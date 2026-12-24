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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BorderAll
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.KeyboardThemePalette
import com.example.core.KeyboardThemes
import com.example.core.ThemeCategory
import com.example.data.KeyboardHeightPreset
import com.example.data.KeyboardSettings
import com.example.data.OneHandMode
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSectionTitle
import com.example.ui.components.GlassToggleRow
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.InterFamily
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ThemesScreen(
    settings: KeyboardSettings,
    onSelectTheme: (String) -> Unit,
    onSetCornerRadius: (Float) -> Unit,
    onSetGlassOpacity: (Float) -> Unit,
    onSetHeightPreset: (KeyboardHeightPreset) -> Unit,
    onSetShowBorders: (Boolean) -> Unit,
    onSetShowNumberRow: (Boolean) -> Unit,
    onSetShowKeyPopups: (Boolean) -> Unit,
    onSetOneHandMode: (OneHandMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(ThemeCategory.ALL) }
    val activePalette = remember(settings.themeId) { KeyboardThemes.byId(settings.themeId) }

    val filteredThemes = remember(selectedCategory) {
        when (selectedCategory) {
            ThemeCategory.ALL -> KeyboardThemes.all
            ThemeCategory.AMOLED -> KeyboardThemes.all.filter { it.isAmoled || it.category == ThemeCategory.AMOLED }
            else -> KeyboardThemes.all.filter { it.category == selectedCategory }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Themes & Style",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${KeyboardThemes.all.size} dark developer & gradient glass themes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Active Theme Live Mini Keyboard Preview
        item {
            GlassCard(accentGlow = activePalette.accentStart, contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = activePalette.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = activePalette.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(activePalette.accentStart, activePalette.accentEnd)))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Active", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
                Spacer(Modifier.height(12.dp))
                MiniKeyboardPreview(
                    palette = activePalette,
                    cornerRadiusDp = settings.keyCornerRadiusDp,
                    glassOpacity = settings.glassOpacity,
                    showBorders = settings.showKeyBorders,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Category Filter Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeCategory.entries.forEach { category ->
                    val active = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .testTag("theme_filter_${category.name.lowercase()}")
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (active) Brush.linearGradient(listOf(activePalette.accentStart, activePalette.accentEnd))
                                else Brush.linearGradient(listOf(GlassSurfaceElevated, GlassSurfaceElevated))
                            )
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else TextSecondary
                        )
                    }
                }
            }
        }

        // 2-column Rounded Theme Cards
        val rows = filteredThemes.chunked(2)
        items(rows.size) { rowIndex ->
            val pair = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { theme ->
                    ThemeCardItem(
                        theme = theme,
                        isSelected = theme.id == settings.themeId,
                        cornerRadiusDp = settings.keyCornerRadiusDp,
                        onClick = { onSelectTheme(theme.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // One UI Appearance Customization Card
        item {
            GlassSectionTitle(
                title = "Shape & Glass",
                subtitle = "Tune corner roundness, opacity, and keyboard height"
            )
            GlassCard {
                SliderRow(
                    label = "Key Button Shape",
                    valueText = "${settings.keyCornerRadiusDp.toInt()} dp",
                    value = settings.keyCornerRadiusDp,
                    range = 2f..26f,
                    accent = activePalette.accentStart,
                    onValueChange = onSetCornerRadius
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Square" to 3f, "Soft" to 6f, "Round" to 12f, "Pill" to 22f).forEach { (label, dp) ->
                        val active = kotlin.math.abs(settings.keyCornerRadiusDp - dp) <= 1.5f
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(dp.coerceAtMost(16f).dp))
                                .background(
                                    if (active) activePalette.accentStart.copy(alpha = 0.25f)
                                    else GlassSurfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (active) activePalette.accentStart else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(dp.coerceAtMost(16f).dp)
                                )
                                .clickable { onSetCornerRadius(dp) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) activePalette.accentStart else TextSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                SliderRow(
                    label = "Glass Opacity",
                    valueText = "${(settings.glassOpacity * 100).toInt()}%",
                    value = settings.glassOpacity,
                    range = 0.60f..1.0f,
                    accent = activePalette.accentEnd,
                    onValueChange = onSetGlassOpacity
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Keyboard Height",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardHeightPreset.entries.forEach { preset ->
                        val active = preset == settings.heightPreset
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) activePalette.accentStart.copy(alpha = 0.25f)
                                    else GlassSurfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (active) activePalette.accentStart else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSetHeightPreset(preset) }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = preset.label.replace("Extra ", "X-"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) activePalette.accentStart else TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "One-Handed Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OneHandMode.entries.forEach { mode ->
                        val active = mode == settings.oneHandMode
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) activePalette.accentStart.copy(alpha = 0.25f)
                                    else GlassSurfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (active) activePalette.accentStart else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSetOneHandMode(mode) }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) activePalette.accentStart else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                GlassToggleRow(
                    icon = Icons.Rounded.Dialpad,
                    title = "Dedicated Number Row",
                    subtitle = "Always show 1–0 above letters",
                    checked = settings.showNumberRow,
                    onCheckedChange = onSetShowNumberRow,
                    accent = activePalette.accentStart
                )
                GlassToggleRow(
                    icon = Icons.Rounded.BorderAll,
                    title = "Glass Key Borders",
                    subtitle = "Crisp rounded rim around each keycap",
                    checked = settings.showKeyBorders,
                    onCheckedChange = onSetShowBorders,
                    accent = activePalette.accentEnd
                )
                GlassToggleRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "Key Press Highlight",
                    subtitle = "Instant visual glow on tap",
                    checked = settings.showKeyPopups,
                    onCheckedChange = onSetShowKeyPopups,
                    accent = activePalette.accentStart
                )
                GlassToggleRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = "Compact One-Hand Ready",
                    subtitle = "Quick toggle available in toolbar",
                    checked = settings.oneHandMode != OneHandMode.OFF,
                    onCheckedChange = { enabled ->
                        onSetOneHandMode(if (enabled) OneHandMode.RIGHT else OneHandMode.OFF)
                    },
                    accent = activePalette.accentEnd
                )
            }
        }
    }
}

@Composable
private fun ThemeCardItem(
    theme: KeyboardThemePalette,
    isSelected: Boolean,
    cornerRadiusDp: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .testTag("theme_card_${theme.id}")
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(theme.bgStart, theme.bgMid, theme.bgEnd)))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) theme.accentStart else theme.keyBorder,
                shape = RoundedCornerShape(24.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(theme.accentStart))
                Box(Modifier.size(12.dp).clip(CircleShape).background(theme.accentEnd))
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(theme.accentStart),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }

        MiniKeyboardPreview(
            palette = theme,
            cornerRadiusDp = (cornerRadiusDp * 0.45f).coerceIn(4f, 10f),
            glassOpacity = 1f,
            showBorders = true
        )

        Column {
            Text(
                text = theme.name,
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = theme.keyText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = theme.subtitle,
                fontFamily = InterFamily,
                fontSize = 10.sp,
                color = theme.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniKeyboardPreview(
    palette: KeyboardThemePalette,
    cornerRadiusDp: Float,
    glassOpacity: Float,
    showBorders: Boolean,
    modifier: Modifier = Modifier
) {
    val r = RoundedCornerShape(cornerRadiusDp.dp)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        palette.bgStart.copy(alpha = glassOpacity),
                        palette.bgEnd.copy(alpha = glassOpacity)
                    )
                )
            )
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(6) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(r)
                        .background(palette.keyBg)
                        .then(if (showBorders) Modifier.border(0.5.dp, palette.keyBorder, r) else Modifier)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(Modifier.weight(1.2f).height(14.dp).clip(r).background(palette.specialKeyBg))
            Box(Modifier.weight(3f).height(14.dp).clip(r).background(palette.spaceKeyBg))
            Box(
                Modifier
                    .weight(1.4f)
                    .height(14.dp)
                    .clip(r)
                    .background(Brush.linearGradient(listOf(palette.accentStart, palette.accentEnd)))
            )
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = GlassSurfaceElevated
            )
        )
    }
}
