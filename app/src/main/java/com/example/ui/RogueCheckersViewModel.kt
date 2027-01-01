package com.example.ui

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.achievements.AchievementCatalog
import com.example.achievements.AchievementDef
import com.example.achievements.AchievementProgress
import com.example.achievements.AchievementStore
import com.example.audio.RivalCutInEvent
import com.example.audio.RivalMood
import com.example.audio.RivalSpeaker
import com.example.audio.RivalUiReactionEvent
import com.example.audio.RivalUiTrigger
import com.example.audio.RivalVoiceBank
import com.example.audio.RivalVoiceCue
import com.example.audio.armorBreakStageForLosses
import com.example.data.AccountCacheManager
import com.example.data.AccountFrameState
import com.example.data.AccountFrameStore
import com.example.data.ComboSkinState
import com.example.data.ComboSkinStore
import com.example.data.LeaderboardEntry
import com.example.data.LocalGameRepository
import com.example.data.MatchRecord
import com.example.data.MusicTrackState
import com.example.data.MusicTrackStore
import com.example.data.RivalSkinState
import com.example.data.RivalSkinStore
import com.example.data.RogueCheckersRepository
import com.example.data.SavedGameSnapshot
import com.example.data.SavedGameStore
import com.example.data.UserProfile
import com.example.data.WaifuGachaState
import com.example.data.WaifuGachaStore
import com.example.game.AccountFrame
import com.example.game.AccountFrameCatalog
import com.example.game.AggregatedModifiers
import com.example.game.BattleTransitionEvent
import com.example.game.BattleTransitionFactory
import com.example.game.BoardEffect
import com.example.game.BoardSkin
import com.example.game.BossWaveTransitionEvent
import com.example.game.EffectType
import com.example.game.OpeningBlastStep
import com.example.game.SmiteStrikeStep
import com.example.game.CheckerMove
import com.example.game.CheckerPiece
import com.example.game.CheckersAi
import com.example.game.CheckersEngine
import com.example.game.ChessPieceType
import com.example.game.ComboSkin
import com.example.game.ComboSkinCatalog
import com.example.game.CutInDisplayMode
import com.example.game.GameMode
import com.example.game.GameOutcomeInfo
import com.example.game.MusicTrack
import com.example.game.MusicTrackCatalog
import com.example.game.PieceSkin
import com.example.game.Player
import com.example.game.RealmTransitionKind
import com.example.game.RoguelikeScaling
import com.example.game.RivalSide
import com.example.game.RivalSkin
import com.example.game.RivalSkinCatalog
import com.example.game.ActiveEncounter
import com.example.game.BossGimmickState
import com.example.game.BossGimmickType
import com.example.game.EncounterType
import com.example.game.ForgeActionKind
import com.example.game.MerchantOfferKind
import com.example.game.ModifierSynergies
import com.example.game.RealmBossGimmickEngine
import com.example.game.RealmEncounterCatalog
import com.example.game.RogueModifier
import com.example.game.RogueModifierCatalog
import com.example.game.SkinCatalog
import com.example.game.SpecialTile
import com.example.game.SpecialTileSystem
import com.example.game.SpecialTileType
import com.example.game.SquarePos
import com.example.game.SynergyResonance
import com.example.game.TemporaryPact
import com.example.game.TowerClimbEvent
import com.example.game.UpgradeRarity
import com.example.game.WaifuCard
import com.example.game.WaifuCardCatalog
import com.example.game.WaifuPullResult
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
import kotlinx.coroutines.flow.firstOrNull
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
    GACHA_BINDER,
    EULA,
    GAME,
    UPGRADE_DRAFT,
    ENCOUNTER,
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
    val enemyCapturesForRegen: Int = 0,
    val aiDifficulty: GameMode = GameMode.AI_MEDIUM,
    val playerLossesThisMatch: Int = 0,
    val turnJumpCount: Int = 0,
    val kingsCapturedThisMatch: Int = 0,
    val darkCapturesThisMatch: Int = 0,
    val revivedThisMatch: Boolean = false,
    val crownsThisMatch: Int = 0,
    val waifuLootBonusPct: Int = 0,
    val waifuAltarExtraChoices: Int = 0,
    val bossWave: Int = 1,
    val totalBossWaves: Int = 1,
    val wave1MatchScore: Int = 0,
    val wave1CoinsEarned: Int = 0,
    val wave1Captures: Int = 0,
    val isOpeningSequenceActive: Boolean = false,
    val isResolvingEffectSequence: Boolean = false,
    val specialTiles: List<SpecialTile> = emptyList(),
    val bossGimmickState: BossGimmickState = BossGimmickState(),
    val temporaryPacts: List<TemporaryPact> = emptyList(),
    val activeEncounter: ActiveEncounter? = null,
    val startingArmyWardBonus: Int = 0,
    val startingArmyThornBonus: Boolean = false,
    val extraDraftRerollTokens: Int = 0,
) {
    fun paidRerollCost(): Int {
        val mods = AggregatedModifiers.from(activeModifiers)
        val raw = BASE_PAID_REROLL_COST + paidRerollsThisFloor * PAID_REROLL_STEP - mods.rerollCostDiscount
        return raw.coerceAtLeast(MIN_PAID_REROLL_COST)
    }

    fun draftChoiceCount(): Int {
        val mods = AggregatedModifiers.from(activeModifiers)
        return (3 + mods.altarExtraChoices + waifuAltarExtraChoices).coerceIn(3, 5)
    }

    fun activeCurseStacks(): Int = RogueModifierCatalog.countCurseStacks(activeModifiers)

    fun activeCurseMultiplier(): Double = RogueModifierCatalog.curseMultiplier(activeModifiers)

    fun activeBoardBonusStacks(): Int = AggregatedModifiers.from(activeModifiers).extraBoardColumns

    fun activePactBonusPct(): Int = temporaryPacts.sumOf { it.rewardBonusPct }

    fun activeBoardBonusPct(): Int =
        AggregatedModifiers.from(activeModifiers).rewardBonusPct + waifuLootBonusPct + activePactBonusPct()

    fun activeAscensionBonusPct(): Int = RoguelikeScaling.ascensionRewardBonusPct(floor)

    fun activeAscensionLabel(): String = RoguelikeScaling.forFloor(floor).shortBadge

    fun activeRewardMultiplier(): Double =
        RogueModifierCatalog.totalRewardMultiplier(activeModifiers, floor) *
            (1.0 + (waifuLootBonusPct + activePactBonusPct()) / 100.0)

    fun activeSynergies(): Set<SynergyResonance> = ModifierSynergies.activeResonances(activeModifiers)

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
    private val rivalSkinStore: RivalSkinStore? = null,
    private val appContext: android.content.Context? = null,
    private val accountFrameStore: AccountFrameStore? = null,
    private val waifuGachaStore: WaifuGachaStore? = null,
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

    private val _accountFrameState = MutableStateFlow(accountFrameStore?.load() ?: AccountFrameState())
    val accountFrameState: StateFlow<AccountFrameState> = _accountFrameState.asStateFlow()

    private val _rivalSkinState = MutableStateFlow(
        if (rivalSkinStore != null && appContext != null) rivalSkinStore.load(appContext) else RivalSkinState(),
    )
    val rivalSkinState: StateFlow<RivalSkinState> = _rivalSkinState.asStateFlow()

    private val _waifuGachaState = MutableStateFlow(waifuGachaStore?.load() ?: WaifuGachaState())
    val waifuGachaState: StateFlow<WaifuGachaState> = _waifuGachaState.asStateFlow()

    private val _lastPullResults = MutableStateFlow<List<WaifuPullResult>>(emptyList())
    val lastPullResults: StateFlow<List<WaifuPullResult>> = _lastPullResults.asStateFlow()

    private var isPullingWaifu = false

    private fun persistAccountCacheNow(savedAtMillis: Long = System.currentTimeMillis()) {
        val ctx = appContext ?: return
        if (!AccountCacheManager.hasMeaningfulLocalProgress(ctx)) return
        AccountCacheManager.saveAccountCacheSync(
            context = ctx,
            avatarStore = null,
            savedAtMillis = savedAtMillis,
        )
    }

    private val _activeCutIn = MutableStateFlow<RivalCutInEvent?>(null)
    val activeCutIn: StateFlow<RivalCutInEvent?> = _activeCutIn.asStateFlow()

    private val _activeBattleTransition = MutableStateFlow<BattleTransitionEvent?>(null)
    val activeBattleTransition: StateFlow<BattleTransitionEvent?> = _activeBattleTransition.asStateFlow()

    private val _activeTowerClimb = MutableStateFlow<TowerClimbEvent?>(null)
    val activeTowerClimb: StateFlow<TowerClimbEvent?> = _activeTowerClimb.asStateFlow()

    private val _activeBossWaveTransition = MutableStateFlow<BossWaveTransitionEvent?>(null)
    val activeBossWaveTransition: StateFlow<BossWaveTransitionEvent?> = _activeBossWaveTransition.asStateFlow()

    private val _activeUiReaction = MutableStateFlow<RivalUiReactionEvent?>(null)
    val activeUiReaction: StateFlow<RivalUiReactionEvent?> = _activeUiReaction.asStateFlow()

    private var lastUiReactionAtMs: Long = 0L

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private var hasReconciledProfileAchievements = false

    private val undoStack = ArrayDeque<BoardSnapshot>()
    private val positionVisitCounts = mutableMapOf<String, Int>()
    private var aiJob: Job? = null
    private var openingSequenceJob: Job? = null
    private var effectSequenceJob: Job? = null
    private var pendingOpeningFinalBoard: List<CheckerPiece>? = null
    private var uiEffectIdSeq = 900_000_000L

    private fun cancelSequenceJobs(restorePendingState: Boolean = false) {
        val pendingFinal = pendingOpeningFinalBoard
        openingSequenceJob?.cancel()
        openingSequenceJob = null
        effectSequenceJob?.cancel()
        effectSequenceJob = null
        pendingOpeningFinalBoard = null
        if (restorePendingState) {
            _game.update { st ->
                val targetBoard = if (pendingFinal != null && st.outcome == null) pendingFinal else st.board
                val safeForced = st.forcedPieceId?.takeIf { fid ->
                    CheckersEngine.getLegalMoves(targetBoard, st.turn, fid, boardSize = st.boardSize).isNotEmpty()
                }
                val restoredLegal = if (st.outcome != null) {
                    emptyList()
                } else {
                    CheckersEngine.getLegalMoves(targetBoard, st.turn, safeForced, boardSize = st.boardSize)
                }
                st.copy(
                    board = targetBoard,
                    forcedPieceId = safeForced,
                    legalMoves = if (st.isOpeningSequenceActive || st.isResolvingEffectSequence || st.legalMoves.isEmpty()) restoredLegal else st.legalMoves,
                    isOpeningSequenceActive = false,
                    isResolvingEffectSequence = false,
                )
            }
        } else {
            _game.update { st ->
                if (st.isOpeningSequenceActive || st.isResolvingEffectSequence) {
                    st.copy(isOpeningSequenceActive = false, isResolvingEffectSequence = false)
                } else st
            }
        }
    }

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
        if (_currentScreen.value == AppScreen.GAME && screen != AppScreen.GAME && screen != AppScreen.UPGRADE_DRAFT && screen != AppScreen.ENCOUNTER) {
            aiJob?.cancel()
            aiJob = null
            cancelSequenceJobs(restorePendingState = true)
            _game.update { if (it.isAiThinking) it.copy(isAiThinking = false) else it }
        }
        val prev = _currentScreen.value
        _currentScreen.value = screen
        if (prev != screen && isYandereThemeActive()) {
            when (screen) {
                AppScreen.HOME -> emitUiReaction(RivalUiTrigger.HOME_GREET)
                AppScreen.SKINS -> emitUiReaction(RivalUiTrigger.SKINS_BROWSE)
                AppScreen.ACHIEVEMENTS, AppScreen.GRIMOIRE, AppScreen.GACHA_BINDER, AppScreen.LEADERBOARD, AppScreen.EULA ->
                    emitUiReaction(RivalUiTrigger.MENU_PEEK)
                AppScreen.GAME -> emitUiReaction(RivalUiTrigger.PLAY_MODE_PICK, force = true)
                else -> Unit
            }
        }
    }

    fun navigateBack() {
        when (_currentScreen.value) {
            AppScreen.GAME, AppScreen.UPGRADE_DRAFT, AppScreen.ENCOUNTER -> {
                aiJob?.cancel()
                aiJob = null
                cancelSequenceJobs(restorePendingState = true)
                _game.update { if (it.isAiThinking) it.copy(isAiThinking = false) else it }
                _activeBattleTransition.value = null
                _activeTowerClimb.value = null
                _currentScreen.value = AppScreen.HOME
            }
            AppScreen.SKINS, AppScreen.LEADERBOARD, AppScreen.ACHIEVEMENTS, AppScreen.GRIMOIRE, AppScreen.GACHA_BINDER, AppScreen.EULA -> _currentScreen.value = AppScreen.HOME
            AppScreen.HOME -> Unit
        }
    }

    fun equippedWaifuCard(): WaifuCard? = _waifuGachaState.value.equippedCard

    private fun effectiveRogueMods(activeModifiers: Map<String, Int>): AggregatedModifiers =
        WaifuCardCatalog.applyBoost(AggregatedModifiers.from(activeModifiers), equippedWaifuCard())

    fun clearLastPullResults() {
        _lastPullResults.value = emptyList()
    }

    fun equipWaifuCard(cardId: String?) {
        val current = _waifuGachaState.value
        val nextId = cardId?.takeIf { it in current.ownedIds }
        val updated = current.copy(equippedCardId = nextId)
        val savedAt = waifuGachaStore?.save(updated) ?: System.currentTimeMillis()
        val committed = updated.copy(lastSavedAtMillis = savedAt)
        _waifuGachaState.value = committed
        persistAccountCacheNow(savedAt)
        val equipped = WaifuCardCatalog.getById(nextId)
        if (equipped != null) {
            _toastMessage.tryEmit("Equipped ${equipped.name} (${equipped.boost.summary})")
            _hapticCue.tryEmit(HapticCue.CROWN)
        } else {
            _toastMessage.tryEmit("Card unequipped")
            _hapticCue.tryEmit(HapticCue.SELECT)
        }
        evaluateGachaAchievements(committed)
        // Keep active game's loot/altar preview fields synced if currently on a Roguelike run
        val waifu = equipped?.boost
        _game.update { state ->
            if (state.mode == GameMode.ROGUELIKE) {
                state.copy(
                    waifuLootBonusPct = waifu?.bonusRewardPct ?: 0,
                    waifuAltarExtraChoices = waifu?.bonusAltarChoices ?: 0,
                )
            } else state
        }
    }

    private fun evaluateGachaAchievements(state: WaifuGachaState, wasTenPull: Boolean = false) {
        val ownedCards = state.ownedIds.mapNotNull(WaifuCardCatalog::getById)
        val totalListedCount = state.totalUniqueListedOwnedCount
        val season1ListedCount = state.uniqueOwnedCountFor(WaifuCardCatalog.SEASON_NUMBER)
        val totalSecretCount = state.totalSecretRelicsOwnedCount
        val season1SecretCount = state.secretRelicsOwnedCountFor(WaifuCardCatalog.SEASON_NUMBER)
        val toUnlock = buildList {
            if (state.totalPulls >= 1) add("gacha_first_summon")
            if (wasTenPull) add("gacha_ten_pull")
            if (state.equippedCardId != null) add("gacha_equip_card")
            if (ownedCards.any { it.rarity == com.example.game.WaifuRarity.RARE }) add("gacha_first_rare")
            if (ownedCards.any { it.rarity == com.example.game.WaifuRarity.EPIC }) add("gacha_first_epic")
            if (ownedCards.any { it.rarity == com.example.game.WaifuRarity.LEGENDARY }) add("gacha_first_legendary")
            if (ownedCards.any { it.rarity == com.example.game.WaifuRarity.MYTHIC }) add("gacha_first_mythic")
            if (ownedCards.any { it.isChase && !it.isSecret }) add("gacha_first_chase")
            if (totalListedCount >= 25) add("gacha_binder_25")
            if (totalListedCount >= 50) add("gacha_binder_50")
            if (totalListedCount >= 75) add("gacha_binder_75")
            if (season1ListedCount >= WaifuCardCatalog.season1Cards.size) add("gacha_season_1_complete")
            if (state.totalPulls >= 50) add("gacha_fifty_pulls")
            if (state.duplicateCoinsConverted >= 100_000L) add("gacha_dup_coins_100k")
            if (totalSecretCount >= 1) add("gacha_secret_relic_first")
            if (season1SecretCount >= WaifuCardCatalog.secretRelicCards.size) add("gacha_secret_relic_all")
        }
        if (toUnlock.isNotEmpty()) unlockInstantFeats(toUnlock)
    }

    fun pullWaifuCards(count: Int, season: Int = WaifuCardCatalog.SEASON_NUMBER) {
        if (isPullingWaifu) return
        val normalizedSeason = if (season in WaifuCardCatalog.SUPPORTED_SEASONS) season else WaifuCardCatalog.SEASON_NUMBER
        val normalizedCount = if (count == 10) 10 else 1
        val cost = WaifuCardCatalog.costForPullCount(normalizedCount)
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.coins < cost) {
            val missing = cost - profile.coins
            _toastMessage.tryEmit("Need $missing more Sovereigns for a ${if (normalizedCount == 10) "10×" else "1×"} summon.")
            return
        }
        isPullingWaifu = true
        viewModelScope.launch {
            try {
                repository.spendCoins(cost, profile)
                    .onSuccess {
                        val prev = _waifuGachaState.value
                        val roll = WaifuCardCatalog.rollPulls(
                            count = normalizedCount,
                            alreadyOwnedIds = prev.ownedIds,
                            currentPity = prev.pityFor(normalizedSeason),
                            season = normalizedSeason,
                        )
                        val newCounts = prev.ownedCounts.toMutableMap()
                        prev.ownedIds.forEach { id -> newCounts.putIfAbsent(id, 1) }
                        roll.results.forEach { res ->
                            newCounts[res.card.id] = (newCounts[res.card.id] ?: 0) + 1
                        }
                        val newOwned = prev.ownedIds + newCounts.keys
                        val autoEquipId = prev.equippedCardId ?: roll.results.maxByOrNull { it.card.rarity.sortOrder }?.card?.id
                        val updated = prev.copy(
                            ownedIds = newOwned,
                            ownedCounts = newCounts,
                            equippedCardId = autoEquipId,
                            totalPulls = prev.totalPulls + normalizedCount,
                            pityCounter = if (normalizedSeason == WaifuCardCatalog.SEASON_NUMBER) roll.updatedPityCounter else prev.pityCounter,
                            pityCounterS2 = if (normalizedSeason == WaifuCardCatalog.SEASON_2_NUMBER) roll.updatedPityCounter else prev.pityCounterS2,
                            duplicateCoinsConverted = prev.duplicateCoinsConverted + roll.totalRefundCoins,
                        )
                        val savedAt = waifuGachaStore?.save(updated) ?: System.currentTimeMillis()
                        val committed = updated.copy(lastSavedAtMillis = savedAt)
                        _waifuGachaState.value = committed
                        if (roll.totalRefundCoins > 0L) {
                            repository.grantCoins(roll.totalRefundCoins)
                        }
                        evaluateGachaAchievements(committed, wasTenPull = normalizedCount == 10)
                        persistAccountCacheNow(savedAt)
                        _lastPullResults.value = roll.results
                        val newCount = roll.results.count { it.isNew }
                        val bestRarity = roll.results.maxByOrNull { it.card.rarity.sortOrder }?.card?.rarity
                        _hapticCue.tryEmit(
                            if (bestRarity == com.example.game.WaifuRarity.MYTHIC ||
                                bestRarity == com.example.game.WaifuRarity.LEGENDARY ||
                                bestRarity == com.example.game.WaifuRarity.RELIC
                            ) {
                                HapticCue.WIN
                            } else {
                                HapticCue.CROWN
                            },
                        )
                        val dupNote = if (roll.totalRefundCoins > 0L) {
                            " • +${roll.totalRefundCoins}¢ from dupes"
                        } else ""
                        _toastMessage.tryEmit("Summoned $normalizedCount card${if (normalizedCount > 1) "s" else ""}: $newCount new!$dupNote")
                    }
                    .onFailure {
                        _toastMessage.tryEmit(it.message ?: "Could not complete summon.")
                    }
            } finally {
                isPullingWaifu = false
            }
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

    fun isYandereThemeActive(): Boolean = _rivalSkinState.value.yandereModeEnabled

    fun setYandereModeEnabled(enabled: Boolean) {
        if (enabled) {
            appContext?.let { rivalSkinStore?.saveYandereModeEnabled(it, true) }
            _rivalSkinState.update { it.copy(yandereModeEnabled = true) }
            persistAccountCacheNow()
            emitUiReaction(RivalUiTrigger.ACTIVATE_YANDERE, force = true, speak = true)
            _toastMessage.tryEmit("Yandere Fantasy Mode activated!")
            return
        }

        val currentRival = _rivalSkinState.value
        val nextPlayerRival = if (RivalSkinCatalog.getPlayerRival(currentRival.equippedPlayerRivalId).isYandereExclusive) {
            RivalSkinCatalog.DEFAULT_PLAYER_RIVAL_ID
        } else {
            currentRival.equippedPlayerRivalId
        }
        val nextOpponentRival = if (RivalSkinCatalog.getOpponentRival(currentRival.equippedOpponentRivalId).isYandereExclusive) {
            RivalSkinCatalog.DEFAULT_OPPONENT_RIVAL_ID
        } else {
            currentRival.equippedOpponentRivalId
        }
        appContext?.let { ctx ->
            rivalSkinStore?.saveYandereModeEnabled(ctx, false)
            if (nextPlayerRival != currentRival.equippedPlayerRivalId) {
                rivalSkinStore?.savePlayerRival(ctx, nextPlayerRival)
            }
            if (nextOpponentRival != currentRival.equippedOpponentRivalId) {
                rivalSkinStore?.saveOpponentRival(ctx, nextOpponentRival)
            }
        }
        _rivalSkinState.update {
            it.copy(
                yandereModeEnabled = false,
                equippedPlayerRivalId = nextPlayerRival,
                equippedOpponentRivalId = nextOpponentRival,
            )
        }

        if (_comboSkinState.value.equippedId == YANDERE_COMBO_ID) {
            val nextCombo = _comboSkinState.value.copy(equippedId = ComboSkinState.DEFAULT_COMBO_SKIN_ID)
            comboSkinStore.save(nextCombo)
            _comboSkinState.value = nextCombo
        }
        if (_musicTrackState.value.equippedId == YANDERE_MUSIC_ID) {
            val nextMusic = _musicTrackState.value.copy(equippedId = MusicTrackState.DEFAULT_TRACK_ID)
            musicTrackStore?.save(nextMusic)
            _musicTrackState.value = nextMusic
        }
        if (AccountFrameCatalog.getFrame(_accountFrameState.value.equippedId).isYandereExclusive) {
            val nextFrame = _accountFrameState.value.copy(equippedId = AccountFrameState.DEFAULT_FRAME_ID)
            accountFrameStore?.save(nextFrame)
            _accountFrameState.value = nextFrame
        }

        _activeUiReaction.value = null
        persistAccountCacheNow()
        viewModelScope.launch {
            val initialProfile = (profileState.value as? UiState.Success)?.data
                ?: repository.observeProfile(currentUserId).firstOrNull()
                ?: return@launch
            val revertBoard = initialProfile.equippedBoardSkin == YANDERE_BOARD_ID ||
                SkinCatalog.getBoardSkin(initialProfile.equippedBoardSkin).isYandereExclusive
            val revertPiece = initialProfile.equippedPieceSkin == YANDERE_PIECE_ID ||
                SkinCatalog.getPieceSkin(initialProfile.equippedPieceSkin).isYandereExclusive
            if (!revertBoard && !revertPiece) return@launch

            var latestProfile = initialProfile
            if (revertBoard) {
                repository.unlockAndEquipBoardSkin(
                    skinId = DEFAULT_BOARD_SKIN_ID,
                    costCoins = 0L,
                    currentProfile = latestProfile,
                    alreadyUnlocked = true,
                )
                latestProfile = repository.observeProfile(currentUserId).firstOrNull()
                    ?: latestProfile.copy(equippedBoardSkin = DEFAULT_BOARD_SKIN_ID)
            }
            if (revertPiece) {
                repository.unlockAndEquipPieceSkin(
                    skinId = DEFAULT_PIECE_SKIN_ID,
                    costCoins = 0L,
                    currentProfile = latestProfile,
                    alreadyUnlocked = true,
                )
            }
            persistAccountCacheNow()
        }
        _toastMessage.tryEmit("Classic Gothic theme restored.")
    }

    fun setCutInDisplayMode(mode: CutInDisplayMode) {
        appContext?.let { rivalSkinStore?.saveCutInMode(it, mode) }
        _rivalSkinState.update { it.copy(cutInDisplayMode = mode) }
        persistAccountCacheNow()
    }

    fun setUiFlirtEnabled(enabled: Boolean) {
        appContext?.let { rivalSkinStore?.saveUiFlirtEnabled(it, enabled) }
        _rivalSkinState.update { it.copy(uiFlirtEnabled = enabled) }
        if (!enabled) _activeUiReaction.value = null
        persistAccountCacheNow()
    }

    fun setBattleTransitionsEnabled(enabled: Boolean) {
        appContext?.let { rivalSkinStore?.saveBattleTransitionsEnabled(it, enabled) }
        _rivalSkinState.update { it.copy(battleTransitionsEnabled = enabled) }
        if (!enabled) _activeBattleTransition.value = null
        persistAccountCacheNow()
    }

    fun dismissBattleTransition() {
        _activeBattleTransition.value = null
    }

    fun purchaseOrEquipRivalSkin(skin: RivalSkin) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (skin.isYandereExclusive && !isYandereThemeActive()) {
            _toastMessage.tryEmit("Activate Yandere Mode to access ${skin.name}.")
            return
        }
        val current = _rivalSkinState.value
        val alreadyUnlocked = skin.id in current.unlockedRivalIds || skin.price == 0L
        viewModelScope.launch {
            if (!alreadyUnlocked) {
                if (profile.coins < skin.price) {
                    _toastMessage.tryEmit("Need ${skin.price} Sovereigns to unlock ${skin.name}.")
                    return@launch
                }
                val spendResult = repository.spendCoins(skin.price, profile)
                if (spendResult.isFailure) {
                    _toastMessage.tryEmit(spendResult.exceptionOrNull()?.message ?: "Could not unlock ${skin.name}.")
                    return@launch
                }
                val unlocked = appContext?.let { rivalSkinStore?.unlockRival(it, skin.id) } ?: (current.unlockedRivalIds + skin.id)
                _rivalSkinState.update { it.copy(unlockedRivalIds = unlocked) }
                _toastMessage.tryEmit("Unlocked ${skin.name}!")
            }
            if (skin.side == RivalSide.PLAYER) {
                appContext?.let { rivalSkinStore?.savePlayerRival(it, skin.id) }
                _rivalSkinState.update { it.copy(equippedPlayerRivalId = skin.id) }
                emitUiReaction(RivalUiTrigger.RIVAL_EQUIP_PLAYER, force = true, speak = true)
            } else {
                appContext?.let { rivalSkinStore?.saveOpponentRival(it, skin.id) }
                _rivalSkinState.update { it.copy(equippedOpponentRivalId = skin.id) }
                emitUiReaction(RivalUiTrigger.RIVAL_EQUIP_OPPONENT, force = true, speak = true)
            }
            previewRivalCutIn(skin)
        }
    }

    fun refreshCustomPortraitPaths() {
        val ctx = appContext ?: return
        val reloaded = rivalSkinStore?.load(ctx) ?: return
        _rivalSkinState.update { it.copy(customPortraitPaths = reloaded.customPortraitPaths) }
    }

    fun previewRivalCutIn(skin: RivalSkin) {
        val speaker = if (skin.side == RivalSide.PLAYER) RivalSpeaker.PLAYER else RivalSpeaker.OPPONENT
        val mood = if (skin.side == RivalSide.PLAYER) RivalMood.BLUSHING else RivalMood.TEASING
        _activeCutIn.value = RivalCutInEvent(
            speaker = speaker,
            text = skin.sampleLine,
            badge = "PREVIEW",
            mood = mood,
        )
        emitRivalVoice(RivalVoiceCue(speaker = speaker, text = skin.sampleLine, combo = 2))
    }

    fun dismissCutIn() {
        _activeCutIn.value = null
    }

    fun dismissUiReaction() {
        _activeUiReaction.value = null
    }

    fun emitUiReaction(
        trigger: RivalUiTrigger,
        force: Boolean = false,
        speak: Boolean = false,
    ) {
        if (!_rivalSkinState.value.uiFlirtEnabled && !force) return
        if (!isYandereThemeActive() && trigger != RivalUiTrigger.ACTIVATE_YANDERE && trigger != RivalUiTrigger.RIVAL_EQUIP_PLAYER && trigger != RivalUiTrigger.RIVAL_EQUIP_OPPONENT && trigger != RivalUiTrigger.POKE_PLAYER && trigger != RivalUiTrigger.POKE_OPPONENT) {
            return
        }
        val now = android.os.SystemClock.elapsedRealtime()
        if (!force && now - lastUiReactionAtMs < 2400L) return
        lastUiReactionAtMs = now
        val event = RivalVoiceBank.uiReactionFor(trigger)
        _activeUiReaction.value = event
        if (speak) {
            emitRivalVoice(RivalVoiceCue(speaker = event.speaker, text = event.line, combo = 1))
        }
    }

    fun pokeRival(speaker: RivalSpeaker) {
        val trigger = if (speaker == RivalSpeaker.PLAYER) RivalUiTrigger.POKE_PLAYER else RivalUiTrigger.POKE_OPPONENT
        emitUiReaction(trigger, force = true, speak = true)
    }

    private fun maybeEmitBattleCutIn(
        speaker: RivalSpeaker,
        text: String,
        badge: String,
        mood: RivalMood,
        isHighlight: Boolean,
        armorBroken: Boolean = false,
        armorBreakStage: Int = 0,
        victimSpeaker: RivalSpeaker? = null,
    ) {
        val mode = _rivalSkinState.value.cutInDisplayMode
        if (mode == CutInDisplayMode.OFF) return
        if (mode == CutInDisplayMode.HIGHLIGHTS && !isHighlight && !armorBroken) return
        _activeCutIn.value = RivalCutInEvent(
            speaker = speaker,
            text = text,
            badge = badge,
            mood = mood,
            armorBroken = armorBroken,
            armorBreakStage = armorBreakStage,
            victimSpeaker = victimSpeaker,
        )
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
            appContext?.let { rivalSkinStore?.saveYandereModeEnabled(it, true) }
            _rivalSkinState.update { it.copy(yandereModeEnabled = true) }
            persistAccountCacheNow()
            val firstCue = RivalVoiceCue(RivalSpeaker.PLAYER, RivalVoiceBank.unlockPlayerLine, combo = 3)
            val replyCue = RivalVoiceCue(RivalSpeaker.OPPONENT, RivalVoiceBank.unlockOpponentLine, queueAfterCurrent = true)
            emitRivalVoice(firstCue)
            _rivalVoiceCue.tryEmit(replyCue)
            emitUiReaction(RivalUiTrigger.ACTIVATE_YANDERE, force = true, speak = false)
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
        _accountFrameState.value = accountFrameStore?.load() ?: AccountFrameState()
        _rivalSkinState.value = if (rivalSkinStore != null && appContext != null) rivalSkinStore.load(appContext) else RivalSkinState()
        _waifuGachaState.value = waifuGachaStore?.load() ?: WaifuGachaState()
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
        cancelSequenceJobs()
        viewModelScope.launch {
            repository.deleteAccountData()
                .onSuccess {
                    savedGameStore.clearAll()
                    achievementStore.clear()
                    comboSkinStore.clear()
                    musicTrackStore?.clear()
                    accountFrameStore?.clear()
                    waifuGachaStore?.clear()
                    appContext?.let { rivalSkinStore?.reset(it) }
                    _savedGames.value = emptyMap()
                    _achievementProgress.value = AchievementProgress()
                    _comboSkinState.value = ComboSkinState()
                    _musicTrackState.value = MusicTrackState()
                    _accountFrameState.value = AccountFrameState()
                    _rivalSkinState.value = RivalSkinState()
                    _waifuGachaState.value = WaifuGachaState()
                    _lastPullResults.value = emptyList()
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
        if (profile.bestRogueFloor >= 25L) candidates += "rogue_floor_25"
        if (profile.bestRogueFloor >= 50L) candidates += "rogue_floor_50"
        if (profile.bestRogueFloor >= 55L) candidates += "rogue_asc_1"
        if (profile.bestRogueFloor >= 70L) candidates += "rogue_asc_2"
        if (profile.bestRogueFloor >= 85L) candidates += "rogue_asc_3"
        if (profile.bestRogueFloor >= 100L) candidates += "rogue_floor_100"
        if (profile.bestRogueScore >= 5000L) candidates += "rogue_score_5000"
        if (profile.bestRogueScore >= 25000L) candidates += "rogue_score_25000"
        if (profile.bestRogueScore >= 100000L) candidates += "rogue_score_100000"
        if (profile.totalWins >= 10L) candidates += "veteran_10"
        if (profile.totalWins >= 50L) candidates += "veteran_50"

        val missingIds = candidates.filterNot { it in current.unlockedIds }.distinct()
        val alreadyDefs = current.unlockedIds.mapNotNull(AchievementCatalog::getById)
        val newlyDefs = missingIds.mapNotNull(AchievementCatalog::getById)
        val allDefsToGrant = alreadyDefs + newlyDefs

        // Ensure frame & music rewards for previously unlocked achievements are synced into local stores
        val frameRewards = allDefsToGrant.mapNotNull { it.rewardFrameId }.filterNot { it in _accountFrameState.value.unlockedIds }
        if (frameRewards.isNotEmpty()) {
            val nextFrames = _accountFrameState.value.copy(
                unlockedIds = _accountFrameState.value.unlockedIds + frameRewards,
            )
            accountFrameStore?.save(nextFrames)
            _accountFrameState.value = nextFrames
        }
        val musicRewards = allDefsToGrant.mapNotNull { it.rewardMusicTrackId }.filterNot { it in _musicTrackState.value.unlockedIds }
        if (musicRewards.isNotEmpty()) {
            val nextMusic = _musicTrackState.value.copy(
                unlockedIds = _musicTrackState.value.unlockedIds + musicRewards,
            )
            musicTrackStore?.save(nextMusic)
            _musicTrackState.value = nextMusic
        }

        if (missingIds.isEmpty()) return

        val updated = current.copy(unlockedIds = current.unlockedIds + missingIds)
        achievementStore.save(updated)
        _achievementProgress.value = updated

        val boardRewards = newlyDefs.mapNotNull { it.rewardBoardSkinId }.filterNot { it in profile.unlockedBoardSkins }
        val pieceRewards = newlyDefs.mapNotNull { it.rewardPieceSkinId }.filterNot { it in profile.unlockedPieceSkins }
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
        if (skin.isYandereExclusive && !isYandereThemeActive()) {
            _toastMessage.tryEmit("Activate Yandere Mode to access ${skin.name}.")
            return
        }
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
        if (skin.isYandereExclusive && !isYandereThemeActive()) {
            _toastMessage.tryEmit("Activate Yandere Mode to access ${skin.name}.")
            return
        }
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
            persistAccountCacheNow()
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
            persistAccountCacheNow()
            _toastMessage.tryEmit(
                if (unlocked) "Now spinning: ${track.title}" else "Unlocked & playing: ${track.title}",
            )
        }
    }

    fun activeAccountFrame(): AccountFrame =
        AccountFrameCatalog.getFrame(_accountFrameState.value.equippedId)

    fun isAccountFrameUnlocked(frame: AccountFrame, profile: UserProfile): Boolean {
        val unlockedAchIds = _achievementProgress.value.unlockedIds
        return frame.id in _accountFrameState.value.unlockedIds ||
            (frame.unlockAchievementId != null && frame.unlockAchievementId in unlockedAchIds) ||
            (frame.unlockFloor > 0 && profile.bestRogueFloor >= frame.unlockFloor && frame.costCoins == 0)
    }

    fun purchaseOrEquipAccountFrame(frame: AccountFrame) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (frame.isYandereExclusive && !isYandereThemeActive()) {
            _toastMessage.tryEmit("Activate Yandere Mode to access ${frame.name}.")
            return
        }
        val unlocked = isAccountFrameUnlocked(frame, profile)
        if (!unlocked && frame.costCoins == 0) {
            _toastMessage.tryEmit("Earn its achievement to unlock the ${frame.name} frame.")
            return
        }
        if (!unlocked && profile.coins < frame.costCoins) {
            _toastMessage.tryEmit("Need ${frame.costCoins - profile.coins} more sovereigns")
            return
        }
        viewModelScope.launch {
            if (!unlocked && frame.costCoins > 0) {
                val spendResult = repository.spendCoins(frame.costCoins.toLong(), profile)
                if (spendResult.isFailure) {
                    _toastMessage.tryEmit(spendResult.exceptionOrNull()?.message ?: "Could not unlock frame")
                    return@launch
                }
            }
            val next = _accountFrameState.value.copy(
                unlockedIds = _accountFrameState.value.unlockedIds + frame.id,
                equippedId = frame.id,
            )
            accountFrameStore?.save(next)
            _accountFrameState.value = next
            persistAccountCacheNow()
            _toastMessage.tryEmit(
                if (unlocked) "Equipped ${frame.name} frame" else "Unlocked & equipped ${frame.name} frame",
            )
        }
    }

    // --- Game Session Actions ---

    fun dismissTowerClimb() {
        _activeTowerClimb.value = null
    }

    fun dismissBossWaveTransition() {
        _activeBossWaveTransition.value = null
    }

    private fun aiDifficultyShortLabel(mode: GameMode): String = when (mode) {
        GameMode.AI_EASY -> "Novice"
        GameMode.AI_HARD -> "Inquisitor"
        else -> "Knight"
    }

    fun autoLoadLatestSavedGame(emitToast: Boolean = true): SavedGameSnapshot? {
        val freshSaves = savedGameStore.loadAll()
        if (freshSaves.isNotEmpty()) {
            _savedGames.value = freshSaves
        }
        val latest = _savedGames.value.values.maxByOrNull { it.savedAtMillis } ?: return null
        resumeGame(latest.mode)
        if (emitToast) {
            _toastMessage.tryEmit("Loaded latest save: ${latest.mode.label} • ${latest.summaryText()}")
        }
        return latest
    }

    fun persistActiveGameSnapshotNow() {
        val screen = _currentScreen.value
        val state = _game.value
        val canSave = when (screen) {
            AppScreen.GAME -> state.outcome == null && state.board.isNotEmpty()
            AppScreen.UPGRADE_DRAFT -> state.mode == GameMode.ROGUELIKE && state.upgradeDraftOptions.isNotEmpty()
            AppScreen.ENCOUNTER -> state.mode == GameMode.ROGUELIKE && state.activeEncounter != null
            else -> false
        }
        if (canSave) {
            persistCurrentState(isUpgradeDraft = screen == AppScreen.UPGRADE_DRAFT)
        } else {
            persistAccountCacheNow()
        }
    }

    fun startNewGame(mode: GameMode, aiDifficultyOverride: GameMode? = null) {
        aiJob?.cancel()
        cancelSequenceJobs()
        undoStack.clear()
        positionVisitCounts.clear()
        _activeBattleTransition.value = null
        _activeTowerClimb.value = null
        _activeBossWaveTransition.value = null
        clearSavedMode(mode)
        val resolvedDifficulty = if (mode == GameMode.ROGUELIKE) {
            (aiDifficultyOverride ?: _selectedAiDifficulty.value)
                .takeIf { it in listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD) }
                ?: GameMode.AI_MEDIUM
        } else if (mode in listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD)) {
            mode
        } else {
            _selectedAiDifficulty.value
        }
        val waifu = if (mode == GameMode.ROGUELIKE) equippedWaifuCard() else null
        val startMods = if (mode == GameMode.ROGUELIKE) effectiveRogueMods(emptyMap()) else AggregatedModifiers()
        val setup = CheckersEngine.createInitialBoardWithOpeningBlasts(
            mode = mode,
            floor = 1,
            mods = startMods,
            boardSize = CheckersEngine.BOARD_SIZE,
        )
        val hasOpeningBlasts = mode == GameMode.ROGUELIKE && setup.blastSteps.isNotEmpty()
        positionVisitCounts[CheckersAi.positionSignature(setup.finalBoard, Player.RED)] = 1
        val legal = if (hasOpeningBlasts) emptyList() else CheckersEngine.getLegalMoves(setup.finalBoard, Player.RED, boardSize = CheckersEngine.BOARD_SIZE)
        val defaultBanner = if (mode == GameMode.ROGUELIKE) {
            val cardTag = waifu?.let { " • ${it.name}" } ?: ""
            "Floor 1 • ${CheckersEngine.getFloorTitle(1)} (${aiDifficultyShortLabel(resolvedDifficulty)})$cardTag"
        } else null
        val initialTiles = if (mode == GameMode.ROGUELIKE) {
            SpecialTileSystem.generateTilesForFloor(1, setup.finalBoard, CheckersEngine.BOARD_SIZE)
        } else emptyList()
        val initialGimmick = if (mode == GameMode.ROGUELIKE) {
            RealmBossGimmickEngine.initForFloor(1, setup.finalBoard)
        } else BossGimmickState()
        _game.value = GameUiState(
            mode = mode,
            board = if (hasOpeningBlasts) setup.initialBoard else setup.finalBoard,
            turn = Player.RED,
            legalMoves = legal,
            floor = if (mode == GameMode.ROGUELIKE) 1 else 0,
            revivesRemaining = startMods.reviveCount,
            draftRerollsRemaining = (1 + startMods.draftRerolls).coerceAtLeast(1),
            statusBanner = if (hasOpeningBlasts) "Opening Salvo locking on..." else defaultBanner,
            boardSize = CheckersEngine.BOARD_SIZE,
            aiDifficulty = resolvedDifficulty,
            waifuLootBonusPct = waifu?.boost?.bonusRewardPct ?: 0,
            waifuAltarExtraChoices = waifu?.boost?.bonusAltarChoices ?: 0,
            isOpeningSequenceActive = hasOpeningBlasts,
            specialTiles = initialTiles,
            bossGimmickState = initialGimmick,
        )
        _currentScreen.value = AppScreen.GAME
        if (hasOpeningBlasts) {
            launchOpeningBlastSequence(
                finalBoard = setup.finalBoard,
                blastSteps = setup.blastSteps,
                boardSize = CheckersEngine.BOARD_SIZE,
                resumeBanner = defaultBanner,
                persistAfter = true,
            )
        }
    }

    fun resumeGame(mode: GameMode) {
        val snap = _savedGames.value[mode] ?: savedGameStore.load(mode) ?: run {
            _toastMessage.tryEmit("No saved ${mode.label} game found.")
            return
        }
        aiJob?.cancel()
        cancelSequenceJobs()
        undoStack.clear()
        positionVisitCounts.clear()
        snap.undoStack.forEach { undoStack.addLast(it) }

        val restoredBoardSize = if (mode == GameMode.ROGUELIKE) {
            maxOf(snap.boardSize, RogueModifierCatalog.boardSizeFor(snap.activeModifiers))
                .coerceIn(CheckersEngine.BOARD_SIZE, CheckersEngine.MAX_BOARD_SIZE)
        } else {
            CheckersEngine.BOARD_SIZE
        }

        if (snap.activeEncounter != null && mode == GameMode.ROGUELIKE) {
            val waifu = equippedWaifuCard()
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
                draftRerollsRemaining = snap.draftRerollsRemaining,
                paidRerollsThisFloor = snap.paidRerollsThisFloor,
                winStreak = snap.winStreak,
                matchComboScore = snap.matchComboScore,
                matchComboCoins = snap.matchComboCoins,
                revivesRemaining = snap.revivesRemaining,
                totalPlayerCapturesForHeal = snap.totalPlayerCapturesForHeal,
                undoAvailable = false,
                boardSize = restoredBoardSize,
                aiDifficulty = snap.aiDifficulty,
                waifuLootBonusPct = waifu?.boost?.bonusRewardPct ?: 0,
                waifuAltarExtraChoices = waifu?.boost?.bonusAltarChoices ?: 0,
                temporaryPacts = snap.temporaryPacts,
                activeEncounter = snap.activeEncounter,
                startingArmyWardBonus = snap.startingArmyWardBonus,
                startingArmyThornBonus = snap.startingArmyThornBonus,
                extraDraftRerollTokens = snap.extraDraftRerollTokens,
            )
            _currentScreen.value = AppScreen.ENCOUNTER
            return
        }

        if (snap.isUpgradeDraft && mode == GameMode.ROGUELIKE) {
            val waifu = equippedWaifuCard()
            val choiceCount = (3 + effectiveRogueMods(snap.activeModifiers).altarExtraChoices).coerceIn(3, 5)
            val restoredDraft = snap.upgradeDraftOptionIds
                .mapNotNull(RogueModifierCatalog::getById)
                .ifEmpty {
                    RogueModifierCatalog.draftChoices(
                        activeModifiers = snap.activeModifiers,
                        floor = snap.floor + 1,
                        count = choiceCount,
                        isBossDraftBoosted = CheckersEngine.isBossFloor(snap.floor),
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
                aiDifficulty = snap.aiDifficulty,
                waifuLootBonusPct = waifu?.boost?.bonusRewardPct ?: 0,
                waifuAltarExtraChoices = waifu?.boost?.bonusAltarChoices ?: 0,
                temporaryPacts = snap.temporaryPacts,
                startingArmyWardBonus = snap.startingArmyWardBonus,
                startingArmyThornBonus = snap.startingArmyThornBonus,
                extraDraftRerollTokens = snap.extraDraftRerollTokens,
            )
            _currentScreen.value = AppScreen.UPGRADE_DRAFT
            return
        }

        val safeForcedId = sanitizeForcedPieceId(
            board = snap.board,
            turn = snap.turn,
            forcedPieceId = snap.forcedPieceId,
            boardSize = restoredBoardSize,
        )
        val legal = CheckersEngine.getLegalMoves(snap.board, snap.turn, safeForcedId, boardSize = restoredBoardSize)
        val isHumanTurn = !(snap.mode.isVsAi && snap.turn == Player.DARK)
        val autoSingleForced = isHumanTurn && legal.size == 1 && legal.first().isCapture
        val restoredSelected = if (autoSingleForced) legal.first().pieceId else safeForcedId
        positionVisitCounts[CheckersAi.positionSignature(snap.board, snap.turn)] = 1
        _game.value = GameUiState(
            mode = snap.mode,
            board = snap.board,
            turn = snap.turn,
            selectedPieceId = restoredSelected,
            legalMoves = legal,
            forcedPieceId = safeForcedId,
            lastMoveFrom = snap.lastMoveFrom,
            lastMoveTo = snap.lastMoveTo,
            isAiThinking = false,
            isOpeningSequenceActive = false,
            isResolvingEffectSequence = false,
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
            aiDifficulty = snap.aiDifficulty,
            waifuLootBonusPct = if (snap.mode == GameMode.ROGUELIKE) equippedWaifuCard()?.boost?.bonusRewardPct ?: 0 else 0,
            waifuAltarExtraChoices = if (snap.mode == GameMode.ROGUELIKE) equippedWaifuCard()?.boost?.bonusAltarChoices ?: 0 else 0,
            bossWave = snap.bossWave,
            totalBossWaves = snap.totalBossWaves,
            wave1MatchScore = snap.wave1MatchScore,
            wave1CoinsEarned = snap.wave1CoinsEarned,
            wave1Captures = snap.wave1Captures,
            specialTiles = snap.specialTiles,
            bossGimmickState = snap.bossGimmickState,
            temporaryPacts = snap.temporaryPacts,
            startingArmyWardBonus = snap.startingArmyWardBonus,
            startingArmyThornBonus = snap.startingArmyThornBonus,
            extraDraftRerollTokens = snap.extraDraftRerollTokens,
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
        if (current.mode == GameMode.ROGUELIKE &&
            current.activeEncounter == null &&
            RealmEncounterCatalog.shouldOfferEncounterFork(current.floor)
        ) {
            val fork = RealmEncounterCatalog.createRouteFork(current.floor)
            _game.update { it.copy(activeEncounter = fork, outcome = null) }
            persistCurrentState(isUpgradeDraft = false)
            _currentScreen.value = AppScreen.ENCOUNTER
            return
        }
        openAltarDraftDirect()
    }

    private fun openAltarDraftDirect() {
        val current = _game.value
        if (current.mode == GameMode.ROGUELIKE && !RogueModifierCatalog.shouldOfferDraft(current.floor)) {
            advanceFloorWithoutDraft()
            return
        }
        val mods = effectiveRogueMods(current.activeModifiers)
        val bossBoosted = CheckersEngine.isBossFloor(current.floor)
        val draft = current.upgradeDraftOptions.ifEmpty {
            RogueModifierCatalog.draftChoices(
                activeModifiers = current.activeModifiers,
                floor = current.floor + 1,
                count = current.draftChoiceCount(),
                isBossDraftBoosted = bossBoosted,
            )
        }
        val isFreshDraft = current.upgradeDraftOptions.isEmpty()
        val rerolls = if (isFreshDraft) {
            (1 + mods.draftRerolls + current.extraDraftRerollTokens).coerceAtLeast(1)
        } else {
            current.draftRerollsRemaining
        }
        _game.update {
            it.copy(
                upgradeDraftOptions = draft,
                draftRerollsRemaining = rerolls,
                extraDraftRerollTokens = if (isFreshDraft) 0 else it.extraDraftRerollTokens,
                activeEncounter = null,
                outcome = null,
            )
        }
        persistCurrentState(isUpgradeDraft = true)
        _currentScreen.value = AppScreen.UPGRADE_DRAFT
    }

    fun selectEncounterRoute(choice: EncounterType?) {
        val current = _game.value
        if (choice == null) {
            openAltarDraftDirect()
            return
        }
        val profileCoins = ((profileState.value as? UiState.Success)?.data?.coins ?: 0L).toInt()
        val enc = RealmEncounterCatalog.createEncounter(
            type = choice,
            floorCleared = current.floor,
            activeModifiers = current.activeModifiers,
            runCoinsAvailable = profileCoins,
        )
        _game.update { it.copy(activeEncounter = enc) }
        persistCurrentState(isUpgradeDraft = false)
        _hapticCue.tryEmit(HapticCue.SELECT)
    }

    fun purchaseMerchantOffer(offerId: String) {
        val current = _game.value
        val encounter = current.activeEncounter ?: return
        if (encounter.type != EncounterType.MERCHANT) return
        val offer = encounter.merchantOffers.firstOrNull { it.id == offerId } ?: return
        if (offer.purchased) return
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.coins < offer.costCoins) {
            _toastMessage.tryEmit("Need ${offer.costCoins - profile.coins} more Sovereigns.")
            return
        }
        viewModelScope.launch {
            repository.spendCoins(offer.costCoins.toLong(), profile)
                .onSuccess {
                    _game.update { st ->
                        val active = st.activeEncounter ?: return@update st
                        var nextMods = st.activeModifiers
                        var nextWard = st.startingArmyWardBonus
                        var nextRerolls = st.extraDraftRerollTokens
                        var note: String
                        when (offer.kind) {
                            MerchantOfferKind.BUY_MODIFIER -> {
                                val mod = offer.modifierId?.let(RogueModifierCatalog::getById)
                                if (mod != null) {
                                    nextMods = nextMods.toMutableMap().apply {
                                        put(mod.id, ((get(mod.id) ?: 0) + 1).coerceAtMost(mod.maxStacks))
                                    }
                                    note = "Bound ${mod.title}!"
                                } else {
                                    note = "Purchased ${offer.title}."
                                }
                            }
                            MerchantOfferKind.ARMY_WARD -> {
                                nextWard += 1
                                note = "Starting army gained +1 permanent Ward!"
                            }
                            MerchantOfferKind.REROLL_TOKEN -> {
                                nextRerolls += 2
                                note = "Gained +2 Altar reroll tokens!"
                            }
                            MerchantOfferKind.REMOVE_CURSE -> {
                                nextMods = removeOneCurseStack(nextMods)
                                note = "Cleansed 1 Curse stack!"
                            }
                        }
                        val updatedOffers = active.merchantOffers.map {
                            if (it.id == offer.id) it.copy(purchased = true) else it
                        }
                        st.copy(
                            activeModifiers = nextMods,
                            startingArmyWardBonus = nextWard,
                            extraDraftRerollTokens = nextRerolls,
                            activeEncounter = active.copy(merchantOffers = updatedOffers, summaryNote = note),
                        )
                    }
                    persistCurrentState(isUpgradeDraft = false)
                    _hapticCue.tryEmit(HapticCue.CROWN)
                    _toastMessage.tryEmit("Purchased ${offer.title}!")
                }
                .onFailure {
                    _toastMessage.tryEmit(it.message ?: "Purchase failed.")
                }
        }
    }

    fun acceptShrinePact(optionId: String) {
        val current = _game.value
        val encounter = current.activeEncounter ?: return
        if (encounter.type != EncounterType.SHRINE || encounter.resolved) return
        val option = encounter.shrineOptions.firstOrNull { it.id == optionId } ?: return

        var nextMods = current.activeModifiers
        if (option.removeCurse) {
            nextMods = removeOneCurseStack(nextMods)
        }
        option.bonusModifierId?.let(RogueModifierCatalog::getById)?.let { mod ->
            nextMods = nextMods.toMutableMap().apply {
                put(mod.id, ((get(mod.id) ?: 0) + 1).coerceAtMost(mod.maxStacks))
            }
        }
        val nextPacts = if (option.tempPact != null) {
            current.temporaryPacts + option.tempPact
        } else {
            current.temporaryPacts
        }
        val nextWard = current.startingArmyWardBonus + if (option.grantArmyWard) 1 else 0
        if (option.rewardCoins > 0) {
            viewModelScope.launch { repository.grantCoins(option.rewardCoins.toLong()) }
        }
        _game.update {
            it.copy(
                activeModifiers = nextMods,
                temporaryPacts = nextPacts,
                startingArmyWardBonus = nextWard,
                activeEncounter = encounter.copy(
                    resolved = true,
                    summaryNote = "Accepted: ${option.title}",
                ),
            )
        }
        persistCurrentState(isUpgradeDraft = false)
        _hapticCue.tryEmit(HapticCue.CROWN)
        _toastMessage.tryEmit("Shrine pact sealed: ${option.title}!")
    }

    fun applyForgeAction(optionId: String) {
        val current = _game.value
        val encounter = current.activeEncounter ?: return
        if (encounter.type != EncounterType.FORGE || encounter.resolved) return
        val option = encounter.forgeOptions.firstOrNull { it.id == optionId } ?: return

        var nextMods = current.activeModifiers
        var nextWard = current.startingArmyWardBonus
        var nextThorn = current.startingArmyThornBonus
        when (option.kind) {
            ForgeActionKind.UPGRADE_MODIFIER -> {
                option.targetModifierId?.let(RogueModifierCatalog::getById)?.let { mod ->
                    nextMods = nextMods.toMutableMap().apply {
                        put(mod.id, ((get(mod.id) ?: 0) + 1).coerceAtMost(mod.maxStacks))
                    }
                }
            }
            ForgeActionKind.TEMPER_WARD -> nextWard += 1
            ForgeActionKind.TEMPER_THORNS -> nextThorn = true
            ForgeActionKind.REFORGE_TWO_TO_HIGHER -> {
                val mutable = nextMods.toMutableMap()
                listOfNotNull(option.targetModifierId, option.secondaryModifierId).forEach { key ->
                    val prev = mutable[key] ?: 0
                    if (prev <= 1) mutable.remove(key) else mutable[key] = prev - 1
                }
                option.resultModifierId?.let(RogueModifierCatalog::getById)?.let { reward ->
                    mutable[reward.id] = ((mutable[reward.id] ?: 0) + 1).coerceAtMost(reward.maxStacks)
                }
                nextMods = mutable
            }
        }
        _game.update {
            it.copy(
                activeModifiers = nextMods,
                startingArmyWardBonus = nextWard,
                startingArmyThornBonus = nextThorn,
                activeEncounter = encounter.copy(
                    resolved = true,
                    summaryNote = "Forged: ${option.title}",
                ),
            )
        }
        persistCurrentState(isUpgradeDraft = false)
        _hapticCue.tryEmit(HapticCue.CROWN)
        _toastMessage.tryEmit("Forge complete: ${option.title}!")
    }

    fun continueFromEncounter() {
        val current = _game.value
        _game.update { it.copy(activeEncounter = null) }
        startFloor(
            nextFloor = current.floor + 1,
            updatedMods = current.activeModifiers,
            newlyBoundModifier = null,
        )
    }

    private fun removeOneCurseStack(modifiers: Map<String, Int>): Map<String, Int> {
        val curseKey = modifiers.keys.firstOrNull { id ->
            RogueModifierCatalog.getById(id)?.category == com.example.game.ModifierCategory.CURSE
        } ?: return modifiers
        return modifiers.toMutableMap().apply {
            val count = this[curseKey] ?: 0
            if (count <= 1) remove(curseKey) else this[curseKey] = count - 1
        }
    }

    private fun applyArmyBonuses(
        board: List<CheckerPiece>,
        playerWardBonus: Int,
        playerThornBonus: Boolean,
        enemyExtraShield: Int,
    ): List<CheckerPiece> {
        if (playerWardBonus <= 0 && !playerThornBonus && enemyExtraShield <= 0) return board
        var thornApplied = false
        return board.map { piece ->
            when (piece.owner) {
                Player.RED -> {
                    val addThorn = playerThornBonus && !thornApplied && !piece.hasThornMail
                    if (addThorn) thornApplied = true
                    piece.copy(
                        shieldCharges = (piece.shieldCharges + playerWardBonus).coerceAtMost(5),
                        hasThornMail = piece.hasThornMail || addThorn,
                    )
                }
                Player.DARK -> {
                    if (enemyExtraShield > 0) {
                        piece.copy(shieldCharges = (piece.shieldCharges + enemyExtraShield).coerceAtMost(5))
                    } else piece
                }
            }
        }
    }

    fun rerollUpgradeDraft() {
        val current = _game.value
        if (current.draftRerollsRemaining <= 0) return
        val draft = RogueModifierCatalog.draftChoices(
            activeModifiers = current.activeModifiers,
            floor = current.floor + 1,
            count = current.draftChoiceCount(),
            excludeIds = current.upgradeDraftOptions.map { it.id }.toSet(),
            isBossDraftBoosted = CheckersEngine.isBossFloor(current.floor),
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
                        isBossDraftBoosted = CheckersEngine.isBossFloor(current.floor),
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

    fun advanceFloorWithoutDraft() {
        val current = _game.value
        startFloor(
            nextFloor = current.floor + 1,
            updatedMods = current.activeModifiers,
            newlyBoundModifier = null,
        )
    }

    fun selectUpgradeAndAdvanceFloor(modifier: RogueModifier) {
        val current = _game.value
        val updatedMods = current.activeModifiers.toMutableMap().apply {
            put(modifier.id, ((get(modifier.id) ?: 0) + 1).coerceAtMost(modifier.maxStacks))
        }
        startFloor(
            nextFloor = current.floor + 1,
            updatedMods = updatedMods,
            newlyBoundModifier = modifier,
        )
    }

    private fun startFloor(
        nextFloor: Int,
        updatedMods: Map<String, Int>,
        newlyBoundModifier: RogueModifier?,
    ) {
        aiJob?.cancel()
        undoStack.clear()
        positionVisitCounts.clear()
        _activeBattleTransition.value = null
        _activeBossWaveTransition.value = null
        val current = _game.value
        val waifu = equippedWaifuCard()
        val aggregated = effectiveRogueMods(updatedMods)
        val nextBoardSize = RogueModifierCatalog.boardSizeFor(updatedMods)
        val nextDiff = RoguelikeScaling.forFloor(nextFloor)
        val nextBossModifiers = if (nextDiff.enemyAffixCount > 0) {
            RogueModifierCatalog.rollBossModifiers(nextFloor)
        } else {
            emptyMap()
        }
        val prevSynergies = ModifierSynergies.activeResonances(current.activeModifiers)
        val nextSynergies = ModifierSynergies.activeResonances(updatedMods, aggregated)
        val newlyUnlockedSynergies = (nextSynergies - prevSynergies).toList()
        val bonusRevive = if (SynergyResonance.CURSED_ASCENDANCY in nextSynergies) 1 else 0
        val instantModFeats = buildList {
            if (newlyBoundModifier?.rarity == UpgradeRarity.RELIC) add("relic_mod_${newlyBoundModifier.id}")
            nextSynergies.forEach { add("synergy_${it.id}") }
        }
        if (instantModFeats.isNotEmpty()) {
            unlockInstantFeats(instantModFeats)
        }
        val synergyToast = if (newlyUnlockedSynergies.isNotEmpty()) {
            " • SYNERGY AWAKENED: ${newlyUnlockedSynergies.joinToString(", ") { it.title }}!"
        } else ""
        cancelSequenceJobs()
        val setup = CheckersEngine.createInitialBoardWithOpeningBlasts(
            mode = GameMode.ROGUELIKE,
            floor = nextFloor,
            mods = aggregated,
            boardSize = nextBoardSize,
            bossMods = AggregatedModifiers.from(nextBossModifiers),
        )
        val nextPacts = current.temporaryPacts
            .map { it.copy(floorsRemaining = it.floorsRemaining - 1) }
            .filter { it.floorsRemaining > 0 }
        val pactExtraLava = nextPacts.sumOf { it.bonusStartingLava }
        val pactEnemyWard = nextPacts.sumOf { it.enemyExtraShield }
        val buffedInitialBoard = applyArmyBonuses(
            setup.initialBoard,
            playerWardBonus = current.startingArmyWardBonus,
            playerThornBonus = current.startingArmyThornBonus,
            enemyExtraShield = pactEnemyWard,
        )
        val buffedFinalBoard = applyArmyBonuses(
            setup.finalBoard,
            playerWardBonus = current.startingArmyWardBonus,
            playerThornBonus = current.startingArmyThornBonus,
            enemyExtraShield = pactEnemyWard,
        )
        val hasOpeningBlasts = setup.blastSteps.isNotEmpty()
        positionVisitCounts[CheckersAi.positionSignature(buffedFinalBoard, Player.RED)] = 1
        val legal = if (hasOpeningBlasts) emptyList() else CheckersEngine.getLegalMoves(buffedFinalBoard, Player.RED, boardSize = nextBoardSize)
        val nextSpecialTiles = SpecialTileSystem.generateTilesForFloor(
            floor = nextFloor,
            board = buffedFinalBoard,
            boardSize = nextBoardSize,
            extraLavaCount = pactExtraLava,
        )
        val nextBossGimmick = RealmBossGimmickEngine.initForFloor(nextFloor, buffedFinalBoard)
        val totalMult = RogueModifierCatalog.totalRewardMultiplier(updatedMods, nextFloor)
        val bonusTag = when {
            newlyBoundModifier != null && newlyBoundModifier.effect.extraBoardColumns > 0 ->
                " • ${nextBoardSize}×${nextBoardSize} • ×${"%.2f".format(totalMult)} Winnings"
            newlyBoundModifier?.category == com.example.game.ModifierCategory.CURSE ->
                " • ×${"%.2f".format(totalMult)} Winnings"
            else -> ""
        }
        val floorSizeTag = if (nextBoardSize > CheckersEngine.BOARD_SIZE) " • ${nextBoardSize}×${nextBoardSize}" else ""
        val ascensionEnterTag = when (nextFloor) {
            51 -> " • ASCENSION I: Risen Sanctum (+20% loot)!"
            66 -> " • ASCENSION II: Eclipse Citadel (+45% loot)!"
            81 -> " • ASCENSION III: Crimson Abyss (+75% loot)!"
            100 -> " • PARAGON: Eternity Throne (+100% loot)!"
            else -> ""
        }
        val isMilestone = CheckersEngine.isMilestoneBossFloor(nextFloor)
        val bossToast = if (nextBossModifiers.isNotEmpty()) {
            val names = nextBossModifiers.entries.mapNotNull { (id, stack) ->
                RogueModifierCatalog.getById(id)?.title?.let { if (stack > 1) "$it ×$stack" else it }
            }.joinToString(", ")
            if (isMilestone) " • 2-Wave Boss rolled: $names"
            else if (nextDiff.isBoss) " • Boss rolled: $names"
            else " • Foe rolled: $names"
        } else ""
        val nextRealm = RoguelikeScaling.realmForFloor(nextFloor)
        val transitionKind = RoguelikeScaling.transitionKindFor(current.floor, nextFloor)
        val isLandmarkTransition = transitionKind == RealmTransitionKind.TOWER_COLLAPSE ||
            transitionKind == RealmTransitionKind.VALHALLA_PORTAL
        val realmPrefix = nextRealm.headerPrefix
        val floorBanner = if (nextBossModifiers.isNotEmpty()) {
            val affixTag = if (isMilestone) "Wave 1/2 • ${nextBossModifiers.values.sum()} relics!"
            else if (nextDiff.isBoss) "${nextBossModifiers.values.sum()} relics!"
            else "${nextBossModifiers.values.sum()} affixes!"
            "$realmPrefix $nextFloor$floorSizeTag • ${CheckersEngine.getFloorTitle(nextFloor)} ($affixTag)"
        } else {
            "$realmPrefix $nextFloor$floorSizeTag • ${CheckersEngine.getFloorTitle(nextFloor)}"
        }
        _game.value = GameUiState(
            mode = GameMode.ROGUELIKE,
            board = if (hasOpeningBlasts) buffedInitialBoard else buffedFinalBoard,
            turn = Player.RED,
            legalMoves = legal,
            floor = nextFloor,
            runScore = current.runScore,
            runTotalCaptures = current.runTotalCaptures,
            runCoinsEarned = current.runCoinsEarned,
            activeModifiers = updatedMods,
            winStreak = current.winStreak,
            paidRerollsThisFloor = 0,
            revivesRemaining = aggregated.reviveCount + bonusRevive,
            bestCaptureCombo = current.bestCaptureCombo,
            statusBanner = if (hasOpeningBlasts) "Opening Salvo locking on..." else floorBanner,
            boardSize = nextBoardSize,
            bossModifiers = nextBossModifiers,
            enemyCapturesForRegen = 0,
            aiDifficulty = current.aiDifficulty,
            waifuLootBonusPct = waifu?.boost?.bonusRewardPct ?: 0,
            waifuAltarExtraChoices = waifu?.boost?.bonusAltarChoices ?: 0,
            bossWave = 1,
            totalBossWaves = if (isMilestone) 2 else 1,
            isOpeningSequenceActive = hasOpeningBlasts,
            specialTiles = nextSpecialTiles,
            bossGimmickState = nextBossGimmick,
            temporaryPacts = nextPacts,
            activeEncounter = null,
            startingArmyWardBonus = current.startingArmyWardBonus,
            startingArmyThornBonus = current.startingArmyThornBonus,
            extraDraftRerollTokens = current.extraDraftRerollTokens,
        )
        _activeTowerClimb.value = TowerClimbEvent(
            id = System.nanoTime(),
            fromFloor = current.floor,
            toFloor = nextFloor,
            floorTitle = CheckersEngine.getFloorTitle(nextFloor),
            isBossFloor = nextDiff.isBoss,
            ascensionLabel = nextDiff.shortBadge,
            synergyUnlocked = newlyUnlockedSynergies.firstOrNull()?.title,
            difficultyLabel = aiDifficultyShortLabel(current.aiDifficulty),
            decadeTier = nextDiff.decadeTier,
            decadeBonusPct = nextDiff.decadeBonusPct,
            realm = nextRealm,
            transitionKind = transitionKind,
            durationMs = if (isLandmarkTransition) 3600L else 2250L,
        )
        if (hasOpeningBlasts) {
            pendingOpeningFinalBoard = buffedFinalBoard
            persistCurrentState(isUpgradeDraft = false)
            launchOpeningBlastSequence(
                finalBoard = buffedFinalBoard,
                blastSteps = setup.blastSteps,
                boardSize = nextBoardSize,
                resumeBanner = floorBanner,
                persistAfter = true,
            )
        } else {
            persistCurrentState(isUpgradeDraft = false)
        }
        _currentScreen.value = AppScreen.GAME
        val leadMsg = when {
            transitionKind == RealmTransitionKind.TOWER_COLLAPSE ->
                "The Tower collapses! Descending into Hell (Floor $nextFloor)!"
            transitionKind == RealmTransitionKind.VALHALLA_PORTAL ->
                "A Portal opens! Entering Valhalla (Floor $nextFloor)!"
            newlyBoundModifier != null -> "Bound ${newlyBoundModifier.title}!"
            else -> "Advancing to Floor $nextFloor!"
        }
        _toastMessage.tryEmit("$leadMsg$bonusTag$synergyToast$ascensionEnterTag$bossToast")
    }

    private fun launchOpeningBlastSequence(
        finalBoard: List<CheckerPiece>,
        blastSteps: List<OpeningBlastStep>,
        boardSize: Int,
        resumeBanner: String?,
        persistAfter: Boolean,
    ) {
        pendingOpeningFinalBoard = finalBoard
        openingSequenceJob?.cancel()
        var myJob: Job? = null
        myJob = viewModelScope.launch {
            try {
                // Wait briefly for the floor intro / collapse / portal overlay to clear so the player sees the salvo!
                var waited = 0L
                while (_activeTowerClimb.value != null && waited < 4200L) {
                    delay(100L)
                    waited += 100L
                }
                delay(320L)

                var destroyedCount = 0
                var crackedCount = 0
                blastSteps.forEachIndexed { idx, step ->
                    if (step.destroyed) destroyedCount++ else if (step.shieldBroken) crackedCount++
                    val fxId = step.effect.id
                    _hapticCue.tryEmit(if (step.shieldBroken) HapticCue.SHIELD_BREAK else HapticCue.CAPTURE)
                    _game.update { st ->
                        st.copy(
                            activeEffects = st.activeEffects + step.effect.copy(delayMs = 0L),
                            shakeCounter = st.shakeCounter + 1,
                            statusBanner = if (blastSteps.size > 1) {
                                "Opening Salvo ${idx + 1}/${blastSteps.size}!"
                            } else {
                                if (step.shieldBroken) "Opening Salvo cracked an enemy ward!" else "Opening Salvo blasted a foe!"
                            },
                        )
                    }
                    // Let the bolt strike visibly onto the unit before removing or cracking it
                    delay(240L)
                    _game.update { st -> st.copy(board = step.boardAfter) }
                    launch {
                        delay(880L)
                        _game.update { st ->
                            st.copy(activeEffects = st.activeEffects.filterNot { it.id == fxId })
                        }
                    }
                    if (idx < blastSteps.lastIndex) {
                        delay(380L)
                    }
                }

                delay(360L)
                pendingOpeningFinalBoard = null
                val legal = CheckersEngine.getLegalMoves(finalBoard, Player.RED, boardSize = boardSize)
                val summary = when {
                    destroyedCount > 0 && crackedCount > 0 -> "Opening Salvo removed $destroyedCount & cracked $crackedCount ward(s)!"
                    destroyedCount > 0 -> "Opening Salvo eliminated $destroyedCount enemy unit(s)!"
                    crackedCount > 0 -> "Opening Salvo cracked $crackedCount enemy ward(s)!"
                    else -> resumeBanner
                }
                _game.update { st ->
                    st.copy(
                        board = finalBoard,
                        legalMoves = legal,
                        isOpeningSequenceActive = false,
                        statusBanner = summary ?: resumeBanner,
                    )
                }
                if (persistAfter) {
                    persistCurrentState(isUpgradeDraft = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (err: Throwable) {
                Log.w(TAG, "Opening blast sequence aborted; restoring playable board", err)
                pendingOpeningFinalBoard = null
                val legal = CheckersEngine.getLegalMoves(finalBoard, Player.RED, boardSize = boardSize)
                _game.update { st ->
                    st.copy(
                        board = finalBoard,
                        legalMoves = legal,
                        isOpeningSequenceActive = false,
                        statusBanner = resumeBanner,
                    )
                }
            } finally {
                if (openingSequenceJob === myJob) {
                    openingSequenceJob = null
                    _game.update { st ->
                        if (st.isOpeningSequenceActive) {
                            val legal = if (st.outcome == null) {
                                CheckersEngine.getLegalMoves(finalBoard, Player.RED, boardSize = boardSize)
                            } else emptyList()
                            st.copy(board = finalBoard, legalMoves = legal, isOpeningSequenceActive = false)
                        } else st
                    }
                }
            }
        }
        openingSequenceJob = myJob
    }

    fun undoLastMove() {
        val state = _game.value
        if (state.mode == GameMode.ROGUELIKE || state.isAiThinking || state.outcome != null) return
        val prev = undoStack.removeLastOrNull() ?: return
        positionVisitCounts.clear()
        positionVisitCounts[CheckersAi.positionSignature(prev.board, prev.turn)] = 1
        val safeForced = sanitizeForcedPieceId(prev.board, prev.turn, prev.forcedPieceId, state.boardSize)
        val prevLegal = CheckersEngine.getLegalMoves(prev.board, prev.turn, safeForced, boardSize = state.boardSize)
        val autoSingle = prevLegal.size == 1 && prevLegal.first().isCapture
        _game.update {
            it.copy(
                board = prev.board,
                turn = prev.turn,
                forcedPieceId = safeForced,
                selectedPieceId = if (autoSingle) prevLegal.first().pieceId else safeForced,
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

    private fun resyncLegalMovesIfStuck(): GameUiState {
        val state = _game.value
        if (state.outcome != null || state.isAiThinking || state.isOpeningSequenceActive || state.isResolvingEffectSequence) {
            return state
        }
        if (state.legalMoves.isNotEmpty()) return state
        val safeForced = sanitizeForcedPieceId(state.board, state.turn, state.forcedPieceId, state.boardSize)
        val recoveredLegal = CheckersEngine.getLegalMoves(state.board, state.turn, safeForced, boardSize = state.boardSize)
        if (recoveredLegal.isNotEmpty()) {
            val updated = state.copy(
                forcedPieceId = safeForced,
                legalMoves = recoveredLegal,
                selectedPieceId = safeForced ?: state.selectedPieceId,
            )
            _game.value = updated
            return updated
        }
        val (isOver, winner) = CheckersEngine.evaluateWinner(state.board, state.turn, state.noProgressPlies, boardSize = state.boardSize)
        if (isOver) {
            handleGameOver(winner)
        }
        return _game.value
    }

    fun onSquareTapped(row: Int, col: Int) {
        val rawState = _game.value
        if (rawState.outcome != null || rawState.isAiThinking || rawState.isOpeningSequenceActive || rawState.isResolvingEffectSequence) return
        if (rawState.mode.isVsAi && rawState.turn == Player.DARK) return
        val state = resyncLegalMovesIfStuck()
        if (state.outcome != null || state.legalMoves.isEmpty()) return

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
        val rawState = _game.value
        if (rawState.outcome != null || rawState.isAiThinking || rawState.isOpeningSequenceActive || rawState.isResolvingEffectSequence) return
        if (rawState.mode.isVsAi && rawState.turn == Player.DARK) return
        val state = resyncLegalMovesIfStuck()
        if (state.outcome != null || state.legalMoves.isEmpty()) return
        if (state.legalMoves.any { it.pieceId == pieceId }) {
            if (state.selectedPieceId != pieceId) {
                _hapticCue.tryEmit(HapticCue.SELECT)
            }
            _game.update { it.copy(selectedPieceId = pieceId, statusBanner = null) }
        }
    }

    fun onPieceDrop(pieceId: Int, toRow: Int, toCol: Int) {
        val rawState = _game.value
        if (rawState.outcome != null || rawState.isAiThinking || rawState.isOpeningSequenceActive || rawState.isResolvingEffectSequence) return
        if (rawState.mode.isVsAi && rawState.turn == Player.DARK) return
        val state = resyncLegalMovesIfStuck()
        if (state.outcome != null || state.legalMoves.isEmpty()) return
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
            effectiveRogueMods(current.activeModifiers)
        } else {
            AggregatedModifiers()
        }

        val bossMods = if (current.mode == GameMode.ROGUELIKE) {
            AggregatedModifiers.from(current.bossModifiers)
        } else {
            AggregatedModifiers()
        }
        val isMultiJumpContinuation = current.forcedPieceId == move.pieceId
        val attackerPiece = current.board.firstOrNull { it.id == move.pieceId }
        val defenderPiece = current.board.firstOrNull { piece ->
            (move.capturedPieceId != null && piece.id == move.capturedPieceId) ||
                (move.capturedRow != null && move.capturedCol != null && piece.row == move.capturedRow && piece.col == move.capturedCol)
        }
        val outcome = CheckersEngine.applyMove(
            board = current.board,
            move = move,
            mods = mods,
            playerCapturesSoFar = current.totalPlayerCapturesForHeal,
            revivesRemaining = current.revivesRemaining,
            isMultiJumpContinuation = isMultiJumpContinuation,
            emitEffects = true,
            boardSize = current.boardSize,
            floor = if (current.mode == GameMode.ROGUELIKE) current.floor else 1,
            bossMods = bossMods,
            enemyCapturesSoFar = current.enemyCapturesForRegen,
        )
        val nextEnemyCapturesForRegen = if (current.turn == Player.DARK && outcome.wasCapture && !outcome.shieldBlocked) {
            current.enemyCapturesForRegen + 1
        } else {
            current.enemyCapturesForRegen
        }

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
        var nextTiles = current.specialTiles
        var nextGimmickState = current.bossGimmickState
        val extraRealmEffects = mutableListOf<BoardEffect>()
        var extraRealmScore = 0
        var realmBanner: String? = null
        var realmShouldShake = false

        if (current.mode == GameMode.ROGUELIKE) {
            val tileOutcome = SpecialTileSystem.resolveLanding(
                board = resolvedBoard,
                tiles = nextTiles,
                movedPieceId = outcome.movedPieceId,
                boardSize = current.boardSize,
                wasCapture = outcome.wasCapture,
                emitEffects = true,
            )
            if (tileOutcome.effects.isNotEmpty() || tileOutcome.tiles != nextTiles || tileOutcome.board != resolvedBoard) {
                resolvedBoard = tileOutcome.board
                nextTiles = tileOutcome.tiles
                extraRealmEffects += tileOutcome.effects
                extraRealmScore += tileOutcome.bonusScore
                if (tileOutcome.banner != null) realmBanner = tileOutcome.banner
                if (tileOutcome.burnedPieceOwner != null || tileOutcome.extraEnemySmiteKills > 0 || tileOutcome.portalWarped) {
                    realmShouldShake = true
                }
                if (tileOutcome.burnedPieceDestroyed && nextForced == outcome.movedPieceId) {
                    nextForced = null
                    nextTurn = current.turn.opponent()
                }
            }
            val slainId = if (outcome.wasCapture && !outcome.shieldBlocked && defenderPiece != null &&
                resolvedBoard.none { it.id == defenderPiece.id }
            ) defenderPiece.id else null
            if (slainId != null || tileOutcome.burnedPieceOwner != null) {
                val reactiveGimmick = RealmBossGimmickEngine.onCombatEvent(
                    board = resolvedBoard,
                    state = nextGimmickState,
                    slainPieceId = slainId,
                    burnedOwner = tileOutcome.burnedPieceOwner,
                    emitEffects = true,
                )
                if (reactiveGimmick.effects.isNotEmpty() || reactiveGimmick.board != resolvedBoard || reactiveGimmick.state != nextGimmickState) {
                    resolvedBoard = reactiveGimmick.board
                    nextGimmickState = reactiveGimmick.state
                    extraRealmEffects += reactiveGimmick.effects
                    extraRealmScore += reactiveGimmick.bonusScore
                    if (reactiveGimmick.banner != null) realmBanner = reactiveGimmick.banner
                    if (reactiveGimmick.effects.isNotEmpty()) realmShouldShake = true
                }
            }
        }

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

        val newMatchScore = current.matchScore + outcome.bonusScore + comboBonusScore + extraRealmScore
        val newMatchComboScore = current.matchComboScore + comboBonusScore
        val newMatchComboCoins = current.matchComboCoins + comboBonusCoins
        val nextPlayerCapturesForHeal = if (current.turn == Player.RED && outcome.wasCapture && !outcome.shieldBlocked) {
            current.totalPlayerCapturesForHeal + 1
        } else {
            current.totalPlayerCapturesForHeal
        }
        val nextRevives = (current.revivesRemaining - outcome.revivedCount).coerceAtLeast(0)

        // Release forced chain-jump lock if a special tile (Portal warp, Rune smite, Crown Rune) or
        // boss gimmick (Infernal Chain) invalidated the jumping piece's follow-up capture.
        if (nextForced != null) {
            val forcedLegal = CheckersEngine.getLegalMoves(resolvedBoard, nextTurn, nextForced, boardSize = current.boardSize)
            if (forcedLegal.isEmpty()) {
                nextForced = null
                nextTurn = current.turn.opponent()
            }
        }

        var (isOver, winner) = CheckersEngine.evaluateWinner(resolvedBoard, nextTurn, nextNoProgress, boardSize = current.boardSize)
        var nextLegal = if (isOver) emptyList() else CheckersEngine.getLegalMoves(resolvedBoard, nextTurn, nextForced, boardSize = current.boardSize)

        // Tick periodic Hell/Valhalla boss gimmicks whenever the turn wraps back to the player
        if (!isOver && current.mode == GameMode.ROGUELIKE && current.turn == Player.DARK && nextTurn == Player.RED) {
            val roundTick = RealmBossGimmickEngine.onRoundStart(
                board = resolvedBoard,
                tiles = nextTiles,
                state = nextGimmickState,
                boardSize = current.boardSize,
                emitEffects = true,
            )
            if (roundTick.effects.isNotEmpty() || roundTick.tiles != nextTiles || roundTick.board != resolvedBoard || roundTick.state != nextGimmickState) {
                resolvedBoard = roundTick.board
                nextTiles = roundTick.tiles
                nextGimmickState = roundTick.state
                extraRealmEffects += roundTick.effects
                if (roundTick.banner != null && realmBanner == null) realmBanner = roundTick.banner
                if (roundTick.effects.any { it.type == EffectType.CROWN_SMITE }) realmShouldShake = true
                if (nextForced != null && CheckersEngine.getLegalMoves(resolvedBoard, nextTurn, nextForced, boardSize = current.boardSize).isEmpty()) {
                    nextForced = null
                }
                val recheck = CheckersEngine.evaluateWinner(resolvedBoard, nextTurn, nextNoProgress, boardSize = current.boardSize)
                isOver = recheck.first
                winner = recheck.second
                nextLegal = if (isOver) emptyList() else CheckersEngine.getLegalMoves(resolvedBoard, nextTurn, nextForced, boardSize = current.boardSize)
            }
        }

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

        // Final invariant: never emit a non-terminal state with an empty legalMoves list caused by a stale forcedPieceId.
        if (!isOver && nextLegal.isEmpty() && nextForced != null) {
            nextForced = null
            val recheck = CheckersEngine.evaluateWinner(resolvedBoard, nextTurn, nextNoProgress, boardSize = current.boardSize)
            isOver = recheck.first
            winner = recheck.second
            nextLegal = if (isOver) emptyList() else CheckersEngine.getLegalMoves(resolvedBoard, nextTurn, null, boardSize = current.boardSize)
        }

        val hasSmiteSequence = outcome.smiteSteps.isNotEmpty()
        val primaryCue = when {
            outcome.shieldBlocked -> HapticCue.SHIELD_BREAK
            !hasSmiteSequence && outcome.crowned -> HapticCue.CROWN
            outcome.wasCapture -> HapticCue.CAPTURE
            else -> HapticCue.MOVE
        }
        _hapticCue.tryEmit(primaryCue)

        val willShowBattleTransition = current.mode == GameMode.ROGUELIKE &&
            _rivalSkinState.value.battleTransitionsEnabled &&
            !isOver &&
            attackerPiece != null &&
            defenderPiece != null &&
            (outcome.wasCapture || outcome.shieldBlocked || outcome.thornTriggered)
        val emitReactionsAndTransition: () -> Unit = {
            var transitionBanterLine: String? = null
            if (isYandereThemeActive() && !isOver) {
                when {
                    current.turn == Player.RED && outcome.enemyCapturedCount > 0 -> {
                        val line = RivalVoiceBank.playerCaptureLine(nextCombo)
                        transitionBanterLine = line
                        emitRivalVoice(
                            RivalVoiceCue(
                                speaker = RivalSpeaker.PLAYER,
                                text = line,
                                combo = nextCombo,
                                pieceId = outcome.movedPieceId,
                            ),
                        )
                        if (!willShowBattleTransition) {
                            val enemyStage = armorBreakStageForLosses(newCaptures)
                            val isHighlight = nextCombo >= 2 || outcome.enemyCapturedCount >= 2 || outcome.crowned
                            val badge = when {
                                outcome.crowned -> "CROWNED!"
                                outcome.enemyCapturedCount >= 2 -> "MULTI-BREAK"
                                nextCombo >= 2 -> "COMBO ×$nextCombo"
                                else -> "ARMOR BREAK"
                            }
                            val breakQuote = RivalVoiceBank.armorBreakLine(RivalSpeaker.OPPONENT, enemyStage)
                            maybeEmitBattleCutIn(
                                speaker = RivalSpeaker.OPPONENT,
                                text = breakQuote,
                                badge = badge,
                                mood = if (enemyStage >= 3) RivalMood.BLUSHING else RivalMood.DRAMATIC,
                                isHighlight = isHighlight,
                                armorBroken = true,
                                armorBreakStage = enemyStage,
                                victimSpeaker = RivalSpeaker.OPPONENT,
                            )
                        }
                    }
                    current.turn == Player.DARK && outcome.enemyCapturedCount > 0 -> {
                        val line = RivalVoiceBank.opponentCaptureLine()
                        transitionBanterLine = line
                        emitRivalVoice(
                            RivalVoiceCue(
                                speaker = RivalSpeaker.OPPONENT,
                                text = line,
                                pieceId = outcome.movedPieceId,
                            ),
                        )
                        if (!willShowBattleTransition) {
                            val playerStage = armorBreakStageForLosses(current.playerLossesThisMatch + outcome.enemyCapturedCount)
                            val isHighlight = outcome.enemyCapturedCount >= 2 || outcome.crowned
                            val badge = when {
                                outcome.crowned -> "RIVAL CROWN!"
                                outcome.enemyCapturedCount >= 2 -> "GUARD BROKEN"
                                else -> "ARMOR BREAK"
                            }
                            val breakQuote = RivalVoiceBank.armorBreakLine(RivalSpeaker.PLAYER, playerStage)
                            maybeEmitBattleCutIn(
                                speaker = RivalSpeaker.PLAYER,
                                text = breakQuote,
                                badge = badge,
                                mood = if (playerStage >= 3) RivalMood.BLUSHING else RivalMood.TEASING,
                                isHighlight = isHighlight,
                                armorBroken = true,
                                armorBreakStage = playerStage,
                                victimSpeaker = RivalSpeaker.PLAYER,
                            )
                        }
                    }
                    current.turn == Player.RED && outcome.crowned -> {
                        val line = RivalVoiceBank.playerCrownLine()
                        transitionBanterLine = line
                        emitRivalVoice(
                            RivalVoiceCue(
                                speaker = RivalSpeaker.PLAYER,
                                text = line,
                                combo = 2,
                                pieceId = outcome.movedPieceId,
                            ),
                        )
                        if (!willShowBattleTransition) {
                            maybeEmitBattleCutIn(RivalSpeaker.PLAYER, line, "CROWNED!", RivalMood.SMUG, isHighlight = true)
                        }
                    }
                    current.turn == Player.DARK && outcome.crowned -> {
                        val line = RivalVoiceBank.opponentCrownLine()
                        transitionBanterLine = line
                        emitRivalVoice(
                            RivalVoiceCue(
                                speaker = RivalSpeaker.OPPONENT,
                                text = line,
                                pieceId = outcome.movedPieceId,
                            ),
                        )
                        if (!willShowBattleTransition) {
                            maybeEmitBattleCutIn(RivalSpeaker.OPPONENT, line, "RIVAL CROWN!", RivalMood.SMUG, isHighlight = true)
                        }
                    }
                }
            }
            if (willShowBattleTransition) {
                val activeComboForSide = if (current.turn == Player.RED) nextCombo else nextDarkCombo
                _activeBattleTransition.value = BattleTransitionFactory.fromMoveOutcome(
                    attacker = attackerPiece,
                    defender = defenderPiece,
                    outcome = outcome,
                    floor = current.floor,
                    comboCount = activeComboForSide,
                    isMultiJumpContinuation = isMultiJumpContinuation,
                    banterLine = transitionBanterLine,
                )
            }
        }

        // Reactions and battle transitions are emitted via emitReactionsAndTransition()
        // either immediately (non-smite moves) or after lightning strikes finish.

        val assassinVanished = outcome.effects.any { it.type == EffectType.SMOKE_VANISH }
        val banner = when {
            skippedFrozenTurn -> "Foe frozen solid! Bonus turn!"
            outcome.revivedCount > 0 -> "Soul Revive raised a fallen piece!"
            outcome.kingCaptureReviveTriggered -> "Regicide Grace raised a fallen pawn!"
            outcome.crownSmiteCount > 0 && outcome.crowned -> "Crowned! Smote ${outcome.crownSmiteCount} foe(s)!"
            outcome.crownSmiteCount > 0 -> "Chain Lightning smote ${outcome.crownSmiteCount} foe(s)!"
            outcome.shieldBlocked -> "Ward deflected the jump!"
            outcome.emberKills > 1 -> "Pyre consumed ${outcome.emberKills} foes!"
            outcome.emberKills == 1 -> "Pyre blasted an adjacent foe!"
            assassinVanished -> "Nightblade struck & vanished in smoke!"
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
            realmBanner != null -> realmBanner
            else -> null
        }

        val shouldShake = realmShouldShake || outcome.shieldBlocked || outcome.emberKills > 0 || outcome.thornTriggered ||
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

        val nextPlayerLosses = current.playerLossesThisMatch + when (current.turn) {
            Player.RED -> outcome.playerLostCount
            Player.DARK -> outcome.enemyCapturedCount
        }
        val nextDarkCaptures = current.darkCapturesThisMatch + if (current.turn == Player.DARK) outcome.enemyCapturedCount else 0
        val nextKingsCaptured = current.kingsCapturedThisMatch + if (
            current.turn == Player.RED && outcome.enemyCapturedCount > 0 && defenderPiece?.isKing == true
        ) 1 else 0
        val nextTurnJumpCount = if (current.turn == Player.RED && outcome.wasCapture && !outcome.shieldBlocked) {
            if (isMultiJumpContinuation) current.turnJumpCount + 1 else 1
        } else if (nextTurn != Player.RED) {
            0
        } else {
            current.turnJumpCount
        }
        val nextRevivedThisMatch = current.revivedThisMatch || outcome.revivedCount > 0 || outcome.kingCaptureReviveTriggered
        val nextCrownsThisMatch = current.crownsThisMatch + if (current.turn == Player.RED && outcome.crowned) 1 else 0

        val crossModeFeats = mutableListOf<String>()
        if (current.turn == Player.RED) {
            if (nextTurnJumpCount >= 4) crossModeFeats += "play_quad_jump_turn"
            if (nextCrownsThisMatch >= 3) crossModeFeats += "play_triple_crown_match"
        }
        if (current.turn == Player.DARK &&
            outcome.thornTriggered &&
            defenderPiece?.hasThornMail == true &&
            attackerPiece != null &&
            outcome.board.none { it.id == attackerPiece.id }
        ) {
            crossModeFeats += "play_thorn_kill_king"
        }
        if (current.mode == GameMode.ROGUELIKE && current.turn == Player.RED) {
            if (nextTurnJumpCount >= 3) crossModeFeats += "feat_triple_jump_turn"
            if (current.boardSize >= 10 && attackerPiece?.isKing == true && mods.grantFlyingKing && nextTurnJumpCount >= 3) {
                crossModeFeats += "play_flying_king_triple"
            }
            if (
                defenderPiece != null &&
                defenderPiece.isKing &&
                defenderPiece.shieldCharges > 0 &&
                mods.pierceShield &&
                outcome.wasCapture &&
                !outcome.shieldBlocked
            ) {
                crossModeFeats += "feat_pierce_shielded_king"
            }
            val totalElims = outcome.enemyCapturedCount + outcome.emberKills + outcome.crownSmiteCount
            if (totalElims >= 3) crossModeFeats += "feat_triple_elim_move"
            if (totalElims >= 5) crossModeFeats += "play_penta_elim_move"
            if (defenderPiece != null && defenderPiece.frozenTurns > 0 && outcome.wasCapture) {
                crossModeFeats += "play_frost_shatter_combo"
            }
            if (outcome.crowned && outcome.crownSmiteCount > 0) {
                crossModeFeats += "play_coronation_smite"
            }
            if (
                attackerPiece != null &&
                attackerPiece.chessType != ChessPieceType.NONE &&
                defenderPiece != null &&
                (defenderPiece.isKing || defenderPiece.chessType != ChessPieceType.NONE) &&
                outcome.wasCapture &&
                !outcome.shieldBlocked
            ) {
                crossModeFeats += "play_chess_assassin"
            }
            if (nextKingsCaptured >= 3) crossModeFeats += "feat_king_hunter_3"
        }
        if (crossModeFeats.isNotEmpty()) unlockInstantFeats(crossModeFeats)

        val activeComboAfterMove = if (isLocalPvp && current.turn == Player.DARK) nextDarkCombo else nextCombo
        if (activeComboAfterMove >= 3) {
            checkComboAchievements(
                combo = activeComboAfterMove,
                mode = current.mode,
                isPlayerTurn = current.turn == Player.RED,
            )
        }

        if (hasSmiteSequence) {
            val smiteEffectIds = outcome.smiteSteps.map { it.effectId }.toSet()
            val smiteBreakIndices = mutableSetOf<Int>()
            outcome.effects.forEachIndexed { idx, eff ->
                if (eff.id in smiteEffectIds && idx > 0) {
                    val prev = outcome.effects[idx - 1]
                    if (prev.type == EffectType.SHIELD_BREAK && prev.row == eff.row && prev.col == eff.col && prev.label == null) {
                        smiteBreakIndices += (idx - 1)
                    }
                }
            }
            val nonSmiteEffects = outcome.effects.filterIndexed { idx, eff ->
                eff.id !in smiteEffectIds && idx !in smiteBreakIndices
            }
            val primaryEffects = nonSmiteEffects.filter {
                it.type == EffectType.CAPTURE || it.type == EffectType.THORN_STRIKE || it.type == EffectType.SHIELD_BREAK
            }
            val primaryEffectIds = primaryEffects.map { it.id }.toSet()
            val staggeredSecondaryEffects = nonSmiteEffects
                .filterNot { it.id in primaryEffectIds }
                .mapIndexed { idx, eff -> eff.copy(delayMs = idx * 100L) }

            val workingBoard = outcome.board.toMutableList()
            for (step in outcome.smiteSteps.asReversed()) {
                val existingIdx = workingBoard.indexOfFirst { it.id == step.targetPiece.id }
                if (step.destroyed) {
                    if (existingIdx == -1) {
                        workingBoard.add(step.targetPiece)
                    } else {
                        workingBoard[existingIdx] = step.targetPiece
                    }
                } else if (step.shieldBroken) {
                    if (existingIdx != -1) {
                        workingBoard[existingIdx] = workingBoard[existingIdx].copy(
                            shieldCharges = workingBoard[existingIdx].shieldCharges + 1
                        )
                    } else {
                        workingBoard.add(step.targetPiece)
                    }
                }
            }
            val preSmiteBoard = workingBoard.toList()

            // Beat 0: show move/capture slash with lightning victims still standing
            _game.update {
                it.copy(
                    board = preSmiteBoard,
                    turn = current.turn,
                    selectedPieceId = null,
                    forcedPieceId = nextForced,
                    legalMoves = emptyList(),
                    isResolvingEffectSequence = true,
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
                    activeEffects = it.activeEffects + primaryEffects,
                    shakeCounter = if (outcome.shieldBlocked || outcome.thornTriggered || outcome.enemyCapturedCount > 1) it.shakeCounter + 1 else it.shakeCounter,
                    undoAvailable = false,
                    statusBanner = null,
                    enemyCapturesForRegen = nextEnemyCapturesForRegen,
                    playerLossesThisMatch = nextPlayerLosses,
                    turnJumpCount = nextTurnJumpCount,
                    kingsCapturedThisMatch = nextKingsCaptured,
                    darkCapturesThisMatch = nextDarkCaptures,
                    revivedThisMatch = nextRevivedThisMatch,
                    crownsThisMatch = nextCrownsThisMatch,
                )
            }

            effectSequenceJob?.cancel()
            var myEffectJob: Job? = null
            myEffectJob = viewModelScope.launch {
                try {
                    // Brief beat so the primary capture jump and slash register first
                    delay(220L)

                    // Beat 1: fire each lightning bolt onto its victim BEFORE removing or cracking it
                    var displayBoard = preSmiteBoard
                    outcome.smiteSteps.forEachIndexed { idx, step ->
                        val boltEffect = outcome.effects.firstOrNull { it.id == step.effectId }?.copy(delayMs = 0L)
                            ?: BoardEffect(
                                id = step.effectId,
                                row = step.targetPiece.row,
                                col = step.targetPiece.col,
                                type = EffectType.CROWN_SMITE,
                                color = step.color,
                                label = step.label,
                                delayMs = 0L,
                            )
                        _hapticCue.tryEmit(HapticCue.SHIELD_BREAK)
                        _game.update { st ->
                            st.copy(
                                activeEffects = st.activeEffects + boltEffect,
                                shakeCounter = st.shakeCounter + 1,
                            )
                        }
                        delay(200L)
                        val impactFxId = if (step.shieldBroken) ++uiEffectIdSeq else null
                        val impactFx = if (impactFxId != null) {
                            BoardEffect(
                                id = impactFxId,
                                row = step.targetPiece.row,
                                col = step.targetPiece.col,
                                type = EffectType.SHIELD_BREAK,
                                color = Color(0xFF63A8E8),
                                label = "CRACK!",
                                delayMs = 0L,
                            )
                        } else null
                        displayBoard = displayBoard.mapNotNull { p ->
                            if (p.id != step.targetPiece.id) p
                            else if (step.destroyed) null
                            else if (step.shieldBroken) p.copy(shieldCharges = (p.shieldCharges - 1).coerceAtLeast(0))
                            else p
                        }
                        _game.update { st ->
                            st.copy(
                                board = displayBoard,
                                activeEffects = if (impactFx != null) st.activeEffects + impactFx else st.activeEffects,
                            )
                        }
                        val cleanupIds = buildSet {
                            add(boltEffect.id)
                            if (impactFxId != null) add(impactFxId)
                        }
                        launch {
                            delay(860L)
                            _game.update { st ->
                                st.copy(activeEffects = st.activeEffects.filterNot { eff -> eff.id in cleanupIds })
                            }
                        }
                        if (idx < outcome.smiteSteps.lastIndex) {
                            delay(170L)
                        }
                    }

                    // Beat 2: apply final board, pop secondary effects, status banner, and cut-in/transition
                    delay(120L)
                    _game.update { st ->
                        st.copy(
                            board = resolvedBoard,
                            turn = nextTurn,
                            selectedPieceId = nextSelectedId,
                            forcedPieceId = nextForced,
                            legalMoves = nextLegal,
                            isResolvingEffectSequence = false,
                            activeEffects = st.activeEffects + staggeredSecondaryEffects + extraRealmEffects,
                            shakeCounter = if (shouldShake) st.shakeCounter + 1 else st.shakeCounter,
                            undoAvailable = undoStack.isNotEmpty() && st.mode != GameMode.ROGUELIKE,
                            statusBanner = finalBanner,
                            specialTiles = nextTiles,
                            bossGimmickState = nextGimmickState,
                        )
                    }
                    if (outcome.crowned) {
                        _hapticCue.tryEmit(HapticCue.CROWN)
                    }
                    emitReactionsAndTransition()

                    val cleanupLaterIds = primaryEffectIds + staggeredSecondaryEffects.map { it.id }.toSet() + extraRealmEffects.map { it.id }.toSet()
                    if (cleanupLaterIds.isNotEmpty()) {
                        val maxDelay = maxOf(
                            staggeredSecondaryEffects.maxOfOrNull { it.delayMs } ?: 0L,
                            extraRealmEffects.maxOfOrNull { it.delayMs } ?: 0L,
                        )
                        launch {
                            delay(940L + maxDelay)
                            _game.update { st ->
                                st.copy(activeEffects = st.activeEffects.filterNot { eff -> eff.id in cleanupLaterIds })
                            }
                        }
                    }

                    if (isOver) {
                        handleGameOver(winner)
                        return@launch
                    }
                    persistCurrentState(isUpgradeDraft = false)
                    if (current.mode.isVsAi && nextTurn == Player.DARK) {
                        scheduleAiMove()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (err: Throwable) {
                    Log.w(TAG, "Effect sequence aborted; restoring final board state", err)
                    _game.update { st ->
                        st.copy(
                            board = resolvedBoard,
                            turn = nextTurn,
                            selectedPieceId = nextSelectedId,
                            forcedPieceId = nextForced,
                            legalMoves = nextLegal,
                            isResolvingEffectSequence = false,
                            statusBanner = finalBanner,
                            specialTiles = nextTiles,
                            bossGimmickState = nextGimmickState,
                        )
                    }
                    if (isOver) {
                        handleGameOver(winner)
                    } else if (current.mode.isVsAi && nextTurn == Player.DARK) {
                        scheduleAiMove()
                    }
                } finally {
                    if (effectSequenceJob === myEffectJob) {
                        effectSequenceJob = null
                        _game.update { st ->
                            if (st.isResolvingEffectSequence) {
                                st.copy(
                                    board = resolvedBoard,
                                    turn = nextTurn,
                                    selectedPieceId = nextSelectedId,
                                    forcedPieceId = nextForced,
                                    legalMoves = nextLegal,
                                    isResolvingEffectSequence = false,
                                )
                            } else st
                        }
                    }
                }
            }
            effectSequenceJob = myEffectJob
            return
        }

        // Non-smite move: keep state & game-over synchronous while staggering cascading VFX smoothly
        val staggeredEffects = (outcome.effects + extraRealmEffects).map { eff ->
            val delayMs = when (eff.type) {
                EffectType.CAPTURE, EffectType.SHIELD_BREAK, EffectType.THORN_STRIKE -> 0L
                EffectType.EMBER_BLAST, EffectType.TILE_LAVA -> 120L
                EffectType.SMOKE_VANISH, EffectType.TILE_PORTAL -> 160L
                EffectType.CROWNED, EffectType.SHIELD_GAIN, EffectType.REVIVE, EffectType.TILE_RUNE -> 220L
                EffectType.MULTI_JUMP, EffectType.TILE_WARNING -> 320L
                EffectType.CROWN_SMITE -> 0L
            }
            eff.copy(delayMs = delayMs)
        }
        _game.update {
            it.copy(
                board = resolvedBoard,
                turn = nextTurn,
                selectedPieceId = nextSelectedId,
                forcedPieceId = nextForced,
                legalMoves = nextLegal,
                isResolvingEffectSequence = false,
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
                activeEffects = it.activeEffects + staggeredEffects,
                shakeCounter = if (shouldShake) it.shakeCounter + 1 else it.shakeCounter,
                undoAvailable = undoStack.isNotEmpty() && it.mode != GameMode.ROGUELIKE,
                statusBanner = finalBanner,
                enemyCapturesForRegen = nextEnemyCapturesForRegen,
                playerLossesThisMatch = nextPlayerLosses,
                turnJumpCount = nextTurnJumpCount,
                kingsCapturedThisMatch = nextKingsCaptured,
                darkCapturesThisMatch = nextDarkCaptures,
                revivedThisMatch = nextRevivedThisMatch,
                crownsThisMatch = nextCrownsThisMatch,
                specialTiles = nextTiles,
                bossGimmickState = nextGimmickState,
            )
        }
        emitReactionsAndTransition()

        if (staggeredEffects.isNotEmpty()) {
            val effectIds = staggeredEffects.map { it.id }.toSet()
            val maxDelay = staggeredEffects.maxOfOrNull { it.delayMs } ?: 0L
            viewModelScope.launch {
                delay(940L + maxDelay)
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
        var myAiJob: Job? = null
        myAiJob = viewModelScope.launch {
            try {
                _game.update { it.copy(isAiThinking = true) }
                val transitionWaitMs = _activeBattleTransition.value?.let { (it.durationMs + 120L).coerceAtMost(980L) } ?: 460L
                delay(transitionWaitMs)
                val snapshot = _game.value
                if (snapshot.outcome != null || snapshot.turn != Player.DARK) {
                    return@launch
                }
                val safeForced = sanitizeForcedPieceId(
                    board = snapshot.board,
                    turn = Player.DARK,
                    forcedPieceId = snapshot.forcedPieceId,
                    boardSize = snapshot.boardSize,
                )
                val currentSig = CheckersAi.positionSignature(snapshot.board, Player.DARK)
                val repeats = positionVisitCounts[currentSig] ?: 1
                val simFloor = if (snapshot.mode == GameMode.ROGUELIKE) snapshot.floor else 1
                val aiMods = if (snapshot.mode == GameMode.ROGUELIKE) effectiveRogueMods(snapshot.activeModifiers) else AggregatedModifiers()
                val aiBossMods = if (snapshot.mode == GameMode.ROGUELIKE) AggregatedModifiers.from(snapshot.bossModifiers) else AggregatedModifiers()
                val concession = withContext(Dispatchers.Default) {
                    CheckersAi.evaluateCpuConcessionDetails(
                        board = snapshot.board,
                        aiPlayer = Player.DARK,
                        forcedPieceId = safeForced,
                        noProgressPlies = snapshot.noProgressPlies,
                        positionRepeats = repeats,
                        boardSize = snapshot.boardSize,
                        floor = simFloor,
                        mods = aiMods,
                        bossMods = aiBossMods,
                    )
                }
                if (concession != null && _game.value.outcome == null) {
                    _game.update { it.copy(isAiThinking = false, statusBanner = concession.shortReason) }
                    handleGameOver(
                        winner = Player.RED,
                        aiConcededReason = concession.shortReason,
                        aiConcededTitle = concession.title,
                        aiConcededDetail = concession.explanation,
                    )
                    return@launch
                }
                val move = withContext(Dispatchers.Default) {
                    CheckersAi.chooseMove(
                        board = snapshot.board,
                        aiPlayer = Player.DARK,
                        mode = snapshot.mode,
                        floor = snapshot.floor,
                        forcedPieceId = safeForced,
                        boardSize = snapshot.boardSize,
                        mods = aiMods,
                        bossMods = aiBossMods,
                        roguelikeDifficulty = snapshot.aiDifficulty,
                        specialTiles = snapshot.specialTiles,
                    )
                }
                if (aiJob === myAiJob) {
                    _game.update { it.copy(isAiThinking = false) }
                }
                if (_game.value.outcome == null) {
                    if (move != null) {
                        executeMove(move, saveUndo = false)
                    } else {
                        val (isOver, winner) = CheckersEngine.evaluateWinner(snapshot.board, Player.DARK, snapshot.noProgressPlies, boardSize = snapshot.boardSize)
                        if (isOver) {
                            handleGameOver(winner)
                        } else {
                            val fallbackLegal = CheckersEngine.getLegalMoves(snapshot.board, Player.RED, boardSize = snapshot.boardSize)
                            _game.update {
                                it.copy(
                                    turn = Player.RED,
                                    forcedPieceId = null,
                                    legalMoves = fallbackLegal,
                                    isAiThinking = false,
                                )
                            }
                        }
                    }
                }
            } finally {
                if (aiJob === myAiJob) {
                    aiJob = null
                    _game.update { if (it.isAiThinking) it.copy(isAiThinking = false) else it }
                }
            }
        }
        aiJob = myAiJob
    }

    private fun handleGameOver(
        winner: Player?,
        aiConcededReason: String? = null,
        aiConcededTitle: String? = null,
        aiConcededDetail: String? = null,
    ) {
        val state = _game.value
        val mods = if (state.mode == GameMode.ROGUELIKE) {
            effectiveRogueMods(state.activeModifiers)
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
        val resolvedConcededTitle = aiConcededTitle ?: if (isRawDraw && state.mode.isVsAi) {
            "Forced Stalemate"
        } else {
            null
        }
        val resolvedConcededDetail = aiConcededDetail ?: if (isRawDraw && state.mode.isVsAi) {
            "Neither side could make progress and the NPC was forced into a stalemate after ${state.noProgressPlies} moves, awarding you the victory."
        } else {
            null
        }

        // Every 10th Roguelike floor zooms out to an expanded board for Boss Wave 2 instead of ending.
        if (playerWon && state.mode == GameMode.ROGUELIKE && CheckersEngine.isMilestoneBossFloor(state.floor) && state.bossWave == 1) {
            transitionToBossWave2(state, mods)
            return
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

        // Curse + Grand Board + Ascension multiplier (multiplies ALL winnings in Crypt Run!)
        val curseStacks = if (state.mode == GameMode.ROGUELIKE) state.activeCurseStacks() else 0
        val curseMultiplier = if (state.mode == GameMode.ROGUELIKE) state.activeCurseMultiplier() else 1.0
        val boardBonusStacks = if (state.mode == GameMode.ROGUELIKE) state.activeBoardBonusStacks() else 0
        val boardBonusPct = if (state.mode == GameMode.ROGUELIKE) state.activeBoardBonusPct() else 0
        val ascensionBonusPct = if (state.mode == GameMode.ROGUELIKE) state.activeAscensionBonusPct() else 0
        val ascensionLabel = if (state.mode == GameMode.ROGUELIKE) state.activeAscensionLabel() else ""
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
        val isMilestoneWave2Victory = playerWon &&
            state.mode == GameMode.ROGUELIKE &&
            CheckersEngine.isMilestoneBossFloor(state.floor) &&
            state.bossWave >= 2
        val combinedMatchCaptures = state.capturesThisMatch + state.wave1Captures
        val rawCoins = baseCoins + comboBonusCoins + streakBonusCoins
        val baseFinalCoins = (rawCoins * totalMultiplier).toInt().coerceAtLeast(10)
        // Milestone Wave 2 victory doubles the boss Sovereign payout only (plus carried Wave 1 earnings).
        val finalCoins = if (isMilestoneWave2Victory) {
            (baseFinalCoins * 2) + state.wave1CoinsEarned
        } else {
            baseFinalCoins + state.wave1CoinsEarned
        }
        val combinedFinalMatchScore = finalMatchScore + state.wave1MatchScore

        val newRunScore = if (state.mode == GameMode.ROGUELIKE) state.runScore + combinedFinalMatchScore else combinedFinalMatchScore
        val newRunCaptures = if (state.mode == GameMode.ROGUELIKE) state.runTotalCaptures + combinedMatchCaptures else combinedMatchCaptures
        val newRunCoins = if (state.mode == GameMode.ROGUELIKE) state.runCoinsEarned + finalCoins else finalCoins
        val isFinalRunLoss = state.mode == GameMode.ROGUELIKE && !playerWon

        _hapticCue.tryEmit(if (playerWon) HapticCue.WIN else HapticCue.LOSE)
        if (isYandereThemeActive() && !isDraw) {
            val winnerOwner = if (playerWon) Player.RED else Player.DARK
            val speaker = if (playerWon) RivalSpeaker.PLAYER else RivalSpeaker.OPPONENT
            val line = if (playerWon) RivalVoiceBank.winLine() else RivalVoiceBank.loseLine()
            val speakerPieceId = state.board.firstOrNull { it.owner == winnerOwner && it.isKing }?.id
                ?: state.board.firstOrNull { it.owner == winnerOwner }?.id
            emitRivalVoice(
                RivalVoiceCue(
                    speaker = speaker,
                    text = line,
                    combo = if (playerWon) 6 else 0,
                    pieceId = speakerPieceId,
                ),
            )
            maybeEmitBattleCutIn(
                speaker = speaker,
                text = line,
                badge = if (playerWon) "VICTORY!" else "DEFEAT",
                mood = if (playerWon) RivalMood.BLUSHING else RivalMood.SMUG,
                isHighlight = true,
            )
        }

        val hasNextDraft = state.mode == GameMode.ROGUELIKE && playerWon && RogueModifierCatalog.shouldOfferDraft(state.floor)
        val isBossDraftBoosted = hasNextDraft && CheckersEngine.isBossFloor(state.floor)
        val nextDraftFloor = if (state.mode == GameMode.ROGUELIKE && playerWon && !hasNextDraft) {
            RogueModifierCatalog.nextDraftFloorAfter(state.floor)
        } else {
            0
        }

        val outcomeInfo = GameOutcomeInfo(
            winner = if (playerWon && isRawDraw) Player.RED else winner,
            mode = state.mode,
            floor = state.floor,
            matchScore = combinedFinalMatchScore,
            runScore = newRunScore,
            coinsEarned = finalCoins,
            captures = combinedMatchCaptures,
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
            aiConcededTitle = resolvedConcededTitle,
            aiConcededDetail = resolvedConcededDetail,
            ascensionBonusPct = ascensionBonusPct,
            ascensionLabel = ascensionLabel,
            isMilestoneWave2Victory = isMilestoneWave2Victory,
            hasNextDraft = hasNextDraft,
            isBossDraftBoosted = isBossDraftBoosted,
            nextDraftFloor = nextDraftFloor,
            bossWave = state.bossWave,
            totalBossWaves = state.totalBossWaves,
        )

        val preRolledDraft = if (hasNextDraft) {
            RogueModifierCatalog.draftChoices(
                activeModifiers = state.activeModifiers,
                floor = state.floor + 1,
                count = state.draftChoiceCount(),
                isBossDraftBoosted = isBossDraftBoosted,
            )
        } else {
            emptyList()
        }
        val initialRerolls = (1 + mods.draftRerolls).coerceAtLeast(1)

        _game.update {
            it.copy(
                matchScore = combinedFinalMatchScore,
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

        if (hasNextDraft) {
            persistCurrentState(isUpgradeDraft = true)
        } else if (state.mode == GameMode.ROGUELIKE && playerWon) {
            persistCurrentState(isUpgradeDraft = false)
        } else {
            clearSavedMode(state.mode)
        }

        val profile = currentProfileOrDefault()
        val remainingRedPieces = state.board.count { it.owner == Player.RED }
        val newlyUnlocked = evaluateAndPersistAchievements(
            mode = state.mode,
            playerWon = playerWon,
            floor = state.floor,
            runScore = newRunScore,
            capturesThisMatch = state.capturesThisMatch,
            activeModifierStacks = state.activeModifiers.values.sum(),
            totalWinsAfterMatch = profile.totalWins + if (playerWon) 1L else 0L,
            activeCurseStacks = curseStacks,
            activeSynergyCount = if (state.mode == GameMode.ROGUELIKE) state.activeSynergies().size else 0,
            runTotalCaptures = newRunCaptures,
            playerLossesThisMatch = state.playerLossesThisMatch,
            remainingRedPieces = remainingRedPieces,
            aiDifficulty = state.aiDifficulty,
            boardSize = state.boardSize,
            darkCapturesThisMatch = state.darkCapturesThisMatch,
            revivedThisMatch = state.revivedThisMatch,
            activeModifierIds = state.activeModifiers.keys,
            activeSynergyIds = if (state.mode == GameMode.ROGUELIKE) state.activeSynergies().map { it.id }.toSet() else emptySet(),
        )
        if (playerWon && state.mode == GameMode.ROGUELIKE && equippedWaifuCard() != null) {
            val cardRunFeats = buildList {
                add("gacha_rogue_win_with_card")
                if (CheckersEngine.isBossFloor(state.floor)) add("gacha_rogue_boss_with_card")
            }
            unlockInstantFeats(cardRunFeats)
        }
        val boardRewards = newlyUnlocked.mapNotNull { it.rewardBoardSkinId }
        val pieceRewards = newlyUnlocked.mapNotNull { it.rewardPieceSkinId }
        val comboRewards = newlyUnlocked.mapNotNull { it.rewardComboSkinId }
        val frameRewards = newlyUnlocked.mapNotNull { it.rewardFrameId }
        val musicRewards = newlyUnlocked.mapNotNull { it.rewardMusicTrackId }
        if (comboRewards.isNotEmpty()) {
            val nextCombo = _comboSkinState.value.copy(unlockedIds = _comboSkinState.value.unlockedIds + comboRewards)
            comboSkinStore.save(nextCombo)
            _comboSkinState.value = nextCombo
        }
        if (frameRewards.isNotEmpty()) {
            val nextFrames = _accountFrameState.value.copy(unlockedIds = _accountFrameState.value.unlockedIds + frameRewards)
            accountFrameStore?.save(nextFrames)
            _accountFrameState.value = nextFrames
        }
        if (musicRewards.isNotEmpty()) {
            val nextMusic = _musicTrackState.value.copy(unlockedIds = _musicTrackState.value.unlockedIds + musicRewards)
            musicTrackStore?.save(nextMusic)
            _musicTrackState.value = nextMusic
        }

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

    private fun transitionToBossWave2(state: GameUiState, mods: AggregatedModifiers) {
        aiJob?.cancel()
        cancelSequenceJobs()
        undoStack.clear()
        positionVisitCounts.clear()
        _activeBattleTransition.value = null

        val oldBoardSize = state.boardSize
        val newBoardSize = CheckersEngine.wave2BoardSizeFor(oldBoardSize)
        val extraRoll = RogueModifierCatalog.rollBossModifiers(state.floor)
        val addedAffixEntry = extraRoll.entries.firstOrNull { (id, _) -> id !in state.bossModifiers }
            ?: extraRoll.entries.firstOrNull()
        val wave2BossMods = state.bossModifiers.toMutableMap().apply {
            if (addedAffixEntry != null) {
                put(addedAffixEntry.key, (get(addedAffixEntry.key) ?: 0) + 1)
            }
        }
        val addedAffixName = addedAffixEntry?.key?.let { RogueModifierCatalog.getById(it)?.title }

        val (wave2Board, reinforcementsAdded) = CheckersEngine.createWave2Board(
            floor = state.floor,
            oldBoard = state.board,
            oldBoardSize = oldBoardSize,
            newBoardSize = newBoardSize,
            mods = mods,
            bossMods = AggregatedModifiers.from(wave2BossMods),
        )
        positionVisitCounts[CheckersAi.positionSignature(wave2Board, Player.RED)] = 1
        val legal = CheckersEngine.getLegalMoves(wave2Board, Player.RED, boardSize = newBoardSize)

        val totalMult = state.activeRewardMultiplier()
        val wave1Score = ((state.matchScore + 250) * totalMult).toInt()
        val wave1Coins = ((state.capturesThisMatch * 10 + state.floor * 12) * totalMult).toInt()

        _hapticCue.tryEmit(HapticCue.CROWN)
        if (isYandereThemeActive()) {
            maybeEmitBattleCutIn(
                speaker = RivalSpeaker.OPPONENT,
                text = "You survived Wave 1? How adorable — now face my true army!",
                badge = "WAVE 2!",
                mood = RivalMood.SMUG,
                isHighlight = true,
            )
        }

        _game.value = state.copy(
            board = wave2Board,
            turn = Player.RED,
            selectedPieceId = null,
            legalMoves = legal,
            forcedPieceId = null,
            lastMoveFrom = null,
            lastMoveTo = null,
            isAiThinking = false,
            isOpeningSequenceActive = false,
            isResolvingEffectSequence = false,
            matchScore = 0,
            capturesThisMatch = 0,
            noProgressPlies = 0,
            matchComboScore = 0,
            matchComboCoins = 0,
            captureCombo = 0,
            activeEffects = emptyList(),
            outcome = null,
            undoAvailable = false,
            boardSize = newBoardSize,
            bossModifiers = wave2BossMods,
            enemyCapturesForRegen = 0,
            bossWave = 2,
            totalBossWaves = 2,
            wave1MatchScore = state.wave1MatchScore + wave1Score,
            wave1CoinsEarned = state.wave1CoinsEarned + wave1Coins,
            wave1Captures = state.wave1Captures + state.capturesThisMatch,
            statusBanner = "Floor ${state.floor} • WAVE 2/2 • ${newBoardSize}×${newBoardSize} Arena!",
            specialTiles = SpecialTileSystem.generateTilesForFloor(
                floor = state.floor,
                board = wave2Board,
                boardSize = newBoardSize,
                extraLavaCount = state.temporaryPacts.sumOf { it.bonusStartingLava },
            ),
            bossGimmickState = RealmBossGimmickEngine.initForFloor(state.floor, wave2Board),
        )
        _activeBossWaveTransition.value = BossWaveTransitionEvent(
            id = System.nanoTime(),
            floor = state.floor,
            fromBoardSize = oldBoardSize,
            toBoardSize = newBoardSize,
            extraAffixName = addedAffixName,
            reinforcementsAdded = reinforcementsAdded,
        )
        persistCurrentState(isUpgradeDraft = false)
        val affixMsg = addedAffixName?.let { " • +1 Boss Affix: $it" }.orEmpty()
        _toastMessage.tryEmit("BOSS WAVE 2! Arena expanded to ${newBoardSize}×${newBoardSize} (+$reinforcementsAdded reinforcements)$affixMsg")
    }

    private fun evaluateAndPersistAchievements(
        mode: GameMode,
        playerWon: Boolean,
        floor: Int,
        runScore: Int,
        capturesThisMatch: Int,
        activeModifierStacks: Int,
        totalWinsAfterMatch: Long,
        activeCurseStacks: Int = 0,
        activeSynergyCount: Int = 0,
        runTotalCaptures: Int = 0,
        playerLossesThisMatch: Int = 0,
        remainingRedPieces: Int = 0,
        aiDifficulty: GameMode = GameMode.AI_MEDIUM,
        boardSize: Int = CheckersEngine.BOARD_SIZE,
        darkCapturesThisMatch: Int = 0,
        revivedThisMatch: Boolean = false,
        activeModifierIds: Set<String> = emptySet(),
        activeSynergyIds: Set<String> = emptySet(),
    ): List<AchievementDef> {
        val current = _achievementProgress.value
        val updatedAiModes = if (playerWon && mode in listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD)) {
            current.beatenAiModes + mode
        } else {
            current.beatenAiModes
        }
        val updatedHardAiWins = current.hardAiWins + if (playerWon && mode == GameMode.AI_HARD) 1 else 0

        val candidates = mutableListOf<String>()
        if (playerWon && mode == GameMode.ROGUELIKE) {
            if (floor >= 1) candidates += "first_crypt_clear"
            if (floor >= 3) candidates += "rogue_floor_3"
            if (floor >= 5) candidates += "rogue_floor_5"
            if (floor >= 8) candidates += "rogue_floor_8"
            if (floor >= 10 && (aiDifficulty == GameMode.AI_MEDIUM || aiDifficulty == GameMode.AI_HARD)) {
                candidates += "rogue_clear_knight"
            }
            if (floor >= 25) candidates += "rogue_floor_25"
            if (floor >= 25 && aiDifficulty == GameMode.AI_HARD) candidates += "feat_inquisitor_floor_25"
            if (floor >= 50) candidates += "rogue_floor_50"
            if (floor >= 55) candidates += "rogue_asc_1"
            if (floor >= 70) candidates += "rogue_asc_2"
            if (floor >= 85) candidates += "rogue_asc_3"
            if (floor >= 100) candidates += "rogue_floor_100"
            if (activeModifierStacks >= 5) candidates += "relic_hoarder"
            if (activeSynergyCount >= 3) candidates += "synergy_master"
            if (activeCurseStacks >= 5) candidates += "curse_pact_5"
            if (activeCurseStacks >= 10) candidates += "feat_curse_10_clear"
            if (CheckersEngine.isBossFloor(floor) && playerLossesThisMatch == 0) {
                candidates += "feat_flawless_boss"
            }
            if (remainingRedPieces == 1) candidates += "feat_one_piece_win"
            if (boardSize >= 12 && activeSynergyCount >= 4) candidates += "feat_grand_board_synergy"
            if (revivedThisMatch) candidates += "play_revive_and_win"
            activeModifierIds.forEach { id ->
                if (RogueModifierCatalog.getById(id)?.rarity == UpgradeRarity.RELIC) {
                    candidates += "relic_mod_$id"
                }
            }
            activeSynergyIds.forEach { synId ->
                candidates += "synergy_$synId"
            }
        }
        if (playerWon && capturesThisMatch >= 6 && remainingRedPieces >= 8) {
            candidates += "play_full_board_sweep"
        }
        if (playerWon && playerLossesThisMatch >= 8) {
            candidates += "play_back_from_brink"
        }
        if (mode == GameMode.ROGUELIKE && runScore >= 5000) {
            candidates += "rogue_score_5000"
        }
        if (mode == GameMode.ROGUELIKE && runScore >= 25000) {
            candidates += "rogue_score_25000"
        }
        if (mode == GameMode.ROGUELIKE && runScore >= 100000) {
            candidates += "rogue_score_100000"
        }
        if (mode == GameMode.ROGUELIKE && runTotalCaptures >= 100) {
            candidates += "capture_100_career"
        }
        if (playerWon) {
            when (mode) {
                GameMode.AI_EASY -> {
                    candidates += "ai_easy_win"
                    if (playerLossesThisMatch == 0) candidates += "ai_easy_flawless"
                }
                GameMode.AI_MEDIUM -> {
                    candidates += "ai_medium_win"
                    if (playerLossesThisMatch == 0) candidates += "ai_medium_flawless"
                }
                GameMode.AI_HARD -> {
                    candidates += "ai_hard_win"
                    if (playerLossesThisMatch == 0) candidates += "ai_hard_flawless"
                }
                else -> Unit
            }
        }
        if (updatedHardAiWins >= 3) {
            candidates += "ai_hard_streak_3"
        }
        if (updatedAiModes.containsAll(listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD))) {
            candidates += "ai_trifecta"
        }
        if (mode == GameMode.LOCAL_PVP) {
            candidates += "pvp_first_match"
            if (maxOf(capturesThisMatch, darkCapturesThisMatch) >= 10) {
                candidates += "pvp_capture_10"
            }
        }
        if (capturesThisMatch >= 10) {
            candidates += "capture_master"
        }
        if (totalWinsAfterMatch >= 10L) {
            candidates += "veteran_10"
        }
        if (totalWinsAfterMatch >= 50L) {
            candidates += "veteran_50"
        }

        val newlyUnlockedIds = candidates.filterNot { it in current.unlockedIds }.distinct()
        if (newlyUnlockedIds.isEmpty() && updatedAiModes == current.beatenAiModes && updatedHardAiWins == current.hardAiWins) {
            return emptyList()
        }

        val updatedProgress = AchievementProgress(
            unlockedIds = current.unlockedIds + newlyUnlockedIds,
            beatenAiModes = updatedAiModes,
            hardAiWins = updatedHardAiWins,
        )
        achievementStore.save(updatedProgress)
        _achievementProgress.value = updatedProgress

        val defs = newlyUnlockedIds.mapNotNull(AchievementCatalog::getById)
        if (defs.size == 1) {
            val d = defs.first()
            val rewardNote = if (d.isSecretReward) " Reward unlocked in Unlocks!" else ""
            _toastMessage.tryEmit("Achievement: ${d.title}!$rewardNote")
        } else if (defs.size > 1) {
            val hasSecret = defs.any { it.isSecretReward }
            val rewardNote = if (hasSecret) " Check Unlocks for new rewards!" else ""
            _toastMessage.tryEmit("Unlocked ${defs.size} achievements!$rewardNote")
        }
        return defs
    }

    private fun unlockInstantFeats(ids: List<String>) {
        val current = _achievementProgress.value
        val newlyUnlockedIds = ids.filterNot { it in current.unlockedIds }.distinct()
        if (newlyUnlockedIds.isEmpty()) return

        val updated = current.copy(unlockedIds = current.unlockedIds + newlyUnlockedIds)
        achievementStore.save(updated)
        _achievementProgress.value = updated

        val defs = newlyUnlockedIds.mapNotNull(AchievementCatalog::getById)
        val boardRewards = defs.mapNotNull { it.rewardBoardSkinId }
        val pieceRewards = defs.mapNotNull { it.rewardPieceSkinId }
        if (boardRewards.isNotEmpty() || pieceRewards.isNotEmpty()) {
            val profile = currentProfileOrDefault()
            viewModelScope.launch {
                repository.grantAchievementSkins(
                    boardSkinIds = boardRewards,
                    pieceSkinIds = pieceRewards,
                    currentProfile = profile,
                )
            }
        }
        val frameRewards = defs.mapNotNull { it.rewardFrameId }
        if (frameRewards.isNotEmpty()) {
            val nextFrames = _accountFrameState.value.copy(
                unlockedIds = _accountFrameState.value.unlockedIds + frameRewards,
            )
            accountFrameStore?.save(nextFrames)
            _accountFrameState.value = nextFrames
        }
        val comboRewards = defs.mapNotNull { it.rewardComboSkinId }
        if (comboRewards.isNotEmpty()) {
            val nextSkins = _comboSkinState.value.copy(
                unlockedIds = _comboSkinState.value.unlockedIds + comboRewards,
            )
            comboSkinStore.save(nextSkins)
            _comboSkinState.value = nextSkins
        }
        val musicRewards = defs.mapNotNull { it.rewardMusicTrackId }
        if (musicRewards.isNotEmpty()) {
            val nextMusic = _musicTrackState.value.copy(
                unlockedIds = _musicTrackState.value.unlockedIds + musicRewards,
            )
            musicTrackStore?.save(nextMusic)
            _musicTrackState.value = nextMusic
        }
        if (defs.size == 1) {
            val d = defs.first()
            val rewardTag = if (d.isSecretReward) " New unlock awarded in Unlocks!" else ""
            _toastMessage.tryEmit("Feat: ${d.title}!$rewardTag")
        } else {
            val hasReward = defs.any { it.isSecretReward }
            val rewardTag = if (hasReward) " Check Unlocks for new rewards!" else ""
            _toastMessage.tryEmit("Unlocked ${defs.size} achievements!$rewardTag")
        }
    }

    private fun checkComboAchievements(
        combo: Int,
        mode: GameMode,
        isPlayerTurn: Boolean,
    ) {
        val current = _achievementProgress.value
        val candidates = mutableListOf<String>()
        if (mode == GameMode.ROGUELIKE && isPlayerTurn) {
            if (combo >= 3) candidates += "combo_3_chain"
            if (combo >= 5) candidates += "combo_5_chain"
            if (combo >= 8) candidates += "combo_8_chain"
            if (combo >= 10) candidates += "feat_combo_10_chain"
            if (combo >= 12) candidates += "play_combo_12_chain"
            if (combo >= 15) candidates += "play_combo_15_chain"
            if (combo >= 20) candidates += "play_combo_20_chain"
        }
        if (mode in listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD) && isPlayerTurn && combo >= 4) {
            candidates += "ai_combo_4_sp"
        }
        if (mode in listOf(GameMode.AI_MEDIUM, GameMode.AI_HARD) && isPlayerTurn && combo >= 6) {
            candidates += "play_sp_combo_6"
        }
        if (mode == GameMode.LOCAL_PVP && combo >= 3) {
            candidates += "pvp_combo_3"
        }
        if (mode == GameMode.LOCAL_PVP && combo >= 5) {
            candidates += "play_pvp_combo_5"
        }
        val newlyUnlockedIds = candidates.filterNot { it in current.unlockedIds }.distinct()
        if (newlyUnlockedIds.isEmpty()) return

        val updated = current.copy(unlockedIds = current.unlockedIds + newlyUnlockedIds)
        achievementStore.save(updated)
        _achievementProgress.value = updated

        val defs = newlyUnlockedIds.mapNotNull(AchievementCatalog::getById)
        val boardRewards = defs.mapNotNull { it.rewardBoardSkinId }
        val pieceRewards = defs.mapNotNull { it.rewardPieceSkinId }
        if (boardRewards.isNotEmpty() || pieceRewards.isNotEmpty()) {
            val profile = currentProfileOrDefault()
            viewModelScope.launch {
                repository.grantAchievementSkins(
                    boardSkinIds = boardRewards,
                    pieceSkinIds = pieceRewards,
                    currentProfile = profile,
                )
            }
        }
        val comboRewards = defs.mapNotNull { it.rewardComboSkinId }
        if (comboRewards.isNotEmpty()) {
            val nextSkins = _comboSkinState.value.copy(
                unlockedIds = _comboSkinState.value.unlockedIds + comboRewards,
            )
            comboSkinStore.save(nextSkins)
            _comboSkinState.value = nextSkins
        }
        val frameRewards = defs.mapNotNull { it.rewardFrameId }
        if (frameRewards.isNotEmpty()) {
            val nextFrames = _accountFrameState.value.copy(
                unlockedIds = _accountFrameState.value.unlockedIds + frameRewards,
            )
            accountFrameStore?.save(nextFrames)
            _accountFrameState.value = nextFrames
        }
        val musicRewards = defs.mapNotNull { it.rewardMusicTrackId }
        if (musicRewards.isNotEmpty()) {
            val nextMusic = _musicTrackState.value.copy(
                unlockedIds = _musicTrackState.value.unlockedIds + musicRewards,
            )
            musicTrackStore?.save(nextMusic)
            _musicTrackState.value = nextMusic
        }
        if (defs.size == 1) {
            val d = defs.first()
            val extra = when {
                d.rewardBoardSkinId != null -> " Secret animated board unlocked!"
                d.rewardPieceSkinId != null -> " Secret animated piece set unlocked!"
                d.rewardMusicTrackId != null -> " Secret music disc unlocked!"
                d.rewardFrameId != null -> " Account Frame unlocked!"
                d.rewardComboSkinId != null -> " Secret animated combo meter unlocked!"
                else -> ""
            }
            _toastMessage.tryEmit("Achievement: ${d.title}!$extra")
        } else {
            val hasSecret = defs.any { it.isSecretReward }
            val extra = if (hasSecret) " Check Unlocks for new rewards!" else ""
            _toastMessage.tryEmit("Unlocked ${defs.size} combo achievements!$extra")
        }
    }

    private fun persistCurrentState(isUpgradeDraft: Boolean) {
        val st = _game.value
        val boardToSave = pendingOpeningFinalBoard ?: st.board
        val snapshot = SavedGameSnapshot(
            mode = st.mode,
            isUpgradeDraft = isUpgradeDraft,
            board = boardToSave,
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
            aiDifficulty = st.aiDifficulty,
            bossWave = st.bossWave,
            totalBossWaves = st.totalBossWaves,
            wave1MatchScore = st.wave1MatchScore,
            wave1CoinsEarned = st.wave1CoinsEarned,
            wave1Captures = st.wave1Captures,
            specialTiles = st.specialTiles,
            bossGimmickState = st.bossGimmickState,
            temporaryPacts = st.temporaryPacts,
            activeEncounter = st.activeEncounter,
            startingArmyWardBonus = st.startingArmyWardBonus,
            startingArmyThornBonus = st.startingArmyThornBonus,
            extraDraftRerollTokens = st.extraDraftRerollTokens,
        )
        savedGameStore.save(snapshot)
        _savedGames.update { it + (st.mode to snapshot) }
        persistAccountCacheNow(snapshot.savedAtMillis)
    }

    private fun clearSavedMode(mode: GameMode) {
        savedGameStore.clear(mode)
        _savedGames.update { it - mode }
    }

    override fun onCleared() {
        aiJob?.cancel()
        cancelSequenceJobs()
        super.onCleared()
    }

    internal companion object {
        const val TAG = "RogueCheckersVM"
        const val YANDERE_BOARD_ID = "yandere_heart"
        const val YANDERE_PIECE_ID = "yandere_heart_pieces"
        const val YANDERE_COMBO_ID = "combo_yandere_heart"
        const val YANDERE_MUSIC_ID = "music_yandere_heart"
        const val DEFAULT_BOARD_SKIN_ID = "obsidian_slate"
        const val DEFAULT_PIECE_SKIN_ID = "tournament_disc"

        /**
         * Returns [forcedPieceId] only if that piece still has at least one legal capture on [board];
         * otherwise returns null so a stale multi-jump lock can never deadlock the turn.
         */
        fun sanitizeForcedPieceId(
            board: List<CheckerPiece>,
            turn: Player,
            forcedPieceId: Int?,
            boardSize: Int,
        ): Int? {
            if (forcedPieceId == null) return null
            return forcedPieceId.takeIf { fid ->
                CheckersEngine.getLegalMoves(board, turn, fid, boardSize = boardSize).isNotEmpty()
            }
        }
    }
}
