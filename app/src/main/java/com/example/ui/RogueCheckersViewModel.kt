package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.achievements.AchievementCatalog
import com.example.achievements.AchievementDef
import com.example.achievements.AchievementProgress
import com.example.achievements.AchievementStore
import com.example.audio.RivalSpeaker
import com.example.audio.RivalVoiceBank
import com.example.audio.RivalVoiceCue
import com.example.data.ComboSkinState
import com.example.data.ComboSkinStore
import com.example.data.LeaderboardEntry
import com.example.data.LocalGameRepository
import com.example.data.MatchRecord
import com.example.data.MusicTrackState
import com.example.data.MusicTrackStore
import com.example.data.RogueCheckersRepository
import com.example.data.SavedGameSnapshot
import com.example.data.SavedGameStore
import com.example.data.UserProfile
import com.example.game.AggregatedModifiers
import com.example.game.BoardEffect
import com.example.game.BoardSkin
import com.example.game.CheckerMove
import com.example.game.CheckerPiece
import com.example.game.CheckersAi
import com.example.game.CheckersEngine
import com.example.game.ComboSkin
import com.example.game.ComboSkinCatalog
import com.example.game.GameMode
import com.example.game.GameOutcomeInfo
import com.example.game.MusicTrack
import com.example.game.MusicTrackCatalog
import com.example.game.PieceSkin
import com.example.game.Player
import com.example.game.RogueModifier
import com.example.game.RogueModifierCatalog
import com.example.game.SkinCatalog
import com.example.game.SquarePos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    HOME,
    SKINS,
    LEADERBOARD,
    ACHIEVEMENTS,
    GRIMOIRE,
    EULA,
    GAME,
    UPGRADE_DRAFT,
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class HapticCue {
    SELECT,
    MOVE,
    CAPTURE,
    SHIELD_BREAK,
    CROWN,
    WIN,
    LOSE,
}

data class BoardSnapshot(
    val board: List<CheckerPiece>,
    val turn: Player,
    val forcedPieceId: Int?,
    val matchScore: Int,
    val captures: Int,
    val noProgressPlies: Int,
)

data class GameUiState(
    val mode: GameMode = GameMode.ROGUELIKE,
    val board: List<CheckerPiece> = emptyList(),
    val turn: Player = Player.RED,
    val selectedPieceId: Int? = null,
    val legalMoves: List<CheckerMove> = emptyList(),
    val forcedPieceId: Int? = null,
    val lastMoveFrom: SquarePos? = null,
    val lastMoveTo: SquarePos? = null,
    val isAiThinking: Boolean = false,
    val floor: Int = 1,
    val runScore: Int = 0,
    val matchScore: Int = 0,
    val capturesThisMatch: Int = 0,
    val runTotalCaptures: Int = 0,
    val runCoinsEarned: Int = 0,
    val noProgressPlies: Int = 0,
    val activeModifiers: Map<String, Int> = emptyMap(),
    val upgradeDraftOptions: List<RogueModifier> = emptyList(),
    val draftRerollsRemaining: Int = 1,
    val paidRerollsThisFloor: Int = 0,
    val winStreak: Int = 0,
    val matchComboScore: Int = 0,
    val matchComboCoins: Int = 0,
    val revivesRemaining: Int = 0,
    val totalPlayerCapturesForHeal: Int = 0,
    val captureCombo: Int = 0,
    val bestCaptureCombo: Int = 0,
    val comboPulseCounter: Int = 0,
    val lastComboBonusScore: Int = 0,
    val lastComboBonusCoins: Int = 0,
    val activeEffects: List<BoardEffect> = emptyList(),
    val shakeCounter: Int = 0,
    val outcome: GameOutcomeInfo? = null,
    val undoAvailable: Boolean = false,
    val statusBanner: String? = null,
    val boardSize: Int = CheckersEngine.BOARD_SIZE,
    val bossModifiers: Map<String, Int> = emptyMap(),
    val darkCaptureCombo: Int = 0,
    val darkBestCaptureCombo: Int = 0,
    val darkComboPulseCounter: Int = 0,
    val darkLastComboBonusScore: Int = 0,
    val darkLastComboBonusCoins: Int = 0,
    val activeComboOwner: Player? = null,
) {
    fun paidRerollCost(): Int {
        val mods = AggregatedModifiers.from(activeModifiers)
        val raw = BASE_PAID_REROLL_COST + paidRerollsThisFloor * PAID_REROLL_STEP - mods.rerollCostDiscount
        return raw.coerceAtLeast(MIN_PAID_REROLL_COST)
    }

    fun draftChoiceCount(): Int {
        val mods = AggregatedModifiers.from(activeModifiers)
        return (3 + mods.altarExtraChoices).coerceIn(3, 5)
    }

    fun activeCurseStacks(): Int = RogueModifierCatalog.countCurseStacks(activeModifiers)

    fun activeCurseMultiplier(): Double = RogueModifierCatalog.curseMultiplier(activeModifiers)

    fun activeBoardBonusStacks(): Int = AggregatedModifiers.from(activeModifiers).extraBoardColumns

    fun activeBoardBonusPct(): Int = AggregatedModifiers.from(activeModifiers).rewardBonusPct

    fun activeRewardMultiplier(): Double = RogueModifierCatalog.totalRewardMultiplier(activeModifiers)

    companion object {
        const val BASE_PAID_REROLL_COST = 25
        const val PAID_REROLL_STEP = 15
        const val MIN_PAID_REROLL_COST = 5
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RogueCheckersViewModel(
    private val repository: RogueCheckersRepository,
    private val savedGameStore: SavedGameStore,
    private val achievementStore: AchievementStore,
    private val comboSkinStore: ComboSkinStore,
    private val musicTrackStore: MusicTrackStore? = null,
    val currentUserId: String,
    initialDisplayName: String?,
) : ViewModel() {

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedAiDifficulty = MutableStateFlow(GameMode.AI_MEDIUM)
    val selectedAiDifficulty: StateFlow<GameMode> = _selectedAiDifficulty.asStateFlow()

    private val _leaderboardMode = MutableStateFlow(GameMode.ROGUELIKE)
    val leaderboardMode: StateFlow<GameMode> = _leaderboardMode.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _musicEnabled = MutableStateFlow(true)
    val musicEnabled: StateFlow<Boolean> = _musicEnabled.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _hapticCue = MutableSharedFlow<HapticCue>(extraBufferCapacity = 8)
    val hapticCue: SharedFlow<HapticCue> = _hapticCue.asSharedFlow()

    private val _rivalVoiceCue = MutableSharedFlow<RivalVoiceCue>(extraBufferCapacity = 8)
    val rivalVoiceCue: SharedFlow<RivalVoiceCue> = _rivalVoiceCue.asSharedFlow()

    private val _activeTalkingCue = MutableStateFlow<RivalVoiceCue?>(null)
    val activeTalkingCue: StateFlow<RivalVoiceCue?> = _activeTalkingCue.asStateFlow()

    private var talkingCueJob: Job? = null
    private var hapticTapCount = 0
    private var lastHapticTapMs = 0L

    private val _game = MutableStateFlow(GameUiState())
    val game: StateFlow<GameUiState> = _game.asStateFlow()

    private val _savedGames = MutableStateFlow<Map<GameMode, SavedGameSnapshot>>(savedGameStore.loadAll())
    val savedGames: StateFlow<Map<GameMode, SavedGameSnapshot>> = _savedGames.asStateFlow()

    private val _achievementProgress = MutableStateFlow(achievementStore.load())
    val achievementProgress: StateFlow<AchievementProgress> = _achievementProgress.asStateFlow()

    private val _comboSkinState = MutableStateFlow(comboSkinStore.load())
    val comboSkinState: StateFlow<ComboSkinState> = _comboSkinState.asStateFlow()

    private val _musicTrackState = MutableStateFlow(musicTrackStore?.load() ?: MusicTrackState())
    val musicTrackState: StateFlow<MusicTrackState> = _musicTrackState.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private var hasReconciledProfileAchievements = false

    private val undoStack = ArrayDeque<BoardSnapshot>()
    private val positionVisitCounts = mutableMapOf<String, Int>()
    private var aiJob: Job? = null

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) {
                reconcileAchievementsFromProfile(profile)
                UiState.Success(profile)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Profile observe error", error)
            emit(UiState.Error(error.message ?: "Failed to load player profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = _leaderboardMode
        .flatMapLatest { mode ->
            repository.observeLeaderboard(mode)
                .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Leaderboard observe error", error)
                    emit(UiState.Error(error.message ?: "Failed to load personal records."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val matchesState: StateFlow<UiState<List<MatchRecord>>> = repository.observeRecentMatches(currentUserId)
        .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Match history observe error", error)
            emit(UiState.Error(error.message ?: "Failed to load match history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensureProfile(currentUserId, initialDisplayName)
                .onFailure { err ->
                    _toastMessage.tryEmit(err.message ?: "Could not initialize profile.")
                }
        }
    }

    fun currentProfileOrDefault(): UserProfile =
        (profileState.value as? UiState.Success)?.data ?: UserProfile(id = currentUserId, userId = currentUserId)

    fun activeBoardSkin(profile: UserProfile): BoardSkin =
        SkinCatalog.getBoardSkin(profile.equippedBoardSkin)

    fun activePieceSkin(profile: UserProfile): PieceSkin =
        SkinCatalog.getPieceSkin(profile.equippedPieceSkin)

    fun activeComboSkin(): ComboSkin =
        ComboSkinCatalog.getComboSkin(_comboSkinState.value.equippedId)

    fun activeMusicTrack(): MusicTrack =
        MusicTrackCatalog.getTrack(_musicTrackState.value.equippedId)

    fun navigateTo(screen: AppScreen) {
        if (_currentScreen.value == AppScreen.GAME && screen != AppScreen.GAME && screen != AppScreen.UPGRADE_DRAFT) {
            aiJob?.cancel()
        }
        _currentScreen.value = screen
    }

    fun navigateBack() {
        when (_currentScreen.value) {
            AppScreen.GAME, AppScreen.UPGRADE_DRAFT -> {
                aiJob?.cancel()
                _currentScreen.value = AppScreen.HOME
            }
            AppScreen.SKINS, AppScreen.LEADERBOARD, AppScreen.ACHIEVEMENTS, AppScreen.GRIMOIRE, AppScreen.EULA -> _currentScreen.value = AppScreen.HOME
            AppScreen.HOME -> Unit
        }
    }

    fun selectAiDifficulty(mode: GameMode) {
        if (mode in listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD)) {
            _selectedAiDifficulty.value = mode
        }
    }

    fun selectLeaderboardMode(mode: GameMode) {
        if (mode.isRanked) {
            _leaderboardMode.value = mode
        }
    }

    fun toggleHaptics() {
        _hapticsEnabled.value = !_hapticsEnabled.value
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastHapticTapMs > 1800L) {
            hapticTapCount = 1
        } else {
            hapticTapCount += 1
        }
        lastHapticTapMs = now
        if (hapticTapCount >= 7) {
            hapticTapCount = 0
            unlockYandereHeartSecret()
        }
    }

    private fun isYandereThemeActive(): Boolean {
        val profile = (profileState.value as? UiState.Success)?.data
        return profile?.equippedBoardSkin == YANDERE_BOARD_ID ||
            profile?.equippedPieceSkin == YANDERE_PIECE_ID ||
            _comboSkinState.value.equippedId == YANDERE_COMBO_ID
    }

    private fun emitRivalVoice(cue: RivalVoiceCue) {
        _rivalVoiceCue.tryEmit(cue)
        _activeTalkingCue.value = cue
        talkingCueJob?.cancel()
        talkingCueJob = viewModelScope.launch {
            delay(2200L)
            if (_activeTalkingCue.value?.id == cue.id) {
                _activeTalkingCue.value = null
            }
        }
    }

    fun previewRivalVoices() {
        val (first, second) = RivalVoiceBank.storePreviewLines()
        emitRivalVoice(first)
        _rivalVoiceCue.tryEmit(second)
    }

    private fun unlockYandereHeartSecret() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val alreadyUnlocked = YANDERE_BOARD_ID in profile.unlockedBoardSkins &&
            YANDERE_PIECE_ID in profile.unlockedPieceSkins &&
            YANDERE_COMBO_ID in _comboSkinState.value.unlockedIds &&
            YANDERE_MUSIC_ID in _musicTrackState.value.unlockedIds

        viewModelScope.launch {
            if (!alreadyUnlocked) {
                repository.grantAchievementSkins(
                    boardSkinIds = listOf(YANDERE_BOARD_ID),
                    pieceSkinIds = listOf(YANDERE_PIECE_ID),
                    currentProfile = profile,
                )
                repository.unlockAndEquipBoardSkin(YANDERE_BOARD_ID, 0L, profile, alreadyUnlocked = true)
                repository.unlockAndEquipPieceSkin(YANDERE_PIECE_ID, 0L, profile, alreadyUnlocked = true)

                val nextCombo = _comboSkinState.value.copy(
                    unlockedIds = _comboSkinState.value.unlockedIds + YANDERE_COMBO_ID,
                    equippedId = YANDERE_COMBO_ID,
                )
                comboSkinStore.save(nextCombo)
                _comboSkinState.value = nextCombo

                val nextMusic = _musicTrackState.value.copy(
                    unlockedIds = _musicTrackState.value.unlockedIds + YANDERE_MUSIC_ID,
                    equippedId = YANDERE_MUSIC_ID,
                )
                musicTrackStore?.save(nextMusic)
                _musicTrackState.value = nextMusic

                _toastMessage.tryEmit("SECRET UNLOCKED: Yandere Heart theme equipped!")
            } else {
                // Re-equip fun easter egg & trigger rivalry exchange again
                repository.unlockAndEquipBoardSkin(YANDERE_BOARD_ID, 0L, profile, alreadyUnlocked = true)
                repository.unlockAndEquipPieceSkin(YANDERE_PIECE_ID, 0L, profile, alreadyUnlocked = true)
                val nextCombo = _comboSkinState.value.copy(equippedId = YANDERE_COMBO_ID)
                comboSkinStore.save(nextCombo)
                _comboSkinState.value = nextCombo
                val nextMusic = _musicTrackState.value.copy(equippedId = YANDERE_MUSIC_ID)
                musicTrackStore?.save(nextMusic)
                _musicTrackState.value = nextMusic
                _toastMessage.tryEmit("Yandere Heart rivalry activated!")
            }
            val firstCue = RivalVoiceCue(RivalSpeaker.PLAYER, RivalVoiceBank.unlockPlayerLine, combo = 3)
            val replyCue = RivalVoiceCue(RivalSpeaker.OPPONENT, RivalVoiceBank.unlockOpponentLine, queueAfterCurrent = true)
            emitRivalVoice(firstCue)
            _rivalVoiceCue.tryEmit(replyCue)
        }
    }

    fun toggleSound() {
        _soundEnabled.value = !_soundEnabled.value
    }

    fun setSoundEnabled(enabled: Boolean) {
        _soundEnabled.value = enabled
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _hapticsEnabled.value = enabled
    }

    fun toggleMusic() {
        _musicEnabled.value = !_musicEnabled.value
    }

    fun setMusicEnabled(enabled: Boolean) {
        _musicEnabled.value = enabled
    }

    fun reloadAllLocalStores() {
        (repository as? LocalGameRepository)?.reloadFromDisk()
        _savedGames.value = savedGameStore.loadAll()
        _achievementProgress.value = achievementStore.load()
        _comboSkinState.value = comboSkinStore.load()
        _musicTrackState.value = musicTrackStore?.load() ?: MusicTrackState()
        hasReconciledProfileAchievements = false
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateDisplayName(name)
                .onSuccess { _toastMessage.tryEmit("Name saved to Records") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Could not update name") }
        }
    }

    fun deleteAccountAndData(onDeleted: () -> Unit) {
        if (_isDeletingAccount.value) return
        _isDeletingAccount.value = true
        aiJob?.cancel()
        viewModelScope.launch {
            repository.deleteAccountData()
                .onSuccess {
                    savedGameStore.clearAll()
                    achievementStore.clear()
                    comboSkinStore.clear()
                    musicTrackStore?.clear()
                    _savedGames.value = emptyMap()
                    _achievementProgress.value = AchievementProgress()
                    _comboSkinState.value = ComboSkinState()
                    _musicTrackState.value = MusicTrackState()
                    hasReconciledProfileAchievements = false
                    _isDeletingAccount.value = false
                    onDeleted()
                }
                .onFailure { err ->
                    _isDeletingAccount.value = false
                    _toastMessage.tryEmit(err.message ?: "Could not delete account.")
                }
        }
    }

    private fun reconcileAchievementsFromProfile(profile: UserProfile) {
        if (hasReconciledProfileAchievements) return
        hasReconciledProfileAchievements = true
        val current = _achievementProgress.value
        val candidates = mutableListOf<String>()
        if (profile.bestRogueFloor >= 1L) candidates += "first_crypt_clear"
        if (profile.bestRogueFloor >= 3L) candidates += "rogue_floor_3"
        if (profile.bestRogueFloor >= 5L) candidates += "rogue_floor_5"
        if (profile.bestRogueFloor >= 8L) candidates += "rogue_floor_8"
        if (profile.bestRogueScore >= 5000L) candidates += "rogue_score_5000"
        if (profile.totalWins >= 10L) candidates += "veteran_10"

        val missingIds = candidates.filterNot { it in current.unlockedIds }.distinct()
        if (missingIds.isEmpty()) return

        val updated = current.copy(unlockedIds = current.unlockedIds + missingIds)
        achievementStore.save(updated)
        _achievementProgress.value = updated
        val defs = missingIds.mapNotNull(AchievementCatalog::getById)

        val boardRewards = defs.mapNotNull { it.rewardBoardSkinId }.filterNot { it in profile.unlockedBoardSkins }
        val pieceRewards = defs.mapNotNull { it.rewardPieceSkinId }.filterNot { it in profile.unlockedPieceSkins }
        if (boardRewards.isNotEmpty() || pieceRewards.isNotEmpty()) {
            viewModelScope.launch {
                repository.grantAchievementSkins(boardRewards, pieceRewards, profile)
            }
        }
    }

    fun isBoardSkinUnlocked(skin: BoardSkin, profile: UserProfile): Boolean {
        val unlockedAchIds = _achievementProgress.value.unlockedIds
        return skin.id in profile.unlockedBoardSkins ||
            (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchIds) ||
            (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
    }

    fun isPieceSkinUnlocked(skin: PieceSkin, profile: UserProfile): Boolean {
        val unlockedAchIds = _achievementProgress.value.unlockedIds
        return skin.id in profile.unlockedPieceSkins ||
            (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchIds) ||
            (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
    }

    fun purchaseOrEquipBoardSkin(skin: BoardSkin) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val unlocked = isBoardSkinUnlocked(skin, profile)
        if (!unlocked && skin.isHidden) {
            _toastMessage.tryEmit("Hidden relic! Earn its secret achievement to unlock.")
            return
        }
        if (!unlocked && profile.coins < skin.costCoins) {
            _toastMessage.tryEmit("Need ${skin.costCoins - profile.coins} more sovereigns")
            return
        }
        viewModelScope.launch {
            repository.unlockAndEquipBoardSkin(
                skinId = skin.id,
                costCoins = skin.costCoins.toLong(),
                currentProfile = profile,
                alreadyUnlocked = unlocked,
            ).onSuccess {
                _toastMessage.tryEmit(if (unlocked) "Equipped ${skin.name}" else "Claimed & equipped ${skin.name}")
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Relic action failed")
            }
        }
    }

    fun purchaseOrEquipPieceSkin(skin: PieceSkin) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val unlocked = isPieceSkinUnlocked(skin, profile)
        if (!unlocked && skin.isHidden) {
            _toastMessage.tryEmit("Hidden relic! Earn its secret achievement to unlock.")
            return
        }
        if (!unlocked && profile.coins < skin.costCoins) {
            _toastMessage.tryEmit("Need ${skin.costCoins - profile.coins} more sovereigns")
            return
        }
        viewModelScope.launch {
            repository.unlockAndEquipPieceSkin(
                skinId = skin.id,
                costCoins = skin.costCoins.toLong(),
                currentProfile = profile,
                alreadyUnlocked = unlocked,
            ).onSuccess {
                _toastMessage.tryEmit(if (unlocked) "Equipped ${skin.name}" else "Claimed & equipped ${skin.name}")
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Relic action failed")
            }
        }
    }

    fun isComboSkinUnlocked(skin: ComboSkin, profile: UserProfile): Boolean {
        val unlockedAchIds = _achievementProgress.value.unlockedIds
        return skin.id in _comboSkinState.value.unlockedIds ||
            (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchIds) ||
            (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
    }

    fun purchaseOrEquipComboSkin(skin: ComboSkin) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val unlocked = isComboSkinUnlocked(skin, profile)
        if (!unlocked && skin.isHidden) {
            _toastMessage.tryEmit("Hidden relic! Earn its secret combo achievement to unlock.")
            return
        }
        if (!unlocked && profile.coins < skin.costCoins) {
            _toastMessage.tryEmit("Need ${skin.costCoins - profile.coins} more sovereigns")
            return
        }
        viewModelScope.launch {
            if (!unlocked && skin.costCoins > 0) {
                val spendResult = repository.spendCoins(skin.costCoins.toLong(), profile)
                if (spendResult.isFailure) {
                    _toastMessage.tryEmit(spendResult.exceptionOrNull()?.message ?: "Relic action failed")
                    return@launch
                }
            }
            val next = _comboSkinState.value.copy(
                unlockedIds = _comboSkinState.value.unlockedIds + skin.id,
                equippedId = skin.id,
            )
            comboSkinStore.save(next)
            _comboSkinState.value = next
            _toastMessage.tryEmit(
                if (unlocked) "Equipped ${skin.name} meter" else "Claimed & equipped ${skin.name} meter",
            )
        }
    }

    fun isMusicTrackUnlocked(track: MusicTrack, profile: UserProfile): Boolean {
        val unlockedAchIds = _achievementProgress.value.unlockedIds
        return track.id in _musicTrackState.value.unlockedIds ||
            (track.unlockAchievementId != null && track.unlockAchievementId in unlockedAchIds) ||
            (track.unlockFloor > 0 && profile.bestRogueFloor >= track.unlockFloor)
    }

    fun purchaseOrEquipMusicTrack(track: MusicTrack) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val unlocked = isMusicTrackUnlocked(track, profile)
        if (!unlocked && track.isHidden) {
            _toastMessage.tryEmit("Hidden disc! Earn its secret achievement to unlock.")
            return
        }
        if (!unlocked && profile.coins < track.costCoins) {
            _toastMessage.tryEmit("Need ${track.costCoins - profile.coins} more sovereigns")
            return
        }
        viewModelScope.launch {
            if (!unlocked && track.costCoins > 0) {
                val spendResult = repository.spendCoins(track.costCoins.toLong(), profile)
                if (spendResult.isFailure) {
                    _toastMessage.tryEmit(spendResult.exceptionOrNull()?.message ?: "Could not unlock disc")
                    return@launch
                }
            }
            val next = _musicTrackState.value.copy(
                unlockedIds = _musicTrackState.value.unlockedIds + track.id,
                equippedId = track.id,
            )
            musicTrackStore?.save(next)
            _musicTrackState.value = next
            _toastMessage.tryEmit(
                if (unlocked) "Now spinning: ${track.title}" else "Unlocked & playing: ${track.title}",
            )
        }
    }

    // --- Game Session Actions ---

    fun startNewGame(mode: GameMode) {
        aiJob?.cancel()
        undoStack.clear()
        positionVisitCounts.clear()
        clearSavedMode(mode)
        val board = CheckersEngine.createInitialBoard(
            mode = mode,
            floor = 1,
            mods = AggregatedModifiers(),
            boardSize = CheckersEngine.BOARD_SIZE,
        )
        positionVisitCounts[CheckersAi.positionSignature(board, Player.RED)] = 1
        val legal = CheckersEngine.getLegalMoves(board, Player.RED, boardSize = CheckersEngine.BOARD_SIZE)
        _game.value = GameUiState(
            mode = mode,
            board = board,
            turn = Player.RED,
            legalMoves = legal,
            floor = if (mode == GameMode.ROGUELIKE) 1 else 0,
            statusBanner = if (mode == GameMode.ROGUELIKE) "Floor 1 • ${CheckersEngine.getFloorTitle(1)}" else null,
            boardSize = CheckersEngine.BOARD_SIZE,
        )
        _currentScreen.value = AppScreen.GAME
    }

    fun resumeGame(mode: GameMode) {
        val snap = _savedGames.value[mode] ?: savedGameStore.load(mode) ?: run {
            _toastMessage.tryEmit("No saved ${mode.label} game found.")
            return
        }
        aiJob?.cancel()
        undoStack.clear()
        positionVisitCounts.clear()
        snap.undoStack.forEach { undoStack.addLast(it) }

        val restoredBoardSize = if (mode == GameMode.ROGUELIKE) {
            maxOf(snap.boardSize, RogueModifierCatalog.boardSizeFor(snap.activeModifiers))
                .coerceIn(CheckersEngine.BOARD_SIZE, CheckersEngine.MAX_BOARD_SIZE)
        } else {
            CheckersEngine.BOARD_SIZE
        }

        if (snap.isUpgradeDraft && mode == GameMode.ROGUELIKE) {
            val choiceCount = (3 + AggregatedModifiers.from(snap.activeModifiers).altarExtraChoices).coerceIn(3, 5)
            val restoredDraft = snap.upgradeDraftOptionIds
                .mapNotNull(RogueModifierCatalog::getById)
                .ifEmpty {
                    RogueModifierCatalog.draftChoices(
                        activeModifiers = snap.activeModifiers,
                        floor = snap.floor + 1,
                        count = choiceCount,
                    )
                }
            _game.value = GameUiState(
                mode = mode,
                board = snap.board,
                turn = Player.RED,
                floor = snap.floor,
                runScore = snap.runScore,
                matchScore = snap.matchScore,
                capturesThisMatch = snap.capturesThisMatch,
                runTotalCaptures = snap.runTotalCaptures,
                runCoinsEarned = snap.runCoinsEarned,
                activeModifiers = snap.activeModifiers,
                upgradeDraftOptions = restoredDraft,
                draftRerollsRemaining = snap.draftRerollsRemaining,
                paidRerollsThisFloor = snap.paidRerollsThisFloor,
                winStreak = snap.winStreak,
                matchComboScore = snap.matchComboScore,
                matchComboCoins = snap.matchComboCoins,
                revivesRemaining = snap.revivesRemaining,
                totalPlayerCapturesForHeal = snap.totalPlayerCapturesForHeal,
                undoAvailable = false,
                boardSize = restoredBoardSize,
            )
            _currentScreen.value = AppScreen.UPGRADE_DRAFT
            return
        }

        val legal = CheckersEngine.getLegalMoves(snap.board, snap.turn, snap.forcedPieceId, boardSize = restoredBoardSize)
        val isHumanTurn = !(snap.mode.isVsAi && snap.turn == Player.DARK)
        val autoSingleForced = isHumanTurn && legal.size == 1 && legal.first().isCapture
        val restoredSelected = if (autoSingleForced) legal.first().pieceId else snap.forcedPieceId
        positionVisitCounts[CheckersAi.positionSignature(snap.board, snap.turn)] = 1
        _game.value = GameUiState(
            mode = snap.mode,
            board = snap.board,
            turn = snap.turn,
            selectedPieceId = restoredSelected,
            legalMoves = legal,
            forcedPieceId = snap.forcedPieceId,
            lastMoveFrom = snap.lastMoveFrom,
            lastMoveTo = snap.lastMoveTo,
            isAiThinking = false,
            floor = snap.floor,
            runScore = snap.runScore,
            matchScore = snap.matchScore,
            capturesThisMatch = snap.capturesThisMatch,
            runTotalCaptures = snap.runTotalCaptures,
            runCoinsEarned = snap.runCoinsEarned,
            noProgressPlies = snap.noProgressPlies,
            activeModifiers = snap.activeModifiers,
            upgradeDraftOptions = snap.upgradeDraftOptionIds.mapNotNull(RogueModifierCatalog::getById),
            draftRerollsRemaining = snap.draftRerollsRemaining,
            paidRerollsThisFloor = snap.paidRerollsThisFloor,
            winStreak = snap.winStreak,
            matchComboScore = snap.matchComboScore,
            matchComboCoins = snap.matchComboCoins,
            revivesRemaining = snap.revivesRemaining,
            totalPlayerCapturesForHeal = snap.totalPlayerCapturesForHeal,
            captureCombo = snap.captureCombo,
            bestCaptureCombo = snap.bestCaptureCombo,
            undoAvailable = undoStack.isNotEmpty() && snap.mode != GameMode.ROGUELIKE,
            statusBanner = when {
                autoSingleForced -> "Only move available — forced capture!"
                snap.forcedPieceId != null -> "Resumed • Chain jump available!"
                else -> "Game resumed"
            },
            boardSize = restoredBoardSize,
            bossModifiers = snap.bossModifiers,
            darkCaptureCombo = snap.darkCaptureCombo,
            darkBestCaptureCombo = snap.darkBestCaptureCombo,
            activeComboOwner = snap.activeComboOwner,
        )
        _currentScreen.value = AppScreen.GAME

        if (snap.mode.isVsAi && snap.turn == Player.DARK) {
            scheduleAiMove()
        }
    }

    fun discardSavedGame(mode: GameMode) {
        clearSavedMode(mode)
        _toastMessage.tryEmit("Discarded saved ${mode.label} game")
    }

    fun restartCurrentMatch() {
        val current = _game.value
        if (current.mode == GameMode.ROGUELIKE) {
            startNewGame(GameMode.ROGUELIKE)
        } else {
            startNewGame(current.mode)
        }
    }

    fun proceedToUpgradeDraft() {
        val current = _game.value
        val mods = AggregatedModifiers.from(current.activeModifiers)
        val draft = current.upgradeDraftOptions.ifEmpty {
            RogueModifierCatalog.draftChoices(
                activeModifiers = current.activeModifiers,
                floor = current.floor + 1,
                count = current.draftChoiceCount(),
            )
        }
        val rerolls = if (current.upgradeDraftOptions.isNotEmpty()) {
            current.draftRerollsRemaining
        } else {
            (1 + mods.draftRerolls).coerceAtLeast(1)
        }
        _game.update {
            it.copy(
                upgradeDraftOptions = draft,
                draftRerollsRemaining = rerolls,
                outcome = null,
            )
        }
        persistCurrentState(isUpgradeDraft = true)
        _currentScreen.value = AppScreen.UPGRADE_DRAFT
    }

    fun rerollUpgradeDraft() {
        val current = _game.value
        if (current.draftRerollsRemaining <= 0) return
        val draft = RogueModifierCatalog.draftChoices(
            activeModifiers = current.activeModifiers,
            floor = current.floor + 1,
            count = current.draftChoiceCount(),
            excludeIds = current.upgradeDraftOptions.map { it.id }.toSet(),
        )
        _game.update {
            it.copy(
                upgradeDraftOptions = draft,
                draftRerollsRemaining = it.draftRerollsRemaining - 1,
            )
        }
        persistCurrentState(isUpgradeDraft = true)
        _hapticCue.tryEmit(HapticCue.SELECT)
    }

    fun paidRerollUpgradeDraft() {
        val current = _game.value
        val cost = current.paidRerollCost()
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.coins < cost) {
            _toastMessage.tryEmit("Need ${cost - profile.coins} more Sovereigns to refresh the Altar.")
            return
        }
        viewModelScope.launch {
            repository.spendCoins(cost.toLong(), profile)
                .onSuccess {
                    val freshDraft = RogueModifierCatalog.draftChoices(
                        activeModifiers = current.activeModifiers,
                        floor = current.floor + 1,
                        count = current.draftChoiceCount(),
                        excludeIds = current.upgradeDraftOptions.map { it.id }.toSet(),
                    )
                    _game.update {
                        it.copy(
                            upgradeDraftOptions = freshDraft,
                            paidRerollsThisFloor = it.paidRerollsThisFloor + 1,
                        )
                    }
                    persistCurrentState(isUpgradeDraft = true)
                    _hapticCue.tryEmit(HapticCue.SELECT)
                    _toastMessage.tryEmit("Altar refreshed for $cost Sovereigns!")
                }
                .onFailure {
                    _toastMessage.tryEmit(it.message ?: "Could not refresh Altar.")
                }
        }
    }

    fun selectUpgradeAndAdvanceFloor(modifier: RogueModifier) {
        aiJob?.cancel()
        undoStack.clear()
        positionVisitCounts.clear()
        val current = _game.value
        val updatedMods = current.activeModifiers.toMutableMap().apply {
            put(modifier.id, ((get(modifier.id) ?: 0) + 1).coerceAtMost(modifier.maxStacks))
        }
        val aggregated = AggregatedModifiers.from(updatedMods)
        val nextFloor = current.floor + 1
        val nextBoardSize = RogueModifierCatalog.boardSizeFor(updatedMods)
        val nextBossModifiers = if (CheckersEngine.isBossFloor(nextFloor)) {
            RogueModifierCatalog.rollBossModifiers(nextFloor)
        } else {
            emptyMap()
        }
        val nextBoard = CheckersEngine.createInitialBoard(
            mode = GameMode.ROGUELIKE,
            floor = nextFloor,
            mods = aggregated,
            boardSize = nextBoardSize,
            bossMods = AggregatedModifiers.from(nextBossModifiers),
        )
        positionVisitCounts[CheckersAi.positionSignature(nextBoard, Player.RED)] = 1
        val legal = CheckersEngine.getLegalMoves(nextBoard, Player.RED, boardSize = nextBoardSize)
        val totalMult = RogueModifierCatalog.totalRewardMultiplier(updatedMods)
        val bonusTag = when {
            modifier.effect.extraBoardColumns > 0 ->
                " • ${nextBoardSize}×${nextBoardSize} • ×${"%.2f".format(totalMult)} Winnings"
            modifier.category == com.example.game.ModifierCategory.CURSE ->
                " • ×${"%.2f".format(totalMult)} Winnings"
            else -> ""
        }
        val floorSizeTag = if (nextBoardSize > CheckersEngine.BOARD_SIZE) " • ${nextBoardSize}×${nextBoardSize}" else ""
        val bossToast = if (nextBossModifiers.isNotEmpty()) {
            val names = nextBossModifiers.keys.mapNotNull { RogueModifierCatalog.getById(it)?.title }.joinToString(", ")
            " • Boss rolled: $names"
        } else ""
        _game.value = GameUiState(
            mode = GameMode.ROGUELIKE,
            board = nextBoard,
            turn = Player.RED,
            legalMoves = legal,
            floor = nextFloor,
            runScore = current.runScore,
            runTotalCaptures = current.runTotalCaptures,
            runCoinsEarned = current.runCoinsEarned,
            activeModifiers = updatedMods,
            winStreak = current.winStreak,
            paidRerollsThisFloor = 0,
            revivesRemaining = aggregated.reviveCount,
            bestCaptureCombo = current.bestCaptureCombo,
            statusBanner = if (nextBossModifiers.isNotEmpty()) {
                "Floor $nextFloor$floorSizeTag • ${CheckersEngine.getFloorTitle(nextFloor)} (${nextBossModifiers.size} relics!)"
            } else {
                "Floor $nextFloor$floorSizeTag • ${CheckersEngine.getFloorTitle(nextFloor)}"
            },
            boardSize = nextBoardSize,
            bossModifiers = nextBossModifiers,
        )
        persistCurrentState(isUpgradeDraft = false)
        _currentScreen.value = AppScreen.GAME
        _toastMessage.tryEmit("Bound ${modifier.title}!$bonusTag$bossToast")
    }

    fun undoLastMove() {
        val state = _game.value
        if (state.mode == GameMode.ROGUELIKE || state.isAiThinking || state.outcome != null) return
        val prev = undoStack.removeLastOrNull() ?: return
        positionVisitCounts.clear()
        positionVisitCounts[CheckersAi.positionSignature(prev.board, prev.turn)] = 1
        val prevLegal = CheckersEngine.getLegalMoves(prev.board, prev.turn, prev.forcedPieceId, boardSize = state.boardSize)
        val autoSingle = prevLegal.size == 1 && prevLegal.first().isCapture
        _game.update {
            it.copy(
                board = prev.board,
                turn = prev.turn,
                forcedPieceId = prev.forcedPieceId,
                selectedPieceId = if (autoSingle) prevLegal.first().pieceId else prev.forcedPieceId,
                legalMoves = prevLegal,
                matchScore = prev.matchScore,
                capturesThisMatch = prev.captures,
                noProgressPlies = prev.noProgressPlies,
                lastMoveFrom = null,
                lastMoveTo = null,
                undoAvailable = undoStack.isNotEmpty(),
                statusBanner = "Move undone",
            )
        }
        persistCurrentState(isUpgradeDraft = false)
    }

    fun onSquareTapped(row: Int, col: Int) {
        val state = _game.value
        if (state.outcome != null || state.isAiThinking) return
        if (state.mode.isVsAi && state.turn == Player.DARK) return

        val tappedPiece = state.board.firstOrNull { it.row == row && it.col == col }

        // If a piece is already selected, check if tapping a legal destination square
        if (state.selectedPieceId != null) {
            val matchingMove = state.legalMoves.firstOrNull {
                it.pieceId == state.selectedPieceId && it.toRow == row && it.toCol == col
            }
            if (matchingMove != null) {
                executeMove(matchingMove, saveUndo = state.mode != GameMode.ROGUELIKE)
                return
            }
        }

        // Otherwise try selecting a piece owned by the current player
        if (tappedPiece != null && tappedPiece.owner == state.turn) {
            val canSelect = state.legalMoves.any { it.pieceId == tappedPiece.id }
            if (canSelect) {
                _hapticCue.tryEmit(HapticCue.SELECT)
                _game.update { it.copy(selectedPieceId = tappedPiece.id, statusBanner = null) }
            } else {
                val mustJump = state.legalMoves.any { it.isCapture }
                if (mustJump) {
                    val onlyOne = state.legalMoves.size == 1
                    _game.update {
                        it.copy(
                            selectedPieceId = if (onlyOne) state.legalMoves.first().pieceId else it.selectedPieceId,
                            statusBanner = if (onlyOne) "Only one legal move — make the forced capture!" else "Capture is mandatory! Choose a glowing piece.",
                        )
                    }
                }
            }
        } else {
            if (state.forcedPieceId == null) {
                _game.update { it.copy(selectedPieceId = null) }
            }
        }
    }

    fun onPieceDragStart(pieceId: Int) {
        val state = _game.value
        if (state.outcome != null || state.isAiThinking) return
        if (state.mode.isVsAi && state.turn == Player.DARK) return
        if (state.legalMoves.any { it.pieceId == pieceId }) {
            if (state.selectedPieceId != pieceId) {
                _hapticCue.tryEmit(HapticCue.SELECT)
            }
            _game.update { it.copy(selectedPieceId = pieceId, statusBanner = null) }
        }
    }

    fun onPieceDrop(pieceId: Int, toRow: Int, toCol: Int) {
        val state = _game.value
        if (state.outcome != null || state.isAiThinking) return
        if (state.mode.isVsAi && state.turn == Player.DARK) return
        val matchingMove = state.legalMoves.firstOrNull {
            it.pieceId == pieceId && it.toRow == toRow && it.toCol == toCol
        }
        if (matchingMove != null) {
            executeMove(matchingMove, saveUndo = state.mode != GameMode.ROGUELIKE)
        }
    }

    private fun executeMove(move: CheckerMove, saveUndo: Boolean) {
        val current = _game.value
        if (saveUndo && current.turn == Player.RED) {
            undoStack.addLast(
                BoardSnapshot(
                    board = current.board,
                    turn = current.turn,
                    forcedPieceId = current.forcedPieceId,
                    matchScore = current.matchScore,
                    captures = current.capturesThisMatch,
                    noProgressPlies = current.noProgressPlies,
                )
            )
            while (undoStack.size > 20) undoStack.removeFirst()
        }

        val mods = if (current.mode == GameMode.ROGUELIKE) {
            AggregatedModifiers.from(current.activeModifiers)
        } else {
            AggregatedModifiers()
        }

        val isMultiJumpContinuation = current.forcedPieceId == move.pieceId
        val outcome = CheckersEngine.applyMove(
            board = current.board,
            move = move,
            mods = mods,
            playerCapturesSoFar = current.totalPlayerCapturesForHeal,
            revivesRemaining = current.revivesRemaining,
            isMultiJumpContinuation = isMultiJumpContinuation,
            emitEffects = true,
            boardSize = current.boardSize,
        )

        val nextNoProgress = if (outcome.wasCapture || outcome.crowned) 0 else current.noProgressPlies + 1
        val baseNextTurn = if (outcome.multiJumpAvailable) current.turn else current.turn.opponent()
        val baseNextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null

        // Thaw the player who just completed their turn (frozen pieces missed this turn)
        var resolvedBoard = if (baseNextTurn != current.turn) {
            CheckersEngine.thawPieces(outcome.board, current.turn)
        } else {
            outcome.board
        }
        var nextTurn = baseNextTurn
        var nextForced = baseNextForced
        var skippedFrozenTurn = false

        val newCaptures = current.capturesThisMatch + outcome.enemyCapturedCount
        val nextCombo: Int
        val nextBestCombo: Int
        val nextDarkCombo: Int
        val nextDarkBestCombo: Int
        val comboBonusScore: Int
        val comboBonusCoins: Int
        val nextComboPulse: Int
        val nextDarkComboPulse: Int
        var nextActiveComboOwner: Player? = current.activeComboOwner
        var comboHeldByGoodMove = false
        var comboBrokenByBlunder = false
        var brokenComboCount = 0
        val isLocalPvp = current.mode == GameMode.LOCAL_PVP
        if (current.turn == Player.RED) {
            nextDarkCombo = current.darkCaptureCombo
            nextDarkBestCombo = current.darkBestCaptureCombo
            nextDarkComboPulse = current.darkComboPulseCounter
            if (outcome.enemyCapturedCount > 0) {
                nextCombo = current.captureCombo + outcome.enemyCapturedCount
                nextBestCombo = maxOf(current.bestCaptureCombo, nextCombo)
                comboBonusScore = if (nextCombo >= 2) {
                    if (nextCombo >= 5) nextCombo * 30 else nextCombo * 20
                } else 0
                comboBonusCoins = if (nextCombo >= 2) {
                    if (nextCombo >= 5) 8 else 4
                } else 0
                nextComboPulse = current.comboPulseCounter + 1
                nextActiveComboOwner = Player.RED
            } else if (outcome.shieldBlocked) {
                nextCombo = current.captureCombo
                nextBestCombo = current.bestCaptureCombo
                comboBonusScore = 0
                comboBonusCoins = 0
                nextComboPulse = current.comboPulseCounter
            } else if (current.captureCombo > 0) {
                val isGood = CheckersAi.isGoodMove(
                    board = current.board,
                    move = move,
                    player = Player.RED,
                    forcedPieceId = current.forcedPieceId,
                    boardSize = current.boardSize,
                )
                if (isGood) {
                    nextCombo = current.captureCombo
                    comboHeldByGoodMove = true
                } else {
                    brokenComboCount = current.captureCombo
                    nextCombo = 0
                    comboBrokenByBlunder = true
                    if (isLocalPvp && nextActiveComboOwner == Player.RED) {
                        nextActiveComboOwner = if (nextDarkCombo > 0) Player.DARK else null
                    }
                }
                nextBestCombo = current.bestCaptureCombo
                comboBonusScore = 0
                comboBonusCoins = 0
                nextComboPulse = current.comboPulseCounter
            } else {
                nextCombo = 0
                nextBestCombo = current.bestCaptureCombo
                comboBonusScore = 0
                comboBonusCoins = 0
                nextComboPulse = current.comboPulseCounter
            }
        } else if (isLocalPvp) {
            nextCombo = current.captureCombo
            nextBestCombo = current.bestCaptureCombo
            nextComboPulse = current.comboPulseCounter
            if (outcome.enemyCapturedCount > 0) {
                nextDarkCombo = current.darkCaptureCombo + outcome.enemyCapturedCount
                nextDarkBestCombo = maxOf(current.darkBestCaptureCombo, nextDarkCombo)
                comboBonusScore = if (nextDarkCombo >= 2) {
                    if (nextDarkCombo >= 5) nextDarkCombo * 30 else nextDarkCombo * 20
                } else 0
                comboBonusCoins = 0
                nextDarkComboPulse = current.darkComboPulseCounter + 1
                nextActiveComboOwner = Player.DARK
            } else if (outcome.shieldBlocked) {
                nextDarkCombo = current.darkCaptureCombo
                nextDarkBestCombo = current.darkBestCaptureCombo
                comboBonusScore = 0
                comboBonusCoins = 0
                nextDarkComboPulse = current.darkComboPulseCounter
            } else if (current.darkCaptureCombo > 0) {
                val isGood = CheckersAi.isGoodMove(
                    board = current.board,
                    move = move,
                    player = Player.DARK,
                    forcedPieceId = current.forcedPieceId,
                    boardSize = current.boardSize,
                )
                if (isGood) {
                    nextDarkCombo = current.darkCaptureCombo
                    comboHeldByGoodMove = true
                } else {
                    brokenComboCount = current.darkCaptureCombo
                    nextDarkCombo = 0
                    comboBrokenByBlunder = true
                    if (nextActiveComboOwner == Player.DARK) {
                        nextActiveComboOwner = if (nextCombo > 0) Player.RED else null
                    }
                }
                nextDarkBestCombo = current.darkBestCaptureCombo
                comboBonusScore = 0
                comboBonusCoins = 0
                nextDarkComboPulse = current.darkComboPulseCounter
            } else {
                nextDarkCombo = 0
                nextDarkBestCombo = current.darkBestCaptureCombo
                comboBonusScore = 0
                comboBonusCoins = 0
                nextDarkComboPulse = current.darkComboPulseCounter
            }
        } else {
            nextCombo = current.captureCombo
            nextBestCombo = current.bestCaptureCombo
            nextDarkCombo = current.darkCaptureCombo
            nextDarkBestCombo = current.darkBestCaptureCombo
            comboBonusScore = 0
            comboBonusCoins = 0
            nextComboPulse = current.comboPulseCounter
            nextDarkComboPulse = current.darkComboPulseCounter
        }

        val newMatchScore = current.matchScore + outcome.bonusScore + comboBonusScore
        val newMatchComboScore = current.matchComboScore + comboBonusScore
        val newMatchComboCoins = current.matchComboCoins + comboBonusCoins
        val nextPlayerCapturesForHeal = if (current.turn == Player.RED && outcome.wasCapture && !outcome.shieldBlocked) {
            current.totalPlayerCapturesForHeal + 1
        } else {
            current.totalPlayerCapturesForHeal
        }
        val nextRevives = (current.revivesRemaining - outcome.revivedCount).coerceAtLeast(0)

        var (isOver, winner) = CheckersEngine.evaluateWinner(resolvedBoard, nextTurn, nextNoProgress, boardSize = current.boardSize)
        var nextLegal = if (isOver) emptyList() else CheckersEngine.getLegalMoves(resolvedBoard, nextTurn, nextForced, boardSize = current.boardSize)

        // If the next player has NO legal moves purely because all remaining pieces are frozen, thaw them and grant the turn back!
        if (!isOver && nextLegal.isEmpty() && nextForced == null && resolvedBoard.any { it.owner == nextTurn && it.frozenTurns > 0 }) {
            resolvedBoard = CheckersEngine.thawPieces(resolvedBoard, nextTurn)
            nextTurn = current.turn
            nextForced = null
            skippedFrozenTurn = true
            val recheck = CheckersEngine.evaluateWinner(resolvedBoard, nextTurn, nextNoProgress, boardSize = current.boardSize)
            isOver = recheck.first
            winner = recheck.second
            nextLegal = if (isOver) emptyList() else CheckersEngine.getLegalMoves(resolvedBoard, nextTurn, null, boardSize = current.boardSize)
        }

        val cue = when {
            outcome.shieldBlocked -> HapticCue.SHIELD_BREAK
            outcome.crowned -> HapticCue.CROWN
            outcome.wasCapture -> HapticCue.CAPTURE
            else -> HapticCue.MOVE
        }
        _hapticCue.tryEmit(cue)

        if (isYandereThemeActive() && !isOver) {
            when {
                current.turn == Player.RED && outcome.enemyCapturedCount > 0 -> {
                    emitRivalVoice(
                        RivalVoiceCue(
                            speaker = RivalSpeaker.PLAYER,
                            text = RivalVoiceBank.playerCaptureLine(nextCombo),
                            combo = nextCombo,
                            pieceId = outcome.movedPieceId,
                        ),
                    )
                }
                current.turn == Player.DARK && outcome.enemyCapturedCount > 0 -> {
                    emitRivalVoice(
                        RivalVoiceCue(
                            speaker = RivalSpeaker.OPPONENT,
                            text = RivalVoiceBank.opponentCaptureLine(),
                            pieceId = outcome.movedPieceId,
                        ),
                    )
                }
                current.turn == Player.RED && outcome.crowned -> {
                    emitRivalVoice(
                        RivalVoiceCue(
                            speaker = RivalSpeaker.PLAYER,
                            text = RivalVoiceBank.playerCrownLine(),
                            combo = 2,
                            pieceId = outcome.movedPieceId,
                        ),
                    )
                }
                current.turn == Player.DARK && outcome.crowned -> {
                    emitRivalVoice(
                        RivalVoiceCue(
                            speaker = RivalSpeaker.OPPONENT,
                            text = RivalVoiceBank.opponentCrownLine(),
                            pieceId = outcome.movedPieceId,
                        ),
                    )
                }
            }
        }

        val banner = when {
            skippedFrozenTurn -> "Foe frozen solid! Bonus turn!"
            outcome.revivedCount > 0 -> "Soul Revive raised a fallen piece!"
            outcome.kingCaptureReviveTriggered -> "Regicide Grace raised a fallen pawn!"
            outcome.crownSmiteCount > 0 && outcome.crowned -> "Crowned! Smote ${outcome.crownSmiteCount} foe(s)!"
            outcome.crownSmiteCount > 0 -> "Chain Lightning smote ${outcome.crownSmiteCount} foe(s)!"
            outcome.shieldBlocked -> "Ward deflected the jump!"
            outcome.emberKills > 1 -> "Pyre consumed ${outcome.emberKills} foes!"
            outcome.emberKills == 1 -> "Pyre blasted an adjacent foe!"
            outcome.frozenCount > 0 -> "Frostbite froze ${outcome.frozenCount} foe(s)!"
            outcome.summonedCount > 0 -> "Raised ${outcome.summonedCount} pawn(s) on the back rank!"
            outcome.thornTriggered -> "Thorn Mail struck back!"
            current.turn == Player.RED && outcome.enemyCapturedCount > 0 && nextCombo >= 8 ->
                (if (isLocalPvp) "P1 MYTHIC ${nextCombo}× COMBO! +$comboBonusScore" else "MYTHIC ${nextCombo}× COMBO! +$comboBonusScore • +${comboBonusCoins}¢")
            current.turn == Player.RED && outcome.enemyCapturedCount > 0 && nextCombo >= 5 ->
                (if (isLocalPvp) "P1 RAMPAGE ${nextCombo}× COMBO! +$comboBonusScore" else "RAMPAGE ${nextCombo}× COMBO! +$comboBonusScore • +${comboBonusCoins}¢")
            current.turn == Player.RED && outcome.enemyCapturedCount > 0 && nextCombo >= 3 ->
                (if (isLocalPvp) "P1 ${nextCombo}× COMBO! +$comboBonusScore" else "${nextCombo}× COMBO! +$comboBonusScore • +${comboBonusCoins}¢")
            isLocalPvp && current.turn == Player.DARK && outcome.enemyCapturedCount > 0 && nextDarkCombo >= 8 -> "P2 MYTHIC ${nextDarkCombo}× COMBO! +$comboBonusScore"
            isLocalPvp && current.turn == Player.DARK && outcome.enemyCapturedCount > 0 && nextDarkCombo >= 5 -> "P2 RAMPAGE ${nextDarkCombo}× COMBO! +$comboBonusScore"
            isLocalPvp && current.turn == Player.DARK && outcome.enemyCapturedCount > 0 && nextDarkCombo >= 3 -> "P2 ${nextDarkCombo}× COMBO! +$comboBonusScore"
            outcome.crowned -> "Crowned a Regent!"
            outcome.multiJumpAvailable -> "Chain jump available!"
            comboHeldByGoodMove && isLocalPvp -> {
                val tag = if (current.turn == Player.RED) "P1" else "P2"
                val held = if (current.turn == Player.RED) nextCombo else nextDarkCombo
                "$tag good move — ${held}× combo held!"
            }
            comboHeldByGoodMove -> "Good move — ${nextCombo}× combo held!"
            comboBrokenByBlunder && isLocalPvp -> {
                val tag = if (current.turn == Player.RED) "P1" else "P2"
                "$tag blunder — ${brokenComboCount}× combo broken"
            }
            comboBrokenByBlunder -> "Blunder — ${brokenComboCount}× combo broken"
            else -> null
        }

        val shouldShake = outcome.shieldBlocked || outcome.emberKills > 0 || outcome.thornTriggered ||
            outcome.crownSmiteCount > 0 || outcome.enemyCapturedCount > 1 ||
            (current.turn == Player.RED && nextCombo >= 2 && outcome.enemyCapturedCount > 0) ||
            (isLocalPvp && current.turn == Player.DARK && nextDarkCombo >= 2 && outcome.enemyCapturedCount > 0)

        if (outcome.wasCapture || outcome.crowned) {
            positionVisitCounts.clear()
        }
        val nextPosSig = CheckersAi.positionSignature(resolvedBoard, nextTurn)
        val nextPosCount = (positionVisitCounts[nextPosSig] ?: 0) + 1
        positionVisitCounts[nextPosSig] = nextPosCount

        val nextIsHumanTurn = !(current.mode.isVsAi && nextTurn == Player.DARK)
        val autoSingleForced = !isOver && nextIsHumanTurn && nextLegal.size == 1 && nextLegal.first().isCapture
        val nextSelectedId = if (autoSingleForced) nextLegal.first().pieceId else nextForced

        val finalBanner = banner ?: when {
            autoSingleForced -> "Only move available — forced capture!"
            else -> null
        }

        _game.update {
            it.copy(
                board = resolvedBoard,
                turn = nextTurn,
                selectedPieceId = nextSelectedId,
                forcedPieceId = nextForced,
                legalMoves = nextLegal,
                lastMoveFrom = SquarePos(move.fromRow, move.fromCol),
                lastMoveTo = SquarePos(move.toRow, move.toCol),
                matchScore = newMatchScore,
                matchComboScore = newMatchComboScore,
                matchComboCoins = newMatchComboCoins,
                capturesThisMatch = newCaptures,
                totalPlayerCapturesForHeal = nextPlayerCapturesForHeal,
                captureCombo = nextCombo,
                bestCaptureCombo = nextBestCombo,
                comboPulseCounter = nextComboPulse,
                lastComboBonusScore = if (current.turn == Player.RED && outcome.enemyCapturedCount > 0) comboBonusScore else it.lastComboBonusScore,
                lastComboBonusCoins = if (current.turn == Player.RED && outcome.enemyCapturedCount > 0) comboBonusCoins else it.lastComboBonusCoins,
                darkCaptureCombo = nextDarkCombo,
                darkBestCaptureCombo = nextDarkBestCombo,
                darkComboPulseCounter = nextDarkComboPulse,
                darkLastComboBonusScore = if (isLocalPvp && current.turn == Player.DARK && outcome.enemyCapturedCount > 0) comboBonusScore else it.darkLastComboBonusScore,
                darkLastComboBonusCoins = if (isLocalPvp && current.turn == Player.DARK && outcome.enemyCapturedCount > 0) comboBonusCoins else it.darkLastComboBonusCoins,
                activeComboOwner = nextActiveComboOwner,
                revivesRemaining = nextRevives,
                noProgressPlies = nextNoProgress,
                activeEffects = it.activeEffects + outcome.effects,
                shakeCounter = if (shouldShake) it.shakeCounter + 1 else it.shakeCounter,
                undoAvailable = undoStack.isNotEmpty() && it.mode != GameMode.ROGUELIKE,
                statusBanner = finalBanner,
            )
        }

        if (current.mode == GameMode.ROGUELIKE && current.turn == Player.RED && nextCombo >= 3) {
            checkComboAchievements(nextCombo)
        }

        if (outcome.effects.isNotEmpty()) {
            val effectIds = outcome.effects.map { it.id }.toSet()
            viewModelScope.launch {
                delay(940L)
                _game.update { st ->
                    st.copy(activeEffects = st.activeEffects.filterNot { eff -> eff.id in effectIds })
                }
            }
        }

        if (isOver) {
            handleGameOver(winner)
            return
        }

        persistCurrentState(isUpgradeDraft = false)

        if (current.mode.isVsAi && nextTurn == Player.DARK) {
            scheduleAiMove()
        }
    }

    private fun scheduleAiMove() {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _game.update { it.copy(isAiThinking = true) }
            delay(460L)
            val snapshot = _game.value
            if (snapshot.outcome != null || snapshot.turn != Player.DARK) {
                _game.update { it.copy(isAiThinking = false) }
                return@launch
            }
            val currentSig = CheckersAi.positionSignature(snapshot.board, Player.DARK)
            val repeats = positionVisitCounts[currentSig] ?: 1
            val concessionReason = withContext(Dispatchers.Default) {
                CheckersAi.evaluateCpuConcession(
                    board = snapshot.board,
                    aiPlayer = Player.DARK,
                    forcedPieceId = snapshot.forcedPieceId,
                    noProgressPlies = snapshot.noProgressPlies,
                    positionRepeats = repeats,
                    boardSize = snapshot.boardSize,
                )
            }
            if (concessionReason != null && _game.value.outcome == null) {
                _game.update { it.copy(isAiThinking = false, statusBanner = concessionReason) }
                handleGameOver(Player.RED, aiConcededReason = concessionReason)
                return@launch
            }
            val move = withContext(Dispatchers.Default) {
                CheckersAi.chooseMove(
                    board = snapshot.board,
                    aiPlayer = Player.DARK,
                    mode = snapshot.mode,
                    floor = snapshot.floor,
                    forcedPieceId = snapshot.forcedPieceId,
                    boardSize = snapshot.boardSize,
                )
            }
            _game.update { it.copy(isAiThinking = false) }
            if (move != null && _game.value.outcome == null) {
                executeMove(move, saveUndo = false)
            }
        }
    }

    private fun handleGameOver(winner: Player?, aiConcededReason: String? = null) {
        val state = _game.value
        val mods = if (state.mode == GameMode.ROGUELIKE) {
            AggregatedModifiers.from(state.activeModifiers)
        } else {
            AggregatedModifiers()
        }
        val isRawDraw = winner == null
        val drawAwardedAsWin = isRawDraw && (state.mode.isVsAi || (state.mode == GameMode.ROGUELIKE && mods.drawCountsAsWin))
        val playerWon = winner == Player.RED || drawAwardedAsWin
        val isDraw = isRawDraw && !playerWon
        val resolvedConcededReason = aiConcededReason ?: if (isRawDraw && state.mode.isVsAi) {
            "Stalemate forced against CPU — victory declared!"
        } else {
            null
        }

        val nextWinStreak = when {
            state.mode == GameMode.ROGUELIKE && playerWon -> state.winStreak + 1
            state.mode == GameMode.ROGUELIKE && !playerWon -> 0
            playerWon -> state.winStreak + 1
            else -> 0
        }

        val modeMult = when (state.mode) {
            GameMode.ROGUELIKE -> 1.0 + (state.floor - 1) * 0.35
            GameMode.AI_HARD -> 1.6
            GameMode.AI_MEDIUM -> 1.25
            GameMode.AI_EASY -> 1.0
            GameMode.LOCAL_PVP -> 0.5
        }

        // Consecutive wins bonus (scales with streak)
        val streakBonusScore = if (playerWon) nextWinStreak * 150 else 0
        val streakBonusCoins = if (playerWon) nextWinStreak * 12 else 0

        // Combo bonus accumulated during the match
        val comboBonusScore = state.matchComboScore
        val comboBonusCoins = state.matchComboCoins

        // Curse + Grand Board multiplier (multiplies ALL winnings in Crypt Run!)
        val curseStacks = if (state.mode == GameMode.ROGUELIKE) state.activeCurseStacks() else 0
        val curseMultiplier = if (state.mode == GameMode.ROGUELIKE) state.activeCurseMultiplier() else 1.0
        val boardBonusStacks = if (state.mode == GameMode.ROGUELIKE) state.activeBoardBonusStacks() else 0
        val boardBonusPct = if (state.mode == GameMode.ROGUELIKE) state.activeBoardBonusPct() else 0
        val totalMultiplier = if (state.mode == GameMode.ROGUELIKE) state.activeRewardMultiplier() else 1.0

        val isBossVictory = playerWon && state.mode == GameMode.ROGUELIKE && CheckersEngine.isBossFloor(state.floor)
        val baseWinScore = when {
            playerWon -> (500 * modeMult).toInt() + (if (isBossVictory) 350 else 0)
            isDraw -> 150
            else -> 0
        }
        val rawMatchScore = state.matchScore + baseWinScore + streakBonusScore
        val finalMatchScore = (rawMatchScore * totalMultiplier).toInt()

        val baseCoins = when {
            playerWon -> (55 + state.capturesThisMatch * 10 + state.floor * 25 + (if (isBossVictory) 60 else 0)) *
                (if (state.mode == GameMode.AI_HARD) 1.5 else 1.0)
            isDraw -> 25.0 + state.capturesThisMatch * 5
            else -> 15.0 + state.capturesThisMatch * 4
        }
        val rawCoins = baseCoins + comboBonusCoins + streakBonusCoins
        val finalCoins = (rawCoins * totalMultiplier).toInt().coerceAtLeast(10)

        val newRunScore = if (state.mode == GameMode.ROGUELIKE) state.runScore + finalMatchScore else finalMatchScore
        val newRunCaptures = if (state.mode == GameMode.ROGUELIKE) state.runTotalCaptures + state.capturesThisMatch else state.capturesThisMatch
        val newRunCoins = if (state.mode == GameMode.ROGUELIKE) state.runCoinsEarned + finalCoins else finalCoins
        val isFinalRunLoss = state.mode == GameMode.ROGUELIKE && !playerWon

        _hapticCue.tryEmit(if (playerWon) HapticCue.WIN else HapticCue.LOSE)
        if (isYandereThemeActive() && !isDraw) {
            val winnerOwner = if (playerWon) Player.RED else Player.DARK
            val speakerPieceId = state.board.firstOrNull { it.owner == winnerOwner && it.isKing }?.id
                ?: state.board.firstOrNull { it.owner == winnerOwner }?.id
            emitRivalVoice(
                RivalVoiceCue(
                    speaker = if (playerWon) RivalSpeaker.PLAYER else RivalSpeaker.OPPONENT,
                    text = if (playerWon) RivalVoiceBank.winLine() else RivalVoiceBank.loseLine(),
                    combo = if (playerWon) 6 else 0,
                    pieceId = speakerPieceId,
                ),
            )
        }

        val outcomeInfo = GameOutcomeInfo(
            winner = if (playerWon && isRawDraw) Player.RED else winner,
            mode = state.mode,
            floor = state.floor,
            matchScore = finalMatchScore,
            runScore = newRunScore,
            coinsEarned = finalCoins,
            captures = state.capturesThisMatch,
            isFinalRunLoss = isFinalRunLoss,
            comboBonusScore = comboBonusScore,
            comboBonusCoins = comboBonusCoins,
            winStreak = nextWinStreak,
            streakBonusScore = streakBonusScore,
            streakBonusCoins = streakBonusCoins,
            curseStacks = curseStacks,
            curseMultiplier = curseMultiplier,
            boardBonusStacks = boardBonusStacks,
            boardBonusPct = boardBonusPct,
            boardSize = state.boardSize,
            totalMultiplier = totalMultiplier,
            aiConcededReason = resolvedConcededReason,
        )

        val preRolledDraft = if (state.mode == GameMode.ROGUELIKE && playerWon) {
            RogueModifierCatalog.draftChoices(
                activeModifiers = state.activeModifiers,
                floor = state.floor + 1,
                count = state.draftChoiceCount(),
            )
        } else {
            emptyList()
        }
        val initialRerolls = (1 + mods.draftRerolls).coerceAtLeast(1)

        _game.update {
            it.copy(
                matchScore = finalMatchScore,
                runScore = newRunScore,
                runTotalCaptures = newRunCaptures,
                runCoinsEarned = newRunCoins,
                winStreak = nextWinStreak,
                upgradeDraftOptions = preRolledDraft,
                draftRerollsRemaining = initialRerolls,
                paidRerollsThisFloor = 0,
                outcome = outcomeInfo,
                isAiThinking = false,
                selectedPieceId = null,
            )
        }

        if (state.mode == GameMode.ROGUELIKE && playerWon) {
            persistCurrentState(isUpgradeDraft = true)
        } else {
            clearSavedMode(state.mode)
        }

        val profile = currentProfileOrDefault()
        val newlyUnlocked = evaluateAndPersistAchievements(
            mode = state.mode,
            playerWon = playerWon,
            floor = state.floor,
            runScore = newRunScore,
            capturesThisMatch = state.capturesThisMatch,
            activeModifierStacks = state.activeModifiers.values.sum(),
            totalWinsAfterMatch = profile.totalWins + if (playerWon) 1L else 0L,
        )
        val boardRewards = newlyUnlocked.mapNotNull { it.rewardBoardSkinId }
        val pieceRewards = newlyUnlocked.mapNotNull { it.rewardPieceSkinId }

        viewModelScope.launch {
            repository.recordMatchResult(
                mode = state.mode,
                won = playerWon,
                draw = isDraw,
                score = newRunScore.toLong(),
                floor = state.floor.toLong(),
                coinsEarned = finalCoins.toLong(),
                captures = state.capturesThisMatch.toLong(),
                profile = profile,
            ).onFailure {
                _toastMessage.tryEmit("Could not save match record on this device.")
            }
            if (boardRewards.isNotEmpty() || pieceRewards.isNotEmpty()) {
                repository.grantAchievementSkins(
                    boardSkinIds = boardRewards,
                    pieceSkinIds = pieceRewards,
                    currentProfile = profile,
                )
            }
        }
    }

    private fun evaluateAndPersistAchievements(
        mode: GameMode,
        playerWon: Boolean,
        floor: Int,
        runScore: Int,
        capturesThisMatch: Int,
        activeModifierStacks: Int,
        totalWinsAfterMatch: Long,
    ): List<AchievementDef> {
        val current = _achievementProgress.value
        val updatedAiModes = if (playerWon && mode in listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD)) {
            current.beatenAiModes + mode
        } else {
            current.beatenAiModes
        }

        val candidates = mutableListOf<String>()
        if (playerWon && mode == GameMode.ROGUELIKE) {
            if (floor >= 1) candidates += "first_crypt_clear"
            if (floor >= 3) candidates += "rogue_floor_3"
            if (floor >= 5) candidates += "rogue_floor_5"
            if (floor >= 8) candidates += "rogue_floor_8"
            if (activeModifierStacks >= 5) candidates += "relic_hoarder"
        }
        if (mode == GameMode.ROGUELIKE && runScore >= 5000) {
            candidates += "rogue_score_5000"
        }
        if (playerWon) {
            when (mode) {
                GameMode.AI_EASY -> candidates += "ai_easy_win"
                GameMode.AI_MEDIUM -> candidates += "ai_medium_win"
                GameMode.AI_HARD -> candidates += "ai_hard_win"
                else -> Unit
            }
        }
        if (updatedAiModes.containsAll(listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD))) {
            candidates += "ai_trifecta"
        }
        if (capturesThisMatch >= 10) {
            candidates += "capture_master"
        }
        if (totalWinsAfterMatch >= 10L) {
            candidates += "veteran_10"
        }

        val newlyUnlockedIds = candidates.filterNot { it in current.unlockedIds }.distinct()
        if (newlyUnlockedIds.isEmpty() && updatedAiModes == current.beatenAiModes) {
            return emptyList()
        }

        val updatedProgress = AchievementProgress(
            unlockedIds = current.unlockedIds + newlyUnlockedIds,
            beatenAiModes = updatedAiModes,
        )
        achievementStore.save(updatedProgress)
        _achievementProgress.value = updatedProgress

        val defs = newlyUnlockedIds.mapNotNull(AchievementCatalog::getById)
        if (defs.size == 1) {
            val d = defs.first()
            val rewardNote = if (d.isSecretReward) " Secret animated skin unlocked!" else ""
            _toastMessage.tryEmit("Achievement: ${d.title}!$rewardNote")
        } else if (defs.size > 1) {
            val hasSecret = defs.any { it.isSecretReward }
            val rewardNote = if (hasSecret) " Check Unlocks for secret animated skin(s)!" else ""
            _toastMessage.tryEmit("Unlocked ${defs.size} achievements!$rewardNote")
        }
        return defs
    }

    private fun checkComboAchievements(combo: Int) {
        val current = _achievementProgress.value
        val candidates = mutableListOf<String>()
        if (combo >= 3) candidates += "combo_3_chain"
        if (combo >= 5) candidates += "combo_5_chain"
        if (combo >= 8) candidates += "combo_8_chain"
        val newlyUnlockedIds = candidates.filterNot { it in current.unlockedIds }.distinct()
        if (newlyUnlockedIds.isEmpty()) return

        val updated = current.copy(unlockedIds = current.unlockedIds + newlyUnlockedIds)
        achievementStore.save(updated)
        _achievementProgress.value = updated

        val defs = newlyUnlockedIds.mapNotNull(AchievementCatalog::getById)
        val comboRewards = defs.mapNotNull { it.rewardComboSkinId }
        if (comboRewards.isNotEmpty()) {
            val nextSkins = _comboSkinState.value.copy(
                unlockedIds = _comboSkinState.value.unlockedIds + comboRewards,
            )
            comboSkinStore.save(nextSkins)
            _comboSkinState.value = nextSkins
        }
        if (defs.size == 1) {
            _toastMessage.tryEmit("Achievement: ${defs.first().title}! Secret animated combo meter unlocked!")
        } else {
            _toastMessage.tryEmit("Unlocked ${defs.size} combo achievements & secret animated meters!")
        }
    }

    private fun persistCurrentState(isUpgradeDraft: Boolean) {
        val st = _game.value
        val snapshot = SavedGameSnapshot(
            mode = st.mode,
            isUpgradeDraft = isUpgradeDraft,
            board = st.board,
            turn = st.turn,
            forcedPieceId = st.forcedPieceId,
            lastMoveFrom = st.lastMoveFrom,
            lastMoveTo = st.lastMoveTo,
            floor = st.floor,
            runScore = st.runScore,
            matchScore = st.matchScore,
            capturesThisMatch = st.capturesThisMatch,
            runTotalCaptures = st.runTotalCaptures,
            runCoinsEarned = st.runCoinsEarned,
            noProgressPlies = st.noProgressPlies,
            activeModifiers = st.activeModifiers,
            upgradeDraftOptionIds = st.upgradeDraftOptions.map { it.id },
            draftRerollsRemaining = st.draftRerollsRemaining,
            paidRerollsThisFloor = st.paidRerollsThisFloor,
            winStreak = st.winStreak,
            matchComboScore = st.matchComboScore,
            matchComboCoins = st.matchComboCoins,
            revivesRemaining = st.revivesRemaining,
            totalPlayerCapturesForHeal = st.totalPlayerCapturesForHeal,
            captureCombo = st.captureCombo,
            bestCaptureCombo = st.bestCaptureCombo,
            undoStack = undoStack.toList(),
            savedAtMillis = System.currentTimeMillis(),
            boardSize = st.boardSize,
            bossModifiers = st.bossModifiers,
            darkCaptureCombo = st.darkCaptureCombo,
            darkBestCaptureCombo = st.darkBestCaptureCombo,
            activeComboOwner = st.activeComboOwner,
        )
        savedGameStore.save(snapshot)
        _savedGames.update { it + (st.mode to snapshot) }
    }

    private fun clearSavedMode(mode: GameMode) {
        savedGameStore.clear(mode)
        _savedGames.update { it - mode }
    }

    override fun onCleared() {
        aiJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val TAG = "RogueCheckersVM"
        const val YANDERE_BOARD_ID = "yandere_heart"
        const val YANDERE_PIECE_ID = "yandere_heart_pieces"
        const val YANDERE_COMBO_ID = "combo_yandere_heart"
        const val YANDERE_MUSIC_ID = "music_yandere_heart"
    }
}
