package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SavedGameSnapshot
import com.example.data.UserProfile
import com.example.game.AccountFrame
import com.example.game.AccountFrameCatalog
import com.example.game.GameMode
import com.example.game.RogueModifierCatalog
import com.example.game.WaifuCard
import com.example.game.WaifuCardCatalog
import com.example.game.WaifuRarity
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import com.example.ui.components.AccountAvatarButton
import com.example.ui.components.AccountMenuSheet
import com.example.ui.components.CoinPill
import com.example.ui.components.EditNameDialog
import com.example.ui.components.GothicFrameCard
import com.example.ui.components.WaifuCardArtwork
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BurnishedCrimson
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline

private enum class ClassicTab { COMPUTER, DUEL }

@Composable
fun HomeScreen(
    profile: UserProfile,
    avatarBitmap: ImageBitmap?,
    selectedAiDifficulty: GameMode,
    savedGames: Map<GameMode, SavedGameSnapshot>,
    unlockedAchievementsCount: Int,
    totalAchievementsCount: Int,
    onSelectAiDifficulty: (GameMode) -> Unit,
    onStartGame: (GameMode) -> Unit,
    onResumeGame: (GameMode) -> Unit,
    onDiscardSavedGame: (GameMode) -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenGrimoire: () -> Unit,
    onOpenEula: () -> Unit,
    onEditName: (String) -> Unit,
    onPickAvatar: () -> Unit,
    onResetAvatar: () -> Unit,
    onResetProgress: () -> Unit,
    isResettingProgress: Boolean = false,
    cloudSaveState: com.example.data.CloudSaveState = com.example.data.CloudSaveState(),
    onLinkGoogleAccount: () -> Unit = {},
    onSwitchGoogleAccount: () -> Unit = {},
    onSyncCloudNow: () -> Unit = {},
    onUnlinkGoogleAccount: () -> Unit = {},
    isUpdatingAvatar: Boolean = false,
    avatarStatusMessage: Pair<String, Boolean>? = null,
    musicEnabled: Boolean = true,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    onToggleMusic: () -> Unit = {},
    onToggleSound: () -> Unit = {},
    onToggleHaptics: () -> Unit = {},
    graphicsQuality: GraphicsQuality = LocalGraphicsQuality.current,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit = {},
    yandereModeActive: Boolean = false,
    uiFlirtEnabled: Boolean = true,
    onToggleYandereMode: (Boolean) -> Unit = {},
    onToggleUiFlirt: (Boolean) -> Unit = {},
    onMenuPeekReaction: () -> Unit = {},
    accountFrame: AccountFrame = AccountFrameCatalog.getFrame(AccountFrameCatalog.DEFAULT_FRAME_ID),
    gachaOwnedCount: Int = 0,
    gachaTotalCount: Int = WaifuCardCatalog.season1Cards.size,
    equippedWaifuCard: WaifuCard? = null,
    onOpenGachaBinder: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showAccountSheet by remember { mutableStateOf(false) }
    var showEditName by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var pendingDiscardMode by remember { mutableStateOf<GameMode?>(null) }
    var pendingNewOverwriteMode by remember { mutableStateOf<GameMode?>(null) }
    var showConfirmRogueDifficulty by remember { mutableStateOf(false) }
    var pendingRogueDifficulty by remember { mutableStateOf(selectedAiDifficulty) }
    var classicTab by remember { mutableStateOf(ClassicTab.COMPUTER) }

    val latestSave = remember(savedGames) {
        savedGames.values.maxByOrNull { it.savedAtMillis }
    }
    val rogueSave = savedGames[GameMode.ROGUELIKE]
    val selectedAiSave = savedGames[selectedAiDifficulty]
    val pvpSave = savedGames[GameMode.LOCAL_PVP]

    if (showAccountSheet) {
        AccountMenuSheet(
            profile = profile,
            avatarBitmap = avatarBitmap,
            musicEnabled = musicEnabled,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            isResettingProgress = isResettingProgress,
            cloudSaveState = cloudSaveState,
            isUpdatingAvatar = isUpdatingAvatar,
            avatarStatusMessage = avatarStatusMessage,
            onDismiss = { showAccountSheet = false },
            onPickAvatar = onPickAvatar,
            onResetAvatar = onResetAvatar,
            onEditName = { showEditName = true },
            onToggleMusic = onToggleMusic,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            yandereModeActive = yandereModeActive,
            uiFlirtEnabled = uiFlirtEnabled,
            onToggleYandereMode = onToggleYandereMode,
            onToggleUiFlirt = onToggleUiFlirt,
            onLinkGoogleAccount = onLinkGoogleAccount,
            onSwitchGoogleAccount = onSwitchGoogleAccount,
            onSyncCloudNow = onSyncCloudNow,
            onUnlinkGoogleAccount = onUnlinkGoogleAccount,
            unlockedAchievementsCount = unlockedAchievementsCount,
            totalAchievementsCount = totalAchievementsCount,
            onOpenAchievements = {
                showAccountSheet = false
                onOpenAchievements()
            },
            onOpenGrimoire = {
                showAccountSheet = false
                onOpenGrimoire()
            },
            onOpenEula = {
                showAccountSheet = false
                onOpenEula()
            },
            onRequestResetProgress = {
                showAccountSheet = false
                showDeleteAccountDialog = true
            },
            graphicsQuality = graphicsQuality,
            onSetGraphicsQuality = onSetGraphicsQuality,
            accountFrame = accountFrame,
        )
    }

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
            onDismissRequest = { if (!isResettingProgress) showDeleteAccountDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Text(
                    "Reset Local Progress?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BloodRose,
                )
            },
            text = {
                Text(
                    text = "This permanently resets your local profile, Sovereign coins, unlocked skins, account frames, music discs, Season 1 card binder, match history, personal records, saved games, and trophy progress on this device. This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onResetProgress()
                    },
                    enabled = !isResettingProgress,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurnishedCrimson,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button"),
                ) {
                    Text(if (isResettingProgress) "Resetting…" else "Reset Progress")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountDialog = false },
                    enabled = !isResettingProgress,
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
                        if (mode == GameMode.ROGUELIKE) {
                            pendingRogueDifficulty = selectedAiDifficulty
                            showConfirmRogueDifficulty = true
                        } else {
                            onStartGame(mode)
                        }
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

    if (showConfirmRogueDifficulty) {
        val diffName = when (pendingRogueDifficulty) {
            GameMode.AI_EASY -> "Novice"
            GameMode.AI_HARD -> "Inquisitor"
            else -> "Knight"
        }
        val diffNote = when (pendingRogueDifficulty) {
            GameMode.AI_EASY -> "Forgiving depth — gentler tower pacing for building wild synergies."
            GameMode.AI_HARD -> "Brutal lookahead & zero blunder jitter. Unlocks the Grand Inquisitor frame at Floor 25+!"
            else -> "Balanced challenge matching the classic Crypt Run curve."
        }
        AlertDialog(
            onDismissRequest = { showConfirmRogueDifficulty = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.testTag("confirm_roguelike_difficulty_dialog"),
            title = {
                Text(
                    text = "Crypt Run Difficulty",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrassGoldBright,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Enter the Crypt on $diffName difficulty? Your 1vAI difficulty applies to every floor of this run.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD).forEach { diff ->
                            val selected = pendingRogueDifficulty == diff
                            FilterChip(
                                selected = selected,
                                onClick = { pendingRogueDifficulty = diff },
                                label = {
                                    Text(
                                        text = when (diff) {
                                            GameMode.AI_EASY -> "Novice"
                                            GameMode.AI_HARD -> "Inquisitor"
                                            else -> "Knight"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrassGold.copy(alpha = 0.24f),
                                    selectedLabelColor = BrassGoldBright,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = BrassGold,
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("confirm_rogue_diff_${diff.apiKey.lowercase()}"),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianNight.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = diffNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pendingRogueDifficulty == GameMode.AI_HARD) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmRogueDifficulty = false
                        onSelectAiDifficulty(pendingRogueDifficulty)
                        onStartGame(GameMode.ROGUELIKE)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianNight),
                    modifier = Modifier.testTag("confirm_roguelike_start_button"),
                ) {
                    Text("Enter ($diffName)", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmRogueDifficulty = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .gothicCryptBackdrop(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWideHome = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideHome) 1040.dp else 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Minimal, clean top header with circular Account button tucked neatly in top-right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rogue Checkers",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrassGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.testTag("offline_mode_badge"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(EmeraldRelic, CircleShape),
                        )
                        Text(
                            text = "Offline Edition",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CoinPill(coins = profile.coins)
                    AccountAvatarButton(
                        avatarBitmap = avatarBitmap,
                        accountFrame = accountFrame,
                        onClick = {
                            showAccountSheet = true
                            onMenuPeekReaction()
                        },
                    )
                }
            }

            // Modern compact progress strip for instant at-a-glance status
            HomeQuickStatsStrip(
                bestFloor = profile.bestRogueFloor,
                totalWins = profile.totalWins,
                unlockedAchievements = unlockedAchievementsCount,
                totalAchievements = totalAchievementsCount,
                binderOwned = gachaOwnedCount,
                binderTotal = gachaTotalCount,
                onOpenAchievements = onOpenAchievements,
                onOpenBinder = onOpenGachaBinder,
            )

            // Slim Resume Bar (only appears when there is an in-progress match)
            if (latestSave != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldRelic.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_latest_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Saved game in progress",
                            tint = EmeraldRelic,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Continue ${latestSave.mode.label}",
                                style = MaterialTheme.typography.labelLarge,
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
                            Text("Resume", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(
                            onClick = { pendingDiscardMode = latestSave.mode },
                            modifier = Modifier.testTag("discard_latest_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Discard saved game",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Adaptive main content grid: 2 columns on unfolded Fold/tablet/PC, single column on phones/flip
            val cryptRunHero: @Composable (Modifier) -> Unit = { heroMod ->
            // Hero Centerpiece: Crypt Run
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.7f)),
                shadowElevation = if (graphicsQuality.enable25DDepth) 18.dp else 14.dp,
                modifier = heroMod
                    .clickable {
                        if (rogueSave != null) onResumeGame(GameMode.ROGUELIKE)
                        else {
                            pendingRogueDifficulty = selectedAiDifficulty
                            showConfirmRogueDifficulty = true
                        }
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
                            .height(216.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianNight.copy(alpha = 0.16f),
                                        ObsidianNight.copy(alpha = 0.68f),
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
                                shape = RoundedCornerShape(6.dp),
                                color = BurnishedCrimson.copy(alpha = 0.36f),
                                border = BorderStroke(1.dp, BloodRose.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                                        text = "${RogueModifierCatalog.count()} RELICS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassGoldBright,
                                    )
                                }
                            }
                            if (profile.bestRogueFloor > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = EmeraldRelic.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.55f)),
                                ) {
                                    Text(
                                        text = "BEST F${profile.bestRogueFloor}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldRelic,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ObsidianNight.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                            ) {
                                val diffChipLabel = when (selectedAiDifficulty) {
                                    GameMode.AI_EASY -> "NOVICE"
                                    GameMode.AI_HARD -> "INQUISITOR"
                                    else -> "KNIGHT"
                                }
                                Text(
                                    text = "AI: $diffChipLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGoldBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(32.dp))

                        Text(
                            text = "Crypt Run",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrassGoldBright,
                        )
                        Text(
                            text = "Bind curses, relics, and wards after every floor.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(Modifier.height(14.dp))

                        if (rogueSave != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onResumeGame(GameMode.ROGUELIKE) },
                                    shape = RoundedCornerShape(10.dp),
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
                                        text = if (rogueSave.isUpgradeDraft) "Altar (F${rogueSave.floor})" else "Resume F${rogueSave.floor}",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { pendingNewOverwriteMode = GameMode.ROGUELIKE },
                                    shape = RoundedCornerShape(10.dp),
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
                                onClick = {
                                    pendingRogueDifficulty = selectedAiDifficulty
                                    showConfirmRogueDifficulty = true
                                },
                                shape = RoundedCornerShape(10.dp),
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
                                Text("Enter the Crypt", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            }

            val classicPlayCard: @Composable (Modifier) -> Unit = { cardMod ->
            // Unified Classic Play Card (replaces two bulky stacked cards)
            GothicFrameCard(modifier = cardMod) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Clean Segmented Switcher
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianNight.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ClassicSegmentButton(
                                label = "vs Computer",
                                icon = Icons.Filled.SmartToy,
                                selected = classicTab == ClassicTab.COMPUTER,
                                hasSave = selectedAiSave != null,
                                onClick = { classicTab = ClassicTab.COMPUTER },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_vs_computer"),
                            )
                            ClassicSegmentButton(
                                label = "Duel (2P)",
                                icon = Icons.Filled.Group,
                                selected = classicTab == ClassicTab.DUEL,
                                hasSave = pvpSave != null,
                                onClick = { classicTab = ClassicTab.DUEL },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_duel_2p"),
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = classicTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "classicModeTab",
                    ) { tab ->
                        if (tab == ClassicTab.COMPUTER) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                                                .size(6.dp)
                                                                .background(EmeraldRelic, CircleShape),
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
                                            shape = RoundedCornerShape(8.dp),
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
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldRelic,
                                                contentColor = ObsidianNight,
                                            ),
                                            modifier = Modifier
                                                .weight(1.6f)
                                                .height(48.dp)
                                                .testTag("resume_ai_button"),
                                        ) {
                                            Text("Resume ${selectedAiDifficulty.label}", fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { pendingNewOverwriteMode = selectedAiDifficulty },
                                            shape = RoundedCornerShape(10.dp),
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
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.42f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("start_ai_button"),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Play ${selectedAiDifficulty.label}")
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = pvpSave?.summaryText() ?: "Pass & play classic checkers on one device.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (pvpSave != null) EmeraldRelic else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (pvpSave != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = { onResumeGame(GameMode.LOCAL_PVP) },
                                            shape = RoundedCornerShape(10.dp),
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
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .height(48.dp)
                                                .testTag("new_pvp_button"),
                                        ) {
                                            Text("New")
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { onStartGame(GameMode.LOCAL_PVP) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("start_pvp_card"),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Start Local Duel")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            if (isWideHome) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    cryptRunHero(Modifier.weight(1.25f))
                    classicPlayCard(Modifier.weight(1f))
                }
            } else {
                cryptRunHero(Modifier.fillMaxWidth())
                classicPlayCard(Modifier.fillMaxWidth())
            }

            // Bottom main menu: Season 1 Anime Card Gacha & Binder entry
            GachaMainMenuCard(
                ownedCount = gachaOwnedCount,
                totalCount = gachaTotalCount,
                equippedCard = equippedWaifuCard,
                onClick = onOpenGachaBinder,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun GachaMainMenuCard(
    ownedCount: Int,
    totalCount: Int,
    equippedCard: WaifuCard?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewCard = equippedCard ?: remember {
        WaifuCardCatalog.season1Cards.first { it.rarity == WaifuRarity.MYTHIC }
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("open_gacha_binder_card"),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianNight,
        border = BorderStroke(
            1.5.dp,
            (equippedCard?.rarity?.accentColor ?: WaifuRarity.MYTHIC.accentColor).copy(alpha = 0.72f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF281226),
                            Color(0xFF16111D),
                        ),
                    ),
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 74.dp)
                    .clip(RoundedCornerShape(9.dp)),
            ) {
                WaifuCardArtwork(
                    card = previewCard,
                    showShimmer = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = WaifuRarity.MYTHIC.accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Sovereign Maidens Gacha",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "Season 1 • $ownedCount / $totalCount in Binder • 10k / 90k (10×)",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGoldBright,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = equippedCard?.let {
                        "Equipped: ${it.name} (${it.boost.summary})"
                    } ?: "Collect 100 anime cards • Equip boosts for Roguelike • Dupes → coins",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (ownedCount.toFloat() / totalCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = equippedCard?.rarity?.accentColor ?: WaifuRarity.MYTHIC.accentColor,
                    trackColor = Color.White.copy(alpha = 0.14f),
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = WaifuRarity.MYTHIC.accentColor.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, WaifuRarity.MYTHIC.accentColor.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = "OPEN",
                    style = MaterialTheme.typography.labelMedium,
                    color = WaifuRarity.MYTHIC.accentColor,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ClassicSegmentButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    hasSave: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) BrassGold.copy(alpha = 0.2f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            if (hasSave) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(EmeraldRelic, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun HomeQuickStatsStrip(
    bestFloor: Long,
    totalWins: Long,
    unlockedAchievements: Int,
    totalAchievements: Int,
    binderOwned: Int,
    binderTotal: Int,
    onOpenAchievements: () -> Unit,
    onOpenBinder: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_quick_stats_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuickStatTile(
            label = "Best Floor",
            value = if (bestFloor > 0L) "F$bestFloor" else "—",
            accent = BrassGoldBright,
            modifier = Modifier.weight(1f),
        )
        QuickStatTile(
            label = "Wins",
            value = totalWins.toString(),
            accent = EmeraldRelic,
            modifier = Modifier.weight(1f),
        )
        QuickStatTile(
            label = "Trophies",
            value = "$unlockedAchievements/$totalAchievements",
            accent = BrassGoldBright,
            onClick = onOpenAchievements,
            modifier = Modifier.weight(1f),
        )
        QuickStatTile(
            label = "Binder",
            value = "$binderOwned/$binderTotal",
            accent = WaifuRarity.MYTHIC.accentColor,
            onClick = onOpenBinder,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

