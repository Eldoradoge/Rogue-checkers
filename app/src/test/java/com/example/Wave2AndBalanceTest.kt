package com.example

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.achievements.AchievementStore
import com.example.data.AccountFrameStore
import com.example.data.ComboSkinStore
import com.example.data.LocalGameRepository
import com.example.data.MusicTrackStore
import com.example.data.RivalSkinStore
import com.example.data.SavedGameSnapshot
import com.example.data.SavedGameStore
import com.example.data.WaifuGachaStore
import com.example.game.AggregatedModifiers
import com.example.game.CheckerPiece
import com.example.game.CheckersEngine
import com.example.game.ChessPieceType
import com.example.game.GameMode
import com.example.game.Player
import com.example.game.RogueModifierCatalog
import com.example.ui.RogueCheckersViewModel
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Wave2AndBalanceTest {

    private lateinit var context: Context

    private companion object {
        const val USER_ID = "offline_wave2_test"
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        listOf(
            "rogue_checkers_offline_v1",
            "rogue_checkers_saves_v1",
            "rogue_checkers_achievements_v1",
            "rogue_checkers_combo_skins_v1",
            "rogue_checkers_music_tracks_v1",
            "rogue_checkers_audio_prefs",
            "rogue_checkers_rival_voices_v1",
            RivalSkinStore.PREFS_NAME,
            "rogue_checkers_account_frames_v1",
            "rogue_checkers_waifu_gacha_v1",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    private fun createViewModel(savedGameStore: SavedGameStore): RogueCheckersViewModel {
        return RogueCheckersViewModel(
            repository = LocalGameRepository(context, USER_ID),
            savedGameStore = savedGameStore,
            achievementStore = AchievementStore(context, USER_ID),
            comboSkinStore = ComboSkinStore(context, USER_ID),
            musicTrackStore = MusicTrackStore(context, USER_ID),
            currentUserId = USER_ID,
            initialDisplayName = "Tester",
            rivalSkinStore = RivalSkinStore,
            appContext = context,
            accountFrameStore = AccountFrameStore(context, USER_ID),
            waifuGachaStore = WaifuGachaStore(context, USER_ID),
        )
    }

    @Test
    fun `milestone boss floors trigger every 10th floor only`() {
        assertTrue(CheckersEngine.isMilestoneBossFloor(10))
        assertTrue(CheckersEngine.isMilestoneBossFloor(20))
        assertTrue(CheckersEngine.isMilestoneBossFloor(30))
        assertFalse(CheckersEngine.isMilestoneBossFloor(0))
        assertFalse(CheckersEngine.isMilestoneBossFloor(5))
        assertFalse(CheckersEngine.isMilestoneBossFloor(15))
        assertFalse(CheckersEngine.isMilestoneBossFloor(11))

        assertEquals(10, CheckersEngine.wave2BoardSizeFor(8))
        assertEquals(12, CheckersEngine.wave2BoardSizeFor(10))
        assertEquals(CheckersEngine.MAX_BOARD_SIZE, CheckersEngine.wave2BoardSizeFor(CheckersEngine.MAX_BOARD_SIZE))
    }

    @Test
    fun `createWave2Board expands 8 to 10 preserves surviving pieces and adds reinforcements`() {
        val survivingRed = listOf(
            CheckerPiece(id = 101, row = 6, col = 3, owner = Player.RED, isKing = true, shieldCharges = 2, hasThornMail = true),
            CheckerPiece(id = 102, row = 7, col = 0, owner = Player.RED, isKing = false, chessType = ChessPieceType.KNIGHT, shieldCharges = 1),
        )
        val (wave2Board, reinforcementsAdded) = CheckersEngine.createWave2Board(
            floor = 10,
            oldBoard = survivingRed,
            oldBoardSize = 8,
            newBoardSize = 10,
            mods = AggregatedModifiers(),
            bossMods = AggregatedModifiers(),
        )

        assertTrue("Expected 2-3 reinforcements, got $reinforcementsAdded", reinforcementsAdded in 2..3)
        val redPieces = wave2Board.filter { it.owner == Player.RED }
        val darkPieces = wave2Board.filter { it.owner == Player.DARK }

        assertEquals(survivingRed.size + reinforcementsAdded, redPieces.size)
        assertTrue("Wave 2 should field an escalated DARK army", darkPieces.size >= 12)
        assertTrue("King crown, shield, and thorns should carry over", redPieces.any { it.isKing && it.shieldCharges == 2 && it.hasThornMail })
        assertTrue("Chess knight role and shield should carry over", redPieces.any { it.chessType == ChessPieceType.KNIGHT && it.shieldCharges == 1 })
        assertTrue("All pieces must remain inside 10x10 bounds", wave2Board.all { it.row in 0 until 10 && it.col in 0 until 10 })
    }

    @Test
    fun `draft cadence offers altar every 2 floors plus boss floors`() {
        assertFalse(RogueModifierCatalog.shouldOfferDraft(1))
        assertTrue(RogueModifierCatalog.shouldOfferDraft(2))
        assertFalse(RogueModifierCatalog.shouldOfferDraft(3))
        assertTrue(RogueModifierCatalog.shouldOfferDraft(4))
        assertTrue(RogueModifierCatalog.shouldOfferDraft(5))
        assertTrue(RogueModifierCatalog.shouldOfferDraft(6))
        assertFalse(RogueModifierCatalog.shouldOfferDraft(7))
        assertTrue(RogueModifierCatalog.shouldOfferDraft(8))
        assertFalse(RogueModifierCatalog.shouldOfferDraft(9))
        assertTrue(RogueModifierCatalog.shouldOfferDraft(10))
        assertFalse(RogueModifierCatalog.shouldOfferDraft(11))
        assertTrue(RogueModifierCatalog.shouldOfferDraft(15))

        assertEquals(2, RogueModifierCatalog.nextDraftFloorAfter(1))
        assertEquals(4, RogueModifierCatalog.nextDraftFloorAfter(2))
        assertEquals(5, RogueModifierCatalog.nextDraftFloorAfter(4))
        assertEquals(10, RogueModifierCatalog.nextDraftFloorAfter(8))
    }

    @Test
    fun `aggregated modifiers enforce tightened power caps`() {
        val stacked = RogueModifierCatalog.all.associate { it.id to 50 }
        val mods = AggregatedModifiers.from(stacked)

        assertTrue("startKings capped at 5, got ${mods.startKings}", mods.startKings <= 5)
        assertTrue("extraShields capped at 8, got ${mods.extraShields}", mods.extraShields <= 8)
        assertTrue("reviveCount capped at 2, got ${mods.reviveCount}", mods.reviveCount <= 2)
        assertTrue("smiteOnStart capped at 2, got ${mods.smiteOnStart}", mods.smiteOnStart <= 2)
        assertTrue("extraKnights capped at 2, got ${mods.extraKnights}", mods.extraKnights <= 2)
        assertTrue("extraRooks capped at 2, got ${mods.extraRooks}", mods.extraRooks <= 2)
    }

    @Test
    fun `saved game store round trips wave 2 fields and defaults legacy json`() {
        val store = SavedGameStore(context, USER_ID)
        val snapshot = SavedGameSnapshot(
            mode = GameMode.ROGUELIKE,
            isUpgradeDraft = false,
            board = listOf(
                CheckerPiece(id = 1, row = 9, col = 0, owner = Player.RED, isKing = true),
                CheckerPiece(id = 2, row = 0, col = 1, owner = Player.DARK),
            ),
            turn = Player.RED,
            forcedPieceId = null,
            lastMoveFrom = null,
            lastMoveTo = null,
            floor = 10,
            runScore = 900,
            matchScore = 300,
            capturesThisMatch = 5,
            runTotalCaptures = 25,
            runCoinsEarned = 420,
            noProgressPlies = 0,
            activeModifiers = emptyMap(),
            upgradeDraftOptionIds = emptyList(),
            draftRerollsRemaining = 1,
            revivesRemaining = 0,
            totalPlayerCapturesForHeal = 0,
            undoStack = emptyList(),
            savedAtMillis = 123456L,
            boardSize = 10,
            bossWave = 2,
            totalBossWaves = 2,
            wave1MatchScore = 450,
            wave1CoinsEarned = 210,
            wave1Captures = 12,
        )

        store.save(snapshot)
        val loaded = store.load(GameMode.ROGUELIKE)
        assertNotNull(loaded)
        assertEquals(2, loaded!!.bossWave)
        assertEquals(2, loaded.totalBossWaves)
        assertEquals(450, loaded.wave1MatchScore)
        assertEquals(210, loaded.wave1CoinsEarned)
        assertEquals(12, loaded.wave1Captures)
        assertTrue(loaded.summaryText().contains("W2/2"))

        // Legacy JSON missing wave fields should still decode cleanly to Wave 1/1
        val prefs = context.getSharedPreferences("rogue_checkers_saves_v1", Context.MODE_PRIVATE)
        val key = "save_${USER_ID}_${GameMode.ROGUELIKE.apiKey}"
        val raw = JSONObject(prefs.getString(key, "{}")!!)
        raw.remove("bossWave")
        raw.remove("totalBossWaves")
        raw.remove("wave1MatchScore")
        raw.remove("wave1CoinsEarned")
        raw.remove("wave1Captures")
        prefs.edit().putString(key, raw.toString()).commit()

        val legacyLoaded = store.load(GameMode.ROGUELIKE)
        assertNotNull(legacyLoaded)
        assertEquals(1, legacyLoaded!!.bossWave)
        assertEquals(1, legacyLoaded.totalBossWaves)
        assertEquals(0, legacyLoaded.wave1MatchScore)
        assertEquals(0, legacyLoaded.wave1CoinsEarned)
        assertEquals(0, legacyLoaded.wave1Captures)
    }

    @Test
    fun `floor 10 wave 1 victory transitions to wave 2 and wave 2 victory awards milestone outcome`() {
        val store = SavedGameStore(context, USER_ID)
        // RED at (5,2) can jump DARK at (4,3) -> landing on (3,4) to clear Wave 1
        store.save(
            SavedGameSnapshot(
                mode = GameMode.ROGUELIKE,
                isUpgradeDraft = false,
                board = listOf(
                    CheckerPiece(id = 1, row = 5, col = 2, owner = Player.RED, isKing = true),
                    CheckerPiece(id = 2, row = 4, col = 3, owner = Player.DARK),
                ),
                turn = Player.RED,
                forcedPieceId = null,
                lastMoveFrom = null,
                lastMoveTo = null,
                floor = 10,
                runScore = 1000,
                matchScore = 200,
                capturesThisMatch = 4,
                runTotalCaptures = 30,
                runCoinsEarned = 500,
                noProgressPlies = 0,
                activeModifiers = emptyMap(),
                upgradeDraftOptionIds = emptyList(),
                draftRerollsRemaining = 1,
                revivesRemaining = 0,
                totalPlayerCapturesForHeal = 0,
                undoStack = emptyList(),
                savedAtMillis = 1000L,
                boardSize = 8,
                bossWave = 1,
                totalBossWaves = 2,
            ),
        )

        val vm = createViewModel(store)
        shadowOf(Looper.getMainLooper()).idle()
        vm.resumeGame(GameMode.ROGUELIKE)
        shadowOf(Looper.getMainLooper()).idle()

        vm.onSquareTapped(5, 2)
        vm.onSquareTapped(3, 4)
        shadowOf(Looper.getMainLooper()).idle()

        val wave2State = vm.game.value
        assertNull("Wave 1 win on floor 10 must not show outcome dialog", wave2State.outcome)
        assertEquals(2, wave2State.bossWave)
        assertEquals(2, wave2State.totalBossWaves)
        assertEquals(10, wave2State.boardSize)
        assertNotNull(vm.activeBossWaveTransition.value)
        assertTrue(wave2State.board.any { it.owner == Player.RED && it.isKing })
        assertTrue(wave2State.board.any { it.owner == Player.DARK })

        // Now simulate being 1 capture away from winning Wave 2 on Floor 10
        store.save(
            SavedGameSnapshot(
                mode = GameMode.ROGUELIKE,
                isUpgradeDraft = false,
                board = listOf(
                    CheckerPiece(id = 1, row = 5, col = 2, owner = Player.RED, isKing = true),
                    CheckerPiece(id = 2, row = 4, col = 3, owner = Player.DARK),
                ),
                turn = Player.RED,
                forcedPieceId = null,
                lastMoveFrom = null,
                lastMoveTo = null,
                floor = 10,
                runScore = wave2State.runScore,
                matchScore = 250,
                capturesThisMatch = 6,
                runTotalCaptures = 36,
                runCoinsEarned = wave2State.runCoinsEarned,
                noProgressPlies = 0,
                activeModifiers = emptyMap(),
                upgradeDraftOptionIds = emptyList(),
                draftRerollsRemaining = 1,
                revivesRemaining = 0,
                totalPlayerCapturesForHeal = 0,
                undoStack = emptyList(),
                savedAtMillis = 2000L,
                boardSize = 10,
                bossWave = 2,
                totalBossWaves = 2,
                wave1MatchScore = wave2State.wave1MatchScore,
                wave1CoinsEarned = wave2State.wave1CoinsEarned,
                wave1Captures = wave2State.wave1Captures,
            ),
        )

        val vm2 = createViewModel(store)
        shadowOf(Looper.getMainLooper()).idle()
        vm2.resumeGame(GameMode.ROGUELIKE)
        shadowOf(Looper.getMainLooper()).idle()
        vm2.onSquareTapped(5, 2)
        vm2.onSquareTapped(3, 4)
        shadowOf(Looper.getMainLooper()).idle()

        val outcome = vm2.game.value.outcome
        assertNotNull("Wave 2 win must show final outcome dialog", outcome)
        assertTrue(outcome!!.isMilestoneWave2Victory)
        assertTrue(outcome.hasNextDraft)
        assertTrue(outcome.isBossDraftBoosted)
        assertEquals(2, outcome.bossWave)
        assertEquals(2, outcome.totalBossWaves)
    }
}
