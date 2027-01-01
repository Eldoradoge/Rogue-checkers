package com.example

import com.example.data.SavedGameSnapshot
import com.example.data.SavedGameStore
import com.example.game.ActiveEncounter
import com.example.game.BossGimmickState
import com.example.game.BossGimmickType
import com.example.game.CheckerPiece
import com.example.game.EncounterType
import com.example.game.ForgeActionKind
import com.example.game.GameMode
import com.example.game.Player
import com.example.game.RealmBossGimmickEngine
import com.example.game.RealmEncounterCatalog
import com.example.game.RogueRealm
import com.example.game.SpecialTile
import com.example.game.SpecialTileSystem
import com.example.game.SpecialTileType
import com.example.game.SquarePos
import com.example.game.TemporaryPact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RealmSystemsTest {

    @Test
    fun lavaCracksShieldOrDestroysUnshieldedPiece() {
        val lava = SpecialTile("lava_1", row = 3, col = 2, type = SpecialTileType.LAVA)

        val shieldedPiece = CheckerPiece(id = 1, row = 3, col = 2, owner = Player.RED, shieldCharges = 1)
        val shieldedOutcome = SpecialTileSystem.resolveLanding(
            board = listOf(shieldedPiece),
            tiles = listOf(lava),
            movedPieceId = 1,
            boardSize = 8,
            wasCapture = false,
        )
        assertFalse(shieldedOutcome.burnedPieceDestroyed)
        assertEquals(0, shieldedOutcome.board.single { it.id == 1 }.shieldCharges)
        assertEquals(Player.RED, shieldedOutcome.burnedPieceOwner)

        val exposedPiece = CheckerPiece(id = 2, row = 3, col = 2, owner = Player.DARK, shieldCharges = 0)
        val exposedOutcome = SpecialTileSystem.resolveLanding(
            board = listOf(exposedPiece),
            tiles = listOf(lava),
            movedPieceId = 2,
            boardSize = 8,
            wasCapture = false,
        )
        assertTrue(exposedOutcome.burnedPieceDestroyed)
        assertTrue(exposedOutcome.board.isEmpty())
        assertTrue(exposedOutcome.bonusScore > 0)
    }

    @Test
    fun warningTileDoesNotTriggerUntilTelegraphExpires() {
        val warningLava = SpecialTile("warn_1", row = 3, col = 2, type = SpecialTileType.LAVA, warningTurns = 1)
        val piece = CheckerPiece(id = 1, row = 3, col = 2, owner = Player.RED, shieldCharges = 0)

        val early = SpecialTileSystem.resolveLanding(
            board = listOf(piece),
            tiles = listOf(warningLava),
            movedPieceId = 1,
            boardSize = 8,
            wasCapture = false,
        )
        assertFalse(early.burnedPieceDestroyed)
        assertEquals(1, early.board.size)
    }

    @Test
    fun runesGrantWardCrownAndSovereignSmiteAndConsumeTile() {
        val pawn = CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED, isKing = false, shieldCharges = 0)
        val foe = CheckerPiece(id = 2, row = 1, col = 2, owner = Player.DARK, isKing = false, shieldCharges = 0)

        val aegisOutcome = SpecialTileSystem.resolveLanding(
            board = listOf(pawn, foe),
            tiles = listOf(SpecialTile("r1", 4, 3, SpecialTileType.RUNE_AEGIS)),
            movedPieceId = 1,
            boardSize = 8,
            wasCapture = false,
        )
        assertEquals(1, aegisOutcome.board.single { it.id == 1 }.shieldCharges)
        assertTrue(aegisOutcome.tiles.single().consumed)

        val crownOutcome = SpecialTileSystem.resolveLanding(
            board = listOf(pawn, foe),
            tiles = listOf(SpecialTile("r2", 4, 3, SpecialTileType.RUNE_CROWN)),
            movedPieceId = 1,
            boardSize = 8,
            wasCapture = false,
        )
        assertTrue(crownOutcome.board.single { it.id == 1 }.isKing)
        assertTrue(crownOutcome.tiles.single().consumed)

        val smiteOutcome = SpecialTileSystem.resolveLanding(
            board = listOf(pawn, foe),
            tiles = listOf(SpecialTile("r3", 4, 3, SpecialTileType.RUNE_SOVEREIGN)),
            movedPieceId = 1,
            boardSize = 8,
            wasCapture = false,
        )
        assertEquals(1, smiteOutcome.extraEnemySmiteKills)
        assertTrue(smiteOutcome.board.none { it.id == 2 })
        assertTrue(smiteOutcome.tiles.single().consumed)
    }

    @Test
    fun portalWarpsWhenExitOpenAndBlocksWhenOccupied() {
        val pA = SpecialTile("pa", 3, 2, SpecialTileType.PORTAL, pairId = 1)
        val pB = SpecialTile("pb", 4, 5, SpecialTileType.PORTAL, pairId = 1)
        val mover = CheckerPiece(id = 1, row = 3, col = 2, owner = Player.RED)

        val warp = SpecialTileSystem.resolveLanding(
            board = listOf(mover),
            tiles = listOf(pA, pB),
            movedPieceId = 1,
            boardSize = 8,
            wasCapture = false,
        )
        assertTrue(warp.portalWarped)
        assertEquals(4, warp.movedToRow)
        assertEquals(5, warp.movedToCol)
        assertEquals(4, warp.board.single().row)
        assertEquals(5, warp.board.single().col)

        val blocker = CheckerPiece(id = 9, row = 4, col = 5, owner = Player.DARK)
        val blocked = SpecialTileSystem.resolveLanding(
            board = listOf(mover, blocker),
            tiles = listOf(pA, pB),
            movedPieceId = 1,
            boardSize = 8,
            wasCapture = false,
        )
        assertFalse(blocked.portalWarped)
        assertEquals(3, blocked.movedToRow)
        assertEquals(2, blocked.movedToCol)
    }

    @Test
    fun hellAndValhallaGenerateDistinctTilesAndBossGimmicks() {
        val board = listOf(
            CheckerPiece(1, 0, 1, Player.DARK, isKing = true),
            CheckerPiece(2, 0, 3, Player.DARK),
            CheckerPiece(3, 7, 0, Player.RED),
        )
        val hellTiles = SpecialTileSystem.generateTilesForFloor(105, board, boardSize = 8)
        assertTrue(hellTiles.any { it.type == SpecialTileType.LAVA })
        val valhallaTiles = SpecialTileSystem.generateTilesForFloor(305, board, boardSize = 8)
        assertTrue(valhallaTiles.any { it.type == SpecialTileType.PORTAL })
        assertTrue(valhallaTiles.any { it.type.name.startsWith("RUNE_") })

        val hellBoss = RealmBossGimmickEngine.initForFloor(105, board)
        assertEquals(RogueRealm.HELL, hellBoss.activeGimmick.realm)
        val valBoss = RealmBossGimmickEngine.initForFloor(305, board)
        assertEquals(RogueRealm.VALHALLA, valBoss.activeGimmick.realm)
    }

    @Test
    fun bossGimmicksHandleSoulTitheInfernalChainHonorDuelAndTelegraphs() {
        val foeA = CheckerPiece(10, 1, 2, Player.DARK, isKing = true, shieldCharges = 1)
        val foeB = CheckerPiece(11, 2, 3, Player.DARK, shieldCharges = 1)
        val hero = CheckerPiece(1, 6, 3, Player.RED)

        val tithe = RealmBossGimmickEngine.onCombatEvent(
            board = listOf(foeA, hero),
            state = BossGimmickState(activeGimmick = BossGimmickType.SOUL_TITHE),
            slainPieceId = null,
            burnedOwner = Player.RED,
        )
        assertEquals(2, tithe.board.single { it.id == 10 }.shieldCharges)

        val chain = RealmBossGimmickEngine.onCombatEvent(
            board = listOf(foeB, hero),
            state = BossGimmickState(activeGimmick = BossGimmickType.INFERNAL_CHAIN, linkedPieceIds = listOf(10, 11)),
            slainPieceId = 10,
            burnedOwner = null,
        )
        assertEquals(0, chain.board.single { it.id == 11 }.shieldCharges)
        assertTrue(chain.state.linkedPieceIds.isEmpty())

        val duel = RealmBossGimmickEngine.onCombatEvent(
            board = listOf(foeB, hero),
            state = BossGimmickState(activeGimmick = BossGimmickType.HONOR_DUEL, honorDuelTargetId = 10),
            slainPieceId = 10,
            burnedOwner = null,
        )
        assertTrue(duel.state.honorDuelCompleted)
        assertEquals(250, duel.bonusScore)
        assertEquals(0, duel.board.single { it.id == 11 }.shieldCharges)

        val magma = RealmBossGimmickEngine.onRoundStart(
            board = listOf(foeA, hero),
            tiles = emptyList(),
            state = BossGimmickState(activeGimmick = BossGimmickType.MAGMA_ERUPTION, turnsUntilTrigger = 1),
            boardSize = 8,
        )
        assertTrue(magma.tiles.any { it.type == SpecialTileType.LAVA && it.warningTurns == 1 })

        val judgment = RealmBossGimmickEngine.onRoundStart(
            board = listOf(foeA, hero),
            tiles = emptyList(),
            state = BossGimmickState(
                activeGimmick = BossGimmickType.VALKYRIE_JUDGMENT,
                turnsUntilTrigger = 2,
                pendingJudgmentCoords = listOf(SquarePos(1, 2)),
            ),
            boardSize = 8,
        )
        assertEquals(0, judgment.board.single { it.id == 10 }.shieldCharges)
        assertTrue(judgment.state.pendingJudgmentCoords.isEmpty())
    }

    @Test
    fun encounterCatalogProducesRouteForksMerchantShrineAndForge() {
        assertTrue(RealmEncounterCatalog.shouldOfferEncounterFork(3))
        assertTrue(RealmEncounterCatalog.shouldOfferEncounterFork(99))
        assertTrue(RealmEncounterCatalog.shouldOfferEncounterFork(299))

        val fork = RealmEncounterCatalog.createRouteFork(102)
        assertEquals(EncounterType.ROUTE_FORK, fork.type)
        assertEquals(RogueRealm.HELL, fork.realm)
        assertEquals(2, fork.forkOptions.size)
        assertNull(fork.forkOptions.first().encounterType)

        val merchant = RealmEncounterCatalog.createEncounter(EncounterType.MERCHANT, 102, emptyMap(), 200)
        assertTrue(merchant.merchantOffers.isNotEmpty())

        val shrine = RealmEncounterCatalog.createEncounter(EncounterType.SHRINE, 305, emptyMap(), 200)
        assertTrue(shrine.shrineOptions.any { it.tempPact != null })

        val forge = RealmEncounterCatalog.createEncounter(EncounterType.FORGE, 102, emptyMap(), 200)
        assertTrue(forge.forgeOptions.any { it.kind == ForgeActionKind.TEMPER_WARD })
        assertTrue(forge.forgeOptions.any { it.kind == ForgeActionKind.TEMPER_THORNS })
    }

    @Test
    fun savedGameStoreRoundTripsNewRealmAndEncounterFields() {
        val context = RuntimeEnvironment.getApplication()
        val store = SavedGameStore(context, userId = "test_user")
        val enc = RealmEncounterCatalog.createEncounter(EncounterType.SHRINE, 105, emptyMap(), 120)
        val snapshot = SavedGameSnapshot(
            mode = GameMode.ROGUELIKE,
            isUpgradeDraft = false,
            board = emptyList(),
            turn = Player.RED,
            forcedPieceId = null,
            lastMoveFrom = null,
            lastMoveTo = null,
            floor = 105,
            runScore = 900,
            matchScore = 100,
            capturesThisMatch = 4,
            runTotalCaptures = 20,
            runCoinsEarned = 180,
            noProgressPlies = 0,
            activeModifiers = mapOf("ward_plate" to 1),
            upgradeDraftOptionIds = emptyList(),
            draftRerollsRemaining = 1,
            revivesRemaining = 0,
            totalPlayerCapturesForHeal = 3,
            undoStack = emptyList(),
            savedAtMillis = 123456L,
            specialTiles = listOf(SpecialTile("t1", 3, 2, SpecialTileType.LAVA, warningTurns = 1)),
            bossGimmickState = BossGimmickState(
                activeGimmick = BossGimmickType.MAGMA_ERUPTION,
                turnsUntilTrigger = 1,
                pendingJudgmentCoords = listOf(SquarePos(2, 3)),
            ),
            temporaryPacts = listOf(TemporaryPact("p1", "Brimstone Tithe", "+60% loot", 2, 60, 1, 1)),
            activeEncounter = enc,
            startingArmyWardBonus = 2,
            startingArmyThornBonus = true,
            extraDraftRerollTokens = 2,
        )
        store.save(snapshot)
        val loaded = store.load(GameMode.ROGUELIKE)
        assertNotNull(loaded)
        loaded!!
        assertEquals(1, loaded.specialTiles.size)
        assertEquals(SpecialTileType.LAVA, loaded.specialTiles.single().type)
        assertEquals(1, loaded.specialTiles.single().warningTurns)
        assertEquals(BossGimmickType.MAGMA_ERUPTION, loaded.bossGimmickState.activeGimmick)
        assertEquals(listOf(SquarePos(2, 3)), loaded.bossGimmickState.pendingJudgmentCoords)
        assertEquals(1, loaded.temporaryPacts.size)
        assertEquals(60, loaded.temporaryPacts.single().rewardBonusPct)
        assertEquals(EncounterType.SHRINE, loaded.activeEncounter?.type)
        assertEquals(2, loaded.startingArmyWardBonus)
        assertTrue(loaded.startingArmyThornBonus)
        assertEquals(2, loaded.extraDraftRerollTokens)
    }
}
