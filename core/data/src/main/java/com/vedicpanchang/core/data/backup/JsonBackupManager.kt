package com.vedicpanchang.core.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.vedicpanchang.core.data.db.*
import com.vedicpanchang.core.data.prefs.UserPreferencesRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AppBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val mantras: List<JapMantraEntity>,
    val ledger: List<JapLedgerEntity>,
    val sankalps: List<JapSankalpEntity>,
    val kundaliProfiles: List<KundaliProfileEntity>,
    val familyTithis: List<FamilyTithiEntity>,
    val reminders: List<ReminderConfigEntity>
)

class JsonBackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: UserPreferencesRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToUri(uri: Uri): Result<Int> = runCatching {
        val payload = AppBackupPayload(
            exportedAtMillis = System.currentTimeMillis(),
            mantras = db.japDao().getAllMantras(),
            ledger = db.japDao().getAllLedger(),
            sankalps = db.japDao().getAllSankalps(),
            kundaliProfiles = db.kundaliDao().getAllProfiles(),
            familyTithis = db.familyTithiDao().getAll(),
            reminders = db.reminderDao().getAll()
        )
        val encoded = json.encodeToString(payload)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(encoded.toByteArray(Charsets.UTF_8))
        } ?: error("फ़ाइल लिखने की अनुमति नहीं मिली")
        payload.mantras.size + payload.kundaliProfiles.size + payload.familyTithis.size
    }

    suspend fun importFromUri(uri: Uri): Result<AppBackupPayload> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: error("बैकअप फ़ाइल पढ़ी नहीं जा सकी")
        val payload = json.decodeFromString<AppBackupPayload>(raw)
        require(payload.schemaVersion >= 1) { "अमान्य बैकअप संस्करण" }

        db.withTransaction {
            payload.mantras.forEach { db.japDao().upsertMantra(it) }
            payload.ledger.forEach { db.japDao().insertLedger(it) }
            payload.sankalps.forEach { db.japDao().upsertSankalp(it) }
            payload.kundaliProfiles.forEach { db.kundaliDao().upsertProfile(it) }
            payload.familyTithis.forEach { db.familyTithiDao().upsert(it) }
            payload.reminders.forEach { db.reminderDao().upsert(it) }
        }
        payload
    }

    /** 1-tap DPDP-compliant atomic local erasure. */
    suspend fun deleteAllUserData() {
        db.withTransaction {
            db.japDao().clearLedger()
            db.japDao().clearSankalps()
            db.japDao().clearMantras()
            db.kundaliDao().clearAll()
            db.familyTithiDao().clearAll()
            db.reminderDao().clearAll()
        }
        prefs.resetAllPreferences()
    }
}
