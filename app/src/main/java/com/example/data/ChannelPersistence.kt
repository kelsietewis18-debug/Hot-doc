package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "channel_favorites")
data class ChannelFavorite(
    @PrimaryKey val channelName: String,
    val isFavorite: Boolean = false,
    val customStreamUrl: String? = null,
    val rating: Int = 0, // 0 to 5 stars
    val notes: String = ""
)

@Entity(tableName = "app_logs")
data class AppStateLog(
    @PrimaryKey val key: String,
    val valueString: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "users")
data class UserAccount(
    @PrimaryKey val email: String,
    val displayName: String,
    val passwordHash: String,
    val isGoogleUser: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ChannelFavoriteDao {
    @Query("SELECT * FROM channel_favorites")
    fun getAllFavorites(): Flow<List<ChannelFavorite>>

    @Query("SELECT * FROM channel_favorites WHERE channelName = :name LIMIT 1")
    suspend fun getByName(name: String): ChannelFavorite?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(favorite: ChannelFavorite)

    @Query("DELETE FROM channel_favorites WHERE channelName = :name")
    suspend fun deleteByName(name: String)

    // User accounts
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserAccount)

    // Logs & Global state
    @Query("SELECT * FROM app_logs WHERE `key` = :key LIMIT 1")
    suspend fun getLog(key: String): AppStateLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AppStateLog)
}

@Database(entities = [ChannelFavorite::class, AppStateLog::class, UserAccount::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun channelFavoriteDao(): ChannelFavoriteDao
}

class ChannelRepository(val dao: ChannelFavoriteDao) {
    val allFavorites: Flow<List<ChannelFavorite>> = dao.getAllFavorites()

    suspend fun getFavorite(channelName: String): ChannelFavorite? {
        return dao.getByName(channelName)
    }

    suspend fun setFavorite(channelName: String, isFav: Boolean, customUrl: String? = null, rating: Int = 0) {
        val existing = dao.getByName(channelName) ?: ChannelFavorite(channelName = channelName)
        dao.insertOrUpdate(existing.copy(
            isFavorite = isFav,
            customStreamUrl = customUrl ?: existing.customStreamUrl,
            rating = rating
        ))
    }

    suspend fun getUserByEmail(email: String): UserAccount? {
        return dao.getUserByEmail(email)
    }

    suspend fun registerUser(user: UserAccount) {
        dao.insertUser(user)
    }

    suspend fun saveVerification(isVerified: Boolean) {
        dao.insertLog(AppStateLog("verified", isVerified.toString()))
    }

    suspend fun isAgeVerified(): Boolean {
        val log = dao.getLog("verified")
        return log?.valueString == "true"
    }

    suspend fun clearVerification() {
        dao.insertLog(AppStateLog("verified", "false"))
    }
}
