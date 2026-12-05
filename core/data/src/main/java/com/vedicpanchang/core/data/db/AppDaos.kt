package com.vedicpanchang.core.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface JapDao {
    @Query("SELECT * FROM jap_mantras ORDER BY id ASC")
    fun observeMantras(): Flow<List<JapMantraEntity>>

    @Query("SELECT * FROM jap_mantras ORDER BY id ASC")
    suspend fun getAllMantras(): List<JapMantraEntity>

    @Query("SELECT * FROM jap_mantras WHERE id = :id LIMIT 1")
    suspend fun getMantraById(id: Long): JapMantraEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMantra(mantra: JapMantraEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedger(entry: JapLedgerEntity): Long

    @Query("SELECT COALESCE(SUM(deltaCount), 0) FROM jap_ledger WHERE mantraId = :mantraId AND dateIso = :dateIso AND sourceTag != 'CUSTOM_START'")
    fun observeTodayCount(mantraId: Long, dateIso: String): Flow<Long>

    @Query("SELECT * FROM jap_ledger ORDER BY timestampMillis DESC")
    suspend fun getAllLedger(): List<JapLedgerEntity>

    @Query("SELECT * FROM jap_sankalps WHERE isActive = 1 ORDER BY id DESC")
    fun observeActiveSankalps(): Flow<List<JapSankalpEntity>>

    @Query("SELECT * FROM jap_sankalps")
    suspend fun getAllSankalps(): List<JapSankalpEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSankalp(sankalp: JapSankalpEntity): Long

    @Query("DELETE FROM jap_ledger")
    suspend fun clearLedger()

    @Query("DELETE FROM jap_sankalps")
    suspend fun clearSankalps()

    @Query("DELETE FROM jap_mantras")
    suspend fun clearMantras()
}

@Dao
interface KundaliDao {
    @Query("SELECT * FROM kundali_profiles ORDER BY isPrimary DESC, id DESC")
    fun observeProfiles(): Flow<List<KundaliProfileEntity>>

    @Query("SELECT * FROM kundali_profiles WHERE isPrimary = 1 LIMIT 1")
    fun observePrimaryProfile(): Flow<KundaliProfileEntity?>

    @Query("SELECT * FROM kundali_profiles")
    suspend fun getAllProfiles(): List<KundaliProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: KundaliProfileEntity): Long

    @Query("UPDATE kundali_profiles SET isPrimary = 0")
    suspend fun clearPrimaryFlags()

    @Delete
    suspend fun deleteProfile(profile: KundaliProfileEntity)

    @Query("DELETE FROM kundali_profiles")
    suspend fun clearAll()
}

@Dao
interface FamilyTithiDao {
    @Query("SELECT * FROM family_tithis ORDER BY id DESC")
    fun observeAll(): Flow<List<FamilyTithiEntity>>

    @Query("SELECT * FROM family_tithis")
    suspend fun getAll(): List<FamilyTithiEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FamilyTithiEntity): Long

    @Delete
    suspend fun delete(item: FamilyTithiEntity)

    @Query("DELETE FROM family_tithis")
    suspend fun clearAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminder_configs")
    fun observeAll(): Flow<List<ReminderConfigEntity>>

    @Query("SELECT * FROM reminder_configs")
    suspend fun getAll(): List<ReminderConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: ReminderConfigEntity)

    @Query("DELETE FROM reminder_configs")
    suspend fun clearAll()
}
