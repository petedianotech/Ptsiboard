package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class PsiboardRepository private constructor(private val db: PsiboardDatabase) {
    private val clipboardDao = db.clipboardDao()
    private val snippetDao = db.snippetDao()
    private val learnedWordDao = db.learnedWordDao()

    val clipboardEntries: Flow<List<ClipboardEntry>> = clipboardDao.observeAll()
    val snippets: Flow<List<TextSnippet>> = snippetDao.observeAll()
    val learnedWords: Flow<List<LearnedWord>> = learnedWordDao.observeTop()

    suspend fun saveClipboardText(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 4000) return
        val existing = clipboardDao.findByContent(text)
        if (existing != null) {
            clipboardDao.insert(existing.copy(timestamp = System.currentTimeMillis()))
        } else {
            clipboardDao.insert(ClipboardEntry(content = text))
        }
    }

    suspend fun getRecentClipboard(): List<ClipboardEntry> = clipboardDao.getRecent()
    suspend fun togglePin(entry: ClipboardEntry) = clipboardDao.setPinned(entry.id, !entry.isPinned)
    suspend fun deleteClipboard(id: Long) = clipboardDao.deleteById(id)
    suspend fun clearUnpinnedClipboard() = clipboardDao.clearUnpinned()

    suspend fun getAllSnippets(): List<TextSnippet> = snippetDao.getAll()
    suspend fun findSnippet(shortcut: String): TextSnippet? = snippetDao.findByShortcut(shortcut)
    suspend fun saveSnippet(shortcut: String, expansion: String, label: String = "") {
        val cleanShortcut = shortcut.trim()
        val cleanExpansion = expansion.trim()
        if (cleanShortcut.isEmpty() || cleanExpansion.isEmpty()) return
        snippetDao.insert(
            TextSnippet(
                shortcut = cleanShortcut,
                expansion = cleanExpansion,
                label = label.trim()
            )
        )
    }
    suspend fun deleteSnippet(id: Long) = snippetDao.deleteById(id)

    suspend fun recordWord(rawWord: String) {
        val word = rawWord.trim()
        if (word.length < 2 || word.length > 32) return
        if (!word.all { it.isLetter() || it == '\'' || it == '-' }) return
        val lower = word.lowercase()
        val existing = learnedWordDao.find(lower)
        val count = (existing?.frequency ?: 0) + 1
        learnedWordDao.upsert(
            LearnedWord(
                word = lower,
                frequency = count,
                lastUsed = System.currentTimeMillis()
            )
        )
    }

    suspend fun searchLearnedWords(prefix: String): List<LearnedWord> {
        if (prefix.isBlank()) return emptyList()
        return learnedWordDao.searchByPrefix(prefix.lowercase())
    }

    suspend fun deleteLearnedWord(word: String) = learnedWordDao.delete(word)
    suspend fun clearLearnedWords() = learnedWordDao.clearAll()

    companion object {
        @Volatile
        private var instance: PsiboardRepository? = null

        fun get(context: Context): PsiboardRepository =
            instance ?: synchronized(this) {
                instance ?: PsiboardRepository(PsiboardDatabase.get(context)).also { instance = it }
            }
    }
}
