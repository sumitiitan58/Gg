package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val text: String,
    val moodTag: String,
    val actionSuggestionJson: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "intent_audit_logs")
data class IntentAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionType: String,
    val summary: String,
    val riskTier: String, // "STANDARD" or "PROTECTED"
    val status: String,   // "EXECUTED", "CANCELLED", "DENIED", "UNAVAILABLE"
    val timestamp: Long = System.currentTimeMillis(),
)

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 16): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface IntentAuditDao {
    @Query("SELECT * FROM intent_audit_logs ORDER BY timestamp DESC, id DESC LIMIT 60")
    fun observeRecent(): Flow<List<IntentAuditEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: IntentAuditEntity): Long

    @Query("DELETE FROM intent_audit_logs")
    suspend fun clearAll()
}

@Database(
    entities = [ChatMessageEntity::class, IntentAuditEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun intentAuditDao(): IntentAuditDao

    companion object {
        @Volatile
        private var INSTANCE: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class JarvisLocalRepository(
    private val chatDao: ChatMessageDao,
    private val auditDao: IntentAuditDao,
) {
    val messages: Flow<List<ChatMessageEntity>> = chatDao.observeAll()
    val auditLogs: Flow<List<IntentAuditEntity>> = auditDao.observeRecent()

    suspend fun getRecentChatHistory(limit: Int = 14): List<ChatMessageEntity> {
        return chatDao.getRecent(limit).reversed()
    }

    suspend fun saveMessage(
        role: String,
        text: String,
        moodTag: String,
        actionSuggestionJson: String? = null,
    ): Long {
        return chatDao.insert(
            ChatMessageEntity(
                role = role,
                text = text,
                moodTag = moodTag,
                actionSuggestionJson = actionSuggestionJson,
            )
        )
    }

    suspend fun logAudit(
        actionType: String,
        summary: String,
        riskTier: String,
        status: String,
    ) {
        auditDao.insert(
            IntentAuditEntity(
                actionType = actionType,
                summary = summary,
                riskTier = riskTier,
                status = status,
            )
        )
    }

    suspend fun clearChatHistory() = chatDao.clearAll()

    suspend fun clearAuditLogs() = auditDao.clearAll()
}
