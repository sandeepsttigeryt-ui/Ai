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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "conversations")
data class ConversationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val conversationId: Long,
  val role: String, // "user" | "assistant" | "system"
  val content: String,
  val providerName: String = "",
  val sourceLinksJson: String = "",
  val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val query: String,
  val summary: String,
  val resultType: String, // "web" | "video"
  val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_reminders")
data class LocalReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val dueLabel: String,
  val isCompleted: Boolean = false,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_entries")
data class MemoryEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val category: String, // "preference" | "fact" | "context"
  val content: String,
  val keywords: String,
  val sourceConversationId: Long = 0L,
  val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ChatDao {
  @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
  fun getAllConversations(): Flow<List<ConversationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertConversation(conversation: ConversationEntity): Long

  @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateConversation(id: Long, title: String, updatedAt: Long)

  @Query("DELETE FROM conversations WHERE id = :id")
  suspend fun deleteConversation(id: Long)

  @Query("DELETE FROM conversations")
  suspend fun clearConversations()

  @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
  fun getMessagesForConversation(conversationId: Long): Flow<List<ChatMessageEntity>>

  @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
  suspend fun getMessagesSnapshot(conversationId: Long): List<ChatMessageEntity>

  @Query("SELECT * FROM chat_messages WHERE conversationId != :excludeConversationId ORDER BY timestamp DESC LIMIT 120")
  suspend fun getRecentOtherMessages(excludeConversationId: Long): List<ChatMessageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: ChatMessageEntity): Long

  @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
  suspend fun deleteMessagesForConversation(conversationId: Long)

  @Query("DELETE FROM chat_messages")
  suspend fun clearMessages()
}

@Dao
interface SearchHistoryDao {
  @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 50")
  fun getRecentSearches(): Flow<List<SearchHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSearch(item: SearchHistoryEntity)

  @Query("DELETE FROM search_history")
  suspend fun clearHistory()
}

@Dao
interface ReminderDao {
  @Query("SELECT * FROM local_reminders ORDER BY isCompleted ASC, createdAt DESC")
  fun getReminders(): Flow<List<LocalReminderEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReminder(reminder: LocalReminderEntity)

  @Query("UPDATE local_reminders SET isCompleted = :completed WHERE id = :id")
  suspend fun setCompleted(id: Long, completed: Boolean)

  @Query("DELETE FROM local_reminders WHERE id = :id")
  suspend fun deleteReminder(id: Long)

  @Query("DELETE FROM local_reminders")
  suspend fun clearReminders()
}

@Dao
interface MemoryDao {
  @Query("SELECT * FROM memory_entries ORDER BY createdAt DESC")
  fun getAllMemories(): Flow<List<MemoryEntryEntity>>

  @Query("SELECT * FROM memory_entries ORDER BY createdAt DESC")
  suspend fun getMemoriesSnapshot(): List<MemoryEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMemory(entry: MemoryEntryEntity): Long

  @Query("DELETE FROM memory_entries WHERE id = :id")
  suspend fun deleteMemory(id: Long)

  @Query("DELETE FROM memory_entries")
  suspend fun clearMemories()
}

@Database(
  entities = [
    ConversationEntity::class,
    ChatMessageEntity::class,
    SearchHistoryEntity::class,
    LocalReminderEntity::class,
    MemoryEntryEntity::class
  ],
  version = 2,
  exportSchema = false
)
abstract class CuteDatabase : RoomDatabase() {
  abstract fun chatDao(): ChatDao
  abstract fun searchHistoryDao(): SearchHistoryDao
  abstract fun reminderDao(): ReminderDao
  abstract fun memoryDao(): MemoryDao

  companion object {
    @Volatile private var INSTANCE: CuteDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `memory_entries` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `category` TEXT NOT NULL,
            `content` TEXT NOT NULL,
            `keywords` TEXT NOT NULL,
            `sourceConversationId` INTEGER NOT NULL,
            `createdAt` INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    fun getInstance(context: Context): CuteDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          CuteDatabase::class.java,
          "cute_ai_local.db"
        )
          .addMigrations(MIGRATION_1_2)
          .build()
          .also { INSTANCE = it }
      }
  }
}

class LocalDataRepository(private val db: CuteDatabase) {
  val conversations: Flow<List<ConversationEntity>> = db.chatDao().getAllConversations()
  val searchHistory: Flow<List<SearchHistoryEntity>> = db.searchHistoryDao().getRecentSearches()
  val reminders: Flow<List<LocalReminderEntity>> = db.reminderDao().getReminders()
  val memories: Flow<List<MemoryEntryEntity>> = db.memoryDao().getAllMemories()

  fun messagesFor(conversationId: Long): Flow<List<ChatMessageEntity>> =
    db.chatDao().getMessagesForConversation(conversationId)

  suspend fun messagesSnapshot(conversationId: Long): List<ChatMessageEntity> =
    db.chatDao().getMessagesSnapshot(conversationId)

  suspend fun createConversation(title: String = "New Conversation"): Long =
    db.chatDao().insertConversation(ConversationEntity(title = title))

  suspend fun appendMessage(
    conversationId: Long,
    role: String,
    content: String,
    providerName: String = "",
    sourceLinksJson: String = "",
    newTitleIfFirst: String? = null
  ) {
    db.chatDao().insertMessage(
      ChatMessageEntity(
        conversationId = conversationId,
        role = role,
        content = content,
        providerName = providerName,
        sourceLinksJson = sourceLinksJson
      )
    )
    if (newTitleIfFirst != null) {
      db.chatDao().updateConversation(
        id = conversationId,
        title = newTitleIfFirst.take(44),
        updatedAt = System.currentTimeMillis()
      )
    } else {
      db.chatDao().updateConversation(
        id = conversationId,
        title = db.chatDao().getMessagesSnapshot(conversationId).firstOrNull()?.content?.take(44) ?: "Conversation",
        updatedAt = System.currentTimeMillis()
      )
    }
  }

  suspend fun deleteConversation(conversationId: Long) {
    db.chatDao().deleteMessagesForConversation(conversationId)
    db.chatDao().deleteConversation(conversationId)
  }

  suspend fun recordSearch(query: String, summary: String, resultType: String) {
    db.searchHistoryDao().insertSearch(
      SearchHistoryEntity(query = query, summary = summary, resultType = resultType)
    )
  }

  suspend fun clearSearchHistory() = db.searchHistoryDao().clearHistory()

  suspend fun addReminder(title: String, dueLabel: String) {
    db.reminderDao().insertReminder(LocalReminderEntity(title = title, dueLabel = dueLabel))
  }

  suspend fun toggleReminder(id: Long, completed: Boolean) =
    db.reminderDao().setCompleted(id, completed)

  suspend fun deleteReminder(id: Long) = db.reminderDao().deleteReminder(id)

  suspend fun addMemory(category: String, content: String, conversationId: Long = 0L) {
    val clean = content.trim()
    if (clean.isBlank()) return
    val existing = db.memoryDao().getMemoriesSnapshot()
    if (existing.any { it.content.equals(clean, ignoreCase = true) }) return
    val keywords = clean.lowercase()
      .split(Regex("[^a-zA-Z0-9\\u0900-\\u097F]+"))
      .filter { it.length >= 3 }
      .distinct()
      .joinToString(",")
    db.memoryDao().insertMemory(
      MemoryEntryEntity(
        category = category,
        content = clean,
        keywords = keywords,
        sourceConversationId = conversationId
      )
    )
  }

  suspend fun deleteMemory(id: Long) = db.memoryDao().deleteMemory(id)

  suspend fun clearMemories() = db.memoryDao().clearMemories()

  suspend fun maybeExtractMemoryFromTurn(userText: String, conversationId: Long) {
    val lower = userText.lowercase().trim()
    val candidate = when {
      lower.startsWith("remember that ") -> userText.substring(14).trim() to "fact"
      lower.startsWith("remember ") -> userText.substring(9).trim() to "fact"
      lower.contains("my name is ") -> userText.trim() to "fact"
      lower.contains("mera naam ") -> userText.trim() to "fact"
      lower.contains("i prefer ") || lower.contains("mujhe ") && lower.contains("pasand") -> userText.trim() to "preference"
      lower.contains("yaad rakhna") || lower.contains("याद रखना") -> userText.trim() to "fact"
      else -> null
    }
    if (candidate != null && candidate.first.length >= 4) {
      addMemory(candidate.second, candidate.first, conversationId)
    }
  }

  /**
   * Retrieval-based local memory (never alters model weights).
   * Returns relevant saved memories plus matching snippets from previous sessions.
   */
  suspend fun retrieveRelevantMemory(query: String, currentConversationId: Long): List<String> {
    val queryTokens = query.lowercase()
      .split(Regex("[^a-zA-Z0-9\\u0900-\\u097F]+"))
      .filter { it.length >= 3 }
      .toSet()

    val saved = db.memoryDao().getMemoriesSnapshot()
    val matchedSaved = saved
      .sortedByDescending { entry ->
        val entryWords = entry.keywords.split(",").toSet()
        val overlap = queryTokens.intersect(entryWords).size
        overlap * 10 + if (entry.category == "preference") 2 else 1
      }
      .take(4)
      .map { "${it.category}: ${it.content}" }

    val pastMatches = if (queryTokens.isNotEmpty()) {
      db.chatDao().getRecentOtherMessages(currentConversationId)
        .filter { msg ->
          val lower = msg.content.lowercase()
          queryTokens.count { tok -> lower.contains(tok) } >= 1
        }
        .take(3)
        .map { msg -> "Past chat (${msg.role}): ${msg.content.take(140)}" }
    } else emptyList()

    return (matchedSaved + pastMatches).distinct().take(6)
  }

  suspend fun clearAllLocalData() {
    db.chatDao().clearMessages()
    db.chatDao().clearConversations()
    db.searchHistoryDao().clearHistory()
    db.reminderDao().clearReminders()
    db.memoryDao().clearMemories()
  }
}
