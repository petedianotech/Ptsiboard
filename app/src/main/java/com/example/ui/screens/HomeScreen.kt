package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.PiAction
import com.example.ai.PiUiState
import com.example.core.KeyboardPage
import com.example.core.KeyboardThemes
import com.example.core.ShiftState
import com.example.core.SuggestionEngine
import com.example.data.ClipboardEntry
import com.example.data.KeyboardSettings
import com.example.data.TextSnippet
import com.example.ime.EnterActionType
import com.example.ime.KeyboardCallbacks
import com.example.ime.PsiboardKeyboardView
import com.example.ime.VoiceUiState
import com.example.ui.AppTab
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.PiViolet
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    settings: KeyboardSettings,
    isImeEnabled: Boolean,
    isImeSelected: Boolean,
    piState: PiUiState,
    clipboardEntries: List<ClipboardEntry>,
    snippets: List<TextSnippet>,
    onNavigate: (AppTab) -> Unit,
    onRunPi: (String, PiAction, String?, String?) -> Unit,
    onDismissPi: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleOneHand: () -> Unit,
    onToggleIncognito: () -> Unit,
    onToggleNumberRow: () -> Unit,
    onTogglePinClipboard: (ClipboardEntry) -> Unit,
    onDeleteClipboard: (Long) -> Unit,
    onCopyText: (String) -> Unit,
    onGetLatestClipboard: () -> String,
    onSetHeightScale: (Float) -> Unit,
    onSetCornerRadius: (Float) -> Unit,
    onToggleFloating: () -> Unit,
    onMoveFloating: (Float, Float) -> Unit,
    onToggleToolbarTool: (String) -> Unit,
    onLearnWord: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = remember(settings.themeId) { KeyboardThemes.byId(settings.themeId) }

    var sandboxValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = "hey im testing ptsiboard and its super fast cant wait to share",
                selection = TextRange(61)
            )
        )
    }
    var shiftState by remember { mutableStateOf(ShiftState.LOWER) }
    var page by remember { mutableStateOf(KeyboardPage.LETTERS) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            val updated = (sandboxValue.text + " " + spoken).trim()
            sandboxValue = TextFieldValue(updated, TextRange(updated.length))
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchVoiceIntent(context, speechLauncher::launch)
        } else {
            Toast.makeText(context, "Mic permission is needed for voice typing", Toast.LENGTH_SHORT).show()
        }
    }

    val triggerVoice = {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchVoiceIntent(context, speechLauncher::launch)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val currentWord = remember(sandboxValue.text, sandboxValue.selection) {
        val before = sandboxValue.text.take(sandboxValue.selection.end.coerceIn(0, sandboxValue.text.length))
        val idx = before.indexOfLast { it.isWhitespace() || it in ".,!?;:" }
        if (idx >= 0) before.substring(idx + 1) else before
    }

    val previousWords = remember(sandboxValue.text, sandboxValue.selection) {
        val before = sandboxValue.text.take(sandboxValue.selection.end.coerceIn(0, sandboxValue.text.length))
        val tokens = before.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val pool = if (currentWord.isNotEmpty() && tokens.isNotEmpty()) tokens.dropLast(1) else tokens
        val p1 = pool.lastOrNull().orEmpty().trim(',', '.', '!', '?')
        val p2 = if (pool.size >= 2) pool[pool.size - 2].trim(',', '.', '!', '?') else ""
        p1 to p2
    }

    val suggestions = remember(currentWord, previousWords) {
        SuggestionEngine.suggest(
            currentWord = currentWord,
            previousWord = previousWords.first,
            secondPreviousWord = previousWords.second
        )
    }

    val callbacks = remember(sandboxValue, settings, snippets) {
        object : KeyboardCallbacks {
            override fun onCommitText(text: String) {
                val sel = sandboxValue.selection
                val s = sandboxValue.text
                val start = sel.min.coerceIn(0, s.length)
                val end = sel.max.coerceIn(0, s.length)

                if (text == " " && currentWord.isNotEmpty()) {
                    val snippet = snippets.firstOrNull { it.shortcut.equals(currentWord, ignoreCase = true) }
                    if (snippet != null) {
                        val repStart = (start - currentWord.length).coerceAtLeast(0)
                        val nextText = s.substring(0, repStart) + snippet.expansion + " " + s.substring(end)
                        val caret = repStart + snippet.expansion.length + 1
                        sandboxValue = TextFieldValue(nextText, TextRange(caret))
                        return
                    }
                    onLearnWord(currentWord, previousWords.first, previousWords.second)
                }

                val nextText = s.substring(0, start) + text + s.substring(end)
                sandboxValue = TextFieldValue(nextText, TextRange(start + text.length))
            }

            override fun onDeleteBackward(deleteWord: Boolean) {
                val sel = sandboxValue.selection
                val s = sandboxValue.text
                val start = sel.min.coerceIn(0, s.length)
                val end = sel.max.coerceIn(0, s.length)
                if (start != end) {
                    sandboxValue = TextFieldValue(s.removeRange(start, end), TextRange(start))
                } else if (start > 0) {
                    val deleteCount = if (deleteWord) {
                        val before = s.substring(0, start).trimEnd()
                        val idx = before.lastIndexOf(' ')
                        if (idx >= 0) start - idx - 1 else start
                    } else 1
                    val newStart = (start - deleteCount.coerceAtLeast(1)).coerceAtLeast(0)
                    sandboxValue = TextFieldValue(s.removeRange(newStart, start), TextRange(newStart))
                }
            }

            override fun onMoveCursor(delta: Int) {
                val pos = (sandboxValue.selection.end + delta).coerceIn(0, sandboxValue.text.length)
                sandboxValue = sandboxValue.copy(selection = TextRange(pos))
            }

            override fun onEnterAction() = onCommitText("\n")

            override fun onApplySuggestion(word: String) {
                val s = sandboxValue.text
                val end = sandboxValue.selection.end.coerceIn(0, s.length)
                val start = (end - currentWord.length).coerceAtLeast(0)
                val nextText = s.substring(0, start) + "$word " + s.substring(end)
                sandboxValue = TextFieldValue(nextText, TextRange(start + word.length + 1))
                onLearnWord(word, previousWords.first, previousWords.second)
            }

            override fun onRunPi(action: PiAction, tone: String?, language: String?) {
                val selected = sandboxValue.let {
                    if (it.selection.min != it.selection.max) {
                        it.text.substring(it.selection.min, it.selection.max)
                    } else it.text
                }
                onRunPi(selected, action, tone, language)
            }

            override fun onApplyPiResult(resultText: String, originalText: String) {
                sandboxValue = TextFieldValue(resultText, TextRange(resultText.length))
                onDismissPi()
            }

            override fun onUndoPi(originalText: String) {
                sandboxValue = TextFieldValue(originalText, TextRange(originalText.length))
                onDismissPi()
            }

            override fun onCopyText(text: String) = onCopyText(text)
            override fun onDismissPi() = onDismissPi()
            override fun onPasteClipboard(entry: ClipboardEntry) = onCommitText(entry.content)
            override fun onPasteCurrentClipboard() {
                val clip = onGetLatestClipboard()
                if (clip.isNotBlank()) onCommitText(clip)
            }
            override fun onTogglePinClipboard(entry: ClipboardEntry) = onTogglePinClipboard(entry)
            override fun onDeleteClipboard(id: Long) = onDeleteClipboard(id)
            override fun onInsertSnippet(snippet: TextSnippet) = onCommitText(snippet.expansion)
            override fun onSelectTheme(themeId: String) = onSelectTheme(themeId)
            override fun onSetHeightScale(scale: Float) = onSetHeightScale(scale)
            override fun onSetCornerRadius(dp: Float) = onSetCornerRadius(dp)
            override fun onToggleFloating() = onToggleFloating()
            override fun onMoveFloating(dx: Float, dy: Float) = onMoveFloating(dx, dy)
            override fun onToggleToolbarTool(toolId: String) = onToggleToolbarTool(toolId)
            override fun onToggleOneHandMode() = onToggleOneHand()
            override fun onToggleIncognito() = onToggleIncognito()
            override fun onToggleNumberRow() = onToggleNumberRow()
            override fun onStartVoiceTyping() = triggerVoice()
            override fun onStopVoiceTyping() {}
            override fun onOpenSettings() = onNavigate(AppTab.SETTINGS)
            override fun onHideKeyboard() {}
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Vector-only Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(palette.accentStart.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))
                        ),
                        RoundedCornerShape(28.dp)
                    )
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_ptsiboard_hero),
                    contentDescription = stringResource(R.string.cd_hero_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = when {
                                isImeSelected -> "Active Keyboard"
                                isImeEnabled -> "Enabled · Switch Now"
                                else -> "Ready to Enable"
                            },
                            color = when {
                                isImeSelected -> AuroraMint
                                isImeEnabled -> SolarAmber
                                else -> CyberCyan
                            }
                        )
                        IconButton(onClick = { onNavigate(AppTab.SETTINGS) }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextPrimary)
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth(0.62f)) {
                        Text(
                            text = "ptsiboard",
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.hero_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // One UI Setup Stepper Card
        item {
            GlassCard(accentGlow = palette.accentStart) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Keyboard Setup",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Android 7+",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentStart
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SetupStepPill(
                        step = "1",
                        title = "Enable",
                        done = isImeEnabled,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_enable_button"),
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                            )
                        }
                    )
                    SetupStepPill(
                        step = "2",
                        title = "Switch",
                        done = isImeSelected,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_switch_button"),
                        onClick = {
                            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.showInputMethodPicker()
                        }
                    )
                }
            }
        }

        // PI Quick Explainer Pill
        item {
            GlassCard(accentGlow = PiViolet, contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(CyberCyan, PiViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_pi_spark),
                            contentDescription = "PI emblem",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PI · Petediano Intelligence",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tap PI to fix grammar instantly. Hold 2 seconds for Tone, Social Post, Translate & 5 more.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Live Interactive Sandbox + Exact Real Keyboard View
        item {
            GlassCard(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.sandbox_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accentStart.copy(alpha = 0.16f))
                                .clickable {
                                    val demo = "me and my team is shiping the new ptsiboard update tomorow it looks insane"
                                    sandboxValue = TextFieldValue(demo, TextRange(demo.length))
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Demo", style = MaterialTheme.typography.labelSmall, color = palette.accentStart)
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(GlassSurfaceElevated)
                                .clickable(onClick = triggerVoice),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice test", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                OutlinedTextField(
                    value = sandboxValue,
                    onValueChange = { sandboxValue = it },
                    placeholder = { Text(stringResource(R.string.sandbox_placeholder)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sandbox_input"),
                    shape = RoundedCornerShape(20.dp),
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentStart,
                        unfocusedBorderColor = palette.keyBorder,
                        focusedContainerColor = Color(0xFF0A0F1A),
                        unfocusedContainerColor = Color(0xFF0A0F1A),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, palette.keyBorder, RoundedCornerShape(22.dp))
                ) {
                    PsiboardKeyboardView(
                        settings = settings,
                        suggestions = suggestions,
                        shiftState = shiftState,
                        page = page,
                        enterAction = EnterActionType.SEND,
                        isPasswordField = false,
                        piState = piState,
                        voiceState = VoiceUiState.Idle,
                        clipboardEntries = clipboardEntries,
                        snippets = snippets,
                        showHideButton = false,
                        onShiftChange = { shiftState = it },
                        onPageChange = { page = it },
                        callbacks = callbacks
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradientPillButton(
                        text = "Fix with PI",
                        icon = Icons.Rounded.AutoAwesome,
                        startColor = palette.accentStart,
                        endColor = palette.accentEnd,
                        onClick = { onRunPi(sandboxValue.text, PiAction.FIX_GRAMMAR, null, null) },
                        modifier = Modifier.weight(1f).testTag("home_fix_pi_button")
                    )
                    GradientPillButton(
                        text = "15 Themes",
                        startColor = Color(0xFF1F2A44),
                        endColor = Color(0xFF283554),
                        onClick = { onNavigate(AppTab.THEMES) },
                        modifier = Modifier.weight(0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupStepPill(
    step: String,
    title: String,
    done: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (done) AuroraMint.copy(alpha = 0.16f) else GlassSurfaceElevated)
            .border(
                1.dp,
                if (done) AuroraMint.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) AuroraMint else CyberCyan,
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text("Step $step", fontSize = 11.sp, color = TextSecondary)
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
        }
    }
}

private fun launchVoiceIntent(context: Context, launch: (Intent) -> Unit) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to type with ptsiboard")
    }
    try {
        launch(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "Speech service is not available on this device", Toast.LENGTH_SHORT).show()
    }
}
