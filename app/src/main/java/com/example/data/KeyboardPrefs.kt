package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PiProviderMode(val id: String, val label: String) {
    FIREBASE_AI_LOGIC("firebase", "Built-in Gemini (Firebase)"),
    CUSTOM_API_KEY("custom_key", "Custom Gemini API Key")
}

enum class KeyboardHeightPreset(val id: String, val label: String, val keyHeightDp: Float) {
    COMPACT("compact", "Compact", 42f),
    NORMAL("normal", "Normal", 48f),
    TALL("tall", "Tall", 54f),
    EXTRA_TALL("extra_tall", "Extra Tall", 60f);

    companion object {
        fun fromId(id: String): KeyboardHeightPreset =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class OneHandMode(val id: String) {
    OFF("off"),
    LEFT("left"),
    RIGHT("right");

    companion object {
        fun fromId(id: String): OneHandMode =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

/**
 * Every tool that can appear in the keyboard's quick-access tools panel.
 * Users can check or uncheck any item right from the keyboard or Settings.
 */
enum class ToolbarTool(val id: String, val label: String) {
    EMOJI("emoji", "Emoji"),
    CLIPBOARD("clipboard", "Clipboard"),
    SNIPPETS("snippets", "Shortcuts"),
    VOICE("voice", "Voice"),
    THEMES("themes", "Themes"),
    RESIZE("resize", "Resize"),
    FLOATING("floating", "Floating"),
    ONE_HAND("one_hand", "One-Hand"),
    NUMBER_ROW("number_row", "Numbers"),
    INCOGNITO("incognito", "Incognito"),
    SETTINGS("settings", "Settings");

    companion object {
        val defaultEnabledIds: Set<String> = entries.map { it.id }.toSet()
    }
}

data class KeyboardSettings(
    val themeId: String = "obsidian_glass",
    // Default square-like keycaps with subtle rounded corners (customizable 2–26dp)
    val keyCornerRadiusDp: Float = 6f,
    val glassOpacity: Float = 0.94f,
    val showKeyBorders: Boolean = true,
    val showNumberRow: Boolean = true,
    val showKeyPopups: Boolean = true,
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
    val heightScale: Float = 1.0f,
    val isFloating: Boolean = false,
    val floatingOffsetX: Float = 0f,
    val floatingOffsetY: Float = 0f,
    val enabledToolbarTools: Set<String> = ToolbarTool.defaultEnabledIds,
    val hapticEnabled: Boolean = true,
    val hapticStrengthMs: Int = 18,
    val soundEnabled: Boolean = false,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val showSuggestions: Boolean = true,
    val spaceCursorSwipe: Boolean = true,
    val backspaceWordDelete: Boolean = true,
    val incognitoMode: Boolean = false,
    val oneHandMode: OneHandMode = OneHandMode.OFF,
    val piProviderMode: PiProviderMode = PiProviderMode.FIREBASE_AI_LOGIC,
    val piModelId: String = DEFAULT_PI_MODEL,
    val piCustomBaseUrl: String = DEFAULT_GEMINI_BASE_URL,
    val piDefaultTone: String = "Professional",
    val piHasCustomKey: Boolean = false,
    val piKeyPreview: String = ""
) {
    val effectiveKeyHeightDp: Float
        get() = (heightPreset.keyHeightDp * heightScale).coerceIn(34f, 74f)

    companion object {
        const val DEFAULT_PI_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_GEMINI_BASE_URL = "https://generativelanguage.googleapis.com"
        val SUPPORTED_MODELS = listOf(
            "gemini-3.5-flash-lite",
            "gemini-4-hydrogen",
            "gemini-3.8-flash"
        )
        val DEFAULT_TONES = listOf(
            "Professional",
            "Friendly",
            "Casual",
            "Bold",
            "Polite",
            "Concise"
        )
    }
}

class KeyboardPrefs private constructor(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var cachedRawKey: String? = null
    @Volatile
    private var cachedHasKey: Boolean = false
    @Volatile
    private var cachedKeyPreview: String = ""
    @Volatile
    private var suppressListener = false

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        if (!suppressListener) {
            _settings.value = readSettings()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun readSettings(): KeyboardSettings {
        val rawEncrypted = prefs.getString(KEY_PI_CUSTOM_API_KEY, "").orEmpty()
        if (rawEncrypted != cachedRawKey) {
            val decrypted = if (rawEncrypted.isNotBlank()) SecureKeyStore.decrypt(rawEncrypted) else ""
            cachedRawKey = rawEncrypted
            cachedHasKey = decrypted.isNotBlank()
            cachedKeyPreview = when {
                decrypted.length > 8 -> "${decrypted.take(4)}••••${decrypted.takeLast(4)}"
                decrypted.isNotEmpty() -> "••••••••"
                else -> ""
            }
        }
        val providerId = prefs.getString(KEY_PI_PROVIDER, PiProviderMode.FIREBASE_AI_LOGIC.id)
        val provider = PiProviderMode.entries.firstOrNull { it.id == providerId }
            ?: PiProviderMode.FIREBASE_AI_LOGIC

        val storedTools = prefs.getStringSet(KEY_ENABLED_TOOLS, null)
        val enabledTools = storedTools?.toSet() ?: ToolbarTool.defaultEnabledIds

        return KeyboardSettings(
            themeId = prefs.getString(KEY_THEME_ID, "obsidian_glass") ?: "obsidian_glass",
            keyCornerRadiusDp = prefs.getFloat(KEY_CORNER_RADIUS, 6f).coerceIn(2f, 26f),
            glassOpacity = prefs.getFloat(KEY_GLASS_OPACITY, 0.94f).coerceIn(0.60f, 1.0f),
            showKeyBorders = prefs.getBoolean(KEY_SHOW_BORDERS, true),
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, true),
            showKeyPopups = prefs.getBoolean(KEY_KEY_POPUPS, true),
            heightPreset = KeyboardHeightPreset.fromId(
                prefs.getString(KEY_HEIGHT_PRESET, KeyboardHeightPreset.NORMAL.id).orEmpty()
            ),
            heightScale = prefs.getFloat(KEY_HEIGHT_SCALE, 1.0f).coerceIn(0.78f, 1.40f),
            isFloating = prefs.getBoolean(KEY_IS_FLOATING, false),
            floatingOffsetX = prefs.getFloat(KEY_FLOAT_X, 0f).coerceIn(-120f, 120f),
            floatingOffsetY = prefs.getFloat(KEY_FLOAT_Y, 0f).coerceIn(-160f, 40f),
            enabledToolbarTools = enabledTools,
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
            hapticStrengthMs = prefs.getInt(KEY_HAPTIC_MS, 18).coerceIn(5, 45),
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, false),
            autoCapitalize = prefs.getBoolean(KEY_AUTO_CAP, true),
            doubleSpacePeriod = prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true),
            showSuggestions = prefs.getBoolean(KEY_SHOW_SUGGESTIONS, true),
            spaceCursorSwipe = prefs.getBoolean(KEY_SPACE_CURSOR, true),
            backspaceWordDelete = prefs.getBoolean(KEY_BACKSPACE_WORD, true),
            incognitoMode = prefs.getBoolean(KEY_INCOGNITO, false),
            oneHandMode = OneHandMode.fromId(prefs.getString(KEY_ONE_HAND, OneHandMode.OFF.id).orEmpty()),
            piProviderMode = provider,
            piModelId = prefs.getString(KEY_PI_MODEL, KeyboardSettings.DEFAULT_PI_MODEL)
                ?.takeIf { it.isNotBlank() } ?: KeyboardSettings.DEFAULT_PI_MODEL,
            piCustomBaseUrl = prefs.getString(KEY_PI_BASE_URL, KeyboardSettings.DEFAULT_GEMINI_BASE_URL)
                ?.takeIf { it.isNotBlank() } ?: KeyboardSettings.DEFAULT_GEMINI_BASE_URL,
            piDefaultTone = prefs.getString(KEY_PI_TONE, "Professional") ?: "Professional",
            piHasCustomKey = cachedHasKey,
            piKeyPreview = cachedKeyPreview
        )
    }

    fun update(block: SharedPreferences.Editor.() -> Unit) {
        suppressListener = true
        try {
            prefs.edit().apply(block).apply()
            _settings.value = readSettings()
        } finally {
            suppressListener = false
        }
    }

    fun setThemeId(id: String) = update { putString(KEY_THEME_ID, id) }
    fun setKeyCornerRadius(dp: Float) = update { putFloat(KEY_CORNER_RADIUS, dp.coerceIn(2f, 26f)) }
    fun setGlassOpacity(alpha: Float) = update { putFloat(KEY_GLASS_OPACITY, alpha.coerceIn(0.60f, 1.0f)) }
    fun setShowKeyBorders(enabled: Boolean) = update { putBoolean(KEY_SHOW_BORDERS, enabled) }
    fun setShowNumberRow(enabled: Boolean) = update { putBoolean(KEY_NUMBER_ROW, enabled) }
    fun setShowKeyPopups(enabled: Boolean) = update { putBoolean(KEY_KEY_POPUPS, enabled) }
    fun setHeightPreset(preset: KeyboardHeightPreset) = update { putString(KEY_HEIGHT_PRESET, preset.id) }
    fun setHeightScale(scale: Float) = update { putFloat(KEY_HEIGHT_SCALE, scale.coerceIn(0.78f, 1.40f)) }
    fun setFloating(enabled: Boolean) = update {
        putBoolean(KEY_IS_FLOATING, enabled)
        if (!enabled) {
            putFloat(KEY_FLOAT_X, 0f)
            putFloat(KEY_FLOAT_Y, 0f)
        }
    }
    fun setFloatingOffset(dx: Float, dy: Float) {
        val clampedX = dx.coerceIn(-120f, 120f)
        val clampedY = dy.coerceIn(-160f, 40f)
        _settings.value = _settings.value.copy(
            floatingOffsetX = clampedX,
            floatingOffsetY = clampedY
        )
        suppressListener = true
        try {
            prefs.edit()
                .putFloat(KEY_FLOAT_X, clampedX)
                .putFloat(KEY_FLOAT_Y, clampedY)
                .apply()
        } finally {
            suppressListener = false
        }
    }
    fun toggleToolbarTool(toolId: String) {
        val current = _settings.value.enabledToolbarTools.toMutableSet()
        if (current.contains(toolId)) {
            if (current.size > 1) current.remove(toolId)
        } else {
            current.add(toolId)
        }
        update { putStringSet(KEY_ENABLED_TOOLS, current) }
    }
    fun setToolbarToolEnabled(toolId: String, enabled: Boolean) {
        val current = _settings.value.enabledToolbarTools.toMutableSet()
        if (enabled) current.add(toolId) else if (current.size > 1) current.remove(toolId)
        update { putStringSet(KEY_ENABLED_TOOLS, current) }
    }
    fun resetToolbarTools() = update { putStringSet(KEY_ENABLED_TOOLS, ToolbarTool.defaultEnabledIds) }

    fun setHapticEnabled(enabled: Boolean) = update { putBoolean(KEY_HAPTIC_ENABLED, enabled) }
    fun setHapticStrengthMs(ms: Int) = update { putInt(KEY_HAPTIC_MS, ms.coerceIn(5, 45)) }
    fun setSoundEnabled(enabled: Boolean) = update { putBoolean(KEY_SOUND_ENABLED, enabled) }
    fun setAutoCapitalize(enabled: Boolean) = update { putBoolean(KEY_AUTO_CAP, enabled) }
    fun setDoubleSpacePeriod(enabled: Boolean) = update { putBoolean(KEY_DOUBLE_SPACE_PERIOD, enabled) }
    fun setShowSuggestions(enabled: Boolean) = update { putBoolean(KEY_SHOW_SUGGESTIONS, enabled) }
    fun setSpaceCursorSwipe(enabled: Boolean) = update { putBoolean(KEY_SPACE_CURSOR, enabled) }
    fun setBackspaceWordDelete(enabled: Boolean) = update { putBoolean(KEY_BACKSPACE_WORD, enabled) }
    fun setIncognitoMode(enabled: Boolean) = update { putBoolean(KEY_INCOGNITO, enabled) }
    fun setOneHandMode(mode: OneHandMode) = update { putString(KEY_ONE_HAND, mode.id) }
    fun setPiProviderMode(mode: PiProviderMode) = update { putString(KEY_PI_PROVIDER, mode.id) }
    fun setPiModelId(modelId: String) = update {
        putString(KEY_PI_MODEL, modelId.trim().ifBlank { KeyboardSettings.DEFAULT_PI_MODEL })
    }
    fun setPiDefaultTone(tone: String) = update { putString(KEY_PI_TONE, tone) }

    fun setPiCustomBaseUrl(url: String) = update {
        val cleaned = url.trim().trimEnd('/')
        val safeUrl = if (cleaned.startsWith("https://")) cleaned else KeyboardSettings.DEFAULT_GEMINI_BASE_URL
        putString(KEY_PI_BASE_URL, safeUrl)
    }

    fun saveCustomApiKey(plainKey: String) {
        val trimmed = plainKey.trim()
        val encrypted = if (trimmed.isNotEmpty()) SecureKeyStore.encrypt(trimmed) else ""
        update { putString(KEY_PI_CUSTOM_API_KEY, encrypted) }
    }

    fun clearCustomApiKey() = update { remove(KEY_PI_CUSTOM_API_KEY) }

    fun getDecryptedCustomApiKey(): String {
        val raw = prefs.getString(KEY_PI_CUSTOM_API_KEY, "").orEmpty()
        return if (raw.isNotBlank()) SecureKeyStore.decrypt(raw) else ""
    }

    companion object {
        private const val PREFS_NAME = "ptsiboard_settings"
        private const val KEY_THEME_ID = "theme_id"
        private const val KEY_CORNER_RADIUS = "corner_radius"
        private const val KEY_GLASS_OPACITY = "glass_opacity"
        private const val KEY_SHOW_BORDERS = "show_borders"
        private const val KEY_NUMBER_ROW = "number_row"
        private const val KEY_KEY_POPUPS = "key_popups"
        private const val KEY_HEIGHT_PRESET = "height_preset"
        private const val KEY_HEIGHT_SCALE = "height_scale"
        private const val KEY_IS_FLOATING = "is_floating"
        private const val KEY_FLOAT_X = "float_x"
        private const val KEY_FLOAT_Y = "float_y"
        private const val KEY_ENABLED_TOOLS = "enabled_toolbar_tools"
        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val KEY_HAPTIC_MS = "haptic_ms"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_AUTO_CAP = "auto_cap"
        private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
        private const val KEY_SHOW_SUGGESTIONS = "show_suggestions"
        private const val KEY_SPACE_CURSOR = "space_cursor"
        private const val KEY_BACKSPACE_WORD = "backspace_word"
        private const val KEY_INCOGNITO = "incognito"
        private const val KEY_ONE_HAND = "one_hand"
        private const val KEY_PI_PROVIDER = "pi_provider"
        private const val KEY_PI_MODEL = "pi_model"
        private const val KEY_PI_BASE_URL = "pi_base_url"
        private const val KEY_PI_TONE = "pi_tone"
        private const val KEY_PI_CUSTOM_API_KEY = "pi_custom_api_key_enc"

        @Volatile
        private var instance: KeyboardPrefs? = null

        fun get(context: Context): KeyboardPrefs =
            instance ?: synchronized(this) {
                instance ?: KeyboardPrefs(context).also { instance = it }
            }
    }
}
