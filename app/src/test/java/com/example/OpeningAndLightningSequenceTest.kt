package com.example

import android.content.Context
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
import com.example.game.CheckerMove
import com.example.game.CheckerPiece
import com.example.game.CheckersEngine
import com.example.game.EffectType
import com.example.game.GameMode
import com.example.game.Player
import com.example.ui.AppScreen
import com.example.ui.RogueCheckersViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpeningAndLightningSequenceTest {

    private lateinit var context: Context

    private companion object {
        const val USER_ID = "offline_seq_test"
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
    fun `opening salvo keeps victims on initialBoard and removes them step by step`() {
        val mods = AggregatedModifiers(smiteOnStart = 2)
        val setup = CheckersEngine.createInitialBoardWithOpeningBlasts(
            mode = GameMode.ROGUELIKE,
            floor = 1,
            mods = mods,
            boardSize = 8,
        )

        assertEquals(2, setup.blastSteps.size)
        val initialDarkCount = setup.initialBoard.count { it.owner == Player.DARK }
        val finalDarkCount = setup.finalBoard.count { it.owner == Player.DARK }
        assertEquals(initialDarkCount - 2, finalDarkCount)

        // Each blast target must exist on initialBoard before the salvo fires
        for (step in setup.blastSteps) {
            assertTrue(setup.initialBoard.any { it.id == step.targetPieceId })
            assertEquals(EffectType.CROWN_SMITE, step.effect.type)
            assertTrue(step.destroyed)
        }

        // First step removes 1 enemy unit; second step yields finalBoard
        assertEquals(initialDarkCount - 1, setup.blastSteps[0].boardAfter.count { it.owner == Player.DARK })
        assertEquals(finalDarkCount, setup.blastSteps[1].boardAfter.count { it.owner == Player.DARK })
        assertEquals(setup.finalBoard.size, setup.blastSteps.last().boardAfter.size)

        // Delegate helper stays consistent with finalBoard composition
        val delegated = CheckersEngine.createInitialBoard(
            mode = GameMode.ROGUELIKE,
            floor = 1,
            mods = mods,
            boardSize = 8,
        )
        assertEquals(setup.finalBoard.count { it.owner == Player.DARK }, delegated.count { it.owner == Player.DARK })
        assertEquals(setup.finalBoard.count { it.owner == Player.RED }, delegated.count { it.owner == Player.RED })
    }

    @Test
    fun `combo capture chain smite records pre-strike victim snapshots matching effect ids`() {
        val board = listOf(
            CheckerPiece(id = 1, row = 5, col = 2, owner = Player.RED, isKing = false),
            CheckerPiece(id = 2, row = 4, col = 3, owner = Player.DARK, isKing = false),
            CheckerPiece(id = 3, row = 1, col = 0, owner = Player.DARK, isKing = false),
            CheckerPiece(id = 4, row = 1, col = 4, owner = Player.DARK, isKing = false),
        )
        val move = CheckerMove(
            pieceId = 1,
            fromRow = 5,
            fromCol = 2,
            toRow = 3,
            toCol = 4,
            capturedRow = 4,
            capturedCol = 3,
            capturedPieceId = 2,
        )
        val outcome = CheckersEngine.applyMove(
            board = board,
            move = move,
            mods = AggregatedModifiers(chainSmiteCount = 2),
            isMultiJumpContinuation = true,
            emitEffects = true,
            boardSize = 8,
            floor = 1,
        )

        assertTrue(outcome.crownSmiteCount >= 1)
        assertEquals(outcome.crownSmiteCount, outcome.smiteSteps.size)
        val smiteEffectIds = outcome.effects
            .filter { it.type == EffectType.CROWN_SMITE }
            .map { it.id }
            .toSet()

        for (step in outcome.smiteSteps) {
            assertTrue("smiteStep effectId must match an emitted CROWN_SMITE effect", step.effectId in smiteEffectIds)
            assertTrue(step.destroyed)
            assertFalse(step.shieldBroken)
            // Victim must be absent from post-move board yet preserved in step.targetPiece
            assertTrue(outcome.board.none { it.id == step.targetPiece.id })
            assertEquals(Player.DARK, step.targetPiece.owner)
        }
    }

    @Test
    fun `king capture smite against shielded enemy records shield break before removal`() {
        val board = listOf(
            CheckerPiece(id = 1, row = 5, col = 2, owner = Player.RED, isKing = true),
            CheckerPiece(id = 2, row = 4, col = 3, owner = Player.DARK, isKing = false),
            CheckerPiece(id = 3, row = 1, col = 0, owner = Player.DARK, isKing = false, shieldCharges = 1),
        )
        val move = CheckerMove(
            pieceId = 1,
            fromRow = 5,
            fromCol = 2,
            toRow = 3,
            toCol = 4,
            capturedRow = 4,
            capturedCol = 3,
            capturedPieceId = 2,
        )
        val outcome = CheckersEngine.applyMove(
            board = board,
            move = move,
            mods = AggregatedModifiers(kingCaptureSmite = 1),
            emitEffects = true,
            boardSize = 8,
            floor = 2,
        )

        assertEquals(1, outcome.smiteSteps.size)
        val step = outcome.smiteSteps.first()
        assertEquals(3, step.targetPiece.id)
        assertEquals(1, step.targetPiece.shieldCharges)
        assertTrue(step.shieldBroken)
        assertFalse(step.destroyed)
        val postVictim = outcome.board.firstOrNull { it.id == 3 }
        assertNotNull(postVictim)
        assertEquals(0, postVictim!!.shieldCharges)
    }

    @Test
    fun `autoLoadLatestSavedGame resumes newest save across modes and upgrade draft`() {
        val store = SavedGameStore(context, USER_ID)
        assertNull(createViewModel(store).autoLoadLatestSavedGame(emitToast = false))

        val olderAi = SavedGameSnapshot(
            mode = GameMode.AI_EASY,
            isUpgradeDraft = false,
            board = listOf(
                CheckerPiece(id = 1, row = 5, col = 2, owner = Player.RED),
                CheckerPiece(id = 2, row = 2, col = 3, owner = Player.DARK),
            ),
            turn = Player.RED,
            forcedPieceId = null,
            lastMoveFrom = null,
            lastMoveTo = null,
            floor = 1,
            runScore = 100,
            matchScore = 40,
            capturesThisMatch = 1,
            runTotalCaptures = 1,
            runCoinsEarned = 10,
            noProgressPlies = 0,
            activeModifiers = emptyMap(),
            upgradeDraftOptionIds = emptyList(),
            draftRerollsRemaining = 0,
            revivesRemaining = 0,
            totalPlayerCapturesForHeal = 0,
            undoStack = emptyList(),
            savedAtMillis = 1000L,
            boardSize = 8,
        )
        val newerRogue = olderAi.copy(
            mode = GameMode.ROGUELIKE,
            floor = 4,
            runScore = 880,
            savedAtMillis = 5000L,
        )
        store.save(olderAi)
        store.save(newerRogue)

        val vm = createViewModel(store)
        val loaded = vm.autoLoadLatestSavedGame(emitToast = false)
        assertNotNull(loaded)
        assertEquals(GameMode.ROGUELIKE, loaded!!.mode)
        assertEquals(4, loaded.floor)
        assertEquals(AppScreen.GAME, vm.currentScreen.value)
        assertEquals(GameMode.ROGUELIKE, vm.game.value.mode)
        assertEquals(4, vm.game.value.floor)

        // Newer upgrade draft save should route straight to UPGRADE_DRAFT
        val draftRogue = newerRogue.copy(
            isUpgradeDraft = true,
            savedAtMillis = 9000L,
        )
        store.save(draftRogue)
        val vm2 = createViewModel(store)
        val loadedDraft = vm2.autoLoadLatestSavedGame(emitToast = false)
        assertNotNull(loadedDraft)
        assertTrue(loadedDraft!!.isUpgradeDraft)
        assertEquals(AppScreen.UPGRADE_DRAFT, vm2.currentScreen.value)
    }

    @Test
    fun `assassin stays on non-capture move and vanishes in smoke after capturing a piece`() {
        val assassin = CheckerPiece(
            id = 10,
            row = 1,
            col = 2,
            owner = Player.RED,
            chessType = com.example.game.ChessPieceType.ASSASSIN,
            shieldCharges = 1,
        )
        val enemy1 = CheckerPiece(id = 20, row = 2, col = 3, owner = Player.DARK)
        val enemy2 = CheckerPiece(id = 21, row = 4, col = 5, owner = Player.DARK)
        val farEnemy = CheckerPiece(id = 22, row = 0, col = 7, owner = Player.DARK)

        // Non-capture move: Assassin remains on the board
        val stepMove = CheckerMove(pieceId = 10, fromRow = 1, fromCol = 2, toRow = 1, toCol = 3)
        val stepOutcome = CheckersEngine.applyMove(
            board = listOf(assassin, farEnemy),
            move = stepMove,
            mods = AggregatedModifiers(),
            emitEffects = true,
            boardSize = 8,
            floor = 1,
        )
        assertTrue("Assassin should remain on board after a non-capture move", stepOutcome.board.any { it.id == 10 })
        assertTrue(stepOutcome.effects.none { it.type == EffectType.SMOKE_VANISH })

        // Capture move: Assassin takes enemy1, vanishes in smoke, does not multi-jump or count as a loss
        val capMove = CheckerMove(
            pieceId = 10,
            fromRow = 1,
            fromCol = 2,
            toRow = 3,
            toCol = 4,
            capturedRow = 2,
            capturedCol = 3,
            capturedPieceId = 20,
        )
        val capOutcome = CheckersEngine.applyMove(
            board = listOf(assassin, enemy1, enemy2),
            move = capMove,
            mods = AggregatedModifiers(),
            revivesRemaining = 1,
            emitEffects = true,
            boardSize = 8,
            floor = 1,
        )
        assertEquals(1, capOutcome.enemyCapturedCount)
        assertEquals(0, capOutcome.playerLostCount)
        assertEquals(0, capOutcome.revivedCount)
        assertFalse(capOutcome.multiJumpAvailable)
        assertTrue("Enemy should be eliminated", capOutcome.board.none { it.id == 20 })
        assertTrue("Assassin should disappear after capturing", capOutcome.board.none { it.id == 10 })
        assertTrue("SMOKE_VANISH effect should fire", capOutcome.effects.any { it.type == EffectType.SMOKE_VANISH })
    }

    @Test
    fun `floor 100 collapses into hell and floor 300 opens portal to valhalla`() {
        assertEquals(com.example.game.RogueRealm.TOWER, com.example.game.RoguelikeScaling.realmForFloor(99))
        assertEquals(com.example.game.RogueRealm.HELL, com.example.game.RoguelikeScaling.realmForFloor(100))
        assertEquals(com.example.game.RogueRealm.HELL, com.example.game.RoguelikeScaling.realmForFloor(299))
        assertEquals(com.example.game.RogueRealm.VALHALLA, com.example.game.RoguelikeScaling.realmForFloor(300))

        assertEquals(
            com.example.game.RealmTransitionKind.TOWER_ASCENT,
            com.example.game.RoguelikeScaling.transitionKindFor(1, 2),
        )
        assertEquals(
            com.example.game.RealmTransitionKind.TOWER_COLLAPSE,
            com.example.game.RoguelikeScaling.transitionKindFor(99, 100),
        )
        assertEquals(
            com.example.game.RealmTransitionKind.HELL_DESCENT,
            com.example.game.RoguelikeScaling.transitionKindFor(100, 101),
        )
        assertEquals(
            com.example.game.RealmTransitionKind.VALHALLA_PORTAL,
            com.example.game.RoguelikeScaling.transitionKindFor(299, 300),
        )
        assertEquals(
            com.example.game.RealmTransitionKind.VALHALLA_MARCH,
            com.example.game.RoguelikeScaling.transitionKindFor(300, 301),
        )

        assertEquals(1, com.example.game.RoguelikeScaling.hellDepthFor(100))
        assertEquals(2, com.example.game.RoguelikeScaling.hellDepthFor(101))
        assertEquals(1, com.example.game.RoguelikeScaling.valhallaHallFor(300))
        assertEquals(2, com.example.game.RoguelikeScaling.valhallaHallFor(301))
        assertTrue(com.example.game.RoguelikeScaling.floorTitle(100).contains("COLLAPSE"))
        assertTrue(com.example.game.RoguelikeScaling.floorTitle(300).contains("PORTAL"))
    }
}
