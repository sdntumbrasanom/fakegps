package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "location_spots")
data class LocationSpotEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double,
    val isPreset: Boolean = false,
    val isFavorite: Boolean = false,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Dao
interface LocationSpotDao {
    @Query("SELECT * FROM location_spots ORDER BY isFavorite DESC, lastUsedAt DESC")
    fun observeAllSpots(): Flow<List<LocationSpotEntity>>

    @Query("SELECT COUNT(*) FROM location_spots")
    suspend fun countSpots(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpot(spot: LocationSpotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(spots: List<LocationSpotEntity>)

    @Query("UPDATE location_spots SET isFavorite = :favorite WHERE id = :id")
    suspend fun updateFavorite(id: Int, favorite: Boolean)

    @Query("UPDATE location_spots SET lastUsedAt = :timestamp WHERE id = :id")
    suspend fun touchLastUsed(id: Int, timestamp: Long)

    @Query("DELETE FROM location_spots WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Database(entities = [LocationSpotEntity::class], version = 1, exportSchema = false)
abstract class GeoDriftDatabase : RoomDatabase() {
    abstract fun locationSpotDao(): LocationSpotDao

    companion object {
        @Volatile
        private var instance: GeoDriftDatabase? = null

        fun getInstance(context: Context): GeoDriftDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GeoDriftDatabase::class.java,
                    "geodrift_cache.db"
                ).build().also { instance = it }
            }
        }

        val defaultPresets: List<LocationSpotEntity> = listOf(
            LocationSpotEntity(
                name = "Monumen Nasional (Monas)",
                subtitle = "Jakarta Pusat, Indonesia",
                latitude = -6.175392,
                longitude = 106.827153,
                isPreset = true,
                isFavorite = true,
                lastUsedAt = 1007L
            ),
            LocationSpotEntity(
                name = "Gedung Sate",
                subtitle = "Bandung, Jawa Barat",
                latitude = -6.902481,
                longitude = 107.618810,
                isPreset = true,
                isFavorite = false,
                lastUsedAt = 1006L
            ),
            LocationSpotEntity(
                name = "Tugu Yogyakarta",
                subtitle = "Yogyakarta, Indonesia",
                latitude = -7.782921,
                longitude = 110.367079,
                isPreset = true,
                isFavorite = false,
                lastUsedAt = 1005L
            ),
            LocationSpotEntity(
                name = "Pantai Kuta",
                subtitle = "Badung, Bali",
                latitude = -8.718492,
                longitude = 115.168632,
                isPreset = true,
                isFavorite = false,
                lastUsedAt = 1004L
            ),
            LocationSpotEntity(
                name = "Marina Bay Sands",
                subtitle = "Singapura",
                latitude = 1.283416,
                longitude = 103.860650,
                isPreset = true,
                isFavorite = false,
                lastUsedAt = 1003L
            ),
            LocationSpotEntity(
                name = "Shibuya Crossing",
                subtitle = "Tokyo, Jepang",
                latitude = 35.659494,
                longitude = 139.700553,
                isPreset = true,
                isFavorite = false,
                lastUsedAt = 1002L
            ),
            LocationSpotEntity(
                name = "Times Square",
                subtitle = "New York, Amerika Serikat",
                latitude = 40.758896,
                longitude = -73.985130,
                isPreset = true,
                isFavorite = false,
                lastUsedAt = 1001L
            )
        )
    }
}
