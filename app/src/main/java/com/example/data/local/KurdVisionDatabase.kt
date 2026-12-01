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

@Entity(tableName = "favorite_channels")
data class FavoriteChannelEntity(
    @PrimaryKey val channelId: String,
    val channelName: String,
    val category: String,
    val logoUrl: String,
    val streamUrl: String,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val channelId: String,
    val channelName: String,
    val category: String,
    val logoUrl: String,
    val streamUrl: String,
    val lastWatchedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_channels")
data class CustomChannelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String,
    val category: String,
    val streamType: String,
    val enabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "registered_devices")
data class RegisteredDeviceEntity(
    @PrimaryKey val deviceId: String,
    val deviceName: String,
    val platform: String,
    val appVersion: String,
    val active: Boolean = true,
    val lastSeenAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface KurdVisionDao {
    @Query("SELECT * FROM favorite_channels ORDER BY addedAtMillis DESC")
    fun observeFavorites(): Flow<List<FavoriteChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(item: FavoriteChannelEntity)

    @Query("DELETE FROM favorite_channels WHERE channelId = :channelId")
    suspend fun deleteFavorite(channelId: String)

    @Query("SELECT * FROM watch_history ORDER BY lastWatchedAtMillis DESC LIMIT 20")
    fun observeHistory(): Flow<List<WatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: WatchHistoryEntity)

    @Query("SELECT * FROM custom_channels ORDER BY createdAtMillis DESC")
    fun observeCustomChannels(): Flow<List<CustomChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomChannel(item: CustomChannelEntity)

    @Query("DELETE FROM custom_channels WHERE id = :id")
    suspend fun deleteCustomChannel(id: String)

    @Query("SELECT * FROM registered_devices ORDER BY lastSeenAtMillis DESC")
    fun observeDevices(): Flow<List<RegisteredDeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: RegisteredDeviceEntity)

    @Query("DELETE FROM registered_devices WHERE deviceId = :deviceId")
    suspend fun deleteDevice(deviceId: String)
}

@Database(
    entities = [
        FavoriteChannelEntity::class,
        WatchHistoryEntity::class,
        CustomChannelEntity::class,
        RegisteredDeviceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KurdVisionDatabase : RoomDatabase() {
    abstract fun dao(): KurdVisionDao

    companion object {
        @Volatile
        private var INSTANCE: KurdVisionDatabase? = null

        fun getInstance(context: Context): KurdVisionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KurdVisionDatabase::class.java,
                    "kurdvision_tv.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
