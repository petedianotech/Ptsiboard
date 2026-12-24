package com.example.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.KeyboardThemePalette
import com.example.data.KeyboardSettings
import com.example.data.OneHandMode
import com.example.data.ToolbarTool
import com.example.ui.theme.InterFamily
import com.example.ui.theme.OutfitFamily

@Composable
fun AllToolsDrawerPanel(
    palette: KeyboardThemePalette,
    settings: KeyboardSettings,
    onToolAction: (ToolbarTool) -> Unit,
    onToggleToolEnabled: (String) -> Unit,
    onClose: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    val displayTools = if (editMode) {
        ToolbarTool.entries
    } else {
        ToolbarTool.entries.filter { settings.enabledToolbarTools.contains(it.id) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.bgMid.copy(alpha = 0.95f))
            .border(1.dp, palette.keyBorder, RoundedCornerShape(18.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (editMode) "Choose Tools" else "Quick Tools",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = palette.keyText
                )
                Text(
                    text = if (editMode) "Check or uncheck items shown here" else "${displayTools.size} active shortcuts",
                    fontFamily = InterFamily,
                    fontSize = 10.sp,
                    color = palette.secondaryText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (editMode) palette.accentStart else palette.keyBg)
                        .clickable { editMode = !editMode }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = if (editMode) Color.White else palette.keyText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (editMode) "Done" else "Edit",
                            fontFamily = InterFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = if (editMode) Color.White else palette.keyText
                        )
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close tools", tint = palette.secondaryText, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 4.dp)
        ) {
            items(displayTools, key = { it.id }) { tool ->
                val isEnabled = settings.enabledToolbarTools.contains(tool.id)
                val isActiveState = when (tool) {
                    ToolbarTool.FLOATING -> settings.isFloating
                    ToolbarTool.ONE_HAND -> settings.oneHandMode != OneHandMode.OFF
                    ToolbarTool.NUMBER_ROW -> settings.showNumberRow
                    ToolbarTool.INCOGNITO -> settings.incognitoMode
                    else -> false
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isActiveState && !editMode) palette.accentStart.copy(alpha = 0.25f)
                            else palette.keyBg
                        )
                        .border(
                            1.dp,
                            if (isActiveState && !editMode) palette.accentStart else palette.keyBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            if (editMode) onToggleToolEnabled(tool.id) else onToolAction(tool)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = iconForTool(tool),
                            contentDescription = tool.label,
                            tint = if (editMode && !isEnabled) palette.secondaryText.copy(alpha = 0.45f)
                            else if (isActiveState) palette.accentStart
                            else palette.keyText,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = tool.label,
                            fontFamily = InterFamily,
                            fontSize = 10.sp,
                            color = if (editMode && !isEnabled) palette.secondaryText.copy(alpha = 0.45f)
                            else palette.keyText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (editMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (isEnabled) palette.accentStart else palette.bgStart)
                                .border(1.dp, palette.accentStart.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isEnabled) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResizeDrawerPanel(
    palette: KeyboardThemePalette,
    settings: KeyboardSettings,
    onHeightScaleChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onToggleFloating: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.bgMid.copy(alpha = 0.96f))
            .border(1.dp, palette.accentStart.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Resize, Shape & Floating",
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = palette.keyText
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Done resizing", tint = palette.secondaryText, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Keyboard height", fontFamily = InterFamily, fontSize = 11.sp, color = palette.secondaryText)
            Text("${(settings.heightScale * 100).toInt()}%", fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = palette.accentStart)
        }
        Slider(
            value = settings.heightScale,
            onValueChange = onHeightScaleChange,
            valueRange = 0.78f..1.40f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = palette.accentStart,
                inactiveTrackColor = palette.keyBg
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Key button corners", fontFamily = InterFamily, fontSize = 11.sp, color = palette.secondaryText)
            Text("${settings.keyCornerRadiusDp.toInt()} dp", fontFamily = InterFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = palette.accentEnd)
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Square" to 3f, "Soft" to 6f, "Round" to 12f, "Pill" to 22f).forEach { (label, dp) ->
                val selected = kotlin.math.abs(settings.keyCornerRadiusDp - dp) <= 1.5f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(dp.coerceAtMost(14f).dp))
                        .background(if (selected) palette.accentStart.copy(alpha = 0.25f) else palette.keyBg)
                        .border(1.dp, if (selected) palette.accentStart else palette.keyBorder, RoundedCornerShape(dp.coerceAtMost(14f).dp))
                        .clickable { onCornerRadiusChange(dp) }
                        .padding(vertical = 8.dp)
                ) {
                    Text(label, fontFamily = InterFamily, fontSize = 11.sp, color = if (selected) palette.accentStart else palette.keyText)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (settings.isFloating) Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd))
                        else Brush.linearGradient(listOf(palette.keyBg, palette.keyBg))
                    )
                    .border(1.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggleFloating)
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = if (settings.isFloating) Color.White else palette.keyText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (settings.isFloating) "Dock Keyboard" else "Float Keyboard",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = if (settings.isFloating) Color.White else palette.keyText
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.keyBg)
                    .border(1.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        onHeightScaleChange(1.0f)
                        onCornerRadiusChange(6f)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text("Reset", fontFamily = InterFamily, fontSize = 12.sp, color = palette.secondaryText)
            }
        }
    }
}

@Composable
fun VoiceListeningBar(
    state: VoiceUiState,
    palette: KeyboardThemePalette,
    onStop: () -> Unit,
    onRetry: () -> Unit
) {
    if (state is VoiceUiState.Idle) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.bgMid.copy(alpha = 0.96f))
            .border(1.dp, palette.accentStart.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when (state) {
                    VoiceUiState.Listening -> "Listening… speak now"
                    is VoiceUiState.Partial -> state.text
                    is VoiceUiState.Error -> state.message
                    VoiceUiState.Idle -> ""
                },
                fontFamily = InterFamily,
                fontSize = 12.sp,
                color = if (state is VoiceUiState.Error) Color(0xFFFB7185) else palette.keyText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Google Voice Typing · Free",
                fontFamily = InterFamily,
                fontSize = 10.sp,
                color = palette.secondaryText
            )
        }
        if (state is VoiceUiState.Error) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accentStart.copy(alpha = 0.25f))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Retry", fontFamily = InterFamily, fontSize = 11.sp, color = palette.accentStart)
            }
        } else {
            IconButton(onClick = onStop) {
                Icon(Icons.Rounded.Stop, contentDescription = "Stop listening", tint = palette.accentStart, modifier = Modifier.size(18.dp))
            }
        }
    }
}

fun iconForTool(tool: ToolbarTool): ImageVector = when (tool) {
    ToolbarTool.EMOJI -> Icons.Rounded.EmojiEmotions
    ToolbarTool.CLIPBOARD -> Icons.Rounded.ContentPaste
    ToolbarTool.SNIPPETS -> Icons.Rounded.Shortcut
    ToolbarTool.VOICE -> Icons.Rounded.Mic
    ToolbarTool.THEMES -> Icons.Rounded.Palette
    ToolbarTool.RESIZE -> Icons.Rounded.Height
    ToolbarTool.FLOATING -> Icons.Rounded.OpenInNew
    ToolbarTool.ONE_HAND -> Icons.Rounded.PhoneAndroid
    ToolbarTool.NUMBER_ROW -> Icons.Rounded.Dialpad
    ToolbarTool.INCOGNITO -> Icons.Rounded.VisibilityOff
    ToolbarTool.SETTINGS -> Icons.Rounded.Settings
}
