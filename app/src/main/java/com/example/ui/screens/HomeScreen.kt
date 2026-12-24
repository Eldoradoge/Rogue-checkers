package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SavedGameSnapshot
import com.example.data.UserProfile
import com.example.game.GameMode
import com.example.game.RogueModifierCatalog
import com.example.ui.components.CoinPill
import com.example.ui.components.EditNameDialog
import com.example.ui.components.GothicDivider
import com.example.ui.components.GothicFrameCard
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BurnishedCrimson
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    selectedAiDifficulty: GameMode,
    savedGames: Map<GameMode, SavedGameSnapshot>,
    unlockedAchievementsCount: Int,
    totalAchievementsCount: Int,
    onSelectAiDifficulty: (GameMode) -> Unit,
    onStartGame: (GameMode) -> Unit,
    onResumeGame: (GameMode) -> Unit,
    onDiscardSavedGame: (GameMode) -> Unit,
    onOpenSkins: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenGrimoire: () -> Unit,
    onOpenEula: () -> Unit,
    onEditName: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    isDeletingAccount: Boolean = false,
    isOfflineStandalone: Boolean = false,
    musicEnabled: Boolean = true,
    onToggleMusic: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showEditName by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var pendingDiscardMode by remember { mutableStateOf<GameMode?>(null) }
    var pendingNewOverwriteMode by remember { mutableStateOf<GameMode?>(null) }

    val latestSave = remember(savedGames) {
        savedGames.values.maxByOrNull { it.savedAtMillis }
    }
    val rogueSave = savedGames[GameMode.ROGUELIKE]
    val selectedAiSave = savedGames[selectedAiDifficulty]
    val pvpSave = savedGames[GameMode.LOCAL_PVP]

    if (showEditName) {
        EditNameDialog(
            currentName = profile.displayName,
            onDismiss = { showEditName = false },
            onSave = {
                showEditName = false
                onEditName(it)
            },
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Text(
                    if (isOfflineStandalone) "Reset Local Progress?" else "Delete Account & Data?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BloodRose,
                )
            },
            text = {
                Text(
                    text = if (isOfflineStandalone) {
                        "This permanently resets your local profile, Sovereign coins, unlocked skins, match history, personal records, saved games, and trophy progress on this device. This cannot be undone."
                    } else {
                        "This permanently deletes your cloud profile, Sovereign coins, unlocked skins, match history, Chronicle leaderboard entries, local saved games, local trophy progress, and Google Sign-In link. This cannot be undone."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                    enabled = !isDeletingAccount,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurnishedCrimson,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button"),
                ) {
                    Text(
                        when {
                            isDeletingAccount && isOfflineStandalone -> "Resetting…"
                            isDeletingAccount -> "Deleting…"
                            isOfflineStandalone -> "Reset Progress"
                            else -> "Delete Forever"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountDialog = false },
                    enabled = !isDeletingAccount,
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    pendingDiscardMode?.let { mode ->
        AlertDialog(
            onDismissRequest = { pendingDiscardMode = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Discard Saved Game?", style = MaterialTheme.typography.headlineMedium, color = BrassGoldBright) },
            text = {
                Text(
                    text = "Your in-progress ${mode.label} session will be permanently cleared.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDiscardMode = null
                        onDiscardSavedGame(mode)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedCrimson, contentColor = Color.White),
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDiscardMode = null }) {
                    Text("Keep")
                }
            },
        )
    }

    pendingNewOverwriteMode?.let { mode ->
        AlertDialog(
            onDismissRequest = { pendingNewOverwriteMode = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Start New ${mode.label}?", style = MaterialTheme.typography.headlineMedium, color = BrassGoldBright) },
            text = {
                Text(
                    text = "Starting a new ${mode.label} will replace your saved progress.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingNewOverwriteMode = null
                        onStartGame(mode)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianNight),
                ) {
                    Text("Start New", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingNewOverwriteMode = null }) {
                    Text("Cancel")
                }
            },
        )
    }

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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Profile Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
                        modifier = Modifier.size(42.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_gothic_crest_1797982857159),
                            contentDescription = "Player gothic crest",
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        IconButton(
                            onClick = { showEditName = true },
                            modifier = Modifier.testTag("edit_name_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit title",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isOfflineStandalone) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = EmeraldRelic.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("offline_mode_badge"),
                        ) {
                            Text(
                                text = "OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldRelic,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    CoinPill(coins = profile.coins)
                    if (!isOfflineStandalone) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign out",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Prominent Resume Banner for the most recently played in-progress game
            if (latestSave != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldRelic.copy(alpha = 0.14f),
                    border = BorderStroke(1.25.dp, EmeraldRelic.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_latest_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldRelic.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.6f)),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = "Saved game in progress",
                                    tint = EmeraldRelic,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "CONTINUE ${latestSave.mode.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldRelic,
                                maxLines = 1,
                            )
                            Text(
                                text = latestSave.summaryText(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (savedGames.size > 1) {
                                Text(
                                    text = "${savedGames.size} games saved across modes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Button(
                            onClick = { onResumeGame(latestSave.mode) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldRelic,
                                contentColor = ObsidianNight,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("resume_latest_button"),
                        ) {
                            Text("Resume", fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = { pendingDiscardMode = latestSave.mode },
                            modifier = Modifier.testTag("discard_latest_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Discard saved game",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Hero Banner Card: Crypt Run (Roguelike Mode)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.65f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (rogueSave != null) onResumeGame(GameMode.ROGUELIKE)
                        else onStartGame(GameMode.ROGUELIKE)
                    }
                    .testTag("start_roguelike_card"),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gothic_banner_1797982858075),
                        contentDescription = "Gothic crypt checkers board",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianNight.copy(alpha = 0.22f),
                                        ObsidianNight.copy(alpha = 0.72f),
                                        ObsidianNight.copy(alpha = 0.96f),
                                    ),
                                ),
                            ),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = BurnishedCrimson.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, BloodRose.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "${RogueModifierCatalog.count()} MODIFIERS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassGoldBright,
                                    )
                                }
                            }
                            if (profile.bestRogueFloor > 0) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = EmeraldRelic.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        text = "FLOOR ${profile.bestRogueFloor}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldRelic,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(44.dp))

                        Text(
                            text = "Crypt Run",
                            style = MaterialTheme.typography.displayLarge,
                            color = BrassGoldBright,
                        )
                        Text(
                            text = "Bind curses, relics, and wards after every victory.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        if (rogueSave != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onResumeGame(GameMode.ROGUELIKE) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BrassGold,
                                        contentColor = ObsidianNight,
                                    ),
                                    modifier = Modifier
                                        .weight(1.6f)
                                        .height(48.dp)
                                        .testTag("resume_roguelike_button"),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (rogueSave.isUpgradeDraft) "Resume Altar (F${rogueSave.floor})" else "Resume Floor ${rogueSave.floor}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { pendingNewOverwriteMode = GameMode.ROGUELIKE },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("start_roguelike_button"),
                                ) {
                                    Text("New Run", color = BrassGoldBright, maxLines = 1)
                                }
                            }
                        } else {
                            Button(
                                onClick = { onStartGame(GameMode.ROGUELIKE) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrassGold,
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("start_roguelike_button"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Enter the Crypt", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Stats Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile("BEST SCORE", profile.bestRogueScore.toString(), BrassGoldBright, Modifier.weight(1f))
                StatTile("VICTORIES", profile.totalWins.toString(), EmeraldRelic, Modifier.weight(1f))
                StatTile("TRIALS", profile.totalGames.toString(), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            }

            GothicDivider()

            // Trial vs Automaton Card
            GothicFrameCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BurnishedCrimson.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, BurnishedCrimson.copy(alpha = 0.6f)),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.SmartToy,
                                    contentDescription = "Automaton opponent",
                                    tint = BloodRose,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column {
                            Text("Trial vs Automaton", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Classic checkers against scaled gothic foes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD).forEach { diff ->
                            val selected = selectedAiDifficulty == diff
                            val hasSave = savedGames.containsKey(diff)
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAiDifficulty(diff) },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        if (hasSave) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(EmeraldRelic, RoundedCornerShape(4.dp)),
                                            )
                                        }
                                        Text(
                                            text = when (diff) {
                                                GameMode.AI_EASY -> "Novice"
                                                GameMode.AI_MEDIUM -> "Knight"
                                                GameMode.AI_HARD -> "Inquisitor"
                                                else -> ""
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                        )
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrassGold.copy(alpha = 0.22f),
                                    selectedLabelColor = BrassGoldBright,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = BrassGold,
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("diff_${diff.apiKey.lowercase()}"),
                            )
                        }
                    }

                    if (selectedAiSave != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onResumeGame(selectedAiDifficulty) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldRelic,
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .weight(1.6f)
                                    .height(48.dp)
                                    .testTag("resume_ai_button"),
                            ) {
                                Text(
                                    text = "Resume ${selectedAiDifficulty.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = { pendingNewOverwriteMode = selectedAiDifficulty },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("start_ai_button"),
                            ) {
                                Text("New", maxLines = 1)
                            }
                        }
                    } else {
                        Button(
                            onClick = { onStartGame(selectedAiDifficulty) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("start_ai_button"),
                        ) {
                            Text("Challenge ${selectedAiDifficulty.label}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Local Duel (2P)
            GothicFrameCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (pvpSave != null) onResumeGame(GameMode.LOCAL_PVP)
                        else onStartGame(GameMode.LOCAL_PVP)
                    }
                    .testTag("start_pvp_card"),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldRelic.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.55f)),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = "Local 2-player duel",
                                        tint = EmeraldRelic,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column {
                                Text("Duel (2P)", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = pvpSave?.summaryText() ?: "Pass & play classic checkers on one device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (pvpSave != null) EmeraldRelic else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (pvpSave == null) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Start Duel",
                                tint = BrassGoldBright,
                            )
                        }
                    }
                    if (pvpSave != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onResumeGame(GameMode.LOCAL_PVP) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldRelic,
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .weight(1.6f)
                                    .height(48.dp)
                                    .testTag("resume_pvp_button"),
                            ) {
                                Text("Resume Duel", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { pendingNewOverwriteMode = GameMode.LOCAL_PVP },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("new_pvp_button"),
                            ) {
                                Text("New")
                            }
                        }
                    }
                }
            }

            // Grimoire & Achievements Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenGrimoire,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_grimoire_button"),
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, tint = BrassGoldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Grimoire (${RogueModifierCatalog.count()})", color = BrassGoldBright, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenAchievements,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_achievements_button"),
                ) {
                    Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = BrassGoldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Trophies ($unlockedAchievementsCount/$totalAchievementsCount)", color = BrassGoldBright, maxLines = 1)
                }
            }

            // Quick shortcuts to Reliquary & Chronicle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenSkins,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_skins_button"),
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reliquary")
                }
                OutlinedButton(
                    onClick = onOpenLeaderboard,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_leaderboard_button"),
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Chronicle")
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onToggleMusic,
                    modifier = Modifier.testTag("home_music_button"),
                ) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                        contentDescription = if (musicEnabled) "Mute background music" else "Unmute background music",
                        tint = if (musicEnabled) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (musicEnabled) "Music: On" else "Music: Off",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (musicEnabled) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                )
                TextButton(
                    onClick = onOpenEula,
                    modifier = Modifier.testTag("home_eula_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "EULA & Data Policy",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                )
                TextButton(
                    onClick = { showDeleteAccountDialog = true },
                    enabled = !isDeletingAccount,
                    modifier = Modifier.testTag("home_delete_account_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = BloodRose,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            isDeletingAccount && isOfflineStandalone -> "Resetting…"
                            isDeletingAccount -> "Deleting…"
                            isOfflineStandalone -> "Reset Progress"
                            else -> "Delete Account"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = BloodRose,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = valueColor,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
