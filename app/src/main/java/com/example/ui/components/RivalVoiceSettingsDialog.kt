package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.InstalledVoiceOption
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ObsidianNight

/**
 * Compact dialog letting players choose their two favorite installed offline
 * voices for the Yandere Heart rivalry (Your Pieces vs Rival Pieces), preview
 * them live, or jump straight to Android TTS settings to download HD voices.
 */
@Composable
fun RivalVoiceSettingsDialog(
    voices: List<InstalledVoiceOption>,
    initialPlayerVoice: String?,
    initialOpponentVoice: String?,
    onSelectPlayerVoice: (String) -> Unit,
    onSelectOpponentVoice: (String) -> Unit,
    onPreview: () -> Unit,
    onOpenSystemTtsSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var editingPlayer by remember { mutableStateOf(true) }
    var selectedPlayer by remember(initialPlayerVoice) { mutableStateOf(initialPlayerVoice) }
    var selectedOpponent by remember(initialOpponentVoice) { mutableStateOf(initialOpponentVoice) }
    val activeSelection = if (editingPlayer) selectedPlayer else selectedOpponent

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1F0C18),
        titleContentColor = Color(0xFFFFB5DE),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = null,
                    tint = Color(0xFFFF4DA6),
                )
                Text(
                    text = "Tune Rival Voices",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pick two distinct installed voices for warmer, more expressive rivalry banter. Download Google HD/Neural voices in system settings for the most lifelike quality.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SpeakerTabButton(
                        label = "Your Pieces",
                        selected = editingPlayer,
                        accent = Color(0xFFFF4DA6),
                        onClick = { editingPlayer = true },
                        modifier = Modifier.weight(1f).testTag("voice_tab_player"),
                    )
                    SpeakerTabButton(
                        label = "Rival Pieces",
                        selected = !editingPlayer,
                        accent = Color(0xFFC259FF),
                        onClick = { editingPlayer = false },
                        modifier = Modifier.weight(1f).testTag("voice_tab_opponent"),
                    )
                }

                if (voices.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF2D1224),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No offline English voices detected yet. Tap below to download HD voices in Android Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(voices, key = { it.name }) { voice ->
                            val isSelected = voice.name == activeSelection
                            val accent = if (editingPlayer) Color(0xFFFF4DA6) else Color(0xFFC259FF)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) accent.copy(alpha = 0.18f) else Color(0xFF2B1021),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accent else Color.White.copy(alpha = 0.10f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (editingPlayer) {
                                            selectedPlayer = voice.name
                                            onSelectPlayerVoice(voice.name)
                                        } else {
                                            selectedOpponent = voice.name
                                            onSelectOpponentVoice(voice.name)
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = voice.displayLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = Color(0xFFFFEDF7),
                                        )
                                        Text(
                                            text = voice.qualityLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (voice.qualityLabel.contains("HD")) Color(0xFF7CF0B6) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPreview,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFFF4DA6).copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_dialog_preview_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Test", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenSystemTtsSettings,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("voice_dialog_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("HD Voices", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = ObsidianNight,
                ),
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun SpeakerTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.25f) else Color(0xFF2B1021),
        border = BorderStroke(1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f)),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFFFFEDF7) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
        )
    }
}
