package com.example.ui

import com.example.game.CheckerPiece
import com.example.game.CheckersEngine
import com.example.game.Player
import com.example.game.SpecialTile
import com.example.game.SpecialTileSystem
import com.example.game.SpecialTileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardLockoutFixTest {

    @Test
    fun staleForcedPieceIdIsClearedAfterPortalWarpInvalidatesChainJump() {
        // RED piece (id=1) sits on a Portal at (4, 3) with a DARK enemy at (3, 4) it could chain-jump,
        // while the Portal exit at (6, 1) leaves id=1 with zero captures.
        // A second RED piece (id=2) has normal moves available.
        val boardBeforeWarp = listOf(
            CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED),
            CheckerPiece(id = 2, row = 6, col = 5, owner = Player.RED),
            CheckerPiece(id = 10, row = 3, col = 4, owner = Player.DARK),
            CheckerPiece(id = 11, row = 1, col = 0, owner = Player.DARK),
        )
        val tiles = listOf(
            SpecialTile("p_in", row = 4, col = 3, type = SpecialTileType.PORTAL, pairId = 1),
            SpecialTile("p_out", row = 6, col = 1, type = SpecialTileType.PORTAL, pairId = 1),
        )

        val warp = SpecialTileSystem.resolveLanding(
            board = boardBeforeWarp,
            tiles = tiles,
            movedPieceId = 1,
            boardSize = CheckersEngine.BOARD_SIZE,
            wasCapture = true,
            emitEffects = false,
        )
        assertTrue("Expected piece to warp through portal", warp.portalWarped)

        // Old buggy behavior: forcedPieceId=1 produces 0 legal moves even though RED has plenty of moves
        val lockedMoves = CheckersEngine.getLegalMoves(warp.board, Player.RED, forcedPieceId = 1, boardSize = CheckersEngine.BOARD_SIZE)
        assertTrue(lockedMoves.isEmpty())

        // Fixed behavior: sanitizeForcedPieceId clears stale lock so full legal moves are available
        val safeForced = RogueCheckersViewModel.sanitizeForcedPieceId(
            board = warp.board,
            turn = Player.RED,
            forcedPieceId = 1,
            boardSize = CheckersEngine.BOARD_SIZE,
        )
        assertNull(safeForced)
        val unlockedMoves = CheckersEngine.getLegalMoves(warp.board, Player.RED, safeForced, boardSize = CheckersEngine.BOARD_SIZE)
        assertTrue(unlockedMoves.isNotEmpty())
    }

    @Test
    fun staleForcedPieceIdIsClearedWhenTargetDestroyedOrPieceRemoved() {
        val boardAfterRuneSmite = listOf(
            CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED),
            CheckerPiece(id = 2, row = 5, col = 6, owner = Player.RED),
            CheckerPiece(id = 11, row = 1, col = 0, owner = Player.DARK),
        )
        assertNull(
            RogueCheckersViewModel.sanitizeForcedPieceId(
                board = boardAfterRuneSmite,
                turn = Player.RED,
                forcedPieceId = 1,
                boardSize = CheckersEngine.BOARD_SIZE,
            ),
        )
        assertNull(
            RogueCheckersViewModel.sanitizeForcedPieceId(
                board = boardAfterRuneSmite,
                turn = Player.RED,
                forcedPieceId = 999, // burned or vanished piece
                boardSize = CheckersEngine.BOARD_SIZE,
            ),
        )
    }

    @Test
    fun validForcedPieceIdIsPreservedWhenChainCaptureRemains() {
        val board = listOf(
            CheckerPiece(id = 1, row = 4, col = 3, owner = Player.RED),
            CheckerPiece(id = 2, row = 6, col = 5, owner = Player.RED),
            CheckerPiece(id = 10, row = 3, col = 4, owner = Player.DARK),
        )
        val safeForced = RogueCheckersViewModel.sanitizeForcedPieceId(
            board = board,
            turn = Player.RED,
            forcedPieceId = 1,
            boardSize = CheckersEngine.BOARD_SIZE,
        )
        assertEquals(1, safeForced)
    }
}
