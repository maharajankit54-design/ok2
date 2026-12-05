package com.vedicpanchang.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        JapMantraEntity::class,
        JapLedgerEntity::class,
        JapSankalpEntity::class,
        KundaliProfileEntity::class,
        FamilyTithiEntity::class,
        ReminderConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun japDao(): JapDao
    abstract fun kundaliDao(): KundaliDao
    abstract fun familyTithiDao(): FamilyTithiDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vedic_panchang_user_data.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
