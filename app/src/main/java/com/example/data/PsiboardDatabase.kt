package com.example.data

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

@Entity(tableName = "clipboard_entries")
data class ClipboardEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val isPinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "text_snippets")
data class TextSnippet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shortcut: String,
    val expansion: String,
    val label: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learned_words")
data class LearnedWord(
    @PrimaryKey val word: String,
    val frequency: Int = 1,
    val lastUsed: Long = System.currentTimeMillis()
)

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, timestamp DESC LIMIT 60")
    fun observeAll(): Flow<List<ClipboardEntry>>

    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, timestamp DESC LIMIT 25")
    suspend fun getRecent(): List<ClipboardEntry>

    @Query("SELECT * FROM clipboard_entries WHERE content = :content LIMIT 1")
    suspend fun findByContent(content: String): ClipboardEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ClipboardEntry)

    @Query("UPDATE clipboard_entries SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_entries WHERE isPinned = 0")
    suspend fun clearUnpinned()
}

@Dao
interface SnippetDao {
    @Query("SELECT * FROM text_snippets ORDER BY shortcut ASC")
    fun observeAll(): Flow<List<TextSnippet>>

    @Query("SELECT * FROM text_snippets ORDER BY shortcut ASC")
    suspend fun getAll(): List<TextSnippet>

    @Query("SELECT * FROM text_snippets WHERE LOWER(shortcut) = LOWER(:shortcut) LIMIT 1")
    suspend fun findByShortcut(shortcut: String): TextSnippet?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snippet: TextSnippet)

    @Query("DELETE FROM text_snippets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LearnedWordDao {
    @Query("SELECT * FROM learned_words ORDER BY frequency DESC, lastUsed DESC LIMIT 300")
    fun observeTop(): Flow<List<LearnedWord>>

    @Query("SELECT * FROM learned_words WHERE word LIKE :prefix || '%' ORDER BY frequency DESC LIMIT 6")
    suspend fun searchByPrefix(prefix: String): List<LearnedWord>

    @Query("SELECT * FROM learned_words WHERE word = :word LIMIT 1")
    suspend fun find(word: String): LearnedWord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: LearnedWord)

    @Query("DELETE FROM learned_words WHERE word = :word")
    suspend fun delete(word: String)

    @Query("DELETE FROM learned_words")
    suspend fun clearAll()
}

@Database(
    entities = [ClipboardEntry::class, TextSnippet::class, LearnedWord::class],
    version = 1,
    exportSchema = false
)
abstract class PsiboardDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao
    abstract fun snippetDao(): SnippetDao
    abstract fun learnedWordDao(): LearnedWordDao

    companion object {
        @Volatile
        private var instance: PsiboardDatabase? = null

        fun get(context: Context): PsiboardDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PsiboardDatabase::class.java,
                    "ptsiboard_local.db"
                ).build().also { instance = it }
            }
    }
}
