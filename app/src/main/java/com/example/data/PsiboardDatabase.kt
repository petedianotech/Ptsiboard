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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

/**
 * Stores personal bigram ("on" -> "my") and trigram ("on my" -> "way")
 * next-word habits so ptsiboard predicts what each user usually types next.
 */
@Entity(
    tableName = "word_transitions",
    primaryKeys = ["contextKey", "nextWord"]
)
data class WordTransition(
    val contextKey: String,
    val nextWord: String,
    val frequency: Int = 1,
    val lastUsed: Long = System.currentTimeMillis()
)

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, timestamp DESC LIMIT 80")
    fun observeAll(): Flow<List<ClipboardEntry>>

    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, timestamp DESC LIMIT 30")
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
    @Query("SELECT * FROM learned_words ORDER BY frequency DESC, lastUsed DESC LIMIT 400")
    fun observeTop(): Flow<List<LearnedWord>>

    @Query("SELECT * FROM learned_words WHERE word LIKE :prefix || '%' ORDER BY frequency DESC, lastUsed DESC LIMIT 8")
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

@Dao
interface TransitionDao {
    @Query(
        "SELECT nextWord FROM word_transitions " +
            "WHERE contextKey = :contextKey " +
            "ORDER BY frequency DESC, lastUsed DESC LIMIT :limit"
    )
    suspend fun getNextWords(contextKey: String, limit: Int = 5): List<String>

    @Query(
        "SELECT * FROM word_transitions " +
            "WHERE contextKey = :contextKey AND nextWord = :nextWord LIMIT 1"
    )
    suspend fun find(contextKey: String, nextWord: String): WordTransition?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transition: WordTransition)

    @Query("DELETE FROM word_transitions")
    suspend fun clearAll()
}

@Database(
    entities = [ClipboardEntry::class, TextSnippet::class, LearnedWord::class, WordTransition::class],
    version = 2,
    exportSchema = false
)
abstract class PsiboardDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao
    abstract fun snippetDao(): SnippetDao
    abstract fun learnedWordDao(): LearnedWordDao
    abstract fun transitionDao(): TransitionDao

    companion object {
        // Preserves user clipboard, shortcuts, and dictionary across app updates.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `word_transitions` (
                        `contextKey` TEXT NOT NULL,
                        `nextWord` TEXT NOT NULL,
                        `frequency` INTEGER NOT NULL,
                        `lastUsed` INTEGER NOT NULL,
                        PRIMARY KEY(`contextKey`, `nextWord`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: PsiboardDatabase? = null

        fun get(context: Context): PsiboardDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PsiboardDatabase::class.java,
                    "ptsiboard_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
