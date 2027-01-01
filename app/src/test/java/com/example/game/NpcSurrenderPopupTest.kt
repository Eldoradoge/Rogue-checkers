package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NpcSurrenderPopupTest {

    @Test
    fun repetitionLoop_returnsDetailedSurrenderExplanation() {
        val board = listOf(
            CheckerPiece(id = 1, row = 2, col = 1, owner = Player.DARK, isKing = true),
            CheckerPiece(id = 2, row = 5, col = 4, owner = Player.RED, isKing = true),
        )
        val details = CheckersAi.evaluateCpuConcessionDetails(
            board = board,
            aiPlayer = Player.DARK,
            forcedPieceId = null,
            noProgressPlies = 2,
            positionRepeats = 3,
        )
        assertNotNull(details)
        assertEquals("Stuck in a Repetition Loop", details!!.title)
        assertTrue(details.explanation.contains("3 times"))
        assertEquals(
            details.shortReason,
            CheckersAi.evaluateCpuConcession(board, Player.DARK, null, 2, 3),
        )
    }

    @Test
    fun outmatchedEndgame_returnsPieceCountExplanation() {
        val board = listOf(
            CheckerPiece(id = 1, row = 1, col = 0, owner = Player.DARK, isKing = false),
            CheckerPiece(id = 2, row = 5, col = 2, owner = Player.RED, isKing = true),
            CheckerPiece(id = 3, row = 5, col = 4, owner = Player.RED, isKing = true),
            CheckerPiece(id = 4, row = 6, col = 1, owner = Player.RED, isKing = true),
        )
        val details = CheckersAi.evaluateCpuConcessionDetails(
            board = board,
            aiPlayer = Player.DARK,
            forcedPieceId = null,
            noProgressPlies = 10,
            positionRepeats = 1,
        )
        assertNotNull(details)
        assertEquals("Hopelessly Outmatched", details!!.title)
        assertTrue(details.explanation.contains("3 vs 1 pieces"))
    }

    @Test
    fun noPathToVictory_returnsDeadlockExplanation() {
        val board = listOf(
            CheckerPiece(id = 1, row = 2, col = 1, owner = Player.DARK, isKing = true),
            CheckerPiece(id = 2, row = 5, col = 4, owner = Player.RED, isKing = true),
        )
        val details = CheckersAi.evaluateCpuConcessionDetails(
            board = board,
            aiPlayer = Player.DARK,
            forcedPieceId = null,
            noProgressPlies = 15,
            positionRepeats = 1,
        )
        assertNotNull(details)
        assertEquals("No Path to Victory", details!!.title)
        assertTrue(details.explanation.contains("15 moves"))
    }

    @Test
    fun noLegalMoves_returnsNullBecauseItIsANormalLoss() {
        val board = listOf(
            CheckerPiece(id = 1, row = 7, col = 0, owner = Player.DARK, isKing = false),
            CheckerPiece(id = 2, row = 2, col = 1, owner = Player.RED, isKing = true),
        )
        val details = CheckersAi.evaluateCpuConcessionDetails(
            board = board,
            aiPlayer = Player.DARK,
            forcedPieceId = null,
            noProgressPlies = 20,
            positionRepeats = 5,
        )
        assertNull(details)
    }
}
