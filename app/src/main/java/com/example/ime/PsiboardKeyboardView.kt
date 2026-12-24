package com.example.ime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.PiUiState
import com.example.core.KeyboardLayouts
import com.example.core.KeyboardPage
import com.example.core.KeyboardThemePalette
import com.example.core.KeyboardThemes
import com.example.core.ShiftState
import com.example.data.ClipboardEntry
import com.example.data.KeyboardSettings
import com.example.data.OneHandMode
import com.example.data.TextSnippet
import com.example.data.ToolbarTool
import com.example.ui.theme.InterFamily
import com.example.ui.theme.OutfitFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PsiboardKeyboardView(
    settings: KeyboardSettings,
    suggestions: List<String>,
    shiftState: ShiftState,
    page: KeyboardPage,
    enterAction: EnterActionType,
    isPasswordField: Boolean,
    piState: PiUiState,
    voiceState: VoiceUiState,
    clipboardEntries: List<ClipboardEntry>,
    snippets: List<TextSnippet>,
    showHideButton: Boolean,
    onShiftChange: (ShiftState) -> Unit,
    onPageChange: (KeyboardPage) -> Unit,
    callbacks: KeyboardCallbacks,
    modifier: Modifier = Modifier
) {
    val palette = remember(settings.themeId) { KeyboardThemes.byId(settings.themeId) }
    var activeDrawer by remember { mutableStateOf(KeyboardDrawer.NONE) }
    var alternatePopupKey by remember { mutableStateOf<String?>(null) }
    var lastShiftTapTime by remember { mutableStateOf(0L) }
    val keyRadius = settings.keyCornerRadiusDp.dp
    val keyHeight = settings.effectiveKeyHeightDp.dp
    val haptic = LocalHapticFeedback.current

    val bgBrush = Brush.linearGradient(
        colors = listOf(
            palette.bgStart.copy(alpha = settings.glassOpacity),
            palette.bgMid.copy(alpha = settings.glassOpacity),
            palette.bgEnd.copy(alpha = settings.glassOpacity)
        )
    )

    val oneHandStartPadding = if (settings.oneHandMode == OneHandMode.RIGHT) 52.dp else 0.dp
    val oneHandEndPadding = if (settings.oneHandMode == OneHandMode.LEFT) 52.dp else 0.dp

    LaunchedEffect(piState) {
        if (piState is PiUiState.Loading || piState is PiUiState.Success || piState is PiUiState.Error) {
            if (activeDrawer == KeyboardDrawer.PI_MENU) activeDrawer = KeyboardDrawer.NONE
        }
    }

    val floatingModifier = if (settings.isFloating) {
        Modifier
            .offset {
                IntOffset(
                    settings.floatingOffsetX.roundToInt(),
                    settings.floatingOffsetY.roundToInt()
                )
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .shadow(16.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, palette.accentStart.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
    } else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(floatingModifier)
            .background(bgBrush)
            .padding(
                start = oneHandStartPadding + 4.dp,
                end = oneHandEndPadding + 4.dp,
                top = if (settings.isFloating) 4.dp else 6.dp,
                bottom = 8.dp
            )
    ) {
        // Floating drag handle bar when Floating Mode is active
        if (settings.isFloating) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            callbacks.onMoveFloating(dragAmount.x, dragAmount.y)
                        }
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Floating · drag",
                    fontFamily = InterFamily,
                    fontSize = 10.sp,
                    color = palette.secondaryText
                )
                Icon(Icons.Rounded.DragHandle, contentDescription = "Drag keyboard", tint = palette.accentStart, modifier = Modifier.size(18.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { callbacks.onToggleFloating() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("Dock", fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, color = palette.accentStart)
                }
            }
        }

        // Voice Listening Bar (built-in Google SpeechRecognizer)
        AnimatedVisibility(
            visible = voiceState !is VoiceUiState.Idle,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            VoiceListeningBar(
                state = voiceState,
                palette = palette,
                onStop = callbacks::onStopVoiceTyping,
                onRetry = callbacks::onStartVoiceTyping
            )
        }

        // PI streaming / result card
        AnimatedVisibility(
            visible = piState !is PiUiState.Idle,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            PiResultCard(
                state = piState,
                palette = palette,
                onApply = { result, orig -> callbacks.onApplyPiResult(result, orig) },
                onUndo = { orig -> callbacks.onUndoPi(orig) },
                onCopy = { text -> callbacks.onCopyText(text) },
                onRetry = { action -> callbacks.onRunPi(action, null, null) },
                onDismiss = { callbacks.onDismissPi() }
            )
        }

        // Top Bar: All-Tools button (⊞) + PI button + Smart Suggestions + Mic
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // All Tools grid toggle (customizable check/uncheck!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .testTag("all_tools_button")
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (activeDrawer == KeyboardDrawer.ALL_TOOLS) palette.accentStart.copy(alpha = 0.28f)
                        else palette.toolbarGlass
                    )
                    .clickable {
                        activeDrawer = if (activeDrawer == KeyboardDrawer.ALL_TOOLS) {
                            KeyboardDrawer.NONE
                        } else {
                            KeyboardDrawer.ALL_TOOLS
                        }
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "All tools",
                    tint = if (activeDrawer == KeyboardDrawer.ALL_TOOLS) palette.accentStart else palette.keyText,
                    modifier = Modifier.size(19.dp)
                )
            }

            // Glowing PI (Petediano Intelligence) pill button
            PiHoldButton(
                palette = palette,
                isActive = activeDrawer == KeyboardDrawer.PI_MENU,
                isBusy = piState is PiUiState.Loading || piState is PiUiState.Streaming,
                onQuickTap = {
                    if (!isPasswordField) {
                        activeDrawer = KeyboardDrawer.NONE
                        callbacks.onRunPi(com.example.ai.PiAction.FIX_GRAMMAR, null, null)
                    }
                },
                onLongHoldComplete = {
                    if (!isPasswordField) {
                        activeDrawer = if (activeDrawer == KeyboardDrawer.PI_MENU) {
                            KeyboardDrawer.NONE
                        } else {
                            KeyboardDrawer.PI_MENU
                        }
                    }
                }
            )

            // Center Smart Next-Word Prediction Strip
            if (!settings.showSuggestions || isPasswordField || suggestions.isEmpty()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.toolbarGlass)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPasswordField) "Secure password field"
                        else if (settings.incognitoMode) "Incognito active"
                        else "Tap ⊞ for tools",
                        fontFamily = InterFamily,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                        maxLines = 1
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.toolbarGlass),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    suggestions.take(3).forEachIndexed { idx, word ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (settings.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    callbacks.onApplySuggestion(word)
                                }
                                .padding(horizontal = 3.dp)
                        ) {
                            Text(
                                text = word,
                                fontFamily = InterFamily,
                                fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = if (idx == 0) palette.accentStart else palette.keyText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (idx < suggestions.take(3).lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(14.dp)
                                    .background(palette.keyBorder)
                            )
                        }
                    }
                }
            }

            // Built-in Google Voice Typing mic button
            if (settings.enabledToolbarTools.contains(ToolbarTool.VOICE.id)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .testTag("voice_typing_button")
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Partial) {
                                palette.accentStart
                            } else palette.toolbarGlass
                        )
                        .clickable {
                            if (voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Partial) {
                                callbacks.onStopVoiceTyping()
                            } else {
                                callbacks.onStartVoiceTyping()
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice typing",
                        tint = if (voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Partial) Color.White else palette.keyText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Long-press alternate character strip
        AnimatedVisibility(
            visible = alternatePopupKey != null,
            enter = fadeIn(tween(80)) + expandVertically(),
            exit = fadeOut(tween(80)) + shrinkVertically()
        ) {
            val alternates = alternatePopupKey?.let { KeyboardLayouts.longPressAlternates[it.lowercase()] }.orEmpty()
            if (alternates.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bgEnd.copy(alpha = 0.96f))
                        .border(1.dp, palette.accentStart.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    alternates.forEach { alt ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.keyBg)
                                .clickable {
                                    callbacks.onCommitText(alt)
                                    alternatePopupKey = null
                                }
                                .padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = alt,
                                fontFamily = InterFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = palette.keyText
                            )
                        }
                    }
                }
            }
        }

        // Active Drawer
        when (activeDrawer) {
            KeyboardDrawer.ALL_TOOLS -> AllToolsDrawerPanel(
                palette = palette,
                settings = settings,
                onToolAction = { tool ->
                    when (tool) {
                        ToolbarTool.EMOJI -> activeDrawer = KeyboardDrawer.EMOJI
                        ToolbarTool.CLIPBOARD -> activeDrawer = KeyboardDrawer.CLIPBOARD
                        ToolbarTool.SNIPPETS -> activeDrawer = KeyboardDrawer.SNIPPETS
                        ToolbarTool.THEMES -> activeDrawer = KeyboardDrawer.THEME_QUICK
                        ToolbarTool.RESIZE -> activeDrawer = KeyboardDrawer.RESIZE
                        ToolbarTool.FLOATING -> {
                            callbacks.onToggleFloating()
                            activeDrawer = KeyboardDrawer.NONE
                        }
                        ToolbarTool.ONE_HAND -> callbacks.onToggleOneHandMode()
                        ToolbarTool.NUMBER_ROW -> callbacks.onToggleNumberRow()
                        ToolbarTool.INCOGNITO -> callbacks.onToggleIncognito()
                        ToolbarTool.VOICE -> {
                            activeDrawer = KeyboardDrawer.NONE
                            callbacks.onStartVoiceTyping()
                        }
                        ToolbarTool.SETTINGS -> {
                            activeDrawer = KeyboardDrawer.NONE
                            callbacks.onOpenSettings()
                        }
                    }
                },
                onToggleToolEnabled = callbacks::onToggleToolbarTool,
                onClose = { activeDrawer = KeyboardDrawer.NONE }
            )
            KeyboardDrawer.RESIZE -> ResizeDrawerPanel(
                palette = palette,
                settings = settings,
                onHeightScaleChange = callbacks::onSetHeightScale,
                onCornerRadiusChange = callbacks::onSetCornerRadius,
                onToggleFloating = callbacks::onToggleFloating,
                onClose = { activeDrawer = KeyboardDrawer.NONE }
            )
            KeyboardDrawer.PI_MENU -> PiActionMenuPanel(
                palette = palette,
                defaultTone = settings.piDefaultTone,
                modelId = settings.piModelId,
                onRunAction = { action, tone, lang ->
                    activeDrawer = KeyboardDrawer.NONE
                    callbacks.onRunPi(action, tone, lang)
                },
                onClose = { activeDrawer = KeyboardDrawer.NONE }
            )
            KeyboardDrawer.EMOJI -> EmojiDrawerPanel(
                palette = palette,
                onEmojiClick = { emoji -> callbacks.onCommitText(emoji) },
                onBackspace = { callbacks.onDeleteBackward(false) },
                onClose = { activeDrawer = KeyboardDrawer.NONE }
            )
            KeyboardDrawer.CLIPBOARD -> ClipboardDrawerPanel(
                palette = palette,
                entries = clipboardEntries,
                incognito = settings.incognitoMode,
                onPaste = { entry ->
                    callbacks.onPasteClipboard(entry)
                    activeDrawer = KeyboardDrawer.NONE
                },
                onPasteCurrent = {
                    callbacks.onPasteCurrentClipboard()
                    activeDrawer = KeyboardDrawer.NONE
                },
                onTogglePin = callbacks::onTogglePinClipboard,
                onDelete = callbacks::onDeleteClipboard,
                onClose = { activeDrawer = KeyboardDrawer.NONE }
            )
            KeyboardDrawer.SNIPPETS -> SnippetsDrawerPanel(
                palette = palette,
                snippets = snippets,
                onInsert = { snippet ->
                    callbacks.onInsertSnippet(snippet)
                    activeDrawer = KeyboardDrawer.NONE
                },
                onClose = { activeDrawer = KeyboardDrawer.NONE }
            )
            KeyboardDrawer.THEME_QUICK -> QuickThemeDrawerPanel(
                currentPalette = palette,
                onSelectTheme = callbacks::onSelectTheme,
                onClose = { activeDrawer = KeyboardDrawer.NONE }
            )
            else -> {
                Spacer(Modifier.height(2.dp))
                when (page) {
                    KeyboardPage.NUMERIC -> NumericKeypad(
                        palette = palette,
                        keyHeight = keyHeight + 6.dp,
                        keyRadius = keyRadius,
                        showBorders = settings.showKeyBorders,
                        enterAction = enterAction,
                        onKey = { callbacks.onCommitText(it) },
                        onBackspace = { callbacks.onDeleteBackward(false) },
                        onEnter = callbacks::onEnterAction,
                        onSwitchLetters = { onPageChange(KeyboardPage.LETTERS) }
                    )
                    KeyboardPage.LETTERS, KeyboardPage.SYMBOLS_1, KeyboardPage.SYMBOLS_2 -> {
                        if (settings.showNumberRow && page == KeyboardPage.LETTERS) {
                            KeyRow(
                                keys = KeyboardLayouts.numberRow,
                                palette = palette,
                                keyHeight = (keyHeight * 0.78f).coerceAtLeast(32.dp),
                                keyRadius = keyRadius,
                                showBorders = settings.showKeyBorders,
                                showHints = false,
                                shiftState = ShiftState.LOWER,
                                onKeyTap = { callbacks.onCommitText(it) },
                                onKeyLongPress = {}
                            )
                        }

                        val row1 = when (page) {
                            KeyboardPage.LETTERS -> KeyboardLayouts.lettersRow1
                            KeyboardPage.SYMBOLS_1 -> KeyboardLayouts.symbols1Row1
                            else -> KeyboardLayouts.symbols2Row1
                        }
                        val row2 = when (page) {
                            KeyboardPage.LETTERS -> KeyboardLayouts.lettersRow2
                            KeyboardPage.SYMBOLS_1 -> KeyboardLayouts.symbols1Row2
                            else -> KeyboardLayouts.symbols2Row2
                        }
                        val row3 = when (page) {
                            KeyboardPage.LETTERS -> KeyboardLayouts.lettersRow3
                            KeyboardPage.SYMBOLS_1 -> KeyboardLayouts.symbols1Row3
                            else -> KeyboardLayouts.symbols2Row3
                        }

                        KeyRow(
                            keys = row1,
                            palette = palette,
                            keyHeight = keyHeight,
                            keyRadius = keyRadius,
                            showBorders = settings.showKeyBorders,
                            showHints = page == KeyboardPage.LETTERS && !settings.showNumberRow,
                            shiftState = shiftState,
                            onKeyTap = { text ->
                                alternatePopupKey = null
                                callbacks.onCommitText(text)
                                if (shiftState == ShiftState.SHIFTED && page == KeyboardPage.LETTERS) {
                                    onShiftChange(ShiftState.LOWER)
                                }
                            },
                            onKeyLongPress = { key -> alternatePopupKey = key }
                        )

                        KeyRow(
                            keys = row2,
                            palette = palette,
                            keyHeight = keyHeight,
                            keyRadius = keyRadius,
                            showBorders = settings.showKeyBorders,
                            showHints = false,
                            shiftState = shiftState,
                            horizontalPadding = if (page == KeyboardPage.LETTERS) 14.dp else 0.dp,
                            onKeyTap = { text ->
                                alternatePopupKey = null
                                callbacks.onCommitText(text)
                                if (shiftState == ShiftState.SHIFTED && page == KeyboardPage.LETTERS) {
                                    onShiftChange(ShiftState.LOWER)
                                }
                            },
                            onKeyLongPress = { key -> alternatePopupKey = key }
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (page == KeyboardPage.LETTERS) {
                                SpecialKeyButton(
                                    palette = palette,
                                    height = keyHeight,
                                    radius = keyRadius,
                                    showBorder = settings.showKeyBorders,
                                    active = shiftState != ShiftState.LOWER,
                                    modifier = Modifier.weight(1.45f),
                                    onClick = {
                                        val now = System.currentTimeMillis()
                                        val next = when {
                                            shiftState == ShiftState.SHIFTED && now - lastShiftTapTime < 350L -> ShiftState.CAPS_LOCK
                                            shiftState == ShiftState.CAPS_LOCK -> ShiftState.LOWER
                                            shiftState == ShiftState.SHIFTED -> ShiftState.LOWER
                                            else -> ShiftState.SHIFTED
                                        }
                                        lastShiftTapTime = now
                                        onShiftChange(next)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardCapslock,
                                        contentDescription = "Shift",
                                        tint = if (shiftState == ShiftState.CAPS_LOCK) Color.White else palette.keyText,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            } else {
                                SpecialKeyButton(
                                    palette = palette,
                                    height = keyHeight,
                                    radius = keyRadius,
                                    showBorder = settings.showKeyBorders,
                                    active = page == KeyboardPage.SYMBOLS_2,
                                    modifier = Modifier.weight(1.45f),
                                    onClick = {
                                        onPageChange(
                                            if (page == KeyboardPage.SYMBOLS_1) KeyboardPage.SYMBOLS_2
                                            else KeyboardPage.SYMBOLS_1
                                        )
                                    }
                                ) {
                                    Text(
                                        text = if (page == KeyboardPage.SYMBOLS_1) "=\\<" else "?123",
                                        fontFamily = InterFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = palette.keyText
                                    )
                                }
                            }

                            row3.forEach { raw ->
                                val display = if (page == KeyboardPage.LETTERS && shiftState != ShiftState.LOWER) {
                                    raw.uppercase()
                                } else raw
                                GlassKeyCap(
                                    label = display,
                                    hint = null,
                                    palette = palette,
                                    height = keyHeight,
                                    radius = keyRadius,
                                    showBorder = settings.showKeyBorders,
                                    modifier = Modifier.weight(1f),
                                    onTap = {
                                        alternatePopupKey = null
                                        callbacks.onCommitText(display)
                                        if (shiftState == ShiftState.SHIFTED && page == KeyboardPage.LETTERS) {
                                            onShiftChange(ShiftState.LOWER)
                                        }
                                    },
                                    onLongPress = { alternatePopupKey = raw }
                                )
                            }

                            RepeatingBackspaceKey(
                                palette = palette,
                                height = keyHeight,
                                radius = keyRadius,
                                showBorder = settings.showKeyBorders,
                                allowWordDelete = settings.backspaceWordDelete,
                                modifier = Modifier.weight(1.45f),
                                onDelete = callbacks::onDeleteBackward
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpecialKeyButton(
                                palette = palette,
                                height = keyHeight,
                                radius = keyRadius,
                                showBorder = settings.showKeyBorders,
                                active = page != KeyboardPage.LETTERS,
                                modifier = Modifier.weight(1.35f),
                                onClick = {
                                    onPageChange(
                                        if (page == KeyboardPage.LETTERS) KeyboardPage.SYMBOLS_1
                                        else KeyboardPage.LETTERS
                                    )
                                }
                            ) {
                                Text(
                                    text = if (page == KeyboardPage.LETTERS) "?123" else "ABC",
                                    fontFamily = OutfitFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = palette.keyText
                                )
                            }

                            GlassKeyCap(
                                label = ",",
                                hint = null,
                                palette = palette,
                                height = keyHeight,
                                radius = keyRadius,
                                showBorder = settings.showKeyBorders,
                                modifier = Modifier.weight(0.85f),
                                onTap = { callbacks.onCommitText(",") },
                                onLongPress = { alternatePopupKey = "," }
                            )

                            SpecialKeyButton(
                                palette = palette,
                                height = keyHeight,
                                radius = keyRadius,
                                showBorder = settings.showKeyBorders,
                                active = false,
                                modifier = Modifier.weight(0.95f),
                                onClick = { activeDrawer = KeyboardDrawer.EMOJI }
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEmotions,
                                    contentDescription = "Emoji",
                                    tint = palette.keyText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SpacebarSwipeKey(
                                label = if (settings.incognitoMode) "ptsiboard · incognito" else "ptsiboard",
                                palette = palette,
                                height = keyHeight,
                                radius = keyRadius,
                                showBorder = settings.showKeyBorders,
                                enableCursorSwipe = settings.spaceCursorSwipe,
                                modifier = Modifier.weight(3.6f),
                                onTap = { callbacks.onCommitText(" ") },
                                onMoveCursor = callbacks::onMoveCursor
                            )

                            GlassKeyCap(
                                label = ".",
                                hint = null,
                                palette = palette,
                                height = keyHeight,
                                radius = keyRadius,
                                showBorder = settings.showKeyBorders,
                                modifier = Modifier.weight(0.85f),
                                onTap = { callbacks.onCommitText(".") },
                                onLongPress = { alternatePopupKey = "." }
                            )

                            EnterActionKey(
                                enterAction = enterAction,
                                palette = palette,
                                height = keyHeight,
                                radius = keyRadius,
                                modifier = Modifier.weight(1.5f),
                                onClick = callbacks::onEnterAction
                            )
                        }

                        if (showHideButton) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = callbacks::onHideKeyboard)
                                        .padding(horizontal = 12.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Hide keyboard",
                                        tint = palette.secondaryText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { activeDrawer = KeyboardDrawer.RESIZE }
                                        .padding(horizontal = 12.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.OpenInFull,
                                        contentDescription = "Resize or float keyboard",
                                        tint = palette.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<String>,
    palette: KeyboardThemePalette,
    keyHeight: Dp,
    keyRadius: Dp,
    showBorders: Boolean,
    showHints: Boolean,
    shiftState: ShiftState,
    horizontalPadding: Dp = 0.dp,
    onKeyTap: (String) -> Unit,
    onKeyLongPress: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 2.5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keys.forEach { raw ->
            val label = if (shiftState != ShiftState.LOWER && raw.length == 1 && raw[0].isLetter()) {
                raw.uppercase()
            } else raw
            GlassKeyCap(
                label = label,
                hint = if (showHints) KeyboardLayouts.keyHintDigits[raw.lowercase()] else null,
                palette = palette,
                height = keyHeight,
                radius = keyRadius,
                showBorder = showBorders,
                modifier = Modifier.weight(1f),
                onTap = { onKeyTap(label) },
                onLongPress = { onKeyLongPress(raw) }
            )
        }
    }
}

@Composable
private fun GlassKeyCap(
    label: String,
    hint: String?,
    palette: KeyboardThemePalette,
    height: Dp,
    radius: Dp,
    showBorder: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bgColor by animateColorAsState(
        targetValue = if (pressed) palette.keyBgPressed else palette.keyBg,
        animationSpec = tween(40),
        label = "keyBg"
    )
    val shape = RoundedCornerShape(radius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bgColor)
            .then(
                if (showBorder) Modifier.border(0.75.dp, palette.keyBorder, shape)
                else Modifier
            )
            .pointerInput(label) {
                detectTapGestures(
                    onPress = { offset ->
                        val press = androidx.compose.foundation.interaction.PressInteraction.Press(offset)
                        interactionSource.emit(press)
                        tryAwaitRelease()
                        interactionSource.emit(androidx.compose.foundation.interaction.PressInteraction.Release(press))
                    },
                    onTap = { onTap() },
                    onLongPress = { onLongPress() }
                )
            }
    ) {
        if (!hint.isNullOrEmpty()) {
            Text(
                text = hint,
                fontFamily = InterFamily,
                fontSize = 9.sp,
                color = palette.secondaryText.copy(alpha = 0.8f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
        }
        Text(
            text = label,
            fontFamily = InterFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (label.length == 1) 19.sp else 14.sp,
            color = palette.keyText,
            maxLines = 1
        )
    }
}

@Composable
private fun SpecialKeyButton(
    palette: KeyboardThemePalette,
    height: Dp,
    radius: Dp,
    showBorder: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(radius)
    val bg = if (active) {
        Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd))
    } else {
        Brush.linearGradient(listOf(palette.specialKeyBg, palette.specialKeyBg))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .then(
                if (showBorder && !active) Modifier.border(0.75.dp, palette.keyBorder, shape)
                else Modifier
            )
            .clickable(onClick = onClick)
    ) {
        content()
    }
}

@Composable
private fun RepeatingBackspaceKey(
    palette: KeyboardThemePalette,
    height: Dp,
    radius: Dp,
    showBorder: Boolean,
    allowWordDelete: Boolean,
    modifier: Modifier = Modifier,
    onDelete: (Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(radius)
    var pressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (pressed) palette.keyBgPressed else palette.specialKeyBg)
            .then(if (showBorder) Modifier.border(0.75.dp, palette.keyBorder, shape) else Modifier)
            .pointerInput(allowWordDelete) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onDelete(false)
                        val repeatJob = scope.launch {
                            delay(380)
                            var tick = 0
                            while (isActive) {
                                onDelete(allowWordDelete && tick >= 6)
                                delay(if (tick < 6) 75L else 120L)
                                tick++
                            }
                        }
                        tryAwaitRelease()
                        repeatJob.cancel()
                        pressed = false
                    }
                )
            }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Backspace",
            tint = palette.keyText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SpacebarSwipeKey(
    label: String,
    palette: KeyboardThemePalette,
    height: Dp,
    radius: Dp,
    showBorder: Boolean,
    enableCursorSwipe: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onMoveCursor: (Int) -> Unit
) {
    val shape = RoundedCornerShape(radius)
    var accumX by remember { mutableFloatStateOf(0f) }
    var scrubbing by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (scrubbing) palette.accentStart.copy(alpha = 0.25f) else palette.spaceKeyBg)
            .then(if (showBorder) Modifier.border(0.75.dp, palette.keyBorder, shape) else Modifier)
            .pointerInput(enableCursorSwipe) {
                detectTapGestures(onTap = { onTap() })
            }
            .then(
                if (enableCursorSwipe) {
                    Modifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                scrubbing = true
                                accumX = 0f
                            },
                            onDragEnd = { scrubbing = false },
                            onDragCancel = { scrubbing = false },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                accumX += dragAmount
                                val stepPx = 18f
                                if (abs(accumX) >= stepPx) {
                                    val steps = (accumX / stepPx).toInt()
                                    onMoveCursor(steps)
                                    accumX -= steps * stepPx
                                }
                            }
                        )
                    }
                } else Modifier
            )
    ) {
        Text(
            text = if (scrubbing) "◄  cursor  ►" else label,
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = if (scrubbing) palette.accentStart else palette.secondaryText,
            maxLines = 1
        )
    }
}

@Composable
private fun EnterActionKey(
    enterAction: EnterActionType,
    palette: KeyboardThemePalette,
    height: Dp,
    radius: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .testTag("keyboard_enter_key")
            .height(height)
            .clip(shape)
            .background(Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd)))
            .clickable(onClick = onClick)
    ) {
        if (enterAction == EnterActionType.ENTER) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                contentDescription = "Enter",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = enterAction.label,
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = Color.White
            )
        }
    }
}

@Composable
private fun NumericKeypad(
    palette: KeyboardThemePalette,
    keyHeight: Dp,
    keyRadius: Dp,
    showBorders: Boolean,
    enterAction: EnterActionType,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onSwitchLetters: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        KeyboardLayouts.numericRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                row.forEach { key ->
                    when (key) {
                        "⌫" -> SpecialKeyButton(
                            palette = palette,
                            height = keyHeight,
                            radius = keyRadius,
                            showBorder = showBorders,
                            active = false,
                            modifier = Modifier.weight(1f),
                            onClick = onBackspace
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete", tint = palette.keyText)
                        }
                        " " -> SpecialKeyButton(
                            palette = palette,
                            height = keyHeight,
                            radius = keyRadius,
                            showBorder = showBorders,
                            active = false,
                            modifier = Modifier.weight(1f),
                            onClick = onSwitchLetters
                        ) {
                            Text("ABC", fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold, color = palette.keyText)
                        }
                        else -> GlassKeyCap(
                            label = key,
                            hint = null,
                            palette = palette,
                            height = keyHeight,
                            radius = keyRadius,
                            showBorder = showBorders,
                            modifier = Modifier.weight(1f),
                            onTap = { onKey(key) },
                            onLongPress = {}
                        )
                    }
                }
            }
        }
        EnterActionKey(
            enterAction = enterAction,
            palette = palette,
            height = keyHeight,
            radius = keyRadius,
            modifier = Modifier.fillMaxWidth(),
            onClick = onEnter
        )
    }
}
