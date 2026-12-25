package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.achievements.AchievementCatalog
import com.example.achievements.AchievementStore
import com.example.audio.BackgroundMusicManager
import com.example.audio.RivalVoiceManager
import com.example.audio.SoundEffectsManager
import com.example.data.ComboSkinStore
import com.example.data.LocalGameRepository
import com.example.data.MusicTrackStore
import com.example.data.SavedGameStore
import com.example.data.UserProfile
import com.example.legal.EulaPreferences
import com.example.ui.AppScreen
import com.example.ui.HapticCue
import com.example.ui.RogueCheckersViewModel
import com.example.ui.UiState
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.EulaScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GrimoireScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.SkinsScreen
import com.example.ui.screens.UpgradeDraftScreen
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RogueCheckersTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            RogueCheckersTheme {
                AppContent()
            }
        }
    }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    var eulaAccepted by remember(context) { mutableStateOf(EulaPreferences.isEulaAccepted(context)) }

    if (!eulaAccepted) {
        EulaScreen(
            isGateMode = true,
            onAccept = {
                EulaPreferences.acceptEula(context)
                eulaAccepted = true
            },
            onDecline = {
                context.findActivity()?.finishAffinity()
            },
        )
        return
    }

    OfflineGameShell(
        currentUserId = LocalGameRepository.DEFAULT_USER_ID,
        initialDisplayName = "Tactician",
    )
}

@Composable
private fun OfflineGameShell(
    currentUserId: String,
    initialDisplayName: String,
) {
    val vm: RogueCheckersViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                RogueCheckersViewModel(
                    repository = LocalGameRepository(app, currentUserId),
                    savedGameStore = SavedGameStore(app, currentUserId),
                    achievementStore = AchievementStore(app, currentUserId),
                    comboSkinStore = ComboSkinStore(app, currentUserId),
                    musicTrackStore = MusicTrackStore(app, currentUserId),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                )
            }
        },
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val soundManager = remember(context) { SoundEffectsManager(context) }
    val rivalVoiceManager = remember(context) { RivalVoiceManager(context) }
    val audioPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("rogue_checkers_audio_prefs", Context.MODE_PRIVATE)
    }
    val initialMusicEnabled = remember(audioPrefs) { audioPrefs.getBoolean("music_enabled", true) }
    val musicManager = remember(initialMusicEnabled) {
        BackgroundMusicManager().apply { setEnabled(initialMusicEnabled) }
    }
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(initialMusicEnabled) {
        vm.setMusicEnabled(initialMusicEnabled)
    }

    DisposableEffect(soundManager) {
        onDispose { soundManager.release() }
    }

    DisposableEffect(rivalVoiceManager) {
        onDispose { rivalVoiceManager.release() }
    }

    DisposableEffect(musicManager, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> musicManager.onHostResume()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> musicManager.onHostPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            musicManager.release()
        }
    }

    val screen by vm.currentScreen.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val selectedAiDifficulty by vm.selectedAiDifficulty.collectAsStateWithLifecycle()
    val leaderboardMode by vm.leaderboardMode.collectAsStateWithLifecycle()
    val gameState by vm.game.collectAsStateWithLifecycle()
    val savedGames by vm.savedGames.collectAsStateWithLifecycle()
    val achievementProgress by vm.achievementProgress.collectAsStateWithLifecycle()
    val comboSkinState by vm.comboSkinState.collectAsStateWithLifecycle()
    val musicTrackState by vm.musicTrackState.collectAsStateWithLifecycle()
    var previewingMusicId by remember { mutableStateOf<String?>(null) }
    val hapticsEnabled by vm.hapticsEnabled.collectAsStateWithLifecycle()
    val soundEnabled by vm.soundEnabled.collectAsStateWithLifecycle()
    val musicEnabled by vm.musicEnabled.collectAsStateWithLifecycle()
    val activeSpeechBubble by vm.activeSpeechBubble.collectAsStateWithLifecycle()
    val isDeletingAccount by vm.isDeletingAccount.collectAsStateWithLifecycle()

    LaunchedEffect(soundEnabled) {
        rivalVoiceManager.setEnabled(soundEnabled)
    }

    LaunchedEffect(vm, rivalVoiceManager) {
        vm.rivalVoiceCue.collect { cue ->
            rivalVoiceManager.speak(cue)
        }
    }

    LaunchedEffect(musicTrackState.equippedId, previewingMusicId) {
        val activeId = previewingMusicId ?: musicTrackState.equippedId
        musicManager.setTrack(activeId)
    }

    LaunchedEffect(screen) {
        if (screen != AppScreen.SKINS && previewingMusicId != null) {
            previewingMusicId = null
        }
    }

    val onToggleMusic: () -> Unit = {
        val next = !musicEnabled
        vm.setMusicEnabled(next)
        musicManager.setEnabled(next)
        audioPrefs.edit().putBoolean("music_enabled", next).apply()
    }

    val profile = (profileState as? UiState.Success)?.data
        ?: UserProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = initialDisplayName.take(24),
        )
    val boardSkin = vm.activeBoardSkin(profile)
    val pieceSkin = vm.activePieceSkin(profile)
    val comboSkin = remember(comboSkinState.equippedId) { vm.activeComboSkin() }

    LaunchedEffect(boardSkin.id, pieceSkin.id) {
        soundManager.setTheme(boardSkin.id, pieceSkin.id)
    }

    LaunchedEffect(vm) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(vm, hapticsEnabled, soundEnabled) {
        vm.hapticCue.collect { cue ->
            if (soundEnabled) {
                soundManager.play(cue)
            }
            if (hapticsEnabled) {
                when (cue) {
                    HapticCue.SELECT, HapticCue.MOVE ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    HapticCue.CAPTURE, HapticCue.SHIELD_BREAK, HapticCue.CROWN, HapticCue.WIN, HapticCue.LOSE ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }

    if (screen == AppScreen.GAME) {
        Box(modifier = Modifier.fillMaxSize()) {
            GameScreen(
                state = gameState,
                boardSkin = boardSkin,
                pieceSkin = pieceSkin,
                comboSkin = comboSkin,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                musicEnabled = musicEnabled,
                onBack = { vm.navigateBack() },
                onSquareTap = vm::onSquareTapped,
                onPieceDragStart = vm::onPieceDragStart,
                onPieceDrop = vm::onPieceDrop,
                onUndo = vm::undoLastMove,
                onRestart = vm::restartCurrentMatch,
                onToggleHaptics = vm::toggleHaptics,
                onToggleSound = vm::toggleSound,
                onToggleMusic = onToggleMusic,
                onProceedUpgradeDraft = vm::proceedToUpgradeDraft,
                onReturnHome = { vm.navigateTo(AppScreen.HOME) },
                activeSpeechBubble = activeSpeechBubble,
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            )
        }
        return
    }

    if (screen == AppScreen.UPGRADE_DRAFT) {
        UpgradeDraftScreen(
            state = gameState,
            playerCoins = profile.coins,
            onSelectUpgrade = vm::selectUpgradeAndAdvanceFloor,
            onReroll = vm::rerollUpgradeDraft,
            onPaidReroll = vm::paidRerollUpgradeDraft,
            onBackHome = { vm.navigateTo(AppScreen.HOME) },
        )
        return
    }

    if (screen == AppScreen.ACHIEVEMENTS) {
        Box(modifier = Modifier.fillMaxSize()) {
            AchievementsScreen(
                progress = achievementProgress,
                onBack = { vm.navigateBack() },
                onOpenReliquary = { vm.navigateTo(AppScreen.SKINS) },
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            )
        }
        return
    }

    if (screen == AppScreen.GRIMOIRE) {
        GrimoireScreen(onBack = { vm.navigateBack() })
        return
    }

    if (screen == AppScreen.EULA) {
        EulaScreen(
            isGateMode = false,
            acceptedAtMillis = EulaPreferences.acceptedTimestampMillis(context),
            onBack = { vm.navigateBack() },
        )
        return
    }

    if (screen == AppScreen.SKINS || screen == AppScreen.LEADERBOARD) {
        BackHandler { vm.navigateBack() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        val navItems = listOf(
            Triple(AppScreen.HOME, "Sanctum", Icons.Filled.SportsEsports to Icons.Outlined.SportsEsports),
            Triple(AppScreen.SKINS, "Reliquary", Icons.Filled.Palette to Icons.Outlined.Palette),
            Triple(AppScreen.LEADERBOARD, "Chronicle", Icons.Filled.EmojiEvents to Icons.Outlined.EmojiEvents),
        )

        Scaffold(
            containerColor = ObsidianNight,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp,
                    ) {
                        navItems.forEach { (dest, label, icons) ->
                            val selected = screen == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianNight,
                                    selectedTextColor = BrassGoldBright,
                                    indicatorColor = BrassGold,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_${label.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        header = { },
                    ) {
                        navItems.forEach { (dest, label, icons) ->
                            val selected = screen == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianNight,
                                    selectedTextColor = BrassGoldBright,
                                    indicatorColor = BrassGold,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (screen) {
                        AppScreen.HOME -> HomeScreen(
                            profile = profile,
                            selectedAiDifficulty = selectedAiDifficulty,
                            savedGames = savedGames,
                            unlockedAchievementsCount = achievementProgress.unlockedIds.size,
                            totalAchievementsCount = AchievementCatalog.all.size,
                            onSelectAiDifficulty = vm::selectAiDifficulty,
                            onStartGame = vm::startNewGame,
                            onResumeGame = vm::resumeGame,
                            onDiscardSavedGame = vm::discardSavedGame,
                            onOpenSkins = { vm.navigateTo(AppScreen.SKINS) },
                            onOpenLeaderboard = { vm.navigateTo(AppScreen.LEADERBOARD) },
                            onOpenAchievements = { vm.navigateTo(AppScreen.ACHIEVEMENTS) },
                            onOpenGrimoire = { vm.navigateTo(AppScreen.GRIMOIRE) },
                            onOpenEula = { vm.navigateTo(AppScreen.EULA) },
                            onEditName = vm::updateDisplayName,
                            onResetProgress = {
                                vm.deleteAccountAndData {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Local progress reset.")
                                    }
                                }
                            },
                            isResettingProgress = isDeletingAccount,
                            musicEnabled = musicEnabled,
                            onToggleMusic = onToggleMusic,
                        )
                        AppScreen.SKINS -> SkinsScreen(
                            profile = profile,
                            comboSkinState = comboSkinState,
                            musicTrackState = musicTrackState,
                            unlockedAchievementIds = achievementProgress.unlockedIds,
                            previewingMusicId = previewingMusicId,
                            onSelectBoardSkin = vm::purchaseOrEquipBoardSkin,
                            onSelectPieceSkin = vm::purchaseOrEquipPieceSkin,
                            onSelectComboSkin = vm::purchaseOrEquipComboSkin,
                            onSelectMusicTrack = vm::purchaseOrEquipMusicTrack,
                            onPreviewSound = { bId, pId ->
                                if (soundEnabled) soundManager.previewCombo(bId, pId)
                            },
                            onPreviewRivalVoices = vm::previewRivalVoices,
                            availableRivalVoices = { rivalVoiceManager.getInstalledVoiceOptions() },
                            selectedPlayerVoiceName = { rivalVoiceManager.selectedPlayerVoiceName() },
                            selectedOpponentVoiceName = { rivalVoiceManager.selectedOpponentVoiceName() },
                            onSelectPlayerVoice = { rivalVoiceManager.setPlayerVoice(it) },
                            onSelectOpponentVoice = { rivalVoiceManager.setOpponentVoice(it) },
                            onOpenTtsSettings = { RivalVoiceManager.openAndroidTtsSettings(context) },
                            onPreviewMusic = { trackId ->
                                previewingMusicId = trackId
                                if (trackId != null && !musicEnabled) {
                                    vm.setMusicEnabled(true)
                                    musicManager.setEnabled(true)
                                    audioPrefs.edit().putBoolean("music_enabled", true).apply()
                                }
                            },
                            onOpenAchievements = { vm.navigateTo(AppScreen.ACHIEVEMENTS) },
                        )
                        AppScreen.LEADERBOARD -> {
                            val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
                            val matchesState by vm.matchesState.collectAsStateWithLifecycle()
                            LeaderboardScreen(
                                currentUserId = currentUserId,
                                selectedMode = leaderboardMode,
                                leaderboardState = leaderboardState,
                                matchesState = matchesState,
                                onSelectMode = vm::selectLeaderboardMode,
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
