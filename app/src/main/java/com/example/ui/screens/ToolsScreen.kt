package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClipboardEntry
import com.example.data.LearnedWord
import com.example.data.TextSnippet
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ToolsScreen(
    clipboardEntries: List<ClipboardEntry>,
    snippets: List<TextSnippet>,
    learnedWords: List<LearnedWord>,
    incognitoMode: Boolean,
    onAddManualClip: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onTogglePinClip: (ClipboardEntry) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onClearUnpinnedClips: () -> Unit,
    onAddSnippet: (String, String, String) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onDeleteLearnedWord: (String) -> Unit,
    onClearLearnedWords: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Clipboard", "Shortcuts", "Dictionary")

    var newClipText by remember { mutableStateOf("") }
    var shortcutTrigger by remember { mutableStateOf("") }
    var shortcutText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Tools & Privacy", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Manage clips, text shortcuts & learned words", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        // Pill segmented switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(GlassSurfaceElevated)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    val active = idx == selectedTab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .testTag("tools_tab_${title.lowercase()}")
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (active) Brush.linearGradient(listOf(CyberCyan, ElectricIndigo))
                                else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else TextSecondary
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Save a clip", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            if (incognitoMode) {
                                StatusPill("Paused · Incognito", CyberCyan)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = newClipText,
                            onValueChange = { newClipText = it },
                            placeholder = { Text("Paste or type text to keep handy...") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            singleLine = false,
                            maxLines = 3,
                            colors = fieldColors()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GradientPillButton(
                                text = "Save Clip",
                                icon = Icons.Rounded.Add,
                                onClick = {
                                    if (newClipText.isNotBlank()) {
                                        onAddManualClip(newClipText)
                                        newClipText = ""
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (clipboardEntries.any { !it.isPinned }) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(GlassSurfaceElevated)
                                        .clickable(onClick = onClearUnpinnedClips)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text("Clear", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                }
                            }
                        }
                    }
                }

                if (clipboardEntries.isEmpty()) {
                    item {
                        GlassCard {
                            Text(
                                text = "No clips saved yet. Copy text in any app or save a note above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(clipboardEntries, key = { "clip_${it.id}" }) { entry ->
                        GlassCard(
                            cornerRadius = 22.dp,
                            contentPadding = 12.dp,
                            accentGlow = if (entry.isPinned) CyberCyan else null
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = entry.content,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onCopyText(entry.content) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = CyberCyan, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onTogglePinClip(entry) }) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = if (entry.isPinned) "Unpin" else "Pin",
                                        tint = if (entry.isPinned) CyberCyan else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteClip(entry.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    GlassCard {
                        Text("Create shortcut", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Type a shortcut followed by Space and ptsiboard expands it automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = shortcutTrigger,
                            onValueChange = { shortcutTrigger = it },
                            label = { Text("Shortcut (e.g. ;mail)") },
                            modifier = Modifier.fillMaxWidth().testTag("snippet_trigger_input"),
                            shape = RoundedCornerShape(18.dp),
                            singleLine = true,
                            colors = fieldColors()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = shortcutText,
                            onValueChange = { shortcutText = it },
                            label = { Text("Full text to insert") },
                            modifier = Modifier.fillMaxWidth().testTag("snippet_text_input"),
                            shape = RoundedCornerShape(18.dp),
                            maxLines = 3,
                            colors = fieldColors()
                        )
                        Spacer(Modifier.height(10.dp))
                        GradientPillButton(
                            text = "Add Shortcut",
                            icon = Icons.Rounded.Add,
                            onClick = {
                                if (shortcutTrigger.isNotBlank() && shortcutText.isNotBlank()) {
                                    onAddSnippet(shortcutTrigger, shortcutText, "")
                                    shortcutTrigger = ""
                                    shortcutText = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("snippet_add_button")
                        )
                    }
                }

                items(snippets, key = { "snip_${it.id}" }) { snippet ->
                    GlassCard(cornerRadius = 22.dp, contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CyberCyan.copy(alpha = 0.18f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = snippet.shortcut,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberCyan
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = snippet.expansion,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete shortcut", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Learned Words (${learnedWords.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "Stored only on your phone. Password fields are always skipped.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            if (learnedWords.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GlassSurfaceElevated)
                                        .clickable(onClick = onClearLearnedWords)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text("Clear all", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }

                items(learnedWords, key = { "word_${it.word}" }) { item ->
                    GlassCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.word, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text("×${item.frequency}", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                            IconButton(onClick = { onDeleteLearnedWord(item.word) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove word", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Permissions Transparency Card (always visible at bottom of Tools)
        item {
            GlassCard(accentGlow = AuroraMint) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(20.dp))
                    Text("Android Permissions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(10.dp))
                PermissionLine(Icons.Rounded.Public, "Internet & Network", "Used only when you tap or hold PI to call Gemini.")
                PermissionLine(Icons.Rounded.Vibration, "Vibrate", "Soft tactile click when pressing keys.")
                PermissionLine(Icons.Rounded.Mic, "Microphone (Optional)", "Requested only when you tap Voice typing.")
            }
        }
    }
}

@Composable
private fun PermissionLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyberCyan,
    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
    focusedContainerColor = Color(0xFF0A0F1A),
    unfocusedContainerColor = Color(0xFF0A0F1A),
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
