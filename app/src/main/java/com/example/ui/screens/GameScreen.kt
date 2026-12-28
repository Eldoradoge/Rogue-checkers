package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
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
import com.example.game.CheckersEngine
import com.example.game.ComboSkin
import com.example.game.ComboSkinCatalog
import com.example.game.GameMode
import com.example.game.GameOutcomeInfo
import com.example.game.PieceSkin
import com.example.game.Player
import com.example.game.RogueModifierCatalog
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
        OutcomeDialog(
            outcome = outcome,
            onProceedDraft = onProceedUpgradeDraft,
            onRematch = onRestart,
            onHome = onReturnHome,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .gothicCryptBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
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
                        Text(
                            text = if (state.mode == GameMode.ROGUELIKE) "CRYPT ${state.floor}" else state.mode.label.uppercase(),
                            style = if (isCompactHeight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                            color = BrassGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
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
                    onSquareTap = onSquareTap,
                    onPieceDragStart = onPieceDragStart,
                    onPieceDrop = onPieceDrop,
                    onDragActiveChange = { isDraggingPiece = it },
                    modifier = Modifier.fillMaxSize(),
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
            .clickable(onClick = onToggle)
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
            onCheckedChange = { onToggle() },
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
                    outcome.ascensionBonusPct > 0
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
            }
        },
        confirmButton = {
            if (playerWon && outcome.mode == GameMode.ROGUELIKE) {
                Button(
                    onClick = onProceedDraft,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianNight),
                    modifier = Modifier.testTag("draft_upgrade_button"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bind Modifier", fontWeight = FontWeight.Bold)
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
