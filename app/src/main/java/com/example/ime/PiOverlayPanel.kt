package com.example.ime

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Expand
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.PiAction
import com.example.ai.PiUiState
import com.example.core.KeyboardThemePalette
import com.example.ui.theme.InterFamily
import com.example.ui.theme.OutfitFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Glowing Petediano Intelligence (PI) pill button:
 * - Quick tap (< 2s): Instant Grammar Fix via Gemini 3.5 Flash-Lite.
 * - Hold for 2 seconds: Animated progress ring fills up and opens the 8-action PI menu.
 */
@Composable
fun PiHoldButton(
    palette: KeyboardThemePalette,
    isActive: Boolean,
    isBusy: Boolean,
    onQuickTap: () -> Unit,
    onLongHoldComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var isPressing by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    val cdText = stringResource(R.string.cd_pi_button)

    val gradient = Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd))

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .testTag("pi_button")
            .semantics { contentDescription = cdText }
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(
                if (isActive || isPressing) gradient
                else Brush.linearGradient(
                    listOf(
                        palette.accentStart.copy(alpha = 0.28f),
                        palette.accentEnd.copy(alpha = 0.28f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = gradient,
                shape = RoundedCornerShape(19.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressing = true
                        holdProgress = 0f
                        val holdDurationMs = 2000L
                        val stepMs = 40L
                        var completedLongHold = false
                        val job = scope.launch {
                            val start = System.currentTimeMillis()
                            while (isActive) {
                                val elapsed = System.currentTimeMillis() - start
                                holdProgress = (elapsed.toFloat() / holdDurationMs).coerceIn(0f, 1f)
                                if (elapsed >= holdDurationMs) {
                                    completedLongHold = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongHoldComplete()
                                    break
                                }
                                delay(stepMs)
                            }
                        }
                        val released = tryAwaitRelease()
                        job.cancel()
                        isPressing = false
                        holdProgress = 0f
                        if (released && !completedLongHold) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickTap()
                        }
                    }
                )
            }
            .padding(horizontal = 12.dp)
    ) {
        if (holdProgress > 0f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRoundRect(
                    brush = gradient,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(19.dp.toPx()),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    alpha = 0.9f
                )
                drawLine(
                    color = Color.White,
                    start = androidx.compose.ui.geometry.Offset(8.dp.toPx(), size.height - 3.dp.toPx()),
                    end = androidx.compose.ui.geometry.Offset(
                        8.dp.toPx() + (size.width - 16.dp.toPx()) * holdProgress,
                        size.height - 3.dp.toPx()
                    ),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = "PI",
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PiActionMenuPanel(
    palette: KeyboardThemePalette,
    defaultTone: String,
    modelId: String,
    onRunAction: (PiAction, String?, String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedSubMenu by remember { mutableStateOf<PiAction?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.bgMid.copy(alpha = 0.94f))
            .border(1.dp, palette.accentStart.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column {
                    Text(
                        text = "Petediano Intelligence",
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = palette.keyText
                    )
                    Text(
                        text = "8 tools · $modelId",
                        fontFamily = InterFamily,
                        fontSize = 11.sp,
                        color = palette.secondaryText
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("pi_menu_close")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close PI menu", tint = palette.secondaryText)
            }
        }

        Spacer(Modifier.height(6.dp))

        AnimatedVisibility(
            visible = expandedSubMenu == PiAction.CHOOSE_TONE,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Text(
                    text = "Pick a tone",
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = palette.accentStart,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PiAction.tones.forEach { tone ->
                        PiChoiceChip(
                            label = tone,
                            selected = tone == defaultTone,
                            palette = palette,
                            onClick = { onRunAction(PiAction.CHOOSE_TONE, tone, null) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        AnimatedVisibility(
            visible = expandedSubMenu == PiAction.TRANSLATE,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                Text(
                    text = "Translate to",
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = palette.accentStart,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PiAction.languages.forEach { lang ->
                        PiChoiceChip(
                            label = lang,
                            selected = false,
                            palette = palette,
                            onClick = { onRunAction(PiAction.TRANSLATE, null, lang) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 4.dp)
        ) {
            items(PiAction.entries) { action ->
                val isSelected = expandedSubMenu == action
                Row(
                    modifier = Modifier
                        .testTag("pi_action_${action.id}")
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) palette.accentStart.copy(alpha = 0.25f)
                            else palette.keyBg
                        )
                        .border(
                            1.dp,
                            if (isSelected) palette.accentStart else palette.keyBorder,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            when (action) {
                                PiAction.CHOOSE_TONE -> expandedSubMenu =
                                    if (expandedSubMenu == action) null else action
                                PiAction.TRANSLATE -> expandedSubMenu =
                                    if (expandedSubMenu == action) null else action
                                else -> onRunAction(action, defaultTone, null)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = iconForPiAction(action),
                        contentDescription = null,
                        tint = palette.accentStart,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = action.title,
                            fontFamily = OutfitFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.keyText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = action.subtitle,
                            fontFamily = InterFamily,
                            fontSize = 10.sp,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PiChoiceChip(
    label: String,
    selected: Boolean,
    palette: KeyboardThemePalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd))
                else Brush.linearGradient(listOf(palette.keyBg, palette.keyBg))
            )
            .border(1.dp, if (selected) Color.Transparent else palette.keyBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            fontFamily = InterFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = if (selected) Color.White else palette.keyText,
            maxLines = 1
        )
    }
}

@Composable
fun PiResultCard(
    state: PiUiState,
    palette: KeyboardThemePalette,
    onApply: (String, String) -> Unit,
    onUndo: (String) -> Unit,
    onCopy: (String) -> Unit,
    onRetry: (PiAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state is PiUiState.Idle) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(palette.bgMid.copy(alpha = 0.96f))
            .border(1.dp, palette.accentStart.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.accentStart,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when (state) {
                        is PiUiState.Loading -> "PI · ${state.action.title}..."
                        is PiUiState.Streaming -> "PI · Writing..."
                        is PiUiState.Success -> "PI · ${state.action.title} ready"
                        is PiUiState.Error -> "PI · ${state.action.title}"
                        PiUiState.Idle -> ""
                    },
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = if (state is PiUiState.Error) Color(0xFFFB7185) else palette.accentStart
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("pi_result_dismiss")
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Dismiss PI result",
                    tint = palette.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        when (state) {
            is PiUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = palette.accentStart,
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Polishing with ${state.detail.ifBlank { "Gemini" }}...",
                        fontFamily = InterFamily,
                        fontSize = 13.sp,
                        color = palette.keyText
                    )
                }
            }
            is PiUiState.Streaming -> {
                Text(
                    text = state.text,
                    fontFamily = InterFamily,
                    fontSize = 13.sp,
                    color = palette.keyText,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            is PiUiState.Success -> {
                Text(
                    text = state.result,
                    fontFamily = InterFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = palette.keyText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 2.dp)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .testTag("pi_apply_button")
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd)))
                            .clickable { onApply(state.result, state.originalText) }
                            .padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Replace", fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.White)
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.keyBg)
                            .border(1.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                            .clickable { onUndo(state.originalText) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Undo, contentDescription = "Restore original", tint = palette.keyText, modifier = Modifier.size(15.dp))
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.keyBg)
                            .border(1.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                            .clickable { onCopy(state.result) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy result", tint = palette.keyText, modifier = Modifier.size(15.dp))
                    }
                }
            }
            is PiUiState.Error -> {
                Text(
                    text = state.message,
                    fontFamily = InterFamily,
                    fontSize = 12.sp,
                    color = palette.keyText.copy(alpha = 0.9f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.keyBg)
                        .border(1.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                        .clickable { onRetry(state.action) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(15.dp))
                    Text("Try again", fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = palette.keyText)
                }
            }
            PiUiState.Idle -> Unit
        }
    }
}

private fun iconForPiAction(action: PiAction): ImageVector = when (action) {
    PiAction.FIX_GRAMMAR -> Icons.Rounded.Spellcheck
    PiAction.CHOOSE_TONE -> Icons.Rounded.RecordVoiceOver
    PiAction.SOCIAL_POST -> Icons.Rounded.Public
    PiAction.MAKE_SHORTER -> Icons.Rounded.Compress
    PiAction.EXPAND_IDEAS -> Icons.Rounded.Expand
    PiAction.SMART_REPLY -> Icons.AutoMirrored.Rounded.Send
    PiAction.TRANSLATE -> Icons.Rounded.Translate
    PiAction.DEV_POLISH -> Icons.Rounded.Code
}
