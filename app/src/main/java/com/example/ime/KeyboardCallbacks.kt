package com.example.ime

import com.example.ai.PiAction
import com.example.data.ClipboardEntry
import com.example.data.TextSnippet

enum class KeyboardDrawer {
    NONE,
    ALL_TOOLS,
    EMOJI,
    CLIPBOARD,
    SNIPPETS,
    PI_MENU,
    THEME_QUICK,
    RESIZE,
    VOICE
}

enum class EnterActionType(val label: String) {
    ENTER("↵"),
    DONE("Done"),
    SEARCH("Search"),
    SEND("Send"),
    GO("Go"),
    NEXT("Next")
}

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data object Listening : VoiceUiState
    data class Partial(val text: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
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
    fun onPasteCurrentClipboard()
    fun onTogglePinClipboard(entry: ClipboardEntry)
    fun onDeleteClipboard(id: Long)
    fun onInsertSnippet(snippet: TextSnippet)
    fun onSelectTheme(themeId: String)
    fun onSetHeightScale(scale: Float)
    fun onSetCornerRadius(dp: Float)
    fun onToggleFloating()
    fun onMoveFloating(dx: Float, dy: Float)
    fun onToggleToolbarTool(toolId: String)
    fun onToggleOneHandMode()
    fun onToggleIncognito()
    fun onToggleNumberRow()
    fun onStartVoiceTyping()
    fun onStopVoiceTyping()
    fun onOpenSettings()
    fun onHideKeyboard()
}
