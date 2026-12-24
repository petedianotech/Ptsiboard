package com.example.ime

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.KeyboardLayouts
import com.example.core.KeyboardThemePalette
import com.example.core.KeyboardThemes
import com.example.data.ClipboardEntry
import com.example.data.TextSnippet
import com.example.ui.theme.InterFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFamily

@Composable
fun EmojiDrawerPanel(
    palette: KeyboardThemePalette,
    onEmojiClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val categories = KeyboardLayouts.emojiCategories
    val current = categories[selectedTab]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.bgMid.copy(alpha = 0.92f))
            .border(1.dp, palette.keyBorder, RoundedCornerShape(22.dp))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                categories.forEachIndexed { index, category ->
                    val active = index == selectedTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) palette.accentStart.copy(alpha = 0.25f) else Color.Transparent)
                            .clickable { selectedTab = index }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${category.icon} ${category.title}",
                            fontFamily = InterFamily,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 12.sp,
                            color = if (active) palette.accentStart else palette.secondaryText
                        )
                    }
                }
            }
            Row {
                IconButton(onClick = onBackspace) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete", tint = palette.keyText, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Back to keys", tint = palette.secondaryText, modifier = Modifier.size(18.dp))
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 4.dp)
        ) {
            items(current.emojis) { emoji ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEmojiClick(emoji) }
                ) {
                    Text(text = emoji, fontSize = 24.sp)
                }
            }
        }
    }
}

@Composable
fun ClipboardDrawerPanel(
    palette: KeyboardThemePalette,
    entries: List<ClipboardEntry>,
    incognito: Boolean,
    onPaste: (ClipboardEntry) -> Unit,
    onPasteCurrent: () -> Unit,
    onTogglePin: (ClipboardEntry) -> Unit,
    onDelete: (Long) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.bgMid.copy(alpha = 0.94f))
            .border(1.dp, palette.keyBorder, RoundedCornerShape(18.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(16.dp))
                Text(
                    text = if (incognito) "Clipboard (Paused)" else "Clipboard (${entries.size})",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = palette.keyText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accentStart.copy(alpha = 0.22f))
                        .clickable(onClick = onPasteCurrent)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("Paste latest", fontFamily = InterFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = palette.accentStart)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close clipboard", tint = palette.secondaryText, modifier = Modifier.size(18.dp))
                }
            }
        }

        val pinnedCount = entries.count { it.isPinned }
        if (pinnedCount > 0) {
            Text(
                text = "PINNED · $pinnedCount",
                fontFamily = InterFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = palette.accentStart,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (entries.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Copy text anywhere and it appears here for one-tap paste.",
                    fontFamily = InterFamily,
                    fontSize = 12.sp,
                    color = palette.secondaryText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(entries, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.keyBg)
                            .border(
                                1.dp,
                                if (entry.isPinned) palette.accentStart.copy(alpha = 0.65f) else palette.keyBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onPaste(entry) }
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.content,
                            fontFamily = InterFamily,
                            fontSize = 12.sp,
                            color = palette.keyText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onTogglePin(entry) }) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = if (entry.isPinned) "Unpin" else "Pin",
                                tint = if (entry.isPinned) palette.accentStart else palette.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { onDelete(entry.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete clip",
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

@Composable
fun SnippetsDrawerPanel(
    palette: KeyboardThemePalette,
    snippets: List<TextSnippet>,
    onInsert: (TextSnippet) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(232.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.bgMid.copy(alpha = 0.92f))
            .border(1.dp, palette.keyBorder, RoundedCornerShape(22.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Shortcut, contentDescription = null, tint = palette.accentStart, modifier = Modifier.size(16.dp))
                Text(
                    text = "Quick Shortcuts",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = palette.keyText
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close shortcuts", tint = palette.secondaryText, modifier = Modifier.size(18.dp))
            }
        }

        if (snippets.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Create shortcuts in Tools tab (e.g. ;sig or //todo).",
                    fontFamily = InterFamily,
                    fontSize = 12.sp,
                    color = palette.secondaryText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(snippets, key = { it.id }) { snippet ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.keyBg)
                            .border(1.dp, palette.keyBorder, RoundedCornerShape(14.dp))
                            .clickable { onInsert(snippet) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accentStart.copy(alpha = 0.22f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = snippet.shortcut,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = palette.accentStart
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = snippet.expansion,
                            fontFamily = InterFamily,
                            fontSize = 12.sp,
                            color = palette.keyText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickThemeDrawerPanel(
    currentPalette: KeyboardThemePalette,
    onSelectTheme: (String) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(currentPalette.bgMid.copy(alpha = 0.94f))
            .border(1.dp, currentPalette.keyBorder, RoundedCornerShape(22.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Switch Dark Theme",
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = currentPalette.keyText
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close themes", tint = currentPalette.secondaryText, modifier = Modifier.size(18.dp))
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(KeyboardThemes.all, key = { it.id }) { theme ->
                val selected = theme.id == currentPalette.id
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(theme.bgStart, theme.bgEnd)))
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) theme.accentStart else theme.keyBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectTheme(theme.id) }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(theme.accentStart))
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(theme.accentEnd))
                    }
                    Text(
                        text = theme.name,
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        color = theme.keyText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
