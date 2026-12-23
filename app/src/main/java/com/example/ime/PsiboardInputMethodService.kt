package com.example.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.widget.Toast
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.ai.PiAction
import com.example.ai.PiIntelligenceEngine
import com.example.ai.PiUiState
import com.example.core.KeyboardPage
import com.example.core.ShiftState
import com.example.core.SuggestionEngine
import com.example.data.ClipboardEntry
import com.example.data.KeyboardPrefs
import com.example.data.OneHandMode
import com.example.data.PsiboardRepository
import com.example.data.TextSnippet
import com.example.ui.theme.PtsiboardTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Production Android InputMethodService supporting Android 7.0+ (API 24–37).
 * Hosts Jetpack Compose with explicit Lifecycle, ViewModelStore, and SavedState owners.
 */
class PsiboardInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner,
    KeyboardCallbacks {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefs: KeyboardPrefs
    private lateinit var repository: PsiboardRepository
    private lateinit var piEngine: PiIntelligenceEngine
    private var clipboardManager: ClipboardManager? = null
    private var audioManager: AudioManager? = null
    private var vibrator: Vibrator? = null

    private var piJob: Job? = null
    private var lastSpaceTapMs: Long = 0L

    private var shiftState by mutableStateOf(ShiftState.SHIFTED)
    private var page by mutableStateOf(KeyboardPage.LETTERS)
    private var enterAction by mutableStateOf(EnterActionType.ENTER)
    private var isPasswordField by mutableStateOf(false)
    private var suggestions by mutableStateOf<List<String>>(listOf("I", "Hey", "Thanks"))
    private val piState = MutableStateFlow<PiUiState>(PiUiState.Idle)
    private val clipboardItems = MutableStateFlow<List<ClipboardEntry>>(emptyList())
    private val snippetItems = MutableStateFlow<List<TextSnippet>>(emptyList())

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (isPasswordField || prefs.settings.value.incognitoMode) return@OnPrimaryClipChangedListener
        val text = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!text.isNullOrBlank()) {
            serviceScope.launch(Dispatchers.IO) {
                repository.saveClipboardText(text)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        prefs = KeyboardPrefs.get(this)
        repository = PsiboardRepository.get(this)
        piEngine = PiIntelligenceEngine(this)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        vibrator = resolveVibrator()

        clipboardManager?.addPrimaryClipChangedListener(clipListener)

        serviceScope.launch {
            repository.clipboardEntries.collect { clipboardItems.value = it }
        }
        serviceScope.launch {
            repository.snippets.collect { snippetItems.value = it }
        }
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@PsiboardInputMethodService)
            setViewTreeViewModelStoreOwner(this@PsiboardInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@PsiboardInputMethodService)

            setContent {
                PtsiboardTheme {
                    val settings by prefs.settings.collectAsState()
                    val currentPiState by piState.collectAsState()
                    val clips by clipboardItems.collectAsState()
                    val snippets by snippetItems.collectAsState()

                    PsiboardKeyboardView(
                        settings = settings,
                        suggestions = suggestions,
                        shiftState = shiftState,
                        page = page,
                        enterAction = enterAction,
                        isPasswordField = isPasswordField,
                        piState = currentPiState,
                        clipboardEntries = clips,
                        snippets = snippets,
                        showHideButton = true,
                        onShiftChange = { shiftState = it },
                        onPageChange = { page = it },
                        callbacks = this@PsiboardInputMethodService,
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        piState.value = PiUiState.Idle
        isPasswordField = detectPasswordField(info)
        enterAction = detectEnterAction(info)
        page = when (info?.inputType?.and(InputType.TYPE_MASK_CLASS)) {
            InputType.TYPE_CLASS_NUMBER,
            InputType.TYPE_CLASS_PHONE -> KeyboardPage.NUMERIC
            else -> KeyboardPage.LETTERS
        }
        refreshCapitalizationAndSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        refreshCapitalizationAndSuggestions()
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipListener)
        piJob?.cancel()
        serviceScope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    // ---- KeyboardCallbacks ----

    override fun onCommitText(text: String) {
        val ic = currentInputConnection ?: return
        playKeyFeedback()

        if (text == " ") {
            val now = System.currentTimeMillis()
            val settings = prefs.settings.value

            // Auto-expand snippet shortcut before committing space
            val currentWord = readCurrentWord()
            if (currentWord.isNotEmpty()) {
                val match = snippetItems.value.firstOrNull { it.shortcut.equals(currentWord, ignoreCase = true) }
                if (match != null) {
                    ic.deleteSurroundingText(currentWord.length, 0)
                    ic.commitText(match.expansion + " ", 1)
                    refreshCapitalizationAndSuggestions()
                    return
                }
                if (!isPasswordField && !settings.incognitoMode) {
                    serviceScope.launch(Dispatchers.IO) { repository.recordWord(currentWord) }
                }
            }

            // Double-space period shortcut
            if (settings.doubleSpacePeriod && now - lastSpaceTapMs < 320L) {
                val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                if (before.length == 2 && before[1] == ' ' && before[0].isLetterOrDigit()) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                    lastSpaceTapMs = 0L
                    refreshCapitalizationAndSuggestions()
                    return
                }
            }
            lastSpaceTapMs = now
        } else {
            lastSpaceTapMs = 0L
        }

        ic.commitText(text, 1)
        refreshCapitalizationAndSuggestions()
    }

    override fun onDeleteBackward(deleteWord: Boolean) {
        val ic = currentInputConnection ?: return
        playKeyFeedback()
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else if (deleteWord) {
            val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
            val trimmedEnd = before.trimEnd()
            val lastSpace = trimmedEnd.lastIndexOf(' ')
            val deleteCount = if (lastSpace >= 0) before.length - lastSpace - 1 else before.length
            ic.deleteSurroundingText(deleteCount.coerceAtLeast(1), 0)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        refreshCapitalizationAndSuggestions()
    }

    override fun onMoveCursor(delta: Int) {
        val ic = currentInputConnection ?: return
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0) ?: return
        val target = (extracted.selectionEnd + delta).coerceIn(0, extracted.text.length)
        ic.setSelection(target, target)
    }

    override fun onEnterAction() {
        val ic = currentInputConnection ?: return
        playKeyFeedback()
        val actionId = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(actionId)
        } else {
            ic.commitText("\n", 1)
        }
    }

    override fun onApplySuggestion(word: String) {
        val ic = currentInputConnection ?: return
        playKeyFeedback()
        val current = readCurrentWord()
        if (current.isNotEmpty()) {
            ic.deleteSurroundingText(current.length, 0)
        }
        ic.commitText("$word ", 1)
        if (!isPasswordField && !prefs.settings.value.incognitoMode) {
            serviceScope.launch(Dispatchers.IO) { repository.recordWord(word) }
        }
        refreshCapitalizationAndSuggestions()
    }

    override fun onRunPi(action: PiAction, tone: String?, language: String?) {
        val text = captureTargetTextForPi()
        if (text.isBlank()) {
            piState.value = PiUiState.Error(action, "Type or select some text first so PI can help.")
            return
        }
        piJob?.cancel()
        piJob = serviceScope.launch {
            piEngine.runAction(
                action = action,
                inputText = text,
                tone = tone ?: prefs.settings.value.piDefaultTone,
                targetLanguage = language ?: "Spanish"
            ).collect { state ->
                piState.value = state
            }
        }
    }

    override fun onApplyPiResult(resultText: String, originalText: String) {
        val ic = currentInputConnection ?: return
        replaceTargetText(ic, resultText)
        piState.value = PiUiState.Idle
        refreshCapitalizationAndSuggestions()
    }

    override fun onUndoPi(originalText: String) {
        val ic = currentInputConnection ?: return
        replaceTargetText(ic, originalText)
        piState.value = PiUiState.Idle
        refreshCapitalizationAndSuggestions()
    }

    override fun onCopyText(text: String) {
        clipboardManager?.setPrimaryClip(ClipData.newPlainText("ptsiboard", text))
        Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    override fun onDismissPi() {
        piJob?.cancel()
        piState.value = PiUiState.Idle
    }

    override fun onPasteClipboard(entry: ClipboardEntry) {
        currentInputConnection?.commitText(entry.content, 1)
        refreshCapitalizationAndSuggestions()
    }

    override fun onTogglePinClipboard(entry: ClipboardEntry) {
        serviceScope.launch(Dispatchers.IO) { repository.togglePin(entry) }
    }

    override fun onDeleteClipboard(id: Long) {
        serviceScope.launch(Dispatchers.IO) { repository.deleteClipboard(id) }
    }

    override fun onInsertSnippet(snippet: TextSnippet) {
        currentInputConnection?.commitText(snippet.expansion, 1)
        refreshCapitalizationAndSuggestions()
    }

    override fun onSelectTheme(themeId: String) = prefs.setThemeId(themeId)

    override fun onToggleOneHandMode() {
        val next = when (prefs.settings.value.oneHandMode) {
            OneHandMode.OFF -> OneHandMode.RIGHT
            OneHandMode.RIGHT -> OneHandMode.LEFT
            OneHandMode.LEFT -> OneHandMode.OFF
        }
        prefs.setOneHandMode(next)
    }

    override fun onToggleIncognito() = prefs.setIncognitoMode(!prefs.settings.value.incognitoMode)

    override fun onToggleNumberRow() = prefs.setShowNumberRow(!prefs.settings.value.showNumberRow)

    override fun onOpenVoiceInput() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra("open_tab", "home")
        }
        startActivity(intent)
    }

    override fun onOpenSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra("open_tab", "settings")
        }
        startActivity(intent)
    }

    override fun onHideKeyboard() {
        requestHideSelf(0)
    }

    // ---- Helpers ----

    private fun captureTargetTextForPi(): String {
        val ic = currentInputConnection ?: return ""
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        if (selected.isNotBlank()) return selected.take(2000)
        val before = ic.getTextBeforeCursor(1500, 0)?.toString().orEmpty()
        val after = ic.getTextAfterCursor(500, 0)?.toString().orEmpty()
        return (before + after).take(2000)
    }

    private fun replaceTargetText(ic: android.view.inputmethod.InputConnection, newText: String) {
        ic.beginBatchEdit()
        try {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText(newText, 1)
            } else {
                val beforeLen = ic.getTextBeforeCursor(1500, 0)?.length ?: 0
                val afterLen = ic.getTextAfterCursor(500, 0)?.length ?: 0
                ic.deleteSurroundingText(beforeLen, afterLen)
                ic.commitText(newText, 1)
            }
        } finally {
            ic.endBatchEdit()
        }
    }

    private fun readCurrentWord(): String {
        val before = currentInputConnection?.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        val idx = before.indexOfLast { it.isWhitespace() || it in ".,!?;:()[]{}" }
        return if (idx >= 0) before.substring(idx + 1) else before
    }

    private fun readPreviousWord(): String {
        val before = currentInputConnection?.getTextBeforeCursor(64, 0)?.toString().orEmpty().trimEnd()
        val parts = before.split(Regex("\\s+"))
        return if (parts.size >= 2) parts[parts.size - 2] else parts.lastOrNull().orEmpty()
    }

    private fun refreshCapitalizationAndSuggestions() {
        val settings = prefs.settings.value
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()

        if (settings.autoCapitalize && page == KeyboardPage.LETTERS && shiftState != ShiftState.CAPS_LOCK) {
            val shouldCap = before.isEmpty() ||
                before.endsWith("\n") ||
                before.trimEnd().let { it.isNotEmpty() && it.last() in ".?!" && before.endsWith(" ") }
            shiftState = if (shouldCap) ShiftState.SHIFTED else ShiftState.LOWER
        }

        if (!isPasswordField && settings.showSuggestions) {
            val current = readCurrentWord()
            val prev = readPreviousWord()
            serviceScope.launch(Dispatchers.IO) {
                val learned = if (current.isNotEmpty()) {
                    repository.searchLearnedWords(current).map { it.word }
                } else emptyList()
                suggestions = SuggestionEngine.suggest(current, prev, learned)
            }
        } else {
            suggestions = emptyList()
        }
    }

    private fun detectPasswordField(info: EditorInfo?): Boolean {
        val type = info?.inputType ?: return false
        val variation = type and InputType.TYPE_MASK_VARIATION
        val cls = type and InputType.TYPE_MASK_CLASS
        return (cls == InputType.TYPE_CLASS_TEXT && variation in listOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        )) || (cls == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
    }

    private fun detectEnterAction(info: EditorInfo?): EnterActionType {
        return when (info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)) {
            EditorInfo.IME_ACTION_DONE -> EnterActionType.DONE
            EditorInfo.IME_ACTION_SEARCH -> EnterActionType.SEARCH
            EditorInfo.IME_ACTION_SEND -> EnterActionType.SEND
            EditorInfo.IME_ACTION_GO -> EnterActionType.GO
            EditorInfo.IME_ACTION_NEXT -> EnterActionType.NEXT
            else -> EnterActionType.ENTER
        }
    }

    private fun playKeyFeedback() {
        val settings = prefs.settings.value
        if (settings.soundEnabled) {
            audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
        }
        if (settings.hapticEnabled) {
            val ms = settings.hapticStrengthMs.toLong()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        }
    }

    private fun resolveVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
