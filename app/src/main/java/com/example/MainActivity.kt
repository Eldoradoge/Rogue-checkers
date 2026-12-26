package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.data.AccountAvatarStore
import com.example.data.ComboSkinStore
import com.example.data.LocalGameRepository
import com.example.data.MusicTrackStore
import com.example.data.ProgressBackupManager
import com.example.data.SavedGameStore
import com.example.data.UserProfile
import com.example.legal.EulaPreferences
import com.example.ui.AppScreen
import com.example.ui.GraphicsQuality
import com.example.ui.HapticCue
import com.example.ui.LocalGraphicsQuality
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
    val avatarStore = remember(context) { AccountAvatarStore(context) }
    val avatarBitmap by avatarStore.avatarBitmap.collectAsStateWithLifecycle()
    val initialMusicEnabled = remember(audioPrefs) { audioPrefs.getBoolean("music_enabled", true) }
    val initialSoundEnabled = remember(audioPrefs) { audioPrefs.getBoolean("sound_enabled", true) }
    val initialHapticsEnabled = remember(audioPrefs) { audioPrefs.getBoolean("haptics_enabled", true) }
    var graphicsQuality by remember(audioPrefs) {
        mutableStateOf(GraphicsQuality.fromPref(audioPrefs.getString(GraphicsQuality.PREF_KEY, null)))
    }
    val musicManager = remember(initialMusicEnabled) {
        BackgroundMusicManager().apply { setEnabled(initialMusicEnabled) }
    }
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isBusyWithBackup by remember { mutableStateOf(false) }

    LaunchedEffect(initialMusicEnabled, initialSoundEnabled, initialHapticsEnabled) {
        vm.setMusicEnabled(initialMusicEnabled)
        vm.setSoundEnabled(initialSoundEnabled)
        vm.setHapticsEnabled(initialHapticsEnabled)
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
    val activeTalkingCue by vm.activeTalkingCue.collectAsStateWithLifecycle()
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

    val onToggleSound: () -> Unit = {
        val next = !soundEnabled
        vm.toggleSound()
        audioPrefs.edit().putBoolean("sound_enabled", next).apply()
    }

    val onToggleHaptics: () -> Unit = {
        val next = !hapticsEnabled
        vm.toggleHaptics()
        audioPrefs.edit().putBoolean("haptics_enabled", next).apply()
    }

    val onSetGraphicsQuality: (GraphicsQuality) -> Unit = { next ->
        graphicsQuality = next
        audioPrefs.edit().putString(GraphicsQuality.PREF_KEY, next.name).apply()
    }

    var isUpdatingAvatar by remember { mutableStateOf(false) }
    var avatarStatusMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val handlePickedAvatarUri: (android.net.Uri?) -> Unit = { uri ->
        if (uri != null) {
            isUpdatingAvatar = true
            avatarStatusMessage = null
            scope.launch {
                avatarStore.saveFromUri(uri)
                    .onSuccess {
                        val msg = "Account picture updated!"
                        avatarStatusMessage = msg to false
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        snackbarHostState.showSnackbar(msg)
                    }
                    .onFailure { err ->
                        val msg = err.message ?: "Could not load selected picture."
                        avatarStatusMessage = msg to true
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        snackbarHostState.showSnackbar(msg)
                    }
                isUpdatingAvatar = false
            }
        }
    }

    val pickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handlePickedAvatarUri,
    )

    val fallbackPickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = handlePickedAvatarUri,
    )

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            isBusyWithBackup = true
            scope.launch {
                ProgressBackupManager.exportToUri(context, uri, avatarStore)
                    .onSuccess { snackbarHostState.showSnackbar("Save backup exported.") }
                    .onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Could not export backup.")
                    }
                isBusyWithBackup = false
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            isBusyWithBackup = true
            scope.launch {
                ProgressBackupManager.importFromUri(context, uri, avatarStore)
                    .onSuccess {
                        vm.reloadAllLocalStores()
                        avatarStore.reloadFromDisk()
                        rivalVoiceManager.reloadFromPrefs()
                        val m = audioPrefs.getBoolean("music_enabled", true)
                        val s = audioPrefs.getBoolean("sound_enabled", true)
                        val h = audioPrefs.getBoolean("haptics_enabled", true)
                        graphicsQuality = GraphicsQuality.fromPref(audioPrefs.getString(GraphicsQuality.PREF_KEY, null))
                        vm.setMusicEnabled(m)
                        musicManager.setEnabled(m)
                        vm.setSoundEnabled(s)
                        vm.setHapticsEnabled(h)
                        snackbarHostState.showSnackbar("Progress restored from backup!")
                    }
                    .onFailure { err ->
                        snackbarHostState.showSnackbar(err.message ?: "Could not restore backup.")
                    }
                isBusyWithBackup = false
            }
        }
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

    CompositionLocalProvider(LocalGraphicsQuality provides graphicsQuality) {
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
                onToggleHaptics = onToggleHaptics,
                onToggleSound = onToggleSound,
                onToggleMusic = onToggleMusic,
                onProceedUpgradeDraft = vm::proceedToUpgradeDraft,
                onReturnHome = { vm.navigateTo(AppScreen.HOME) },
                activeTalkingCue = activeTalkingCue,
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            )
        }
        return@CompositionLocalProvider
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
        return@CompositionLocalProvider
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
        return@CompositionLocalProvider
    }

    if (screen == AppScreen.GRIMOIRE) {
        GrimoireScreen(onBack = { vm.navigateBack() })
        return@CompositionLocalProvider
    }

    if (screen == AppScreen.EULA) {
        EulaScreen(
            isGateMode = false,
            acceptedAtMillis = EulaPreferences.acceptedTimestampMillis(context),
            onBack = { vm.navigateBack() },
        )
        return@CompositionLocalProvider
    }

    if (screen == AppScreen.SKINS || screen == AppScreen.LEADERBOARD) {
        BackHandler { vm.navigateBack() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)

        val navItems = listOf(
            Triple(AppScreen.HOME, "Play", Icons.Filled.SportsEsports to Icons.Outlined.SportsEsports),
            Triple(AppScreen.SKINS, "Unlocks", Icons.Filled.Palette to Icons.Outlined.Palette),
            Triple(AppScreen.LEADERBOARD, "Records", Icons.Filled.EmojiEvents to Icons.Outlined.EmojiEvents),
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
                            avatarBitmap = avatarBitmap,
                            isUpdatingAvatar = isUpdatingAvatar,
                            avatarStatusMessage = avatarStatusMessage,
                            selectedAiDifficulty = selectedAiDifficulty,
                            savedGames = savedGames,
                            unlockedAchievementsCount = achievementProgress.unlockedIds.size,
                            totalAchievementsCount = AchievementCatalog.all.size,
                            onSelectAiDifficulty = vm::selectAiDifficulty,
                            onStartGame = vm::startNewGame,
                            onResumeGame = vm::resumeGame,
                            onDiscardSavedGame = vm::discardSavedGame,
                            onOpenAchievements = { vm.navigateTo(AppScreen.ACHIEVEMENTS) },
                            onOpenGrimoire = { vm.navigateTo(AppScreen.GRIMOIRE) },
                            onOpenEula = { vm.navigateTo(AppScreen.EULA) },
                            onEditName = vm::updateDisplayName,
                            onPickAvatar = {
                                avatarStatusMessage = null
                                runCatching {
                                    pickAvatarLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }.onFailure {
                                    runCatching {
                                        fallbackPickAvatarLauncher.launch("image/*")
                                    }.onFailure { err ->
                                        val msg = err.message ?: "Could not open image picker."
                                        avatarStatusMessage = msg to true
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            onResetAvatar = {
                                avatarStore.clearAvatar()
                                avatarStatusMessage = "Reset to default crest." to false
                                Toast.makeText(context, "Reset to default crest.", Toast.LENGTH_SHORT).show()
                                scope.launch { snackbarHostState.showSnackbar("Reset to default crest.") }
                            },
                            onExportBackup = {
                                exportBackupLauncher.launch("rogue_checkers_backup.json")
                            },
                            onImportBackup = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onResetProgress = {
                                vm.deleteAccountAndData {
                                    avatarStore.clearAvatar()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Local progress reset.")
                                    }
                                }
                            },
                            isResettingProgress = isDeletingAccount,
                            isBusyWithBackup = isBusyWithBackup,
                            musicEnabled = musicEnabled,
                            soundEnabled = soundEnabled,
                            hapticsEnabled = hapticsEnabled,
                            onToggleMusic = onToggleMusic,
                            onToggleSound = onToggleSound,
                            onToggleHaptics = onToggleHaptics,
                            graphicsQuality = graphicsQuality,
                            onSetGraphicsQuality = onSetGraphicsQuality,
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
}
