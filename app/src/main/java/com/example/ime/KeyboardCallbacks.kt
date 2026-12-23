package com.example.ime

import com.example.ai.PiAction
import com.example.data.ClipboardEntry
import com.example.data.TextSnippet

enum class KeyboardDrawer {
    NONE,
    EMOJI,
    CLIPBOARD,
    SNIPPETS,
    PI_MENU,
    THEME_QUICK
}

enum class EnterActionType(val label: String) {
    ENTER("↵"),
    DONE("Done"),
    SEARCH("Search"),
    SEND("Send"),
    GO("Go"),
    NEXT("Next")
}

interface KeyboardCallbacks {
    fun onCommitText(text: String)
    fun onDeleteBackward(deleteWord: Boolean = false)
    fun onMoveCursor(delta: Int)
    fun onEnterAction()
    fun onApplySuggestion(word: String)
    fun onRunPi(action: PiAction, tone: String? = null, language: String? = null)
    fun onApplyPiResult(resultText: String, originalText: String)
    fun onUndoPi(originalText: String)
    fun onCopyText(text: String)
    fun onDismissPi()
    fun onPasteClipboard(entry: ClipboardEntry)
    fun onTogglePinClipboard(entry: ClipboardEntry)
    fun onDeleteClipboard(id: Long)
    fun onInsertSnippet(snippet: TextSnippet)
    fun onSelectTheme(themeId: String)
    fun onToggleOneHandMode()
    fun onToggleIncognito()
    fun onToggleNumberRow()
    fun onOpenVoiceInput()
    fun onOpenSettings()
    fun onHideKeyboard()
}
