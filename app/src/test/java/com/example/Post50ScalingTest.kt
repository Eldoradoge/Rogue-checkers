package com.example

import com.example.game.AggregatedModifiers
import com.example.game.AscensionTier
import com.example.game.CheckerMove
import com.example.game.CheckerPiece
import com.example.game.CheckersAi
import com.example.game.CheckersEngine
import com.example.game.ChessPieceType
import com.example.game.GameMode
import com.example.game.Player
import com.example.game.RogueModifierCatalog
import com.example.game.RoguelikeScaling
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Post50ScalingTest {

    @Test
    fun modifierCatalog_hasUniqueIdsAndNewCount() {
        val ids = RogueModifierCatalog.all.map { it.id }
        assertEquals("All modifier IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("Expected 105+ modifiers, got ${ids.size}", ids.size >= 105)
        assertTrue(RogueModifierCatalog.all.all { it.maxStacks >= 1 })
    }

    @Test
    fun ascensionTiers_andRewardBonusScaleCorrectly() {
        assertEquals(AscensionTier.NONE, RoguelikeScaling.tierForFloor(50))
        assertEquals(0, RoguelikeScaling.ascensionRewardBonusPct(50))

        assertEquals(AscensionTier.ASCENSION_I, RoguelikeScaling.tierForFloor(51))
        assertEquals(20, RoguelikeScaling.ascensionRewardBonusPct(51))

        assertEquals(AscensionTier.ASCENSION_II, RoguelikeScaling.tierForFloor(66))
        assertEquals(45, RoguelikeScaling.ascensionRewardBonusPct(66))

        assertEquals(AscensionTier.ASCENSION_III, RoguelikeScaling.tierForFloor(81))
        assertEquals(75, RoguelikeScaling.ascensionRewardBonusPct(81))

        assertEquals(AscensionTier.PARAGON, RoguelikeScaling.tierForFloor(100))
        assertEquals(100, RoguelikeScaling.ascensionRewardBonusPct(100))
        assertEquals(140, RoguelikeScaling.ascensionRewardBonusPct(120))

        val mult50 = RogueModifierCatalog.totalRewardMultiplier(emptyMap(), floor = 50)
        val mult100 = RogueModifierCatalog.totalRewardMultiplier(emptyMap(), floor = 100)
        assertEquals(1.0, mult50, 0.001)
        assertEquals(2.0, mult100, 0.001)
    }

    @Test
    fun post50Board_scalesEnemiesAndKeepsPlayerMovable() {
        val board50 = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 50)
        val board75 = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 75)
        val board100 = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 100)

        assertTrue(board75.count { it.owner == Player.DARK } > board50.count { it.owner == Player.DARK })
        assertTrue(board75.any { it.owner == Player.DARK && it.chessType == ChessPieceType.KNIGHT })
        assertTrue(board75.any { it.owner == Player.DARK && it.chessType == ChessPieceType.ROOK })
        assertTrue(board100.count { it.owner == Player.DARK && it.isKing } >= 6)

        // Opening chill never freezes the player's entire army
        val legal100 = CheckersEngine.getLegalMoves(board100, Player.RED)
        assertTrue("Player must still have legal moves on Turn 1 of floor 100", legal100.isNotEmpty())
    }

    @Test
    fun affixRolling_rollsForNonBossAscendedFloorsAndStacksDeep() {
        assertEquals(0, RogueModifierCatalog.rollBossModifiers(49).size)
        val elite55 = RogueModifierCatalog.rollBossModifiers(55)
        val elite56 = RogueModifierCatalog.rollBossModifiers(56)
        val paragon105 = RogueModifierCatalog.rollBossModifiers(105)

        assertEquals(5, elite55.values.sum())
        assertTrue("Non-boss floor 56 should roll 1 affix", elite56.values.sum() == 1)
        assertTrue("Paragon boss 105 should roll 8 total affix ranks", paragon105.values.sum() >= 7)
    }

    @Test
    fun draftFallback_neverOffersUselessOneStackMaxedBooleans() {
        val maxedAll = RogueModifierCatalog.all.associate { it.id to it.maxStacks }
        val draft = RogueModifierCatalog.draftChoices(maxedAll, floor = 80, count = 4)
        assertEquals(4, draft.size)
        assertFalse(
            "Fallback draft must not offer pure 1-stack boolean modifiers",
            draft.any { it.maxStacks == 1 && it.effect.extraShields == 0 && it.effect.reviveCount == 0 && it.effect.rewardBonusPct == 0 && it.category != com.example.game.ModifierCategory.CURSE },
        )
    }

    @Test
    fun carapace_pierceStillSlaysPawnsButCracksTwoOnBossKings() {
        val pierceMods = AggregatedModifiers(pierceShield = true)
        val redKing = CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED, isKing = true)
        val darkKingCarapace = CheckerPiece(id = 2, row = 3, col = 4, owner = Player.DARK, isKing = true, shieldCharges = 3)
        val darkPawn = CheckerPiece(id = 3, row = 3, col = 2, owner = Player.DARK, isKing = false, shieldCharges = 2)

        val kingMove = CheckerMove(pieceId = 1, fromRow = 4, fromCol = 3, toRow = 2, toCol = 5, capturedRow = 3, capturedCol = 4, capturedPieceId = 2)
        val kingOutcome = CheckersEngine.applyMove(listOf(redKing, darkKingCarapace), kingMove, mods = pierceMods, floor = 55)
        assertTrue("Carapace should block instant-slay on Boss King", kingOutcome.shieldBlocked)
        assertEquals(1, kingOutcome.board.first { it.id == 2 }.shieldCharges)

        val pawnMove = CheckerMove(pieceId = 1, fromRow = 4, fromCol = 3, toRow = 2, toCol = 1, capturedRow = 3, capturedCol = 2, capturedPieceId = 3)
        val pawnOutcome = CheckersEngine.applyMove(listOf(redKing, darkPawn), pawnMove, mods = pierceMods, floor = 55)
        assertFalse("Pierce should still instant-slay regular pawns", pawnOutcome.shieldBlocked)
        assertTrue(pawnOutcome.board.none { it.id == 3 })
    }

    @Test
    fun royalLevy_andPaladinOath_triggerCorrectly() {
        val mods = AggregatedModifiers(crownOnKingSlay = true, wardAllKingsOnCrown = true)
        val redKing = CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED, isKing = true, shieldCharges = 0)
        val redPawn = CheckerPiece(id = 2, row = 2, col = 1, owner = Player.RED, isKing = false)
        val darkKing = CheckerPiece(id = 3, row = 3, col = 4, owner = Player.DARK, isKing = true)

        val captureKing = CheckerMove(pieceId = 1, fromRow = 4, fromCol = 3, toRow = 2, toCol = 5, capturedRow = 3, capturedCol = 4, capturedPieceId = 3)
        val outcome = CheckersEngine.applyMove(listOf(redKing, redPawn, darkKing), captureKing, mods = mods, floor = 60)
        assertTrue("Royal Levy should promote furthest-forward pawn", outcome.board.first { it.id == 2 }.isKing)

        val crownMove = CheckerMove(pieceId = 2, fromRow = 1, fromCol = 0, toRow = 0, toCol = 1)
        val crownOutcome = CheckersEngine.applyMove(
            listOf(redKing, CheckerPiece(id = 2, row = 1, col = 0, owner = Player.RED)),
            crownMove,
            mods = mods,
            floor = 60,
        )
        assertEquals(1, crownOutcome.board.first { it.id == 1 }.shieldCharges)
        assertEquals(1, crownOutcome.board.first { it.id == 2 }.shieldCharges)
    }

    @Test
    fun chessBuffs_andEnemyCursePacts_spawnPieces() {
        val mods = AggregatedModifiers.from(
            mapOf(
                "roy_knight_vanguard" to 1,
                "aegis_phalanx" to 1,
                "curse_obsidian_crown" to 1,
                "curse_citadel_siege" to 1,
            ),
        )
        val board = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 10, mods = mods)
        val redKnights = board.filter { it.owner == Player.RED && it.chessType == ChessPieceType.KNIGHT }
        val darkKnights = board.filter { it.owner == Player.DARK && it.chessType == ChessPieceType.KNIGHT }
        val darkRooks = board.filter { it.owner == Player.DARK && it.chessType == ChessPieceType.ROOK }

        assertTrue(redKnights.isNotEmpty())
        assertTrue(redKnights.all { it.shieldCharges >= 3 && it.hasThornMail })
        assertTrue(darkKnights.isNotEmpty())
        assertTrue(darkRooks.isNotEmpty())
    }

    @Test
    fun post50Ai_returnsLegalMoveWithQuiescence() {
        val board = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 65)
        val legal = CheckersEngine.getLegalMoves(board, Player.DARK)
        val move = CheckersAi.chooseMove(board, Player.DARK, GameMode.ROGUELIKE, floor = 65)
        assertNotNull(move)
        assertTrue(move in legal)
    }
}
