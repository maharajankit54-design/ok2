package com.vedicpanchang.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "jap_mantras")
data class JapMantraEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameHi: String,
    val startingOffset: Long = 0L,
    val currentSessionCount: Long = 0L,
    val lifetimeCount: Long = 0L,
    val currentStreakDays: Int = 0,
    val lastJapDateIso: String = "",
    val graceUsedThisWeek: Boolean = false
)

@Serializable
@Entity(tableName = "jap_ledger")
data class JapLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mantraId: Long,
    val dateIso: String,
    val deltaCount: Long,
    val sourceTag: String, // "TAP", "VOLUME", "LIKHIT", "MANUAL_SYNC", "CUSTOM_START"
    val timestampMillis: Long
)

@Serializable
@Entity(tableName = "jap_sankalps")
data class JapSankalpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mantraId: Long,
    val titleHi: String,
    val targetTotalCount: Long,
    val targetDays: Int,
    val startDateIso: String,
    val chantsPerMinute: Int = 30,
    val isActive: Boolean = true
)

@Serializable
@Entity(tableName = "kundali_profiles")
data class KundaliProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val birthDateIso: String, // YYYY-MM-DD
    val birthTimeIso: String, // HH:mm
    val birthTimeUnknown: Boolean = false,
    val cityId: Int = 1,
    val cityNameHi: String = "गुना",
    val latitude: Double = 24.6464,
    val longitude: Double = 77.3113,
    val timezoneId: String = "Asia/Kolkata",
    val isPrimary: Boolean = false
)

@Serializable
@Entity(tableName = "family_tithis")
data class FamilyTithiEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val eventTypeHi: String, // "जन्मदिन" or "बरसी / पुण्यतिथि"
    val originalDateIso: String,
    val masaHi: String,
    val pakshaHi: String,
    val tithiHi: String,
    val remind7DaysBefore: Boolean = true,
    val remind1DayBefore: Boolean = true
)

@Serializable
@Entity(tableName = "reminder_configs")
data class ReminderConfigEntity(
    @PrimaryKey val key: String, // "EKADASHI_EVE", "PARANA", "MORNING_PANCHANG", "BRAHMAMUHURTA_JAP", "SANDHYA_JAP"
    val titleHi: String,
    val enabled: Boolean,
    val hour24: Int,
    val minute: Int
)
