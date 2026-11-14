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
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val content: String,
    val modelUsed: String,
    val thinkingMode: Boolean = false,
    val mediaUri: String? = null,
    val mediaType: String? = null, // "IMAGE", "VIDEO", "AUDIO"
    val groundingInfo: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "studio_media")
data class StudioMediaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prompt: String,
    val mediaType: String, // "IMAGE" or "VIDEO"
    val modelUsed: String,
    val aspectRatio: String,
    val resolution: String,
    val base64Data: String? = null,
    val statusNote: String = "Completado",
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "direct_bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetQueryOrUrl: String,
    val category: String, // "SUPERBUSCADOR", "DEEPWEB_ONION", "DORK", "EVIDENCE_OCR", "COORDINATES"
    val engineUsed: String,
    val strictExactMatch: Boolean = true,
    val notes: String = "",
    val syncedToCloudVault: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface AegisDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()

    @Query("SELECT * FROM studio_media ORDER BY timestamp DESC")
    fun getAllStudioMedia(): Flow<List<StudioMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudioMedia(media: StudioMediaEntity): Long

    @Query("DELETE FROM studio_media WHERE id = :id")
    suspend fun deleteStudioMedia(id: Long)

    @Query("DELETE FROM studio_media")
    suspend fun clearAllStudioMedia()

    @Query("SELECT * FROM direct_bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM direct_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("DELETE FROM direct_bookmarks")
    suspend fun clearAllBookmarks()
}

@Database(
    entities = [
        ChatMessageEntity::class,
        StudioMediaEntity::class,
        BookmarkEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun aegisDao(): AegisDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aegis_cyber_vault.db"
                ).fallbackToDestructiveMigration(true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class AegisRepository(private val dao: AegisDao) {
    val allMessages: Flow<List<ChatMessageEntity>> = dao.getAllMessages()
    val allStudioMedia: Flow<List<StudioMediaEntity>> = dao.getAllStudioMedia()
    val allBookmarks: Flow<List<BookmarkEntity>> = dao.getAllBookmarks()

    suspend fun insertMessage(message: ChatMessageEntity): Long = dao.insertMessage(message)
    suspend fun clearMessages() = dao.clearAllMessages()

    suspend fun insertStudioMedia(media: StudioMediaEntity): Long = dao.insertStudioMedia(media)
    suspend fun deleteStudioMedia(id: Long) = dao.deleteStudioMedia(id)

    suspend fun insertBookmark(bookmark: BookmarkEntity): Long = dao.insertBookmark(bookmark)
    suspend fun deleteBookmark(id: Long) = dao.deleteBookmark(id)

    suspend fun wipeEntireVault() {
        dao.clearAllMessages()
        dao.clearAllStudioMedia()
        dao.clearAllBookmarks()
    }
}
