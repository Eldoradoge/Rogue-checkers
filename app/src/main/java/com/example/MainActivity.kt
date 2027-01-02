package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.net.Uri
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.AccountCacheManager
import com.example.data.AccountFrameStore
import com.example.data.ApkDownloadProgress
import com.example.data.AppLanguage
import com.example.data.AppLanguageStore
import com.example.data.CloudSaveManager
import com.example.data.CloudSaveState
import com.example.data.ComboSkinStore
import com.example.data.GitHubReleaseInfo
import com.example.data.GitHubUpdateChecker
import com.example.data.InstallSessionEvent
import java.io.File
import com.example.data.LocalGameRepository
import com.example.data.MusicTrackStore
import com.example.data.RivalSkinStore
import com.example.data.SavedGameStore
import com.example.data.UpdateCheckResult
import com.example.data.UserProfile
import com.example.data.WaifuGachaStore
import com.example.game.RivalSkinCatalog
import com.example.game.WaifuCardCatalog
import com.example.legal.EulaPreferences
import com.example.ui.AppScreen
import com.example.ui.GraphicsQuality
import com.example.ui.HapticCue
import com.example.ui.LocalGraphicsQuality
import com.example.ui.RogueCheckersViewModel
import com.example.ui.UiState
import com.example.ui.components.ConfigureGitHubRepoDialog
import com.example.ui.components.GitHubUpdateAvailableDialog
import com.example.ui.components.QuickPurchaseToastOverlay
import com.example.ui.components.QuickToastEvent
import com.example.ui.components.RivalBattleCutInOverlay
import com.example.ui.components.RivalCompanionOverlay
import com.example.ui.components.YandereAmbientBackdrop
import com.example.ui.components.isQuickConfirmationMessage
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.EulaScreen
import com.example.ui.screens.GachaBinderScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GrimoireScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.RealmEncounterScreen
import com.example.ui.screens.SkinsScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.screens.UpgradeDraftScreen
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RogueCheckersTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Clean up any leftover APK files from a previous completed update
        GitHubUpdateChecker.cleanupOldUpdateApks(this)
        // Automatically load the most recent valid save file across all local cache stores
        val autoLoadedSave = AccountCacheManager.restoreAccountCacheIfNewerSync(
            context = this,
            avatarStore = AccountAvatarStore(this),
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            RogueCheckersTheme {
                AppContent(autoLoadedSaveMillis = autoLoadedSave?.savedAtMillis)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (AccountCacheManager.hasMeaningfulLocalProgress(applicationContext)) {
            AccountCacheManager.saveAccountCacheSync(
                context = applicationContext,
                avatarStore = AccountAvatarStore(applicationContext),
            )
        }
    }

    override fun onDestroy() {
        if (AccountCacheManager.hasMeaningfulLocalProgress(applicationContext)) {
            AccountCacheManager.saveAccountCacheSync(
                context = applicationContext,
                avatarStore = AccountAvatarStore(applicationContext),
            )
        }
        super.onDestroy()
    }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun AppContent(autoLoadedSaveMillis: Long? = null) {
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
        autoLoadedSaveMillis = autoLoadedSaveMillis,
    )
}

@Composable
private fun OfflineGameShell(
    currentUserId: String,
    initialDisplayName: String,
    autoLoadedSaveMillis: Long? = null,
) {
    val vm: RogueCheckersViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val appPrefs = app.getSharedPreferences("rogue_checkers_audio_prefs", Context.MODE_PRIVATE)
                val savedMusic = appPrefs.getBoolean("music_enabled", true)
                val savedSound = appPrefs.getBoolean("sound_enabled", true)
                val savedHaptics = appPrefs.getBoolean("haptics_enabled", true)
                val savedAiKey = appPrefs.getString("selected_ai_difficulty", null)
                val savedAi = com.example.game.GameMode.entries.firstOrNull { it.apiKey == savedAiKey && it.isVsAi }
                RogueCheckersViewModel(
                    repository = LocalGameRepository(app, currentUserId),
                    savedGameStore = SavedGameStore(app, currentUserId),
                    achievementStore = AchievementStore(app, currentUserId),
                    comboSkinStore = ComboSkinStore(app, currentUserId),
                    musicTrackStore = MusicTrackStore(app, currentUserId),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    rivalSkinStore = RivalSkinStore,
                    appContext = app.applicationContext,
                    accountFrameStore = AccountFrameStore(app, currentUserId),
                    waifuGachaStore = WaifuGachaStore(app, currentUserId),
                ).apply {
                    setMusicEnabled(savedMusic)
                    setSoundEnabled(savedSound)
                    setHapticsEnabled(savedHaptics)
                    if (savedAi != null) selectAiDifficulty(savedAi)
                }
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
    var graphicsQuality by remember(audioPrefs) {
        mutableStateOf(GraphicsQuality.fromPref(audioPrefs.getString(GraphicsQuality.PREF_KEY, null)))
    }
    val musicManager = remember {
        BackgroundMusicManager().apply { setEnabled(initialMusicEnabled) }
    }
    remember(rivalVoiceManager) {
        rivalVoiceManager.setEnabled(initialSoundEnabled)
        true
    }
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    var quickToastEvent by remember { mutableStateOf<QuickToastEvent?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val cloudSaveManager = remember(context) { CloudSaveManager(context.applicationContext) }
    val initialLinkedFile = remember(cloudSaveManager) { cloudSaveManager.getLinkedCloudFile() }
    var cloudSaveState by remember {
        mutableStateOf(
            CloudSaveState(
                linkedUri = initialLinkedFile?.uriString,
                linkedFileName = initialLinkedFile?.fileName,
                linkedProviderLabel = initialLinkedFile?.providerLabel,
                lastLocalSaveMillis = AccountCacheManager.getLastLocalSaveMillis(context),
                lastCloudSaveMillis = AccountCacheManager.getLastCloudSaveMillis(context),
                statusMessage = if (autoLoadedSaveMillis != null) {
                    "Auto-loaded most recent save file."
                } else {
                    null
                },
            ),
        )
    }
    var githubRepo by remember(context) { mutableStateOf(GitHubUpdateChecker.getConfiguredRepo(context)) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var pendingUpdateRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
    var showConfigureRepoDialog by remember { mutableStateOf(false) }
    var isSavingBeforeUpdate by remember { mutableStateOf(false) }
    var updateDownloadProgress by remember { mutableStateOf<ApkDownloadProgress?>(null) }
    var updateErrorMessage by remember { mutableStateOf<String?>(null) }
    var pendingInstallApkFile by remember { mutableStateOf<File?>(null) }
    var showTitleScreen by rememberSaveable { mutableStateOf(true) }
    var showTitleEula by remember { mutableStateOf(false) }
    var currentLanguage by remember(context) { mutableStateOf(AppLanguageStore.load(context)) }

    val startInstallSession: (File) -> Unit = { apkFile ->
        isSavingBeforeUpdate = true
        updateErrorMessage = null
        updateDownloadProgress = ApkDownloadProgress(1L, 1L, "Starting Android installer…")
        scope.launch {
            GitHubUpdateChecker.installApk(context, apkFile)
                .onFailure { err ->
                    isSavingBeforeUpdate = false
                    updateDownloadProgress = null
                    val msg = err.message ?: "Could not open Android's package installer."
                    updateErrorMessage = msg
                    snackbarHostState.showSnackbar(msg)
                }
        }
    }

    LaunchedEffect(Unit) {
        GitHubUpdateChecker.installEvents.collect { event ->
            when (event) {
                is InstallSessionEvent.NeedsUserAction -> {
                    isSavingBeforeUpdate = false
                    updateDownloadProgress = null
                    runCatching {
                        val confirmIntent = event.confirmIntent
                        val hostActivity = generateSequence(context) { ctx ->
                            if (ctx is ContextWrapper) ctx.baseContext else null
                        }.filterIsInstance<Activity>().firstOrNull()
                        if (hostActivity != null) {
                            hostActivity.startActivity(confirmIntent)
                        } else {
                            context.startActivity(confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }.onFailure { err ->
                        val msg = err.message ?: "Could not launch Android's update confirmation dialog."
                        updateErrorMessage = msg
                        snackbarHostState.showSnackbar(msg)
                    }
                }
                InstallSessionEvent.Succeeded -> {
                    isSavingBeforeUpdate = false
                    updateDownloadProgress = null
                    updateErrorMessage = null
                    pendingUpdateRelease = null
                    snackbarHostState.showSnackbar("Update installed successfully!")
                }
                is InstallSessionEvent.Failed -> {
                    isSavingBeforeUpdate = false
                    updateDownloadProgress = null
                    updateErrorMessage = event.message
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        val apkFile = pendingInstallApkFile ?: GitHubUpdateChecker.getPendingInstallApk(context)
        if (apkFile != null && apkFile.exists()) {
            if (GitHubUpdateChecker.canInstallUnknownApps(context)) {
                pendingInstallApkFile = null
                GitHubUpdateChecker.clearPendingInstallApk(context)
                startInstallSession(apkFile)
            } else {
                updateErrorMessage = "Permission to install unknown apps is still disabled. Enable it to update automatically."
            }
        }
    }

    // Resume a pending downloaded update if Android restarted the app after toggling "Install unknown apps".
    LaunchedEffect(context) {
        val pendingFile = GitHubUpdateChecker.getPendingInstallApk(context)
        if (pendingFile != null && GitHubUpdateChecker.canInstallUnknownApps(context)) {
            GitHubUpdateChecker.clearPendingInstallApk(context)
            startInstallSession(pendingFile)
        }
    }

    val reloadAllRuntimeState: () -> Unit = {
        vm.reloadAllLocalStores()
        avatarStore.reloadFromDisk()
        rivalVoiceManager.reloadFromPrefs()
        currentLanguage = AppLanguageStore.load(context)
        val m = audioPrefs.getBoolean("music_enabled", true)
        val s = audioPrefs.getBoolean("sound_enabled", true)
        val h = audioPrefs.getBoolean("haptics_enabled", true)
        val aiKey = audioPrefs.getString("selected_ai_difficulty", null)
        val aiMode = com.example.game.GameMode.entries.firstOrNull { it.apiKey == aiKey && it.isVsAi }
        graphicsQuality = GraphicsQuality.fromPref(audioPrefs.getString(GraphicsQuality.PREF_KEY, null))
        vm.setMusicEnabled(m)
        musicManager.setEnabled(m)
        vm.setSoundEnabled(s)
        rivalVoiceManager.setEnabled(s)
        vm.setHapticsEnabled(h)
        if (aiMode != null) vm.selectAiDifficulty(aiMode)
    }

    val saveLocalCacheNow: (String?) -> Long = { explicitKey ->
        val key = explicitKey ?: AccountCacheManager.getActiveAccountKey(context)
        val saved = AccountCacheManager.saveAccountCacheSync(
            context = context,
            accountKey = key,
            avatarStore = avatarStore,
        ).getOrNull()
        val ts = saved?.savedAtMillis ?: AccountCacheManager.getLastLocalSaveMillis(context)
        cloudSaveState = cloudSaveState.copy(lastLocalSaveMillis = ts)
        ts
    }

    val syncWithLinkedCloudUri: suspend (Uri, Boolean) -> Unit = { uri, forceLoadCloud ->
        cloudSaveState = cloudSaveState.copy(isSyncing = true, statusMessage = "Syncing with cloud drive…", isError = false)
        val localTs = saveLocalCacheNow(null)
        val readRes = cloudSaveManager.readSaveFromUri(uri)
        val remoteSave = readRes.getOrNull()

        if (forceLoadCloud) {
            if (readRes.isSuccess && remoteSave != null) {
                AccountCacheManager.restoreFromPayloadJsonSync(
                    context = context,
                    payloadJson = remoteSave.payloadJson,
                    avatarStore = avatarStore,
                    avatarBase64 = remoteSave.avatarBase64,
                    savedAtMillis = remoteSave.savedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                )
                val ts = remoteSave.savedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                AccountCacheManager.saveAccountCache(
                    context = context,
                    avatarStore = avatarStore,
                    savedAtMillis = ts,
                    payloadJsonOverride = remoteSave.payloadJson,
                )
                AccountCacheManager.setLastCloudSaveMillis(context, ts)
                reloadAllRuntimeState()
                val linkedInfo = cloudSaveManager.saveLinkedCloudFile(uri)
                val msg = "Loaded save from ${linkedInfo.providerLabel} (${linkedInfo.fileName})."
                cloudSaveState = cloudSaveState.copy(
                    linkedUri = linkedInfo.uriString,
                    linkedFileName = linkedInfo.fileName,
                    linkedProviderLabel = linkedInfo.providerLabel,
                    lastLocalSaveMillis = ts,
                    lastCloudSaveMillis = ts,
                    isSyncing = false,
                    statusMessage = msg,
                    isError = false,
                )
                snackbarHostState.showSnackbar(msg)
            } else {
                val errMsg = readRes.exceptionOrNull()?.message ?: "Could not load selected save file."
                cloudSaveState = cloudSaveState.copy(isSyncing = false, statusMessage = errMsg, isError = true)
                snackbarHostState.showSnackbar(errMsg)
            }
        } else if (remoteSave != null && remoteSave.savedAtMillis > localTs) {
            AccountCacheManager.restoreFromPayloadJsonSync(
                context = context,
                payloadJson = remoteSave.payloadJson,
                avatarStore = avatarStore,
                avatarBase64 = remoteSave.avatarBase64,
                savedAtMillis = remoteSave.savedAtMillis,
            )
            AccountCacheManager.saveAccountCache(
                context = context,
                avatarStore = avatarStore,
                savedAtMillis = remoteSave.savedAtMillis,
                payloadJsonOverride = remoteSave.payloadJson,
            )
            AccountCacheManager.setLastCloudSaveMillis(context, remoteSave.savedAtMillis)
            reloadAllRuntimeState()
            val msg = "Loaded newest save from ${cloudSaveState.linkedProviderLabel ?: "Cloud Drive"}."
            cloudSaveState = cloudSaveState.copy(
                lastLocalSaveMillis = remoteSave.savedAtMillis,
                lastCloudSaveMillis = remoteSave.savedAtMillis,
                isSyncing = false,
                statusMessage = msg,
                isError = false,
            )
            snackbarHostState.showSnackbar(msg)
        } else {
            val payload = AccountCacheManager.buildStoresPayloadJson(context)
            val summary = AccountCacheManager.extractSummary(context, initialDisplayName)
            val avatarB64 = avatarStore.exportBase64()
            val uploadRes = cloudSaveManager.writeSaveToUri(uri, summary, payload, localTs, avatarB64)
            if (uploadRes.isSuccess) {
                AccountCacheManager.setLastCloudSaveMillis(context, localTs)
                val msg = "Synced save to ${cloudSaveState.linkedProviderLabel ?: "Cloud Drive"}."
                cloudSaveState = cloudSaveState.copy(
                    lastLocalSaveMillis = localTs,
                    lastCloudSaveMillis = localTs,
                    isSyncing = false,
                    statusMessage = msg,
                    isError = false,
                )
                snackbarHostState.showSnackbar(msg)
            } else {
                val errMsg = uploadRes.exceptionOrNull()?.message ?: "Could not update cloud drive save file."
                cloudSaveState = cloudSaveState.copy(isSyncing = false, statusMessage = errMsg, isError = true)
                snackbarHostState.showSnackbar(errMsg)
            }
        }
    }

    var pendingRivalPortraitSkinId by remember { mutableStateOf<String?>(null) }
    val handlePickedRivalPortrait: (Uri?) -> Unit = { uri ->
        val skinId = pendingRivalPortraitSkinId
        pendingRivalPortraitSkinId = null
        if (uri != null && skinId != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    RivalSkinStore.importCustomPortrait(context, skinId, uri)
                }
                if (savedPath != null) {
                    vm.refreshCustomPortraitPaths()
                    snackbarHostState.showSnackbar("Custom rival portrait saved.")
                } else {
                    snackbarHostState.showSnackbar("Could not load selected image.")
                }
            }
        }
    }
    val pickRivalPortraitLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handlePickedRivalPortrait,
    )
    val fallbackPickRivalPortraitLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = handlePickedRivalPortrait,
    )

    val createCloudSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) {
            cloudSaveState = cloudSaveState.copy(
                isSyncing = false,
                statusMessage = "Cloud save upload cancelled.",
                isError = false,
            )
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            cloudSaveState = cloudSaveState.copy(isSyncing = true, statusMessage = "Uploading save to cloud drive…", isError = false)
            val ts = saveLocalCacheNow(null)
            val payload = AccountCacheManager.buildStoresPayloadJson(context)
            val summary = AccountCacheManager.extractSummary(context, initialDisplayName)
            val avatarB64 = avatarStore.exportBase64()
            cloudSaveManager.writeSaveToUri(uri, summary, payload, ts, avatarB64)
                .onSuccess {
                    val linkedInfo = cloudSaveManager.saveLinkedCloudFile(uri)
                    val isPersisted = cloudSaveManager.hasPersistablePermission(linkedInfo.uriString)
                    AccountCacheManager.setLastCloudSaveMillis(context, ts)
                    val msg = if (isPersisted) {
                        "Saved & linked to ${linkedInfo.providerLabel} (${linkedInfo.fileName})."
                    } else {
                        "Uploaded to ${linkedInfo.providerLabel} (${linkedInfo.fileName})."
                    }
                    cloudSaveState = cloudSaveState.copy(
                        linkedUri = if (isPersisted) linkedInfo.uriString else cloudSaveState.linkedUri,
                        linkedFileName = if (isPersisted) linkedInfo.fileName else cloudSaveState.linkedFileName,
                        linkedProviderLabel = if (isPersisted) linkedInfo.providerLabel else cloudSaveState.linkedProviderLabel,
                        lastLocalSaveMillis = ts,
                        lastCloudSaveMillis = ts,
                        isSyncing = false,
                        statusMessage = msg,
                        isError = false,
                    )
                    snackbarHostState.showSnackbar(msg)
                }
                .onFailure { err ->
                    val errMsg = err.message ?: "Could not upload save to cloud drive."
                    cloudSaveState = cloudSaveState.copy(isSyncing = false, statusMessage = errMsg, isError = true)
                    snackbarHostState.showSnackbar(errMsg)
                }
        }
    }

    val openCloudSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) {
            cloudSaveState = cloudSaveState.copy(
                isSyncing = false,
                statusMessage = "Load cancelled.",
                isError = false,
            )
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            syncWithLinkedCloudUri(uri, true)
        }
    }

    var startupAutoLoadDone by rememberSaveable { mutableStateOf(false) }
    var userHasNavigated by rememberSaveable { mutableStateOf(false) }

    // On startup, quietly reconcile newest save if user linked a persistable cloud drive file
    LaunchedEffect(cloudSaveManager) {
        val linked = cloudSaveManager.getLinkedCloudFile()
        if (linked != null && cloudSaveManager.hasPersistablePermission(linked.uriString)) {
            val uri = Uri.parse(linked.uriString)
            val localTs = AccountCacheManager.getLastLocalSaveMillis(context)
            cloudSaveManager.readSaveFromUri(uri).onSuccess { remoteSave ->
                if (remoteSave.savedAtMillis > localTs || !AccountCacheManager.hasMeaningfulLocalProgress(context)) {
                    AccountCacheManager.restoreFromPayloadJsonSync(
                        context = context,
                        payloadJson = remoteSave.payloadJson,
                        avatarStore = avatarStore,
                        avatarBase64 = remoteSave.avatarBase64,
                        savedAtMillis = remoteSave.savedAtMillis,
                    )
                    AccountCacheManager.saveAccountCache(
                        context = context,
                        avatarStore = avatarStore,
                        savedAtMillis = remoteSave.savedAtMillis,
                        payloadJsonOverride = remoteSave.payloadJson,
                    )
                    AccountCacheManager.setLastCloudSaveMillis(context, remoteSave.savedAtMillis)
                    reloadAllRuntimeState()
                    if (!showTitleScreen && vm.currentScreen.value == AppScreen.HOME && !userHasNavigated) {
                        vm.autoLoadLatestSavedGame()
                    }
                    cloudSaveState = cloudSaveState.copy(
                        lastLocalSaveMillis = remoteSave.savedAtMillis,
                        lastCloudSaveMillis = remoteSave.savedAtMillis,
                        statusMessage = "Synced newest save from ${linked.providerLabel}.",
                        isError = false,
                    )
                }
            }
        }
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
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    musicManager.onHostPause()
                    if (AccountCacheManager.hasMeaningfulLocalProgress(context)) {
                        val ts = saveLocalCacheNow(null)
                        val linked = cloudSaveManager.getLinkedCloudFile()
                        if (linked != null && cloudSaveManager.hasPersistablePermission(linked.uriString)) {
                            val payload = AccountCacheManager.buildStoresPayloadJson(context)
                            val summary = AccountCacheManager.extractSummary(context, initialDisplayName)
                            val avatarB64 = avatarStore.exportBase64()
                            scope.launch {
                                cloudSaveManager.writeSaveToUri(
                                    uri = Uri.parse(linked.uriString),
                                    summary = summary,
                                    payloadJson = payload,
                                    savedAtMillis = ts,
                                    avatarBase64 = avatarB64,
                                ).onSuccess {
                                    AccountCacheManager.setLastCloudSaveMillis(context, ts)
                                    cloudSaveState = cloudSaveState.copy(lastCloudSaveMillis = ts)
                                }
                            }
                        }
                    }
                }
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
    val accountFrameState by vm.accountFrameState.collectAsStateWithLifecycle()
    val waifuGachaState by vm.waifuGachaState.collectAsStateWithLifecycle()
    val lastPullResults by vm.lastPullResults.collectAsStateWithLifecycle()
    val rivalSkinState by vm.rivalSkinState.collectAsStateWithLifecycle()
    val activeCutIn by vm.activeCutIn.collectAsStateWithLifecycle()
    val activeBattleTransition by vm.activeBattleTransition.collectAsStateWithLifecycle()
    val activeTowerClimb by vm.activeTowerClimb.collectAsStateWithLifecycle()
    val activeBossWaveTransition by vm.activeBossWaveTransition.collectAsStateWithLifecycle()
    val activeUiReaction by vm.activeUiReaction.collectAsStateWithLifecycle()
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

    LaunchedEffect(waifuGachaState.lastSavedAtMillis) {
        if (waifuGachaState.lastSavedAtMillis > cloudSaveState.lastLocalSaveMillis) {
            cloudSaveState = cloudSaveState.copy(lastLocalSaveMillis = waifuGachaState.lastSavedAtMillis)
        }
    }

    LaunchedEffect(vm) {
        if (!startupAutoLoadDone) {
            startupAutoLoadDone = true
            vm.reloadAllLocalStores()
            val hasSave = vm.savedGames.value.isNotEmpty()
            if (hasSave) {
                snackbarHostState.showSnackbar("Saved progress loaded and ready to resume.")
            } else if (autoLoadedSaveMillis != null) {
                snackbarHostState.showSnackbar("Auto-loaded most recent save file.")
            }
        }
    }

    val runUpdateCheck: (Boolean) -> Unit = { manual ->
        if (!isCheckingUpdates) {
            scope.launch {
                val repo = GitHubUpdateChecker.getConfiguredRepo(context)
                if (repo.isBlank()) {
                    if (manual) {
                        showConfigureRepoDialog = true
                    }
                    return@launch
                }
                isCheckingUpdates = true
                if (manual) updateStatusText = "Checking $repo…"
                when (val result = GitHubUpdateChecker.checkForUpdate(context, repoOverride = repo)) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        pendingUpdateRelease = result.release
                        updateStatusText = buildString {
                            append("Update available: v${result.release.versionName}")
                            result.release.versionCode?.let { append(" (build $it)") }
                            result.release.updateDetectionNote?.takeIf { it.isNotBlank() }?.let {
                                append(" • $it")
                            }
                        }
                    }
                    is UpdateCheckResult.UpToDate -> {
                        val remoteLabel = result.remoteVersionName?.takeIf { it.isNotBlank() }?.let { name ->
                            "v$name" + (result.remoteVersionCode?.let { " (build $it)" } ?: "")
                        } ?: "unknown"
                        updateStatusText = "Up to date • Installed: v${result.currentVersionName} (build ${result.currentVersionCode}) • GitHub: $remoteLabel"
                        if (manual) snackbarHostState.showSnackbar(updateStatusText!!)
                    }
                    is UpdateCheckResult.Error -> {
                        updateStatusText = result.message
                        if (manual) snackbarHostState.showSnackbar(result.message)
                    }
                    UpdateCheckResult.NotConfigured -> {
                        updateStatusText = null
                    }
                }
                isCheckingUpdates = false
            }
        }
    }

    LaunchedEffect(context) {
        if (githubRepo.isNotBlank()) {
            runUpdateCheck(false)
        }
    }

    LaunchedEffect(screen) {
        if (screen != AppScreen.HOME && startupAutoLoadDone) {
            userHasNavigated = true
        }
        if (screen != AppScreen.SKINS && previewingMusicId != null) {
            previewingMusicId = null
        }
    }

    val onToggleMusic: () -> Unit = {
        val next = !vm.musicEnabled.value
        vm.setMusicEnabled(next)
        musicManager.setEnabled(next)
        audioPrefs.edit().putBoolean("music_enabled", next).commit()
        saveLocalCacheNow(null)
    }

    val onToggleSound: () -> Unit = {
        val next = !vm.soundEnabled.value
        vm.setSoundEnabled(next)
        rivalVoiceManager.setEnabled(next)
        audioPrefs.edit().putBoolean("sound_enabled", next).commit()
        saveLocalCacheNow(null)
    }

    val onToggleHaptics: () -> Unit = {
        vm.toggleHaptics()
        audioPrefs.edit().putBoolean("haptics_enabled", vm.hapticsEnabled.value).commit()
        saveLocalCacheNow(null)
    }

    val onSetGraphicsQuality: (GraphicsQuality) -> Unit = { next ->
        graphicsQuality = next
        audioPrefs.edit().putString(GraphicsQuality.PREF_KEY, next.name).commit()
        saveLocalCacheNow(null)
    }

    val onSelectAiDifficulty: (com.example.game.GameMode) -> Unit = { diff ->
        vm.selectAiDifficulty(diff)
        audioPrefs.edit().putString("selected_ai_difficulty", diff.apiKey).commit()
        saveLocalCacheNow(null)
    }

    val onLinkGoogleAccount: () -> Unit = {
        runCatching {
            createCloudSaveLauncher.launch(CloudSaveManager.DEFAULT_SAVE_FILE_NAME)
        }.onFailure { err ->
            val msg = err.message ?: "Could not open cloud drive save picker."
            cloudSaveState = cloudSaveState.copy(statusMessage = msg, isError = true)
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }
    }

    val onSwitchGoogleAccount: () -> Unit = {
        runCatching {
            openCloudSaveLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
        }.onFailure { err ->
            val msg = err.message ?: "Could not open cloud drive file picker."
            cloudSaveState = cloudSaveState.copy(statusMessage = msg, isError = true)
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }
    }

    val onSyncCloudNow: () -> Unit = {
        val linked = cloudSaveManager.getLinkedCloudFile()
        if (linked == null || !cloudSaveManager.hasPersistablePermission(linked.uriString)) {
            onLinkGoogleAccount()
        } else {
            scope.launch {
                syncWithLinkedCloudUri(Uri.parse(linked.uriString), false)
            }
        }
    }

    val onUnlinkGoogleAccount: () -> Unit = {
        saveLocalCacheNow(null)
        cloudSaveManager.clearLinkedCloudFile()
        cloudSaveState = CloudSaveState(
            linkedUri = null,
            linkedFileName = null,
            linkedProviderLabel = null,
            lastLocalSaveMillis = AccountCacheManager.getLastLocalSaveMillis(context),
            lastCloudSaveMillis = 0L,
            isSyncing = false,
            statusMessage = "Unlinked. Auto Backup & local cache remain active.",
            isError = false,
        )
        scope.launch { snackbarHostState.showSnackbar("Unlinked cloud drive save file.") }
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
            if (isQuickConfirmationMessage(msg)) {
                quickToastEvent = QuickToastEvent(id = System.nanoTime(), message = msg)
            } else {
                snackbarHostState.showSnackbar(msg)
            }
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

    val yandereModeActive = rivalSkinState.yandereModeEnabled
    val playerRivalSkin = remember(rivalSkinState.equippedPlayerRivalId) {
        RivalSkinCatalog.getPlayerRival(rivalSkinState.equippedPlayerRivalId)
    }
    val opponentRivalSkin = remember(rivalSkinState.equippedOpponentRivalId) {
        RivalSkinCatalog.getOpponentRival(rivalSkinState.equippedOpponentRivalId)
    }

    LaunchedEffect(yandereModeActive) {
        if (yandereModeActive && screen == AppScreen.HOME) {
            vm.emitUiReaction(com.example.audio.RivalUiTrigger.HOME_GREET, force = false, speak = false)
        }
    }

    RogueCheckersTheme(yandereMode = yandereModeActive) {
    CompositionLocalProvider(LocalGraphicsQuality provides graphicsQuality) {
    Box(modifier = Modifier.fillMaxSize()) {
    Box(modifier = Modifier.fillMaxSize()) {
    if (showTitleScreen) {
        if (showTitleEula) {
            EulaScreen(
                isGateMode = false,
                acceptedAtMillis = EulaPreferences.acceptedTimestampMillis(context),
                onBack = { showTitleEula = false },
            )
        } else {
            val latestSaved = savedGames.values.maxByOrNull { it.savedAtMillis }
            TitleScreen(
                profile = profile,
                avatarBitmap = avatarBitmap,
                latestSavedGame = latestSaved,
                currentLanguage = currentLanguage,
                yandereModeActive = yandereModeActive,
                cloudSaveState = cloudSaveState,
                onStart = {
                    showTitleScreen = false
                    vm.navigateTo(AppScreen.HOME)
                },
                onSelectLanguage = { lang: AppLanguage ->
                    AppLanguageStore.save(context, lang)
                    currentLanguage = lang
                    saveLocalCacheNow(null)
                },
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
                onLinkCloudAccount = onLinkGoogleAccount,
                onLoadCloudFile = onSwitchGoogleAccount,
                onSyncCloudNow = onSyncCloudNow,
                onUnlinkCloud = onUnlinkGoogleAccount,
                onOpenEula = { showTitleEula = true },
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp),
        )
        return@Box
    }
    BackHandler(enabled = screen == AppScreen.HOME) {
        showTitleScreen = true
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
                onToggleHaptics = onToggleHaptics,
                onToggleSound = onToggleSound,
                onToggleMusic = onToggleMusic,
                graphicsQuality = graphicsQuality,
                onSetGraphicsQuality = onSetGraphicsQuality,
                onProceedUpgradeDraft = vm::proceedToUpgradeDraft,
                onReturnHome = { vm.navigateTo(AppScreen.HOME) },
                activeTalkingCue = activeTalkingCue,
                activeCutIn = activeCutIn,
                rivalSkinState = rivalSkinState,
                yandereModeActive = yandereModeActive,
                onPokeRival = vm::pokeRival,
                onDismissCutIn = vm::dismissCutIn,
                activeBattleTransition = activeBattleTransition,
                onDismissBattleTransition = vm::dismissBattleTransition,
                onToggleBattleTransitions = vm::setBattleTransitionsEnabled,
                onToggleYandereMode = vm::setYandereModeEnabled,
                onSelectCutInMode = vm::setCutInDisplayMode,
                onToggleUiFlirt = vm::setUiFlirtEnabled,
                activeTowerClimb = activeTowerClimb,
                onDismissTowerClimb = vm::dismissTowerClimb,
                activeBossWaveTransition = activeBossWaveTransition,
                onDismissBossWaveTransition = vm::dismissBossWaveTransition,
            )
            YandereAmbientBackdrop()
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            )
        }
        return@Box
    }

    if (screen == AppScreen.UPGRADE_DRAFT) {
        Box(modifier = Modifier.fillMaxSize()) {
            UpgradeDraftScreen(
                state = gameState,
                playerCoins = profile.coins,
                onSelectUpgrade = vm::selectUpgradeAndAdvanceFloor,
                onReroll = vm::rerollUpgradeDraft,
                onPaidReroll = vm::paidRerollUpgradeDraft,
                onBackHome = { vm.navigateTo(AppScreen.HOME) },
            )
            YandereAmbientBackdrop()
        }
        return@Box
    }

    if (screen == AppScreen.ENCOUNTER) {
        val activeEnc = gameState.activeEncounter
        if (activeEnc != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                RealmEncounterScreen(
                    state = gameState,
                    encounter = activeEnc,
                    playerCoins = profile.coins,
                    onSelectRoute = vm::selectEncounterRoute,
                    onPurchaseMerchantOffer = vm::purchaseMerchantOffer,
                    onAcceptShrinePact = vm::acceptShrinePact,
                    onApplyForgeAction = vm::applyForgeAction,
                    onContinue = vm::continueFromEncounter,
                    onBackHome = { vm.navigateTo(AppScreen.HOME) },
                )
                YandereAmbientBackdrop()
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(16.dp),
                )
            }
            return@Box
        }
    }

    if (screen == AppScreen.ACHIEVEMENTS) {
        Box(modifier = Modifier.fillMaxSize()) {
            AchievementsScreen(
                progress = achievementProgress,
                onBack = { vm.navigateBack() },
                onOpenReliquary = { vm.navigateTo(AppScreen.SKINS) },
            )
            YandereAmbientBackdrop()
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            )
        }
        return@Box
    }

    if (screen == AppScreen.GRIMOIRE) {
        Box(modifier = Modifier.fillMaxSize()) {
            GrimoireScreen(onBack = { vm.navigateBack() })
            YandereAmbientBackdrop()
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            )
        }
        return@Box
    }

    if (screen == AppScreen.GACHA_BINDER) {
        Box(modifier = Modifier.fillMaxSize()) {
            GachaBinderScreen(
                coins = profile.coins,
                gachaState = waifuGachaState,
                lastPullResults = lastPullResults,
                onPull = vm::pullWaifuCards,
                onEquipCard = vm::equipWaifuCard,
                onDismissPullResults = vm::clearLastPullResults,
                onBack = { vm.navigateBack() },
                yandereModeActive = yandereModeActive,
            )
            YandereAmbientBackdrop()
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            )
        }
        return@Box
    }

    if (screen == AppScreen.EULA) {
        Box(modifier = Modifier.fillMaxSize()) {
            EulaScreen(
                isGateMode = false,
                acceptedAtMillis = EulaPreferences.acceptedTimestampMillis(context),
                onBack = { vm.navigateBack() },
            )
            YandereAmbientBackdrop()
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            )
        }
        return@Box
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
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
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
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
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
                        containerColor = MaterialTheme.colorScheme.surface,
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
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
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
                            onSelectAiDifficulty = onSelectAiDifficulty,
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
                            onResetProgress = {
                                vm.deleteAccountAndData {
                                    avatarStore.clearAvatar()
                                    saveLocalCacheNow(null)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Local progress reset.")
                                    }
                                }
                            },
                            isResettingProgress = isDeletingAccount,
                            cloudSaveState = cloudSaveState,
                            onLinkGoogleAccount = onLinkGoogleAccount,
                            onSwitchGoogleAccount = onSwitchGoogleAccount,
                            onSyncCloudNow = onSyncCloudNow,
                            onUnlinkGoogleAccount = onUnlinkGoogleAccount,
                            musicEnabled = musicEnabled,
                            soundEnabled = soundEnabled,
                            hapticsEnabled = hapticsEnabled,
                            onToggleMusic = onToggleMusic,
                            onToggleSound = onToggleSound,
                            onToggleHaptics = onToggleHaptics,
                            graphicsQuality = graphicsQuality,
                            onSetGraphicsQuality = onSetGraphicsQuality,
                            yandereModeActive = yandereModeActive,
                            uiFlirtEnabled = rivalSkinState.uiFlirtEnabled,
                            onToggleYandereMode = vm::setYandereModeEnabled,
                            onToggleUiFlirt = vm::setUiFlirtEnabled,
                            onMenuPeekReaction = {
                                vm.emitUiReaction(com.example.audio.RivalUiTrigger.MENU_PEEK)
                            },
                            accountFrame = com.example.game.AccountFrameCatalog.getFrame(accountFrameState.equippedId),
                            gachaOwnedCount = waifuGachaState.totalUniqueListedOwnedCount,
                            gachaTotalCount = waifuGachaState.totalListedCardCount,
                            equippedWaifuCard = waifuGachaState.equippedCard,
                            onOpenGachaBinder = { vm.navigateTo(AppScreen.GACHA_BINDER) },
                            githubRepo = githubRepo,
                            updateStatusText = updateStatusText,
                            isCheckingUpdates = isCheckingUpdates,
                            onConfigureGitHubRepo = { showConfigureRepoDialog = true },
                            onCheckForUpdates = { runUpdateCheck(true) },
                        )
                        AppScreen.SKINS -> SkinsScreen(
                            profile = profile,
                            comboSkinState = comboSkinState,
                            musicTrackState = musicTrackState,
                            accountFrameState = accountFrameState,
                            avatarBitmap = avatarBitmap,
                            rivalSkinState = rivalSkinState,
                            yandereModeActive = yandereModeActive,
                            unlockedAchievementIds = achievementProgress.unlockedIds,
                            previewingMusicId = previewingMusicId,
                            onSelectBoardSkin = vm::purchaseOrEquipBoardSkin,
                            onSelectPieceSkin = vm::purchaseOrEquipPieceSkin,
                            onSelectComboSkin = vm::purchaseOrEquipComboSkin,
                            onSelectMusicTrack = vm::purchaseOrEquipMusicTrack,
                            onSelectAccountFrame = vm::purchaseOrEquipAccountFrame,
                            onToggleYandereMode = vm::setYandereModeEnabled,
                            onSelectCutInMode = vm::setCutInDisplayMode,
                            onToggleUiFlirt = vm::setUiFlirtEnabled,
                            onSelectRivalSkin = vm::purchaseOrEquipRivalSkin,
                            onPickCustomRivalPortrait = { skin ->
                                pendingRivalPortraitSkinId = skin.id
                                runCatching {
                                    pickRivalPortraitLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                }.onFailure {
                                    runCatching { fallbackPickRivalPortraitLauncher.launch("image/*") }
                                }
                            },
                            onResetCustomRivalPortrait = { skin ->
                                RivalSkinStore.clearCustomPortrait(context, skin.id)
                                vm.refreshCustomPortraitPaths()
                                scope.launch { snackbarHostState.showSnackbar("Reset ${skin.name} portrait.") }
                            },
                            onPreviewRivalCutIn = vm::previewRivalCutIn,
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
                                    audioPrefs.edit().putBoolean("music_enabled", true).commit()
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
                    YandereAmbientBackdrop()
                    if (screen == AppScreen.SKINS) {
                        RivalBattleCutInOverlay(
                            cutIn = activeCutIn,
                            playerSkin = playerRivalSkin,
                            opponentSkin = opponentRivalSkin,
                            playerCustomPath = rivalSkinState.customPortraitPaths[playerRivalSkin.id],
                            opponentCustomPath = rivalSkinState.customPortraitPaths[opponentRivalSkin.id],
                            onDismiss = vm::dismissCutIn,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                        )
                    }
                    RivalCompanionOverlay(
                        reaction = activeUiReaction,
                        playerSkin = playerRivalSkin,
                        opponentSkin = opponentRivalSkin,
                        playerCustomPath = rivalSkinState.customPortraitPaths[playerRivalSkin.id],
                        opponentCustomPath = rivalSkinState.customPortraitPaths[opponentRivalSkin.id],
                        onPokeSpeaker = vm::pokeRival,
                        onDismiss = vm::dismissUiReaction,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
    QuickPurchaseToastOverlay(
        event = quickToastEvent,
        modifier = Modifier.align(Alignment.TopCenter),
    )
    pendingUpdateRelease?.let { release ->
        val persistAllBeforeUpdate: suspend () -> Unit = {
            vm.persistActiveGameSnapshotNow()
            val ts = saveLocalCacheNow(null)
            val linked = cloudSaveManager.getLinkedCloudFile()
            if (linked != null && cloudSaveManager.hasPersistablePermission(linked.uriString)) {
                val payload = AccountCacheManager.buildStoresPayloadJson(context)
                val summary = AccountCacheManager.extractSummary(context, initialDisplayName)
                val avatarB64 = avatarStore.exportBase64()
                cloudSaveManager.writeSaveToUri(
                    uri = Uri.parse(linked.uriString),
                    summary = summary,
                    payloadJson = payload,
                    savedAtMillis = ts,
                    avatarBase64 = avatarB64,
                ).onSuccess {
                    AccountCacheManager.setLastCloudSaveMillis(context, ts)
                    cloudSaveState = cloudSaveState.copy(lastCloudSaveMillis = ts)
                }
            }
        }

        GitHubUpdateAvailableDialog(
            release = release,
            isUpdating = isSavingBeforeUpdate,
            downloadProgress = updateDownloadProgress,
            errorMessage = updateErrorMessage,
            onSaveAndInstallUpdate = {
                if (isSavingBeforeUpdate) return@GitHubUpdateAvailableDialog
                isSavingBeforeUpdate = true
                updateErrorMessage = null
                updateDownloadProgress = ApkDownloadProgress(0L, -1L, "Saving game…")
                scope.launch {
                    persistAllBeforeUpdate()
                    val downloadResult = GitHubUpdateChecker.downloadAndVerifyApk(
                        context = context,
                        release = release,
                        onProgress = { progress -> updateDownloadProgress = progress },
                    )
                    isSavingBeforeUpdate = false
                    updateDownloadProgress = null
                    downloadResult
                        .onSuccess { apkFile ->
                            if (!GitHubUpdateChecker.canInstallUnknownApps(context)) {
                                pendingInstallApkFile = apkFile
                                GitHubUpdateChecker.savePendingInstallApk(context, apkFile)
                                updateErrorMessage = "Allow \"Install unknown apps\" for Rogue Checkers to complete the update."
                                runCatching {
                                    unknownSourcesLauncher.launch(GitHubUpdateChecker.createUnknownSourcesIntent(context))
                                }.onFailure {
                                    pendingInstallApkFile = null
                                    GitHubUpdateChecker.clearPendingInstallApk(context)
                                    updateErrorMessage = "Could not open install permission settings."
                                }
                            } else {
                                GitHubUpdateChecker.clearPendingInstallApk(context)
                                startInstallSession(apkFile)
                            }
                        }
                        .onFailure { err ->
                            updateErrorMessage = err.message ?: "Failed to download update APK."
                        }
                }
            },
            onOpenGitHubFallback = {
                if (isSavingBeforeUpdate) return@GitHubUpdateAvailableDialog
                isSavingBeforeUpdate = true
                updateErrorMessage = null
                scope.launch {
                    persistAllBeforeUpdate()
                    val opened = GitHubUpdateChecker.openReleasePage(context, release.releasePageUrl)
                    isSavingBeforeUpdate = false
                    pendingUpdateRelease = null
                    snackbarHostState.showSnackbar(
                        if (opened) "Game saved. Opening GitHub release page…"
                        else "Game saved, but could not open the browser link.",
                    )
                }
            },
            onDismiss = {
                pendingUpdateRelease = null
                updateErrorMessage = null
                updateDownloadProgress = null
            },
        )
    }
    if (showConfigureRepoDialog) {
        ConfigureGitHubRepoDialog(
            currentRepo = githubRepo,
            onDismiss = { showConfigureRepoDialog = false },
            onSave = { nextRepo ->
                val saved = GitHubUpdateChecker.setConfiguredRepo(context, nextRepo)
                showConfigureRepoDialog = false
                if (saved != null) {
                    githubRepo = saved
                    updateStatusText = if (saved.isBlank()) "Update checks disabled." else null
                    if (saved.isNotBlank()) {
                        runUpdateCheck(true)
                    } else {
                        scope.launch { snackbarHostState.showSnackbar("GitHub update checks disabled.") }
                    }
                }
            },
        )
    }
    }
    }
    }
    }
}
