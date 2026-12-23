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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.PiAction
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
import com.example.ui.theme.InterFamily
import com.example.ui.theme.OutfitFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun PsiboardKeyboardView(
    settings: KeyboardSettings,
    suggestions: List<String>,
    shiftState: ShiftState,
    page: KeyboardPage,
    enterAction: EnterActionType,
    isPasswordField: Boolean,
    piState: PiUiState,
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
    var showToolbar by remember { mutableStateOf(false) }
    var alternatePopupKey by remember { mutableStateOf<String?>(null) }
    var lastShiftTapTime by remember { mutableStateOf(0L) }
    val keyRadius = settings.keyCornerRadiusDp.dp
    val keyHeight = settings.heightPreset.keyHeightDp.dp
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
            if (activeDrawer == KeyboardDrawer.PI_MENU) {
                activeDrawer = KeyboardDrawer.NONE
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(bgBrush)
            .padding(
                start = oneHandStartPadding + 4.dp,
                end = oneHandEndPadding + 4.dp,
                top = 6.dp,
                bottom = 8.dp
            )
    ) {
        // PI streaming / result card (shows cleanly right above keys)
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

        // Top Bar: Quick Tools / Live Suggestions + glowing PI button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Glowing PI (Petediano Intelligence) button
            PiHoldButton(
                palette = palette,
                isActive = activeDrawer == KeyboardDrawer.PI_MENU,
                isBusy = piState is PiUiState.Loading || piState is PiUiState.Streaming,
                onQuickTap = {
                    if (!isPasswordField) {
                        activeDrawer = KeyboardDrawer.NONE
                        callbacks.onRunPi(PiAction.FIX_GRAMMAR, null, null)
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

            // Center Strip: Either Quick Tools OR Smart Suggestions
            if (showToolbar || !settings.showSuggestions || isPasswordField || suggestions.isEmpty()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(palette.toolbarGlass)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ToolbarMiniButton(
                        icon = Icons.Rounded.EmojiEmotions,
                        desc = "Emoji",
                        active = activeDrawer == KeyboardDrawer.EMOJI,
                        palette = palette,
                        onClick = {
                            activeDrawer = if (activeDrawer == KeyboardDrawer.EMOJI) KeyboardDrawer.NONE else KeyboardDrawer.EMOJI
                        }
                    )
                    ToolbarMiniButton(
                        icon = Icons.Rounded.ContentPaste,
                        desc = "Clipboard",
                        active = activeDrawer == KeyboardDrawer.CLIPBOARD,
                        palette = palette,
                        onClick = {
                            activeDrawer = if (activeDrawer == KeyboardDrawer.CLIPBOARD) KeyboardDrawer.NONE else KeyboardDrawer.CLIPBOARD
                        }
                    )
                    ToolbarMiniButton(
                        icon = Icons.Rounded.Shortcut,
                        desc = "Shortcuts",
                        active = activeDrawer == KeyboardDrawer.SNIPPETS,
                        palette = palette,
                        onClick = {
                            activeDrawer = if (activeDrawer == KeyboardDrawer.SNIPPETS) KeyboardDrawer.NONE else KeyboardDrawer.SNIPPETS
                        }
                    )
                    ToolbarMiniButton(
                        icon = Icons.Rounded.Palette,
                        desc = "Themes",
                        active = activeDrawer == KeyboardDrawer.THEME_QUICK,
                        palette = palette,
                        onClick = {
                            activeDrawer = if (activeDrawer == KeyboardDrawer.THEME_QUICK) KeyboardDrawer.NONE else KeyboardDrawer.THEME_QUICK
                        }
                    )
                    ToolbarMiniButton(
                        icon = Icons.Rounded.PhoneAndroid,
                        desc = "One-hand",
                        active = settings.oneHandMode != OneHandMode.OFF,
                        palette = palette,
                        onClick = callbacks::onToggleOneHandMode
                    )
                    ToolbarMiniButton(
                        icon = Icons.Rounded.VisibilityOff,
                        desc = "Incognito",
                        active = settings.incognitoMode,
                        palette = palette,
                        onClick = callbacks::onToggleIncognito
                    )
                    ToolbarMiniButton(
                        icon = Icons.Rounded.Mic,
                        desc = "Voice typing",
                        active = false,
                        palette = palette,
                        onClick = callbacks::onOpenVoiceInput
                    )
                    ToolbarMiniButton(
                        icon = Icons.Rounded.Settings,
                        desc = "Settings",
                        active = false,
                        palette = palette,
                        onClick = callbacks::onOpenSettings
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(palette.toolbarGlass),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    suggestions.take(3).forEachIndexed { idx, word ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (settings.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    callbacks.onApplySuggestion(word)
                                }
                                .padding(horizontal = 4.dp)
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
                                    .height(16.dp)
                                    .background(palette.keyBorder)
                            )
                        }
                    }
                }
            }

            // Toggle between Suggestions & Toolbar icons
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.toolbarGlass)
                    .clickable { showToolbar = !showToolbar }
            ) {
                Icon(
                    imageVector = if (showToolbar) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.Palette,
                    contentDescription = "Toggle quick tools",
                    tint = if (settings.incognitoMode) palette.accentEnd else palette.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Long-press alternate character strip
        AnimatedVisibility(
            visible = alternatePopupKey != null,
            enter = fadeIn(tween(90)) + expandVertically(),
            exit = fadeOut(tween(90)) + shrinkVertically()
        ) {
            val alternates = alternatePopupKey?.let { KeyboardLayouts.longPressAlternates[it.lowercase()] }.orEmpty()
            if (alternates.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.bgEnd.copy(alpha = 0.96f))
                        .border(1.dp, palette.accentStart.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    alternates.forEach { alt ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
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

        // Active Drawer Overlay (PI Menu / Emoji / Clipboard / Snippets / Quick Theme)
        when (activeDrawer) {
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
            KeyboardDrawer.NONE -> {
                // Core Keyboard Layout
                Spacer(Modifier.height(2.dp))
                when (page) {
                    KeyboardPage.NUMERIC -> NumericKeypad(
                        palette = palette,
                        keyHeight = keyHeight + 8.dp,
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
                                keyHeight = (keyHeight * 0.78f).coerceAtLeast(34.dp),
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

                        // Row 3: Shift / Symbols2 + letters + Backspace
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

                        // Row 4: ?123 | , | Emoji | Space (cursor swipe!) | . | Enter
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
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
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
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarMiniButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    active: Boolean,
    palette: KeyboardThemePalette,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (active) palette.accentStart.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (active) palette.accentStart else palette.keyText.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )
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
        animationSpec = tween(45),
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
