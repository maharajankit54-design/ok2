package com.vedicpanchang.core.data.city

import android.content.Context
import androidx.room.*
import com.vedicpanchang.core.astrology.CityLocation
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "cities",
    indices = [
        Index(value = ["nameEn"]),
        Index(value = ["nameHi"])
    ]
)
data class CityEntity(
    @PrimaryKey val id: Int,
    val nameEn: String,
    val nameHi: String,
    val stateHi: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val isDefault: Int
) {
    fun toDomain() = CityLocation(
        id = id,
        nameEn = nameEn,
        nameHi = nameHi,
        stateHi = stateHi,
        latitude = latitude,
        longitude = longitude,
        timezoneId = timezoneId
    )
}

@Dao
interface CityDao {
    @Query("SELECT * FROM cities ORDER BY isDefault DESC, nameHi ASC LIMIT 50")
    fun observeDefaultCities(): Flow<List<CityEntity>>

    @Query("""
        SELECT * FROM cities
        WHERE nameHi LIKE '%' || :q || '%'
           OR nameEn LIKE '%' || :q || '%' COLLATE NOCASE
           OR stateHi LIKE '%' || :q || '%'
        ORDER BY
            CASE
                WHEN nameHi LIKE :q || '%' OR nameEn LIKE :q || '%' COLLATE NOCASE THEN 0
                ELSE 1
            END,
            isDefault DESC,
            nameHi ASC
        LIMIT 40
    """)
    suspend fun searchCities(q: String): List<CityEntity>

    @Query("SELECT * FROM cities WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): CityEntity?
}

@Database(entities = [CityEntity::class], version = 1, exportSchema = false)
abstract class CityDatabase : RoomDatabase() {
    abstract fun cityDao(): CityDao

    companion object {
        @Volatile private var INSTANCE: CityDatabase? = null

        fun getInstance(context: Context): CityDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CityDatabase::class.java,
                    "indian_cities_runtime.db"
                )
                    .createFromAsset("databases/indian_cities.db")
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
