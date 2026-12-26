package com.example.game

import kotlin.math.abs
import kotlin.random.Random

object CheckersAi {

    private const val INF = 1_000_000

    fun chooseMove(
        board: List<CheckerPiece>,
        aiPlayer: Player,
        mode: GameMode,
        floor: Int = 1,
        forcedPieceId: Int? = null,
        boardSize: Int = CheckersEngine.BOARD_SIZE,
    ): CheckerMove? {
        val legal = CheckersEngine.getLegalMoves(board, aiPlayer, forcedPieceId, boardSize = boardSize)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val (rawDepth, jitterChance) = when (mode) {
            GameMode.AI_EASY -> 2 to 0.35
            GameMode.AI_MEDIUM -> 3 to 0.08
            GameMode.AI_HARD -> 4 to 0.0
            GameMode.ROGUELIKE -> when {
                floor <= 1 -> 2 to 0.22
                floor == 2 -> 3 to 0.12
                floor == 3 -> 3 to 0.04
                floor in 4..5 -> 4 to 0.0
                else -> 4 to 0.0
            }
            GameMode.LOCAL_PVP -> 2 to 0.2
        }
        val depth = when {
            boardSize >= 12 -> rawDepth.coerceAtMost(2)
            boardSize >= 10 -> rawDepth.coerceAtMost(3)
            else -> rawDepth
        }

        if (jitterChance > 0 && Random.nextDouble() < jitterChance) {
            val captureMoves = legal.filter { it.isCapture }
            val pool = if (captureMoves.isNotEmpty()) captureMoves else legal
            return pool.random()
        }

        val ordered = orderMoves(board, legal, boardSize)
        var bestScore = -INF
        val bestMoves = mutableListOf<CheckerMove>()
        var alpha = -INF
        val beta = INF

        for (move in ordered) {
            val outcome = CheckersEngine.applyMove(board, move, emitEffects = false, boardSize = boardSize)
            val nextTurn = if (outcome.multiJumpAvailable) aiPlayer else aiPlayer.opponent()
            val nextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null
            val score = minimax(
                board = outcome.board,
                depth = if (outcome.multiJumpAvailable) depth else depth - 1,
                alphaIn = alpha,
                betaIn = beta,
                turn = nextTurn,
                aiPlayer = aiPlayer,
                forcedPieceId = nextForced,
                boardSize = boardSize,
            )
            if (score > bestScore) {
                bestScore = score
                bestMoves.clear()
                bestMoves += move
            } else if (score == bestScore) {
                bestMoves += move
            }
            if (score > alpha) alpha = score
        }

        return bestMoves.randomOrNull() ?: ordered.first()
    }

    /**
     * Checks whether a player's move is tactically solid (no major blunder compared
     * to the best legal move at a fast local 2-ply search) so good positional moves
     * preserve an active combo without increasing it.
     */
    fun isGoodMove(
        board: List<CheckerPiece>,
        move: CheckerMove,
        player: Player,
        forcedPieceId: Int? = null,
        boardSize: Int = CheckersEngine.BOARD_SIZE,
    ): Boolean {
        val legal = CheckersEngine.getLegalMoves(board, player, forcedPieceId, boardSize = boardSize)
        if (legal.size <= 1) return true

        val searchDepth = if (boardSize >= 11) 1 else 2
        val chosenOutcome = CheckersEngine.applyMove(board, move, emitEffects = false, boardSize = boardSize)
        if (chosenOutcome.crowned || chosenOutcome.enemyCapturedCount > 0) return true

        val chosenNextTurn = if (chosenOutcome.multiJumpAvailable) player else player.opponent()
        val chosenNextForced = if (chosenOutcome.multiJumpAvailable) chosenOutcome.movedPieceId else null
        val chosenScore = minimax(
            board = chosenOutcome.board,
            depth = if (chosenOutcome.multiJumpAvailable) searchDepth else searchDepth - 1,
            alphaIn = -INF,
            betaIn = INF,
            turn = chosenNextTurn,
            aiPlayer = player,
            forcedPieceId = chosenNextForced,
            boardSize = boardSize,
        )

        var bestScore = chosenScore
        for (candidate in orderMoves(board, legal, boardSize)) {
            if (candidate == move) continue
            val outcome = CheckersEngine.applyMove(board, candidate, emitEffects = false, boardSize = boardSize)
            val nextTurn = if (outcome.multiJumpAvailable) player else player.opponent()
            val nextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null
            val score = minimax(
                board = outcome.board,
                depth = if (outcome.multiJumpAvailable) searchDepth else searchDepth - 1,
                alphaIn = bestScore - GOOD_MOVE_TOLERANCE - 1,
                betaIn = INF,
                turn = nextTurn,
                aiPlayer = player,
                forcedPieceId = nextForced,
                boardSize = boardSize,
            )
            if (score > bestScore) {
                bestScore = score
                if (bestScore - chosenScore > GOOD_MOVE_TOLERANCE) {
                    return false
                }
            }
        }
        return (bestScore - chosenScore) <= GOOD_MOVE_TOLERANCE
    }

    private const val GOOD_MOVE_TOLERANCE = 45

    private fun minimax(
        board: List<CheckerPiece>,
        depth: Int,
        alphaIn: Int,
        betaIn: Int,
        turn: Player,
        aiPlayer: Player,
        forcedPieceId: Int?,
        boardSize: Int,
    ): Int {
        val legal = CheckersEngine.getLegalMoves(board, turn, forcedPieceId, boardSize = boardSize)
        if (legal.isEmpty()) {
            return if (turn == aiPlayer) -50_000 - depth * 10 else 50_000 + depth * 10
        }
        if (depth <= 0) {
            return evaluate(board, aiPlayer, boardSize)
        }

        val maximizing = turn == aiPlayer
        var alpha = alphaIn
        var beta = betaIn
        var best = if (maximizing) -INF else INF
        val ordered = orderMoves(board, legal, boardSize)

        for (move in ordered) {
            val outcome = CheckersEngine.applyMove(board, move, emitEffects = false, boardSize = boardSize)
            val nextTurn = if (outcome.multiJumpAvailable) turn else turn.opponent()
            val nextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null
            val nextDepth = if (outcome.multiJumpAvailable) depth else depth - 1
            val value = minimax(outcome.board, nextDepth, alpha, beta, nextTurn, aiPlayer, nextForced, boardSize)
            if (maximizing) {
                if (value > best) best = value
                if (best > alpha) alpha = best
            } else {
                if (value < best) best = value
                if (best < beta) beta = best
            }
            if (beta <= alpha) break
        }
        return best
    }

    private fun orderMoves(
        board: List<CheckerPiece>,
        moves: List<CheckerMove>,
        boardSize: Int,
    ): List<CheckerMove> {
        if (moves.size <= 1) return moves
        val maxIdx = boardSize - 1
        val center = maxIdx / 2.0
        val pieceById = board.associateBy { it.id }
        return moves.sortedByDescending { move ->
            val p = pieceById[move.pieceId]
            var priority = 0
            if (move.isCapture) priority += 100
            if (p != null && !p.isKing && ((p.owner == Player.RED && move.toRow == 0) || (p.owner == Player.DARK && move.toRow == maxIdx))) {
                priority += 60
            }
            // Prefer center columns slightly
            priority += (center + 0.5 - abs(move.toCol - center)).toInt()
            priority
        }
    }

    private fun evaluate(
        board: List<CheckerPiece>,
        aiPlayer: Player,
        boardSize: Int,
    ): Int {
        val maxIdx = boardSize - 1
        val center = maxIdx / 2.0
        var score = 0
        for (p in board) {
            var value = if (p.isKing) 185 else 100
            if (p.shieldCharges > 0) value += 55 * p.shieldCharges
            if (p.hasBackstep && !p.isKing) value += 22
            if (p.hasFlyingKing && p.isKing) value += 48
            if (p.hasEmberCapture && p.isKing) value += 45
            if (p.hasThornMail) value += 35

            // Advancement bonus for pawns
            if (!p.isKing) {
                val advance = if (p.owner == Player.DARK) p.row else (maxIdx - p.row)
                value += advance * 6
            } else {
                // Kings favor center control
                val centerDist = abs(p.row - center) + abs(p.col - center)
                value += ((maxIdx - centerDist) * 3).toInt()
            }

            // Slight edge-column safety bonus
            if (p.col == 0 || p.col == maxIdx) value += 6

            // Back rank protection bonus
            if ((p.owner == Player.DARK && p.row == 0) || (p.owner == Player.RED && p.row == maxIdx)) {
                value += 14
            }

            if (p.owner == aiPlayer) score += value else score -= value
        }
        return score
    }
}
