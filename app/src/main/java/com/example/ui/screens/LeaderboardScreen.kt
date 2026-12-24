package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LeaderboardEntry
import com.example.data.MatchRecord
import com.example.game.GameMode
import com.example.ui.UiState
import com.example.ui.components.GothicDivider
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BurnishedCrimson
import com.example.ui.theme.EmeraldRelic

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    selectedMode: GameMode,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    matchesState: UiState<List<MatchRecord>>,
    onSelectMode: (GameMode) -> Unit,
    modifier: Modifier = Modifier,
    isOfflineStandalone: Boolean = false,
    onOpenPlayGamesLeaderboard: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .gothicCryptBackdrop(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CHRONICLE", style = MaterialTheme.typography.headlineLarge, color = BrassGoldBright)
                    Text(
                        if (isOfflineStandalone) {
                            "Personal best records saved on this device."
                        } else {
                            "Sovereigns of the crypt, synced in real time."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onOpenPlayGamesLeaderboard != null) {
                    OutlinedButton(
                        onClick = onOpenPlayGamesLeaderboard,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("open_play_games_lb_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = "Google Play Games Leaderboards",
                            tint = BrassGoldBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            GothicDivider()

            // Mode filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(GameMode.ROGUELIKE, GameMode.AI_HARD, GameMode.AI_MEDIUM, GameMode.AI_EASY).forEach { mode ->
                    val selected = mode == selectedMode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassGold.copy(alpha = 0.22f),
                            selectedLabelColor = BrassGoldBright,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = BrassGold,
                        ),
                        modifier = Modifier.testTag("lb_mode_${mode.apiKey.lowercase()}"),
                    )
                }
            }

            // Global Rankings Section
            when (leaderboardState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = BrassGoldBright)
                }
                is UiState.Error -> Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = leaderboardState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                is UiState.Success -> {
                    val entries = leaderboardState.data
                    if (entries.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = BrassGold.copy(alpha = 0.6f),
                                    modifier = Modifier.size(38.dp),
                                )
                                Text("No scores yet in ${selectedMode.label}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (isOfflineStandalone) {
                                        "Finish a match to record your personal best!"
                                    } else {
                                        "Finish a match to claim the #1 throne!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        entries.forEachIndexed { idx, entry ->
                            val rank = idx + 1
                            val isMe = entry.userId == currentUserId
                            val rankColor = when (rank) {
                                1 -> Color(0xFFFFD54F)
                                2 -> Color(0xFFCFD8DC)
                                3 -> Color(0xFFD79A6B)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isMe) BrassGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isMe || rank == 1) 1.5.dp else 1.dp,
                                    color = if (isMe) BrassGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = rankColor.copy(alpha = 0.18f),
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$rank",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = rankColor,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (selectedMode == GameMode.ROGUELIKE) "Floor ${entry.floor}  •  ${entry.wins} wins" else "${entry.wins} wins",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = entry.score.toString(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = BrassGoldBright,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Personal Match History
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.History, contentDescription = null, tint = BrassGoldBright, modifier = Modifier.size(18.dp))
                Text("RECENT MATCHES", style = MaterialTheme.typography.labelMedium, color = BrassGoldBright)
            }

            when (matchesState) {
                is UiState.Loading -> Text("Loading history...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                is UiState.Error -> Text(matchesState.message, style = MaterialTheme.typography.bodyMedium, color = BurnishedCrimson)
                is UiState.Success -> {
                    if (matchesState.data.isEmpty()) {
                        Text(
                            "Your completed matches will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        matchesState.data.take(8).forEach { m ->
                            val badgeColor = when (m.outcome) {
                                "WIN" -> EmeraldRelic
                                "DRAW" -> BrassGoldBright
                                else -> BurnishedCrimson
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = m.mode.replace("_", " "),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (m.floor > 0) "Floor ${m.floor}  •  +${m.coinsEarned} coins" else "+${m.coinsEarned} coins",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("${m.score}", style = MaterialTheme.typography.labelMedium, color = BrassGoldBright)
                                        Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.18f)) {
                                            Text(
                                                m.outcome,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
