package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.KeyboardSettings
import com.example.data.PiProviderMode
import com.example.ui.ConnectionTestState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSectionTitle
import com.example.ui.components.GlassToggleRow
import com.example.ui.components.GradientPillButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PiViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    connectionTestState: ConnectionTestState,
    onSetPiProvider: (PiProviderMode) -> Unit,
    onSetPiModel: (String) -> Unit,
    onSetPiBaseUrl: (String) -> Unit,
    onSetPiDefaultTone: (String) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onTestConnection: () -> Unit,
    onSetAutoCap: (Boolean) -> Unit,
    onSetDoubleSpacePeriod: (Boolean) -> Unit,
    onSetSuggestions: (Boolean) -> Unit,
    onSetSpaceCursor: (Boolean) -> Unit,
    onSetBackspaceWord: (Boolean) -> Unit,
    onSetHapticEnabled: (Boolean) -> Unit,
    onSetHapticStrengthMs: (Int) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetIncognito: (Boolean) -> Unit,
    onToggleToolbarTool: (String, Boolean) -> Unit,
    onResetToolbarTools: () -> Unit,
    modifier: Modifier = Modifier
) {
    var apiKeyDraft by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }
    var customModelDraft by remember(settings.piModelId) { mutableStateOf(settings.piModelId) }
    var baseUrlDraft by remember(settings.piCustomBaseUrl) { mutableStateOf(settings.piCustomBaseUrl) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Configure PI Gemini AI, typing speed, and haptics", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        // PI Intelligence & Gemini API Configuration Card
        item {
            GlassCard(accentGlow = PiViolet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PiViolet, modifier = Modifier.size(22.dp))
                        Text("PI · Gemini AI", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    StatusPill(
                        label = if (settings.piProviderMode == PiProviderMode.FIREBASE_AI_LOGIC) "No Key Needed"
                        else if (settings.piHasCustomKey) "Key Saved" else "Key Missing",
                        color = if (settings.piProviderMode == PiProviderMode.FIREBASE_AI_LOGIC || settings.piHasCustomKey) {
                            AuroraMint
                        } else CoralError
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Tap PI to fix grammar. Hold 2 seconds for Tone, Social Post, Translate & more.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))

                // Provider Mode Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PiProviderMode.entries.forEach { mode ->
                        val active = mode == settings.piProviderMode
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .testTag("pi_provider_${mode.id}")
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Brush.linearGradient(listOf(CyberCyan, PiViolet))
                                    else Brush.linearGradient(listOf(GlassSurfaceElevated, GlassSurfaceElevated))
                                )
                                .clickable { onSetPiProvider(mode) }
                                .padding(horizontal = 8.dp, vertical = 11.dp)
                        ) {
                            Text(
                                text = if (mode == PiProviderMode.FIREBASE_AI_LOGIC) "Built-in Gemini" else "Custom API Key",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Gemini Model", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardSettings.SUPPORTED_MODELS.forEach { model ->
                        val active = settings.piModelId == model
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) CyberCyan.copy(alpha = 0.24f) else GlassSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (active) CyberCyan else Color.White.copy(alpha = 0.1f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    customModelDraft = model
                                    onSetPiModel(model)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = model,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) CyberCyan else TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customModelDraft,
                    onValueChange = {
                        customModelDraft = it
                        onSetPiModel(it)
                    },
                    label = { Text("Active model ID") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = settingsFieldColors()
                )

                // Custom API Key Config (shown when user selects Custom API Key mode)
                if (settings.piProviderMode == PiProviderMode.CUSTOM_API_KEY) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (settings.piHasCustomKey) "Saved key: ${settings.piKeyPreview} (encrypted on device)"
                        else "Enter your Gemini API key (encrypted locally with Android Keystore)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (settings.piHasCustomKey) AuroraMint else TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        label = { Text("Gemini API Key") },
                        placeholder = { Text("Paste key here...") },
                        singleLine = true,
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Show or hide API key",
                                    tint = TextSecondary
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = CyberCyan)
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("custom_api_key_input"),
                        colors = settingsFieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GradientPillButton(
                            text = "Save Key",
                            onClick = {
                                if (apiKeyDraft.isNotBlank()) {
                                    onSaveApiKey(apiKeyDraft)
                                    apiKeyDraft = ""
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("save_api_key_button")
                        )
                        if (settings.piHasCustomKey) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(GlassSurfaceElevated)
                                    .clickable(onClick = onClearApiKey)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text("Remove", style = MaterialTheme.typography.labelLarge, color = CoralError)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = baseUrlDraft,
                        onValueChange = {
                            baseUrlDraft = it
                            onSetPiBaseUrl(it)
                        },
                        label = { Text("API Base URL (HTTPS)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = settingsFieldColors()
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text("Default Tone", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardSettings.DEFAULT_TONES.forEach { tone ->
                        val active = settings.piDefaultTone == tone
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) PiViolet.copy(alpha = 0.25f) else GlassSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (active) PiViolet else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSetPiDefaultTone(tone) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(tone, style = MaterialTheme.typography.labelSmall, color = if (active) PiViolet else TextSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientPillButton(
                        text = if (connectionTestState is ConnectionTestState.Testing) "Testing..." else "Test PI Connection",
                        icon = Icons.Rounded.AutoAwesome,
                        startColor = CyberCyan,
                        endColor = ElectricIndigo,
                        onClick = onTestConnection,
                        modifier = Modifier.weight(1f).testTag("test_pi_connection_button")
                    )
                    if (connectionTestState is ConnectionTestState.Testing) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = CyberCyan, strokeWidth = 2.dp)
                    }
                }

                when (connectionTestState) {
                    is ConnectionTestState.Success -> {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(AuroraMint.copy(alpha = 0.14f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Connected! Sample fix: \"${connectionTestState.sampleFix}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                    is ConnectionTestState.Error -> {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(CoralError.copy(alpha = 0.14f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralError, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = connectionTestState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                    else -> Unit
                }
            }
        }

        // Fast Typing Preferences
        item {
            GlassSectionTitle("Typing & Speed")
            GlassCard {
                GlassToggleRow(
                    icon = Icons.Rounded.TextFields,
                    title = "Auto-Capitalize",
                    subtitle = "Capitalize the first letter of new sentences",
                    checked = settings.autoCapitalize,
                    onCheckedChange = onSetAutoCap
                )
                GlassToggleRow(
                    icon = Icons.Rounded.Spellcheck,
                    title = "Smart Suggestions",
                    subtitle = "Next-word & fast prefix completion strip",
                    checked = settings.showSuggestions,
                    onCheckedChange = onSetSuggestions
                )
                GlassToggleRow(
                    icon = Icons.Rounded.SpaceBar,
                    title = "Spacebar Cursor Control",
                    subtitle = "Slide finger on space to move cursor",
                    checked = settings.spaceCursorSwipe,
                    onCheckedChange = onSetSpaceCursor
                )
                GlassToggleRow(
                    icon = Icons.Rounded.SpaceBar,
                    title = "Double-Space Period",
                    subtitle = "Tap space twice for quick punctuation",
                    checked = settings.doubleSpacePeriod,
                    onCheckedChange = onSetDoubleSpacePeriod
                )
                GlassToggleRow(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    title = "Fast Word Delete",
                    subtitle = "Hold backspace to delete whole words",
                    checked = settings.backspaceWordDelete,
                    onCheckedChange = onSetBackspaceWord
                )
                GlassToggleRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Incognito Mode",
                    subtitle = "Pause clipboard saving and word learning",
                    checked = settings.incognitoMode,
                    onCheckedChange = onSetIncognito,
                    accent = PiViolet
                )
            }
        }

        // Sound & Haptics
        item {
            GlassSectionTitle("Sound & Haptics")
            GlassCard {
                GlassToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Key Haptic Feedback",
                    subtitle = "Crisp tactile pulse on every press",
                    checked = settings.hapticEnabled,
                    onCheckedChange = onSetHapticEnabled
                )
                if (settings.hapticEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Vibration strength", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("${settings.hapticStrengthMs} ms", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    }
                    Slider(
                        value = settings.hapticStrengthMs.toFloat(),
                        onValueChange = { onSetHapticStrengthMs(it.toInt()) },
                        valueRange = 5f..45f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = CyberCyan,
                            inactiveTrackColor = GlassSurfaceElevated
                        )
                    )
                }
                GlassToggleRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Key Tap Sound",
                    subtitle = "Subtle audio click when typing",
                    checked = settings.soundEnabled,
                    onCheckedChange = onSetSoundEnabled
                )
            }
        }

        // Customizable Quick Tools Grid Checklist
        item {
            GlassSectionTitle(
                title = "Prediction Bar Tools",
                subtitle = "Check or uncheck items shown when you tap ⊞ on the keyboard"
            )
            GlassCard {
                com.example.data.ToolbarTool.entries.forEach { tool ->
                    val checked = settings.enabledToolbarTools.contains(tool.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleToolbarTool(tool.id, !checked) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleToolbarTool(tool.id, it) },
                            colors = androidx.compose.material3.CheckboxDefaults.colors(
                                checkedColor = CyberCyan,
                                checkmarkColor = Color.White
                            )
                        )
                        Icon(
                            imageVector = com.example.ime.iconForTool(tool),
                            contentDescription = null,
                            tint = if (checked) CyberCyan else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = tool.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (checked) TextPrimary else TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassSurfaceElevated)
                        .clickable(onClick = onResetToolbarTools)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Reset all tools", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                }
            }
        }

        // Build Info Card
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
                    Text("ptsiboard v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Android 7.0+ (API 24+) · Pure vector graphics · Auto-incrementing signed GitHub Actions APK.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyberCyan,
    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
    focusedContainerColor = Color(0xFF0A0F1A),
    unfocusedContainerColor = Color(0xFF0A0F1A),
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
