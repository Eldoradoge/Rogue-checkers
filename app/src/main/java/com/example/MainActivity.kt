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
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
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
import com.example.data.CloudSaveManager
import com.example.data.CloudSaveState
import com.example.data.ComboSkinStore
import com.example.data.DriveAuthStepResult
import com.example.data.LocalGameRepository
import com.example.data.MusicTrackStore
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
        // Automatically restore the active account's cache file if prefs are empty or older than cache
        val activeKey = AccountCacheManager.getActiveAccountKey(this)
        val cached = AccountCacheManager.loadAccountCacheSync(this, activeKey)
        val currentLocalTs = AccountCacheManager.getLastLocalSaveMillis(this)
        if (cached != null && (!AccountCacheManager.hasMeaningfulLocalProgress(this) || cached.savedAtMillis > currentLocalTs)) {
            val avatarStore = AccountAvatarStore(this)
            AccountCacheManager.restoreFromPayloadJsonSync(
                context = this,
                payloadJson = cached.payloadJson,
                avatarStore = avatarStore,
                avatarBase64 = cached.avatarBase64,
                savedAtMillis = cached.savedAtMillis,
            )
        }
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

    override fun onStop() {
        super.onStop()
        AccountCacheManager.saveAccountCacheSync(
            context = applicationContext,
            avatarStore = AccountAvatarStore(applicationContext),
        )
    }

    override fun onDestroy() {
        AccountCacheManager.saveAccountCacheSync(
            context = applicationContext,
            avatarStore = AccountAvatarStore(applicationContext),
        )
        super.onDestroy()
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
    val lifecycleOwner = LocalLifecycleOwner.current
    val cloudSaveManager = remember(context) { CloudSaveManager(context.applicationContext) }
    var cloudSaveState by remember {
        mutableStateOf(
            CloudSaveState(
                linkedUid = AccountCacheManager.getLinkedCloudUid(context),
                linkedEmail = AccountCacheManager.getLinkedCloudEmail(context),
                lastLocalSaveMillis = AccountCacheManager.getLastLocalSaveMillis(context),
                lastCloudSaveMillis = AccountCacheManager.getLastCloudSaveMillis(context),
            ),
        )
    }

    val reloadAllRuntimeState: () -> Unit = {
        vm.reloadAllLocalStores()
        avatarStore.reloadFromDisk()
        rivalVoiceManager.reloadFromPrefs()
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

    var showDrivePermissionDialog by rememberSaveable { mutableStateOf(false) }
    var pendingAuthIsSwitching by rememberSaveable { mutableStateOf(false) }
    var pendingAuthPrevKey by rememberSaveable { mutableStateOf<String?>(null) }

    val reconcileAccountSave: suspend (String, String?, String, Boolean, String?) -> Unit =
        reconcile@{ accessToken, fallbackEmail, accountKey, isSwitchingAccount, previousKey ->
            cloudSaveState = cloudSaveState.copy(isSyncing = true, statusMessage = "Checking Google Drive & local saves…", isError = false)
            val userInfoResult = cloudSaveManager.fetchUserInfo(accessToken)
            val identity = userInfoResult.getOrNull()
            val resolvedKey = identity?.accountKey ?: accountKey
            val resolvedEmail = identity?.email?.takeIf { it.isNotBlank() } ?: fallbackEmail

            if (userInfoResult.isFailure && identity == null && resolvedKey.isBlank()) {
                val errMsg = userInfoResult.exceptionOrNull()?.message ?: "Could not verify Google email."
                cloudSaveState = cloudSaveState.copy(isSyncing = false, statusMessage = errMsg, isError = true)
                snackbarHostState.showSnackbar(errMsg)
                return@reconcile
            }

            // Save the previous account before changing active pointer when switching/linking
            if (previousKey != null && previousKey != resolvedKey) {
                AccountCacheManager.saveAccountCache(context, accountKey = previousKey, avatarStore = avatarStore)
            }
            AccountCacheManager.setActiveAccountMeta(
                context = context,
                accountKey = resolvedKey,
                cloudLinkedUid = resolvedKey,
                cloudLinkedEmail = resolvedEmail,
            )
            val localForAccount = AccountCacheManager.loadAccountCacheSync(context, resolvedKey)
            val driveResult = cloudSaveManager.fetchAccountSave(accessToken)
            val driveSave = driveResult.getOrNull()

            if (driveResult.isFailure) {
                val errMsg = driveResult.exceptionOrNull()?.message ?: "Google Drive unreachable — using local save."
                if (isSwitchingAccount && localForAccount != null) {
                    AccountCacheManager.restoreFromPayloadJsonSync(
                        context = context,
                        payloadJson = localForAccount.payloadJson,
                        avatarStore = avatarStore,
                        avatarBase64 = localForAccount.avatarBase64,
                        savedAtMillis = localForAccount.savedAtMillis,
                    )
                    reloadAllRuntimeState()
                }
                val localTs = localForAccount?.savedAtMillis ?: saveLocalCacheNow(resolvedKey)
                cloudSaveState = cloudSaveState.copy(
                    linkedUid = resolvedKey,
                    linkedEmail = resolvedEmail,
                    lastLocalSaveMillis = localTs,
                    isSyncing = false,
                    statusMessage = errMsg,
                    isError = true,
                )
                snackbarHostState.showSnackbar(errMsg)
            } else if (driveSave != null && (localForAccount == null || driveSave.savedAtMillis > localForAccount.savedAtMillis)) {
                // Google Drive save is newest (or the only save for this account) -> load it!
                val avatarToRestore = driveSave.avatarBase64 ?: localForAccount?.avatarBase64
                AccountCacheManager.restoreFromPayloadJsonSync(
                    context = context,
                    payloadJson = driveSave.payloadJson,
                    avatarStore = avatarStore,
                    avatarBase64 = avatarToRestore,
                    savedAtMillis = driveSave.savedAtMillis,
                )
                AccountCacheManager.saveAccountCache(
                    context = context,
                    accountKey = resolvedKey,
                    avatarStore = avatarStore,
                    savedAtMillis = driveSave.savedAtMillis,
                    payloadJsonOverride = driveSave.payloadJson,
                )
                AccountCacheManager.setLastCloudSaveMillis(context, driveSave.savedAtMillis)
                reloadAllRuntimeState()
                val msg = "Loaded newest save from Google Drive."
                cloudSaveState = cloudSaveState.copy(
                    linkedUid = resolvedKey,
                    linkedEmail = resolvedEmail,
                    lastLocalSaveMillis = driveSave.savedAtMillis,
                    lastCloudSaveMillis = driveSave.savedAtMillis,
                    isSyncing = false,
                    statusMessage = msg,
                    isError = false,
                )
                snackbarHostState.showSnackbar(msg)
            } else if (isSwitchingAccount && localForAccount != null && (driveSave == null || localForAccount.savedAtMillis >= driveSave.savedAtMillis)) {
                // Local cache for this account is newest -> restore it and upload to Drive
                AccountCacheManager.restoreFromPayloadJsonSync(
                    context = context,
                    payloadJson = localForAccount.payloadJson,
                    avatarStore = avatarStore,
                    avatarBase64 = localForAccount.avatarBase64,
                    savedAtMillis = localForAccount.savedAtMillis,
                )
                reloadAllRuntimeState()
                val summary = AccountCacheManager.extractSummary(context, initialDisplayName)
                val uploadRes = cloudSaveManager.uploadAccountSave(
                    accessToken = accessToken,
                    accountKey = resolvedKey,
                    summary = summary,
                    payloadJson = localForAccount.payloadJson,
                    savedAtMillis = localForAccount.savedAtMillis,
                    avatarBase64 = localForAccount.avatarBase64,
                )
                val cloudTs = uploadRes.getOrNull() ?: AccountCacheManager.getLastCloudSaveMillis(context)
                if (uploadRes.isSuccess) AccountCacheManager.setLastCloudSaveMillis(context, cloudTs)
                val msg = if (uploadRes.isSuccess) {
                    "Loaded newest local save & synced to Google Drive."
                } else {
                    "Loaded account's local save (Drive upload pending)."
                }
                cloudSaveState = cloudSaveState.copy(
                    linkedUid = resolvedKey,
                    linkedEmail = resolvedEmail,
                    lastLocalSaveMillis = localForAccount.savedAtMillis,
                    lastCloudSaveMillis = cloudTs,
                    isSyncing = false,
                    statusMessage = msg,
                    isError = uploadRes.isFailure,
                )
                snackbarHostState.showSnackbar(msg)
            } else {
                // No newer Drive save: upload current local progress to the user's Google Drive
                val localPayload = AccountCacheManager.buildStoresPayloadJson(context)
                val avatarB64 = avatarStore.exportBase64()
                val ts = if (localForAccount != null && localForAccount.savedAtMillis > AccountCacheManager.getLastLocalSaveMillis(context)) {
                    localForAccount.savedAtMillis
                } else {
                    System.currentTimeMillis()
                }
                AccountCacheManager.saveAccountCache(
                    context = context,
                    accountKey = resolvedKey,
                    avatarStore = avatarStore,
                    savedAtMillis = ts,
                    payloadJsonOverride = localPayload,
                )
                val summary = AccountCacheManager.extractSummary(context, initialDisplayName)
                val uploadRes = cloudSaveManager.uploadAccountSave(
                    accessToken = accessToken,
                    accountKey = resolvedKey,
                    summary = summary,
                    payloadJson = localPayload,
                    savedAtMillis = ts,
                    avatarBase64 = avatarB64,
                )
                if (uploadRes.isSuccess) {
                    AccountCacheManager.setLastCloudSaveMillis(context, ts)
                    val msg = if (isSwitchingAccount) {
                        "No prior Drive save found — current progress synced."
                    } else {
                        "Google Drive save up to date."
                    }
                    cloudSaveState = cloudSaveState.copy(
                        linkedUid = resolvedKey,
                        linkedEmail = resolvedEmail,
                        lastLocalSaveMillis = ts,
                        lastCloudSaveMillis = ts,
                        isSyncing = false,
                        statusMessage = msg,
                        isError = false,
                    )
                    if (isSwitchingAccount) snackbarHostState.showSnackbar(msg)
                } else {
                    val errMsg = uploadRes.exceptionOrNull()?.message ?: "Could not upload to Google Drive."
                    cloudSaveState = cloudSaveState.copy(
                        linkedUid = resolvedKey,
                        linkedEmail = resolvedEmail,
                        lastLocalSaveMillis = ts,
                        isSyncing = false,
                        statusMessage = errMsg,
                        isError = true,
                    )
                    snackbarHostState.showSnackbar(errMsg)
                }
            }
        }

    var pendingPickedEmail by rememberSaveable { mutableStateOf<String?>(null) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        cloudSaveManager.extractAuthorizationResult(context, result.data, result.resultCode)
            .onSuccess { token ->
                val email = pendingPickedEmail
                cloudSaveManager.cacheAuthorizedSession(token, email)
                val isSwitch = pendingAuthIsSwitching
                val prevKey = pendingAuthPrevKey
                scope.launch {
                    val fallbackKey = if (isSwitch) "" else (AccountCacheManager.getLinkedCloudUid(context) ?: AccountCacheManager.getActiveAccountKey(context))
                    reconcileAccountSave(token, email, fallbackKey, isSwitch, prevKey)
                }
            }
            .onFailure { err ->
                val raw = err.message ?: "Google Drive authorization failed."
                val isCancel = raw == "USER_CANCELLED"
                val msg = if (isCancel) {
                    "Google Drive permission cancelled (result ${result.resultCode})."
                } else {
                    raw
                }
                cloudSaveState = cloudSaveState.copy(
                    isSyncing = false,
                    statusMessage = msg,
                    isError = !isCancel,
                )
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
    }

    val startDriveAuthorization: (String?, Boolean, String?) -> Unit = { email, isSwitching, prevKey ->
        pendingPickedEmail = email
        pendingAuthIsSwitching = isSwitching
        pendingAuthPrevKey = prevKey
        cloudSaveState = cloudSaveState.copy(
            isSyncing = true,
            statusMessage = "Requesting Google email & Drive permission…",
            isError = false,
        )
        cloudSaveManager.authorizeDrive(
            context = context,
            accountEmail = email,
        ) { authStep ->
            when (authStep) {
                is DriveAuthStepResult.Authorized -> {
                    scope.launch {
                        val fallbackKey = if (isSwitching) "" else (AccountCacheManager.getLinkedCloudUid(context) ?: AccountCacheManager.getActiveAccountKey(context))
                        reconcileAccountSave(authStep.accessToken, email, fallbackKey, isSwitching, prevKey)
                    }
                }
                is DriveAuthStepResult.ResolutionRequired -> {
                    runCatching {
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(authStep.intentSender).build())
                    }.onFailure { err ->
                        val msg = err.message ?: "Could not open Google permission dialog."
                        cloudSaveState = cloudSaveState.copy(isSyncing = false, statusMessage = msg, isError = true)
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                }
                is DriveAuthStepResult.Failed -> {
                    val isCancel = authStep.message == "USER_CANCELLED"
                    val msg = if (isCancel) "Google Drive permission cancelled." else authStep.message
                    cloudSaveState = cloudSaveState.copy(isSyncing = false, statusMessage = msg, isError = !isCancel)
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            }
        }
    }

    val accountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            cloudSaveState = cloudSaveState.copy(
                isSyncing = false,
                statusMessage = "Account selection cancelled.",
                isError = false,
            )
            return@rememberLauncherForActivityResult
        }
        val pickedEmail = result.data?.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME)
        startDriveAuthorization(pickedEmail, pendingAuthIsSwitching, pendingAuthPrevKey)
    }

    // On startup, silently authorize & reconcile newest save (Drive vs local) only if already granted
    LaunchedEffect(cloudSaveManager) {
        val prevLinkedUid = AccountCacheManager.getLinkedCloudUid(context)
        val prevLinkedEmail = AccountCacheManager.getLinkedCloudEmail(context)
        if (!prevLinkedUid.isNullOrBlank()) {
            cloudSaveManager.authorizeDrive(
                context = context,
                accountEmail = prevLinkedEmail,
            ) { authStep ->
                if (authStep is DriveAuthStepResult.Authorized) {
                    scope.launch {
                        reconcileAccountSave(authStep.accessToken, prevLinkedEmail, prevLinkedUid, false, null)
                    }
                }
                // Never pop an unsolicited permission dialog on launch if consent is missing/revoked.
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
                    val ts = saveLocalCacheNow(null)
                    val uid = AccountCacheManager.getLinkedCloudUid(context)
                    val token = cloudSaveManager.currentAccessToken
                    if (!uid.isNullOrBlank() && !token.isNullOrBlank()) {
                        val payload = AccountCacheManager.buildStoresPayloadJson(context)
                        val summary = AccountCacheManager.extractSummary(context, initialDisplayName)
                        val avatarB64 = avatarStore.exportBase64()
                        scope.launch {
                            cloudSaveManager.uploadAccountSave(
                                accessToken = token,
                                accountKey = uid,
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
        audioPrefs.edit().putBoolean("music_enabled", next).commit()
        saveLocalCacheNow(null)
    }

    val onToggleSound: () -> Unit = {
        val next = !soundEnabled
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
        showDrivePermissionDialog = true
    }

    val onSwitchGoogleAccount: () -> Unit = {
        val prevKey = AccountCacheManager.getActiveAccountKey(context)
        pendingAuthIsSwitching = true
        pendingAuthPrevKey = prevKey
        cloudSaveState = cloudSaveState.copy(
            isSyncing = true,
            statusMessage = "Choose a Google account…",
            isError = false,
        )
        runCatching {
            accountPickerLauncher.launch(cloudSaveManager.buildAccountPickerIntent(cloudSaveState.linkedEmail))
        }.onFailure {
            // Fallback directly to Google's OAuth consent screen if system picker is unavailable
            startDriveAuthorization(null, true, prevKey)
        }
    }

    val onSyncCloudNow: () -> Unit = {
        val linkedUid = AccountCacheManager.getLinkedCloudUid(context)
        val linkedEmail = AccountCacheManager.getLinkedCloudEmail(context)
        val token = cloudSaveManager.currentAccessToken
        if (linkedUid.isNullOrBlank()) {
            showDrivePermissionDialog = true
        } else if (token.isNullOrBlank()) {
            startDriveAuthorization(linkedEmail, false, null)
        } else {
            scope.launch {
                saveLocalCacheNow(linkedUid)
                reconcileAccountSave(token, linkedEmail, linkedUid, false, null)
            }
        }
    }

    val onUnlinkGoogleAccount: () -> Unit = {
        val prevKey = AccountCacheManager.getActiveAccountKey(context)
        val prevEmail = AccountCacheManager.getLinkedCloudEmail(context)
        saveLocalCacheNow(prevKey)
        saveLocalCacheNow(AccountCacheManager.LOCAL_ACCOUNT_KEY)
        cloudSaveManager.revokeDriveAccess(context, prevEmail) {
            AccountCacheManager.setActiveAccountMeta(
                context = context,
                accountKey = AccountCacheManager.LOCAL_ACCOUNT_KEY,
                cloudLinkedUid = null,
                cloudLinkedEmail = null,
            )
            cloudSaveState = CloudSaveState(
                linkedUid = null,
                linkedEmail = null,
                lastLocalSaveMillis = AccountCacheManager.getLastLocalSaveMillis(context),
                lastCloudSaveMillis = 0L,
                isSyncing = false,
                statusMessage = "Unlinked. Using device cache only.",
                isError = false,
            )
            scope.launch { snackbarHostState.showSnackbar("Unlinked Google Drive account.") }
        }
    }

    if (showDrivePermissionDialog) {
        AlertDialog(
            onDismissRequest = { showDrivePermissionDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = BrassGoldBright,
            title = { Text("Link Google Drive Save") },
            text = {
                Text(
                    "Rogue Checkers will ask Google for permission to:\n\n" +
                        "• View your Google email address to identify your save account.\n" +
                        "• Store a private save file (rogue_checkers_save.json) in your own Google Drive app folder.\n\n" +
                        "The app cannot view or edit any other files in your Drive, and you can unlink at any time.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDrivePermissionDialog = false
                        val prevKey = AccountCacheManager.getActiveAccountKey(context)
                        val isSwitch = prevKey != AccountCacheManager.LOCAL_ACCOUNT_KEY
                        // Launch Google's native account + permission sheet directly (single prompt, avoids AccountManager cancellation issues)
                        startDriveAuthorization(null, isSwitch, prevKey)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassGold,
                        contentColor = ObsidianNight,
                    ),
                    modifier = Modifier.testTag("drive_permission_confirm_button"),
                ) {
                    Text("Allow & Link")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDrivePermissionDialog = false },
                    modifier = Modifier.testTag("drive_permission_cancel_button"),
                ) {
                    Text("Not Now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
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
                graphicsQuality = graphicsQuality,
                onSetGraphicsQuality = onSetGraphicsQuality,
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
                }
            }
        }
    }
    }
}
