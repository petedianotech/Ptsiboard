package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.PiAction
import com.example.ai.PiIntelligenceEngine
import com.example.ai.PiUiState
import com.example.data.ClipboardEntry
import com.example.data.KeyboardHeightPreset
import com.example.data.KeyboardPrefs
import com.example.data.KeyboardSettings
import com.example.data.LearnedWord
import com.example.data.OneHandMode
import com.example.data.PiProviderMode
import com.example.data.PsiboardRepository
import com.example.data.TextSnippet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("Home"),
    THEMES("Themes"),
    TOOLS("Tools"),
    SETTINGS("Settings")
}

sealed interface ConnectionTestState {
    data object Idle : ConnectionTestState
    data object Testing : ConnectionTestState
    data class Success(val sampleFix: String) : ConnectionTestState
    data class Error(val message: String) : ConnectionTestState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = KeyboardPrefs.get(application)
    private val repository = PsiboardRepository.get(application)
    private val piEngine = PiIntelligenceEngine(application)
    private val clipboardManager = application.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    val settings: StateFlow<KeyboardSettings> = prefs.settings

    val clipboardEntries: StateFlow<List<ClipboardEntry>> = repository.clipboardEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val snippets: StateFlow<List<TextSnippet>> = repository.snippets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learnedWords: StateFlow<List<LearnedWord>> = repository.learnedWords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isImeEnabled = MutableStateFlow(false)
    val isImeEnabled: StateFlow<Boolean> = _isImeEnabled.asStateFlow()

    private val _isImeSelected = MutableStateFlow(false)
    val isImeSelected: StateFlow<Boolean> = _isImeSelected.asStateFlow()

    private val _previewPiState = MutableStateFlow<PiUiState>(PiUiState.Idle)
    val previewPiState: StateFlow<PiUiState> = _previewPiState.asStateFlow()

    private val _connectionTestState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val connectionTestState: StateFlow<ConnectionTestState> = _connectionTestState.asStateFlow()

    private var piPreviewJob: Job? = null

    init {
        refreshImeStatus()
        seedStarterSnippetsIfEmpty()
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val pkg = ctx.packageName
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        val defaultId = android.provider.Settings.Secure.getString(
            ctx.contentResolver,
            android.provider.Settings.Secure.DEFAULT_INPUT_METHOD
        ).orEmpty()
        _isImeEnabled.value = enabled
        _isImeSelected.value = defaultId.startsWith(pkg)
    }

    private fun seedStarterSnippetsIfEmpty() {
        viewModelScope.launch(Dispatchers.IO) {
            if (repository.getAllSnippets().isEmpty()) {
                repository.saveSnippet("//todo", "TODO: Follow up after release check", "Dev TODO")
                repository.saveSnippet(";sig", "Best regards,\nSent via ptsiboard", "Signature")
                repository.saveSnippet("gitfix", "fix: resolve issue and improve stability", "Commit")
            }
        }
    }

    // ---- PI Preview Sandbox ----
    fun runPiOnPreview(text: String, action: PiAction, tone: String? = null, language: String? = null) {
        if (text.isBlank()) {
            _previewPiState.value = PiUiState.Error(action, "Type something in the box first so PI can help.")
            return
        }
        piPreviewJob?.cancel()
        piPreviewJob = viewModelScope.launch {
            piEngine.runAction(
                action = action,
                inputText = text,
                tone = tone ?: settings.value.piDefaultTone,
                targetLanguage = language ?: "Spanish"
            ).collect { _previewPiState.value = it }
        }
    }

    fun dismissPreviewPi() {
        piPreviewJob?.cancel()
        _previewPiState.value = PiUiState.Idle
    }

    // ---- Settings actions ----
    fun setThemeId(id: String) = prefs.setThemeId(id)
    fun setKeyCornerRadius(dp: Float) = prefs.setKeyCornerRadius(dp)
    fun setGlassOpacity(alpha: Float) = prefs.setGlassOpacity(alpha)
    fun setShowKeyBorders(enabled: Boolean) = prefs.setShowKeyBorders(enabled)
    fun setShowNumberRow(enabled: Boolean) = prefs.setShowNumberRow(enabled)
    fun setShowKeyPopups(enabled: Boolean) = prefs.setShowKeyPopups(enabled)
    fun setHeightPreset(preset: KeyboardHeightPreset) = prefs.setHeightPreset(preset)
    fun setHeightScale(scale: Float) = prefs.setHeightScale(scale)
    fun setFloating(enabled: Boolean) = prefs.setFloating(enabled)
    fun toggleFloating() = prefs.setFloating(!settings.value.isFloating)
    fun moveFloating(dx: Float, dy: Float) {
        val cur = settings.value
        prefs.setFloatingOffset(cur.floatingOffsetX + dx, cur.floatingOffsetY + dy)
    }
    fun toggleToolbarTool(toolId: String) = prefs.toggleToolbarTool(toolId)
    fun setToolbarToolEnabled(toolId: String, enabled: Boolean) = prefs.setToolbarToolEnabled(toolId, enabled)
    fun resetToolbarTools() = prefs.resetToolbarTools()
    fun setHapticEnabled(enabled: Boolean) = prefs.setHapticEnabled(enabled)
    fun setHapticStrengthMs(ms: Int) = prefs.setHapticStrengthMs(ms)
    fun setSoundEnabled(enabled: Boolean) = prefs.setSoundEnabled(enabled)
    fun setAutoCapitalize(enabled: Boolean) = prefs.setAutoCapitalize(enabled)
    fun setDoubleSpacePeriod(enabled: Boolean) = prefs.setDoubleSpacePeriod(enabled)
    fun setShowSuggestions(enabled: Boolean) = prefs.setShowSuggestions(enabled)
    fun setSpaceCursorSwipe(enabled: Boolean) = prefs.setSpaceCursorSwipe(enabled)
    fun setBackspaceWordDelete(enabled: Boolean) = prefs.setBackspaceWordDelete(enabled)
    fun setIncognitoMode(enabled: Boolean) = prefs.setIncognitoMode(enabled)
    fun setOneHandMode(mode: OneHandMode) = prefs.setOneHandMode(mode)
    fun toggleOneHandMode() {
        val next = when (settings.value.oneHandMode) {
            OneHandMode.OFF -> OneHandMode.RIGHT
            OneHandMode.RIGHT -> OneHandMode.LEFT
            OneHandMode.LEFT -> OneHandMode.OFF
        }
        prefs.setOneHandMode(next)
    }

    fun setPiProviderMode(mode: PiProviderMode) {
        prefs.setPiProviderMode(mode)
        _connectionTestState.value = ConnectionTestState.Idle
    }

    fun setPiModelId(modelId: String) = prefs.setPiModelId(modelId)
    fun setPiCustomBaseUrl(url: String) = prefs.setPiCustomBaseUrl(url)
    fun setPiDefaultTone(tone: String) = prefs.setPiDefaultTone(tone)

    fun saveCustomApiKey(key: String) {
        prefs.saveCustomApiKey(key)
        _connectionTestState.value = ConnectionTestState.Idle
    }

    fun clearCustomApiKey() {
        prefs.clearCustomApiKey()
        _connectionTestState.value = ConnectionTestState.Idle
    }

    fun testPiConnection() {
        viewModelScope.launch {
            _connectionTestState.value = ConnectionTestState.Testing
            val res = piEngine.testConnection()
            _connectionTestState.value = res.fold(
                onSuccess = { ConnectionTestState.Success(it) },
                onFailure = { ConnectionTestState.Error(it.message ?: "Connection failed") }
            )
        }
    }

    // ---- Clipboard, Snippets, Dictionary ----
    fun copyToClipboard(text: String) {
        clipboardManager?.setPrimaryClip(ClipData.newPlainText("ptsiboard", text))
        Toast.makeText(getApplication(), "Copied", Toast.LENGTH_SHORT).show()
    }

    fun saveManualClipboard(text: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.saveClipboardText(text) }
    }

    fun togglePinClipboard(entry: ClipboardEntry) {
        viewModelScope.launch(Dispatchers.IO) { repository.togglePin(entry) }
    }

    fun deleteClipboard(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteClipboard(id) }
    }

    fun clearUnpinnedClipboard() {
        viewModelScope.launch(Dispatchers.IO) { repository.clearUnpinnedClipboard() }
    }

    fun saveSnippet(shortcut: String, expansion: String, label: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.saveSnippet(shortcut, expansion, label) }
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteSnippet(id) }
    }

    fun deleteLearnedWord(word: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.deleteLearnedWord(word) }
    }

    fun clearLearnedWords() {
        viewModelScope.launch(Dispatchers.IO) { repository.clearLearnedWords() }
    }

    fun getLatestSystemClipboard(): String = runCatching {
        clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString().orEmpty()
    }.getOrDefault("")

    fun recordLearnedWord(word: String, prev1: String = "", prev2: String = "") {
        if (!settings.value.incognitoMode) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.recordWord(word)
                if (prev1.isNotBlank()) {
                    repository.recordWordSequence(prev2, prev1, word)
                }
            }
        }
    }

    suspend fun predictPersonalNext(prev2: String, prev1: String): List<String> =
        repository.predictPersonalNextWords(prev2, prev1, limit = 4)
}
