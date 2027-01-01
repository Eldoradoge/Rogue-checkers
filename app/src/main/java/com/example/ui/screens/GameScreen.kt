package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import com.example.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.BoardSkin
import com.example.game.BossGimmickType
import com.example.game.BossWaveTransitionEvent
import com.example.game.CheckersEngine
import com.example.game.ComboSkin
import com.example.game.ComboSkinCatalog
import com.example.game.GameMode
import com.example.game.GameOutcomeInfo
import com.example.game.PieceSkin
import com.example.game.Player
import com.example.game.RogueModifierCatalog
import com.example.game.SpecialTileType
import com.example.ui.GameUiState
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import com.example.ui.components.CheckersBoardView
import com.example.ui.components.ModifierChip
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BurnishedCrimson
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.SakuraRose
import com.example.ui.theme.VelvetPlumVoid
import kotlinx.coroutines.delay

@Composable
fun GameScreen(
    state: GameUiState,
    boardSkin: BoardSkin,
    pieceSkin: PieceSkin,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    onBack: () -> Unit,
    onSquareTap: (Int, Int) -> Unit,
    onPieceDragStart: (Int) -> Unit,
    onPieceDrop: (Int, Int, Int) -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleSound: () -> Unit,
    onProceedUpgradeDraft: () -> Unit,
    onReturnHome: () -> Unit,
    comboSkin: ComboSkin = ComboSkinCatalog.comboSkins.first(),
    musicEnabled: Boolean = true,
    onToggleMusic: () -> Unit = {},
    graphicsQuality: GraphicsQuality = LocalGraphicsQuality.current,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit = {},
    activeTalkingCue: com.example.audio.RivalVoiceCue? = null,
    activeCutIn: com.example.audio.RivalCutInEvent? = null,
    rivalSkinState: com.example.data.RivalSkinState = com.example.data.RivalSkinState(),
    yandereModeActive: Boolean = false,
    onPokeRival: (com.example.audio.RivalSpeaker) -> Unit = {},
    onDismissCutIn: () -> Unit = {},
    activeBattleTransition: com.example.game.BattleTransitionEvent? = null,
    onDismissBattleTransition: () -> Unit = {},
    onToggleBattleTransitions: (Boolean) -> Unit = {},
    onToggleYandereMode: (Boolean) -> Unit = {},
    onSelectCutInMode: (com.example.game.CutInDisplayMode) -> Unit = {},
    onToggleUiFlirt: (Boolean) -> Unit = {},
    activeTowerClimb: com.example.game.TowerClimbEvent? = null,
    onDismissTowerClimb: () -> Unit = {},
    activeBossWaveTransition: BossWaveTransitionEvent? = null,
    onDismissBossWaveTransition: () -> Unit = {},
) {
    BackHandler { onBack() }

    val redPieces = state.board.filter { it.owner == Player.RED }
    val darkPieces = state.board.filter { it.owner == Player.DARK }
    val redKings = redPieces.count { it.isKing }
    val darkKings = darkPieces.count { it.isKing }
    val isLocalPvp = state.mode == GameMode.LOCAL_PVP
    val darkComboSkin = remember(comboSkin) { ComboSkinCatalog.darkPlayerVariant(comboSkin) }
    var isDraggingPiece by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    if (showSettingsSheet) {
        GameSettingsSheet(
            musicEnabled = musicEnabled,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            graphicsQuality = graphicsQuality,
            yandereModeActive = yandereModeActive,
            battleTransitionsEnabled = rivalSkinState.battleTransitionsEnabled,
            cutInMode = rivalSkinState.cutInDisplayMode,
            uiFlirtEnabled = rivalSkinState.uiFlirtEnabled,
            onToggleMusic = onToggleMusic,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            onSetGraphicsQuality = onSetGraphicsQuality,
            onToggleBattleTransitions = onToggleBattleTransitions,
            onToggleYandereMode = onToggleYandereMode,
            onSelectCutInMode = onSelectCutInMode,
            onToggleUiFlirt = onToggleUiFlirt,
            onRestart = {
                showSettingsSheet = false
                onRestart()
            },
            onDismiss = { showSettingsSheet = false },
        )
    }

    state.outcome?.let { outcome ->
        val showSurrenderPopupFirst = outcome.winner == Player.RED &&
            outcome.mode.isVsAi &&
            !outcome.aiConcededReason.isNullOrBlank()
        var surrenderAcknowledged by remember(outcome) { mutableStateOf(false) }

        if (showSurrenderPopupFirst && !surrenderAcknowledged) {
            NpcSurrenderDialog(
                outcome = outcome,
                onContinue = { surrenderAcknowledged = true },
            )
        } else {
            OutcomeDialog(
                outcome = outcome,
                onProceedDraft = onProceedUpgradeDraft,
                onRematch = onRestart,
                onHome = onReturnHome,
            )
        }
    }

    val activeRealm = if (state.mode == GameMode.ROGUELIKE) {
        com.example.game.RoguelikeScaling.realmForFloor(state.floor)
    } else {
        com.example.game.RogueRealm.TOWER
    }
    val isPreview = androidx.compose.ui.platform.LocalInspectionMode.current
    val realmHeaderColor = when (activeRealm) {
        com.example.game.RogueRealm.HELL -> Color(0xFFFF7A3D)
        com.example.game.RogueRealm.VALHALLA -> Color(0xFF7BE8FF)
        com.example.game.RogueRealm.TOWER -> BrassGoldBright
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .gothicCryptBackdrop(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (state.mode == GameMode.ROGUELIKE && activeRealm != com.example.game.RogueRealm.TOWER) {
            val realmBgRes = if (activeRealm == com.example.game.RogueRealm.HELL) {
                R.drawable.img_hell_descent_bg_1798677282344
            } else {
                R.drawable.img_valhalla_realm_bg_1798677282868
            }
            coil.compose.AsyncImage(
                model = realmBgRes,
                contentDescription = "${activeRealm.displayName} arena backdrop",
                placeholder = if (isPreview) androidx.compose.ui.res.painterResource(realmBgRes) else null,
                error = androidx.compose.ui.res.painterResource(realmBgRes),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (activeRealm == com.example.game.RogueRealm.HELL) 0.42f else 0.36f },
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (activeRealm == com.example.game.RogueRealm.HELL) {
                                listOf(
                                    Color(0xFF1A0606).copy(alpha = 0.72f),
                                    Color(0xFF220808).copy(alpha = 0.48f),
                                    Color(0xFF140505).copy(alpha = 0.78f),
                                )
                            } else {
                                listOf(
                                    Color(0xFF0A1128).copy(alpha = 0.72f),
                                    Color(0xFF122042).copy(alpha = 0.46f),
                                    Color(0xFF090F22).copy(alpha = 0.76f),
                                )
                            },
                        ),
                    ),
            )
        }
        val isWideTwoPane = maxWidth >= 720.dp || (maxWidth > maxHeight && maxWidth >= 600.dp)
        val isCompactHeight = maxHeight < 560.dp

        val topControlsBar: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactHeight) 48.dp else 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("game_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to sanctum",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (state.mode == GameMode.ROGUELIKE) "${activeRealm.headerPrefix} ${state.floor}" else state.mode.label.uppercase(),
                                style = if (isCompactHeight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                                color = realmHeaderColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (state.mode == GameMode.ROGUELIKE && state.totalBossWaves > 1) {
                                val waveBg = if (yandereModeActive) VelvetPlumVoid.copy(alpha = 0.9f) else BurnishedCrimson.copy(alpha = 0.85f)
                                val waveBorder = if (yandereModeActive) SakuraRose else BrassGoldBright
                                val waveText = if (yandereModeActive) SakuraBlush else BrassGoldBright
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = waveBg,
                                    border = BorderStroke(1.dp, waveBorder.copy(alpha = 0.85f)),
                                    modifier = Modifier.testTag("boss_wave_badge"),
                                ) {
                                    Text(
                                        text = "WAVE ${state.bossWave}/${state.totalBossWaves}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = waveText,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (state.mode == GameMode.ROGUELIKE) {
                                val sizeTag = if (state.boardSize > CheckersEngine.BOARD_SIZE) " • ${state.boardSize}×${state.boardSize}" else ""
                                val diffTag = when (state.aiDifficulty) {
                                    GameMode.AI_EASY -> "Novice"
                                    GameMode.AI_HARD -> "Inquisitor"
                                    else -> "Knight"
                                }
                                "${CheckersEngine.getFloorTitle(state.floor)} • $diffTag$sizeTag"
                            } else {
                                "Score ${state.matchScore}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.mode != GameMode.ROGUELIKE) {
                        IconButton(
                            onClick = onUndo,
                            enabled = state.undoAvailable && !state.isAiThinking,
                            modifier = Modifier.testTag("game_undo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo move",
                                tint = if (state.undoAvailable) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("game_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Game settings",
                            tint = BrassGoldBright,
                        )
                    }
                }
            }
        }

        val opponentBar: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SideStatusBar(
                    name = when {
                        state.mode == GameMode.ROGUELIKE -> CheckersEngine.getFloorTitle(state.floor)
                        state.mode == GameMode.LOCAL_PVP -> "Player 2 (Dark)"
                        else -> state.mode.label
                    },
                    pieceColor = pieceSkin.darkPrimary,
                    rimColor = pieceSkin.darkRim,
                    pieceCount = darkPieces.size,
                    kingCount = darkKings,
                    isTurn = state.turn == Player.DARK,
                    isThinking = state.isAiThinking,
                    subtitle = if (state.mode == GameMode.ROGUELIKE) {
                        CheckersEngine.getFloorAffixSummary(state.floor, state.bossModifiers.values.sum())
                    } else null,
                    activeCombo = if (isLocalPvp) state.darkCaptureCombo else 0,
                    comboLabel = if (isLocalPvp && state.darkCaptureCombo > 0) "P2 ${state.darkCaptureCombo}×" else null,
                    comboAccentColor = darkComboSkin.accentColor,
                    comboPrimaryColor = darkComboSkin.primaryColor,
                    isCompactHeight = isCompactHeight,
                )
                if (state.mode == GameMode.ROGUELIKE && state.bossModifiers.isNotEmpty()) {
                    val isBoss = CheckersEngine.isBossFloor(state.floor)
                    val rollBadge = if (isBoss) "BOSS ROLL" else "ASCEND ROLL"
                    val rollAccent = if (isBoss) BloodRose else MaterialTheme.colorScheme.tertiary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = rollAccent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, rollAccent.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = rollBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = rollAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                        state.bossModifiers.entries.forEach { (id, stacks) ->
                            val mod = RogueModifierCatalog.getById(id)
                            if (mod != null) {
                                ModifierChip(modifierItem = mod, stacks = stacks)
                            }
                        }
                    }
                }
            }
        }

        val playerBar: @Composable () -> Unit = {
            SideStatusBar(
                name = if (state.mode == GameMode.LOCAL_PVP) "Player 1 (Crimson)" else "You (Crimson)",
                pieceColor = pieceSkin.redPrimary,
                rimColor = pieceSkin.redRim,
                pieceCount = redPieces.size,
                kingCount = redKings,
                isTurn = state.turn == Player.RED,
                isThinking = false,
                subtitle = if (state.mode == GameMode.ROGUELIKE) "Run Score: ${state.runScore + state.matchScore}  •  Slain: ${state.capturesThisMatch}" else "Captures: ${state.capturesThisMatch}",
                revivesRemaining = if (state.mode == GameMode.ROGUELIKE) state.revivesRemaining else 0,
                activeCombo = state.captureCombo,
                comboLabel = if (isLocalPvp && state.captureCombo > 0) "P1 ${state.captureCombo}×" else null,
                comboAccentColor = comboSkin.accentColor,
                comboPrimaryColor = comboSkin.primaryColor,
                isCompactHeight = isCompactHeight,
            )
        }

        val notificationSlot: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactHeight) 32.dp else 38.dp)
                    .testTag("game_notification_slot"),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedVisibility(
                    visible = state.statusBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrassGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.statusBanner ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrassGoldBright,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        val modifiersStrip: @Composable () -> Unit = {
            if (state.mode == GameMode.ROGUELIKE) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "BOUND MODIFIERS (${state.activeModifiers.values.sum()})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val boardBonusPct = state.activeBoardBonusPct()
                                if (boardBonusPct > 0) {
                                    Text(
                                        text = "${state.boardSize}×${state.boardSize} +${boardBonusPct}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.testTag("game_board_bonus_badge"),
                                    )
                                }
                                val curseStacks = state.activeCurseStacks()
                                if (curseStacks > 0) {
                                    Text(
                                        text = "CURSE ×${"%.2f".format(state.activeCurseMultiplier())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BloodRose,
                                        modifier = Modifier.testTag("game_curse_multiplier_badge"),
                                    )
                                }
                                if (state.winStreak > 0) {
                                    Text(
                                        text = "STREAK ${state.winStreak}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrassGoldBright,
                                        modifier = Modifier.testTag("game_win_streak_badge"),
                                    )
                                }
                                if (state.revivesRemaining > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = "Soul revives remaining",
                                            tint = EmeraldRelic,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "${state.revivesRemaining} Revive",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldRelic,
                                        )
                                    }
                                }
                            }
                        }
                        if (state.activeModifiers.isEmpty()) {
                            Text(
                                text = "Clear Floor 1 to bind your first dark modifier.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                        } else {
                            val activeSynergies = remember(state.activeModifiers) { state.activeSynergies() }
                            if (activeSynergies.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("game_active_synergies_row"),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    activeSynergies.forEach { syn ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = BrassGold.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.72f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AutoAwesome,
                                                    contentDescription = "Active synergy",
                                                    tint = BrassGoldBright,
                                                    modifier = Modifier.size(12.dp),
                                                )
                                                Text(
                                                    text = syn.title.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrassGoldBright,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.activeModifiers.entries.forEach { (id, stacks) ->
                                    val mod = RogueModifierCatalog.getById(id)
                                    if (mod != null) {
                                        ModifierChip(modifierItem = mod, stacks = stacks)
                                    }
                                }
                            }
                        }

                        val activeGimmick = state.bossGimmickState.activeGimmick
                        val activeTileTypes = remember(state.specialTiles) {
                            state.specialTiles.filter { !it.consumed }.map { it.type }.distinct()
                        }
                        if (activeGimmick != BossGimmickType.NONE || activeTileTypes.isNotEmpty() || state.temporaryPacts.isNotEmpty()) {
                            var realmInfoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("game_realm_mechanics_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (activeGimmick != BossGimmickType.NONE) {
                                    Surface(
                                        onClick = {
                                            realmInfoDialog = activeGimmick.displayName to
                                                "${activeGimmick.description}\n\nNext trigger: in ${state.bossGimmickState.turnsUntilTrigger} round(s)."
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF47160C),
                                        border = BorderStroke(1.dp, Color(0xFFFF7A3D).copy(alpha = 0.8f)),
                                        modifier = Modifier.testTag("game_boss_gimmick_chip"),
                                    ) {
                                        Text(
                                            text = "BOSS: ${activeGimmick.displayName.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFFFD86B),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                activeTileTypes.forEach { tileType ->
                                    val chipColor = when (tileType) {
                                        SpecialTileType.LAVA -> Color(0xFFFF6B35)
                                        SpecialTileType.RUNE_AEGIS -> Color(0xFF60A5FA)
                                        SpecialTileType.RUNE_CROWN -> Color(0xFFFFD86B)
                                        SpecialTileType.RUNE_SOVEREIGN -> Color(0xFF4CF0FF)
                                        SpecialTileType.PORTAL -> Color(0xFFC084FC)
                                    }
                                    Surface(
                                        onClick = {
                                            realmInfoDialog = tileType.displayName to tileType.ruleSummary
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = chipColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, chipColor.copy(alpha = 0.65f)),
                                        modifier = Modifier.testTag("game_tile_chip_${tileType.name.lowercase()}"),
                                    ) {
                                        Text(
                                            text = tileType.shortBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = chipColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                state.temporaryPacts.forEach { pact ->
                                    Surface(
                                        onClick = {
                                            realmInfoDialog = pact.title to
                                                "${pact.description}\n\nFloors remaining: ${pact.floorsRemaining}"
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF2B1A33),
                                        border = BorderStroke(1.dp, Color(0xFFE879F9).copy(alpha = 0.65f)),
                                    ) {
                                        Text(
                                            text = "${pact.title.uppercase()} • ${pact.floorsRemaining}F",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFF5D0FE),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            realmInfoDialog?.let { (title, body) ->
                                AlertDialog(
                                    onDismissRequest = { realmInfoDialog = null },
                                    title = { Text(title, fontWeight = FontWeight.ExtraBold) },
                                    text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
                                    confirmButton = {
                                        Button(onClick = { realmInfoDialog = null }) {
                                            Text("Got it")
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        val playerRivalSkin = remember(rivalSkinState.equippedPlayerRivalId) {
            com.example.game.RivalSkinCatalog.getPlayerRival(rivalSkinState.equippedPlayerRivalId)
        }
        val opponentRivalSkin = remember(rivalSkinState.equippedOpponentRivalId) {
            com.example.game.RivalSkinCatalog.getOpponentRival(rivalSkinState.equippedOpponentRivalId)
        }
        val playerArmorStage = remember(state.playerLossesThisMatch) {
            com.example.audio.armorBreakStageForLosses(state.playerLossesThisMatch)
        }
        val opponentArmorStage = remember(state.capturesThisMatch) {
            com.example.audio.armorBreakStageForLosses(state.capturesThisMatch)
        }
        val rivalHudBar: @Composable () -> Unit = {
            if (yandereModeActive) {
                com.example.ui.components.GameRivalPortraitHud(
                    playerSkin = playerRivalSkin,
                    opponentSkin = opponentRivalSkin,
                    playerCustomPath = rivalSkinState.customPortraitPaths[playerRivalSkin.id],
                    opponentCustomPath = rivalSkinState.customPortraitPaths[opponentRivalSkin.id],
                    speakingSide = activeTalkingCue?.speaker ?: activeCutIn?.speaker,
                    onPokePlayer = { onPokeRival(com.example.audio.RivalSpeaker.PLAYER) },
                    onPokeOpponent = { onPokeRival(com.example.audio.RivalSpeaker.OPPONENT) },
                    playerArmorBreakStage = playerArmorStage,
                    opponentArmorBreakStage = opponentArmorStage,
                )
            }
        }

        val boardZoomScale = remember { Animatable(1f) }
        LaunchedEffect(activeBossWaveTransition?.id) {
            val event = activeBossWaveTransition ?: return@LaunchedEffect
            val startScale = if (event.toBoardSize > event.fromBoardSize && event.toBoardSize > 0) {
                (event.fromBoardSize.toFloat() / event.toBoardSize.toFloat()).coerceIn(0.68f, 0.90f)
            } else {
                1.22f
            }
            boardZoomScale.snapTo(startScale)
            boardZoomScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
            )
        }

        val boardWidget: @Composable (Modifier) -> Unit = { boardModifier ->
            Box(modifier = boardModifier, contentAlignment = Alignment.Center) {
                CheckersBoardView(
                    board = state.board,
                    selectedPieceId = state.selectedPieceId,
                    legalMoves = state.legalMoves,
                    lastMoveFrom = state.lastMoveFrom,
                    lastMoveTo = state.lastMoveTo,
                    activeEffects = state.activeEffects,
                    shakeCounter = state.shakeCounter,
                    boardSkin = boardSkin,
                    pieceSkin = pieceSkin,
                    combo = state.captureCombo,
                    comboSkin = comboSkin,
                    comboPulseKey = state.comboPulseCounter,
                    lastComboBonusScore = state.lastComboBonusScore,
                    lastComboBonusCoins = state.lastComboBonusCoins,
                    darkCombo = if (isLocalPvp) state.darkCaptureCombo else 0,
                    darkComboSkin = darkComboSkin,
                    darkComboPulseKey = if (isLocalPvp) state.darkComboPulseCounter else 0,
                    darkLastComboBonusScore = if (isLocalPvp) state.darkLastComboBonusScore else 0,
                    darkLastComboBonusCoins = if (isLocalPvp) state.darkLastComboBonusCoins else 0,
                    activeComboOwner = if (isLocalPvp) state.activeComboOwner else null,
                    isLocalPvp = isLocalPvp,
                    talkingCue = activeTalkingCue,
                    boardSize = state.boardSize,
                    specialTiles = if (state.mode == GameMode.ROGUELIKE) state.specialTiles else emptyList(),
                    pendingJudgmentCoords = if (state.mode == GameMode.ROGUELIKE) state.bossGimmickState.pendingJudgmentCoords else emptyList(),
                    onSquareTap = onSquareTap,
                    onPieceDragStart = onPieceDragStart,
                    onPieceDrop = onPieceDrop,
                    onDragActiveChange = { isDraggingPiece = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = boardZoomScale.value
                            scaleY = boardZoomScale.value
                        },
                )
                com.example.ui.components.RivalBattleCutInOverlay(
                    cutIn = activeCutIn,
                    playerSkin = playerRivalSkin,
                    opponentSkin = opponentRivalSkin,
                    playerCustomPath = rivalSkinState.customPortraitPaths[playerRivalSkin.id],
                    opponentCustomPath = rivalSkinState.customPortraitPaths[opponentRivalSkin.id],
                    onDismiss = onDismissCutIn,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 8.dp),
                )
            }
        }

        if (isWideTwoPane) {
            // Canonical side-by-side layout for unfolded Fold phones, tablets & Google Play Games on PC
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .widthIn(max = 1280.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    boardWidget(
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f, matchHeightConstraintsFirst = true),
                    )
                }

                Column(
                    modifier = Modifier
                        .widthIn(min = 280.dp, max = 360.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState(), enabled = !isDraggingPiece),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    topControlsBar()
                    rivalHudBar()
                    opponentBar()
                    notificationSlot()
                    playerBar()
                    modifiersStrip()
                }
            }
        } else {
            // Vertical layout for portrait phones, folded Fold cover screens & Flip phones
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState(), enabled = !isDraggingPiece)
                    .padding(horizontal = if (isCompactHeight) 10.dp else 14.dp, vertical = if (isCompactHeight) 4.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 10.dp),
            ) {
                topControlsBar()
                rivalHudBar()
                opponentBar()
                boardWidget(Modifier.fillMaxWidth().aspectRatio(1f))
                notificationSlot()
                playerBar()
                modifiersStrip()
                Spacer(Modifier.height(if (isCompactHeight) 4.dp else 8.dp))
            }
        }

        // Full-width anime battle transition overlay for Roguelike captures & defended clashes
        com.example.ui.components.AnimeBattleTransitionOverlay(
            event = activeBattleTransition,
            yandereModeActive = yandereModeActive,
            playerSkin = playerRivalSkin,
            opponentSkin = opponentRivalSkin,
            playerCustomPath = rivalSkinState.customPortraitPaths[playerRivalSkin.id],
            opponentCustomPath = rivalSkinState.customPortraitPaths[opponentRivalSkin.id],
            onDismiss = onDismissBattleTransition,
            playerArmorBreakStage = playerArmorStage,
            opponentArmorBreakStage = opponentArmorStage,
            modifier = Modifier.fillMaxSize(),
        )

        // Animated "Climb the Tower" transition between Roguelike floors
        com.example.ui.components.TowerClimbOverlay(
            event = activeTowerClimb,
            yandereModeActive = yandereModeActive,
            onDismiss = onDismissTowerClimb,
            modifier = Modifier.fillMaxSize(),
        )

        // Animated Boss Wave 2 phase transition & arena expansion banner
        BossWave2BannerOverlay(
            event = activeBossWaveTransition,
            yandereModeActive = yandereModeActive,
            onDismiss = onDismissBossWaveTransition,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun BossWave2BannerOverlay(
    event: BossWaveTransitionEvent?,
    yandereModeActive: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(event?.id) {
        val current = event ?: return@LaunchedEffect
        delay(current.durationMs)
        onDismiss()
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(260)),
        modifier = modifier,
    ) {
        val current = event ?: return@AnimatedVisibility
        val cardBg = if (yandereModeActive) VelvetPlumVoid.copy(alpha = 0.94f) else ObsidianNight.copy(alpha = 0.94f)
        val borderColor = if (yandereModeActive) SakuraRose else BrassGoldBright
        val titleColor = if (yandereModeActive) SakuraBlush else BrassGoldBright
        val accentChip = if (yandereModeActive) SakuraRose else BurnishedCrimson

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(onClick = onDismiss)
                .testTag("boss_wave2_banner"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(2.dp, borderColor),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentChip.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = "FLOOR ${current.floor} • MILESTONE BOSS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = "PHASE II — ARENA EXPANDS",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${current.fromBoardSize}×${current.fromBoardSize} → ${current.toBoardSize}×${current.toBoardSize}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (yandereModeActive) SakuraRose else BrassGold,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldRelic.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = "+${current.reinforcementsAdded} reinforcements",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldRelic,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        if (!current.extraAffixName.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BloodRose.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, BloodRose.copy(alpha = 0.60f)),
                            ) {
                                Text(
                                    text = "+1 Boss Affix: ${current.extraAffixName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BloodRose,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Tap to engage",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SideStatusBar(
    name: String,
    pieceColor: Color,
    rimColor: Color,
    pieceCount: Int,
    kingCount: Int,
    isTurn: Boolean,
    isThinking: Boolean,
    subtitle: String?,
    revivesRemaining: Int = 0,
    activeCombo: Int = 0,
    comboLabel: String? = null,
    comboAccentColor: Color = BrassGoldBright,
    comboPrimaryColor: Color = BrassGold,
    isCompactHeight: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isTurn) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isTurn) 1.5.dp else 1.dp,
            color = if (isTurn) BrassGold.copy(alpha = 0.82f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isCompactHeight) 56.dp else 66.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(pieceColor)
                        .padding(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(rimColor.copy(alpha = 0.25f)),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isThinking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = BrassGoldBright,
                            )
                        } else if (isTurn) {
                            Text(
                                text = "TURN",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright,
                                maxLines = 1,
                            )
                        }
                        if (activeCombo > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = comboPrimaryColor.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, comboAccentColor.copy(alpha = 0.78f)),
                                modifier = Modifier.testTag("game_combo_crest"),
                            ) {
                                Text(
                                    text = comboLabel ?: "${activeCombo}×",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = comboAccentColor,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "$pieceCount LEFT",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                val secondaryText = when {
                    kingCount > 0 -> "$kingCount REGENT${if (kingCount > 1) "S" else ""}"
                    revivesRemaining > 0 -> "$revivesRemaining REVIVE"
                    else -> ""
                }
                val secondaryColor = when {
                    kingCount > 0 -> BrassGoldBright
                    revivesRemaining > 0 -> EmeraldRelic
                    else -> Color.Transparent
                }
                Text(
                    text = secondaryText.ifEmpty { " " },
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameSettingsSheet(
    musicEnabled: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    graphicsQuality: GraphicsQuality,
    yandereModeActive: Boolean,
    battleTransitionsEnabled: Boolean,
    cutInMode: com.example.game.CutInDisplayMode,
    uiFlirtEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit,
    onToggleBattleTransitions: (Boolean) -> Unit,
    onToggleYandereMode: (Boolean) -> Unit,
    onSelectCutInMode: (com.example.game.CutInDisplayMode) -> Unit,
    onToggleUiFlirt: (Boolean) -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        scrimColor = Color.Black.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = BrassGoldBright)
                Text(
                    text = "Game Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GameSettingToggleRow(
                        icon = if (musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                        title = "Background Music",
                        checked = musicEnabled,
                        onToggle = onToggleMusic,
                        testTag = "game_music_button",
                    )
                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                    GameSettingToggleRow(
                        icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        title = "Sound Effects & Voices",
                        checked = soundEnabled,
                        onToggle = onToggleSound,
                        testTag = "game_sound_button",
                    )
                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                    GameSettingToggleRow(
                        icon = Icons.Filled.Vibration,
                        title = "Haptic Feedback",
                        checked = hapticsEnabled,
                        onToggle = onToggleHaptics,
                        testTag = "game_haptics_button",
                    )
                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                    GameSettingToggleRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = "Anime Battle Transitions",
                        checked = battleTransitionsEnabled,
                        onToggle = { onToggleBattleTransitions(!battleTransitionsEnabled) },
                        testTag = "game_battle_transitions_toggle",
                    )
                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                    GameSettingToggleRow(
                        icon = Icons.Filled.Favorite,
                        title = "Yandere Fantasy Mode",
                        checked = yandereModeActive,
                        onToggle = { onToggleYandereMode(!yandereModeActive) },
                        testTag = "game_yandere_toggle",
                    )
                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                    GameSettingToggleRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = "UI Flirt Reactions",
                        checked = uiFlirtEnabled,
                        onToggle = { onToggleUiFlirt(!uiFlirtEnabled) },
                        testTag = "game_ui_flirt_toggle",
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Battle Cut-Ins",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.example.game.CutInDisplayMode.entries.forEach { mode ->
                            androidx.compose.material3.FilterChip(
                                selected = cutInMode == mode,
                                onClick = { onSelectCutInMode(mode) },
                                label = { Text(mode.label, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("game_cutin_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = BrassGoldBright, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Graphics Quality",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = graphicsQuality.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (graphicsQuality == GraphicsQuality.ULTRA) BrassGoldBright else EmeraldRelic,
                        )
                    }
                    Slider(
                        value = graphicsQuality.level.toFloat(),
                        onValueChange = { raw ->
                            val next = GraphicsQuality.fromLevel(raw.roundToInt().coerceIn(0, 3))
                            if (next != graphicsQuality) onSetGraphicsQuality(next)
                        },
                        valueRange = 0f..3f,
                        steps = 2,
                        colors = SliderDefaults.colors(
                            thumbColor = BrassGoldBright,
                            activeTrackColor = BrassGold,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainer,
                            activeTickColor = ObsidianNight,
                            inactiveTickColor = ObsidianOutline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("game_settings_graphics_slider"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        GraphicsQuality.entries.forEach { tier ->
                            val selected = tier == graphicsQuality
                            Box(
                                modifier = Modifier
                                    .size(width = 64.dp, height = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSetGraphicsQuality(tier) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tier.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selected) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onRestart,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BloodRose.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("game_restart_button"),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = BloodRose, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Restart Match", color = BloodRose, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GameSettingToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { onToggle() },
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianNight,
                checkedTrackColor = BrassGoldBright,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )
    }
}

@Composable
private fun NpcSurrenderDialog(
    outcome: GameOutcomeInfo,
    onContinue: () -> Unit,
) {
    val reasonTitle = outcome.aiConcededTitle ?: "Opponent Surrendered"
    val explanation = outcome.aiConcededDetail
        ?: outcome.aiConcededReason
        ?: "The NPC saw no path forward and conceded the match."

    AlertDialog(
        onDismissRequest = onContinue,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrassGold.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.65f)),
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "Opponent surrendered",
                            tint = BrassGoldBright,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Text(
                    text = "Opponent Surrendered",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrassGoldBright,
                    textAlign = TextAlign.Center,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("npc_surrender_popup"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldRelic.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = reasonTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldRelic,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("npc_surrender_explanation"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldRelic,
                    contentColor = ObsidianNight,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("surrender_popup_continue_button"),
            ) {
                Text(
                    text = "Continue",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    )
}

@Composable
private fun OutcomeDialog(
    outcome: GameOutcomeInfo,
    onProceedDraft: () -> Unit,
    onRematch: () -> Unit,
    onHome: () -> Unit,
) {
    val playerWon = outcome.winner == Player.RED
    val isDraw = outcome.winner == null
    val isBossCleared = playerWon && outcome.mode == GameMode.ROGUELIKE && CheckersEngine.isBossFloor(outcome.floor)
    val headline = when {
        outcome.mode == GameMode.LOCAL_PVP && outcome.winner != null -> "${outcome.winner.name} Prevails"
        isDraw -> "Stalemate"
        outcome.isMilestoneWave2Victory -> "Milestone Boss Defeated"
        isBossCleared -> "Boss Defeated"
        playerWon && outcome.mode == GameMode.ROGUELIKE -> "Crypt ${outcome.floor} Cleared"
        playerWon -> "Victory"
        else -> "Fallen"
    }
    val accent = when {
        playerWon -> EmeraldRelic
        isDraw -> BrassGoldBright
        else -> BloodRose
    }

    AlertDialog(
        onDismissRequest = {},
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playerWon) Icons.Filled.EmojiEvents else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accent,
                    textAlign = TextAlign.Center,
                )
                if (outcome.aiConcededReason != null) {
                    Text(
                        text = outcome.aiConcededReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = BrassGoldBright,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("outcome_conceded_reason"),
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    RewardStat("SCORE", outcome.runScore.toString(), BrassGoldBright)
                    RewardStat("SLAIN", outcome.captures.toString(), MaterialTheme.colorScheme.onSurface)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BrassGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = BrassGoldBright, modifier = Modifier.size(18.dp))
                        Text(
                            text = "+${outcome.coinsEarned} Sovereigns",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrassGoldBright,
                        )
                    }
                }
                val hasBonusBreakdown = outcome.comboBonusScore > 0 ||
                    outcome.comboBonusCoins > 0 ||
                    outcome.streakBonusScore > 0 ||
                    outcome.streakBonusCoins > 0 ||
                    outcome.curseStacks > 0 ||
                    outcome.boardBonusPct > 0 ||
                    outcome.ascensionBonusPct > 0 ||
                    outcome.isMilestoneWave2Victory
                if (hasBonusBreakdown) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("outcome_bonus_breakdown"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (outcome.isMilestoneWave2Victory) {
                                BreakdownRow(
                                    label = "Wave 2 Milestone",
                                    value = "2× Boss Sovereigns",
                                    accent = BrassGoldBright,
                                )
                            }
                            if (outcome.comboBonusScore > 0 || outcome.comboBonusCoins > 0) {
                                BreakdownRow(
                                    label = "Combo Bonus",
                                    value = "+${outcome.comboBonusScore} pts  •  +${outcome.comboBonusCoins}¢",
                                    accent = EmeraldRelic,
                                )
                            }
                            if (outcome.streakBonusScore > 0 || outcome.streakBonusCoins > 0) {
                                BreakdownRow(
                                    label = "Win Streak (×${outcome.winStreak})",
                                    value = "+${outcome.streakBonusScore} pts  •  +${outcome.streakBonusCoins}¢",
                                    accent = BrassGoldBright,
                                )
                            }
                            if (outcome.ascensionBonusPct > 0) {
                                BreakdownRow(
                                    label = if (outcome.ascensionLabel.isNotBlank()) outcome.ascensionLabel else "Ascension",
                                    value = "+${outcome.ascensionBonusPct}% Score & Coins",
                                    accent = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            if (outcome.boardBonusPct > 0) {
                                BreakdownRow(
                                    label = "Grand Board (${outcome.boardSize}×${outcome.boardSize})",
                                    value = "+${outcome.boardBonusPct}% Score & Coins",
                                    accent = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (outcome.curseStacks > 0) {
                                BreakdownRow(
                                    label = "${outcome.curseStacks} Curse${if (outcome.curseStacks == 1) "" else "s"}",
                                    value = "×${"%.2f".format(outcome.totalMultiplier)} Total Mult",
                                    accent = BloodRose,
                                )
                            }
                        }
                    }
                }
                if (playerWon && outcome.mode == GameMode.ROGUELIKE && !outcome.hasNextDraft && outcome.nextDraftFloor > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("next_altar_hint"),
                    ) {
                        Text(
                            text = "Next Altar: Floor ${outcome.nextDraftFloor}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BrassGoldBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (playerWon && outcome.mode == GameMode.ROGUELIKE) {
                val buttonLabel = when {
                    !outcome.hasNextDraft -> "Next Floor"
                    outcome.isBossDraftBoosted -> "Boss Altar"
                    else -> "Bind Modifier"
                }
                Button(
                    onClick = onProceedDraft,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianNight),
                    modifier = Modifier.testTag("draft_upgrade_button"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(buttonLabel, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onRematch,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianNight),
                    modifier = Modifier.testTag("rematch_button"),
                ) {
                    Text(if (outcome.isFinalRunLoss) "New Descent" else "Rematch", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onHome,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("outcome_home_button"),
            ) {
                Text("Play")
            }
        },
    )
}

@Composable
private fun RewardStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}
