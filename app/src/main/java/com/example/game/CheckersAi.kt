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
        mods: AggregatedModifiers = AggregatedModifiers(),
        bossMods: AggregatedModifiers = AggregatedModifiers(),
        roguelikeDifficulty: GameMode = GameMode.AI_MEDIUM,
        specialTiles: List<SpecialTile> = emptyList(),
    ): CheckerMove? {
        val legal = CheckersEngine.getLegalMoves(board, aiPlayer, forcedPieceId, boardSize = boardSize)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val (rawDepth, jitterChance) = when (mode) {
            GameMode.AI_EASY -> 2 to 0.35
            GameMode.AI_MEDIUM -> 3 to 0.08
            GameMode.AI_HARD -> 4 to 0.0
            GameMode.ROGUELIKE -> {
                val floorDiff = RoguelikeScaling.forFloor(floor)
                val (rawBaseDepth, rawBaseJitter) = when {
                    floor <= 2 -> 2 to 0.30
                    floor in 3..4 -> 2 to 0.18
                    floor == 5 -> 3 to 0.06 // Boss floor
                    floor in 6..7 -> 2 to 0.10
                    floor in 8..9 -> 3 to 0.08
                    floor == 10 -> 3 to 0.0 // Boss floor
                    floor in 11..14 -> 3 to 0.04
                    else -> 4 to 0.0
                }
                val baseDepth = (rawBaseDepth + (floorDiff.decadeTier / 4)).coerceAtMost(4)
                val baseJitter = (rawBaseJitter - floorDiff.aiJitterPenalty).coerceAtLeast(0.0)
                when (roguelikeDifficulty) {
                    GameMode.AI_EASY -> {
                        val easyDepth = if (floorDiff.decadeTier >= 3) baseDepth else (baseDepth - 1).coerceAtLeast(2)
                        val easyJitter = (baseJitter + (0.12 - floorDiff.aiJitterPenalty * 0.5).coerceAtLeast(0.0)).coerceAtMost(0.42)
                        easyDepth to easyJitter
                    }
                    GameMode.AI_HARD -> (baseDepth + 1).coerceAtMost(4) to 0.0
                    else -> baseDepth to baseJitter
                }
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

        val (qMaxExt, qNodeBudget) = if (mode == GameMode.ROGUELIKE) {
            RoguelikeScaling.aiQuiescenceBudget(floor, boardSize)
        } else {
            0 to 0
        }
        val qCounter = if (qNodeBudget > 0) intArrayOf(qNodeBudget) else null
        val ordered = orderMoves(board, legal, boardSize)
        var bestScore = -INF
        val bestMoves = mutableListOf<CheckerMove>()
        var alpha = -INF
        val beta = INF
        val simFloor = if (mode == GameMode.ROGUELIKE) floor else 1

        for (move in ordered) {
            val outcome = CheckersEngine.applyMove(
                board = board,
                move = move,
                mods = mods,
                emitEffects = false,
                boardSize = boardSize,
                floor = simFloor,
                bossMods = bossMods,
            )
            val nextTurn = if (outcome.multiJumpAvailable) aiPlayer else aiPlayer.opponent()
            val nextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null
            val movingPiece = board.firstOrNull { it.id == move.pieceId }
            val tileDelta = SpecialTileSystem.aiLandingHeuristic(specialTiles, move.toRow, move.toCol, movingPiece)
            val score = minimax(
                board = outcome.board,
                depth = if (outcome.multiJumpAvailable) depth else depth - 1,
                alphaIn = alpha,
                betaIn = beta,
                turn = nextTurn,
                aiPlayer = aiPlayer,
                forcedPieceId = nextForced,
                boardSize = boardSize,
                mods = mods,
                bossMods = bossMods,
                floor = simFloor,
                extLeft = qMaxExt,
                qNodes = qCounter,
            ) + tileDelta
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
    private const val FORCED_LOSS_THRESHOLD = -40_000
    private const val MAX_CONCESSION_NODES = 6_000

    /**
     * Builds a compact canonical signature for repetition tracking within a single match.
     */
    fun positionSignature(board: List<CheckerPiece>, turn: Player): String {
        val sb = StringBuilder(board.size * 6 + 4)
        sb.append(if (turn == Player.RED) 'R' else 'D').append('|')
        board.sortedWith(compareBy<CheckerPiece> { it.row }.thenBy { it.col }).forEach { p ->
            sb.append(p.row).append(',').append(p.col)
                .append(if (p.owner == Player.RED) 'r' else 'd')
                .append(if (p.isKing) 'K' else 'p')
                .append(
                    when (p.chessType) {
                        ChessPieceType.KNIGHT -> 'N'
                        ChessPieceType.ROOK -> 'R'
                        ChessPieceType.ASSASSIN -> 'A'
                        ChessPieceType.NONE -> '-'
                    },
                )
                .append(';')
        }
        return sb.toString()
    }

    /**
     * Returns a short player-facing reason when the AI can only end in a draw or loss
     * so the match declares victory immediately instead of shuffling pieces back and forth.
     */
    data class AiSurrenderDetails(
        val shortReason: String,
        val title: String,
        val explanation: String,
    )

    fun evaluateCpuConcession(
        board: List<CheckerPiece>,
        aiPlayer: Player,
        forcedPieceId: Int?,
        noProgressPlies: Int,
        positionRepeats: Int,
        boardSize: Int = CheckersEngine.BOARD_SIZE,
        floor: Int = 1,
        mods: AggregatedModifiers = AggregatedModifiers(),
        bossMods: AggregatedModifiers = AggregatedModifiers(),
    ): String? = evaluateCpuConcessionDetails(
        board = board,
        aiPlayer = aiPlayer,
        forcedPieceId = forcedPieceId,
        noProgressPlies = noProgressPlies,
        positionRepeats = positionRepeats,
        boardSize = boardSize,
        floor = floor,
        mods = mods,
        bossMods = bossMods,
    )?.shortReason

    fun evaluateCpuConcessionDetails(
        board: List<CheckerPiece>,
        aiPlayer: Player,
        forcedPieceId: Int?,
        noProgressPlies: Int,
        positionRepeats: Int,
        boardSize: Int = CheckersEngine.BOARD_SIZE,
        floor: Int = 1,
        mods: AggregatedModifiers = AggregatedModifiers(),
        bossMods: AggregatedModifiers = AggregatedModifiers(),
    ): AiSurrenderDetails? {
        val legal = CheckersEngine.getLegalMoves(board, aiPlayer, forcedPieceId, boardSize = boardSize)
        if (legal.isEmpty()) return null // Normal no-move terminal check handles this
        val npcPieces = board.count { it.owner == aiPlayer }
        val playerPieces = board.count { it.owner != aiPlayer }
        val eval = evaluate(board, aiPlayer, boardSize, floor)
        val isAscended = floor >= RoguelikeScaling.ASCENSION_START_FLOOR

        // 1. Repetition loop when CPU has no decisive advantage
        val repeatLimit = if (isAscended) 4 else 3
        if (positionRepeats >= repeatLimit && eval <= 60) {
            return AiSurrenderDetails(
                shortReason = "Opponent repeated into a draw — victory declared!",
                title = "Stuck in a Repetition Loop",
                explanation = "The NPC repeated this exact board position $positionRepeats times without gaining an advantage, so it surrendered rather than loop forever.",
            )
        }

        // 2. Stalled endgame with no captures/crowns where CPU is behind or stuck drawing
        val outmatchedPlies = if (isAscended) 14 else 8
        val outmatchedEval = if (isAscended) -260 else -140
        if (noProgressPlies >= outmatchedPlies && eval <= outmatchedEval) {
            return AiSurrenderDetails(
                shortReason = "Opponent outmatched — victory declared!",
                title = "Hopelessly Outmatched",
                explanation = "After $noProgressPlies moves without a capture or promotion, the NPC fell too far behind ($playerPieces vs $npcPieces pieces) and conceded the match.",
            )
        }
        val drawPlies = if (isAscended) 22 else 14
        if (noProgressPlies >= drawPlies && eval <= 20) {
            return AiSurrenderDetails(
                shortReason = "Opponent can only draw — victory declared!",
                title = "No Path to Victory",
                explanation = "After $noProgressPlies moves without progress, the NPC couldn't find any way to break the deadlock or win, so it conceded.",
            )
        }

        // 3. Exact bounded forced-loss check: every legal AI move loses within search depth
        val proofDepth = if (boardSize >= 10) 3 else 4
        var nodesLeft = MAX_CONCESSION_NODES
        var allForcedLoss = true
        for (move in orderMoves(board, legal, boardSize)) {
            val outcome = CheckersEngine.applyMove(
                board = board,
                move = move,
                mods = mods,
                emitEffects = false,
                boardSize = boardSize,
                floor = floor,
                bossMods = bossMods,
            )
            val nextTurn = if (outcome.multiJumpAvailable) aiPlayer else aiPlayer.opponent()
            val nextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null
            val nextDepth = if (outcome.multiJumpAvailable) proofDepth else proofDepth - 1
            val counter = intArrayOf(nodesLeft)
            val score = boundedMinimax(
                board = outcome.board,
                depth = nextDepth,
                alphaIn = -INF,
                betaIn = FORCED_LOSS_THRESHOLD + 1,
                turn = nextTurn,
                aiPlayer = aiPlayer,
                forcedPieceId = nextForced,
                boardSize = boardSize,
                nodesRemaining = counter,
                floor = floor,
                mods = mods,
                bossMods = bossMods,
            )
            nodesLeft = counter[0]
            if (nodesLeft <= 0 || score > FORCED_LOSS_THRESHOLD) {
                allForcedLoss = false
                break
            }
        }
        if (allForcedLoss) {
            return AiSurrenderDetails(
                shortReason = "Forced loss ahead — opponent resigned!",
                title = "Forced Defeat Ahead",
                explanation = "Every legal move remaining for the NPC (${legal.size} option${if (legal.size == 1) "" else "s"}) leads to a forced loss within $proofDepth turns, so it resigned.",
            )
        }

        return null
    }

    private fun boundedMinimax(
        board: List<CheckerPiece>,
        depth: Int,
        alphaIn: Int,
        betaIn: Int,
        turn: Player,
        aiPlayer: Player,
        forcedPieceId: Int?,
        boardSize: Int,
        nodesRemaining: IntArray,
        floor: Int = 1,
        mods: AggregatedModifiers = AggregatedModifiers(),
        bossMods: AggregatedModifiers = AggregatedModifiers(),
    ): Int {
        nodesRemaining[0]--
        if (nodesRemaining[0] <= 0) return 0
        val legal = CheckersEngine.getLegalMoves(board, turn, forcedPieceId, boardSize = boardSize)
        if (legal.isEmpty()) {
            return if (turn == aiPlayer) -50_000 - depth * 10 else 50_000 + depth * 10
        }
        if (depth <= 0) {
            return evaluate(board, aiPlayer, boardSize, floor)
        }
        val maximizing = turn == aiPlayer
        var alpha = alphaIn
        var beta = betaIn
        var best = if (maximizing) -INF else INF
        for (move in orderMoves(board, legal, boardSize)) {
            val outcome = CheckersEngine.applyMove(
                board = board,
                move = move,
                mods = mods,
                emitEffects = false,
                boardSize = boardSize,
                floor = floor,
                bossMods = bossMods,
            )
            val nextTurn = if (outcome.multiJumpAvailable) turn else turn.opponent()
            val nextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null
            val nextDepth = if (outcome.multiJumpAvailable) depth else depth - 1
            val value = boundedMinimax(outcome.board, nextDepth, alpha, beta, nextTurn, aiPlayer, nextForced, boardSize, nodesRemaining, floor, mods, bossMods)
            if (maximizing) {
                if (value > best) best = value
                if (best > alpha) alpha = best
            } else {
                if (value < best) best = value
                if (best < beta) beta = best
            }
            if (beta <= alpha || nodesRemaining[0] <= 0) break
        }
        return best
    }

    private fun minimax(
        board: List<CheckerPiece>,
        depth: Int,
        alphaIn: Int,
        betaIn: Int,
        turn: Player,
        aiPlayer: Player,
        forcedPieceId: Int?,
        boardSize: Int,
        mods: AggregatedModifiers = AggregatedModifiers(),
        bossMods: AggregatedModifiers = AggregatedModifiers(),
        floor: Int = 1,
        extLeft: Int = 0,
        qNodes: IntArray? = null,
    ): Int {
        val legal = CheckersEngine.getLegalMoves(board, turn, forcedPieceId, boardSize = boardSize)
        if (legal.isEmpty()) {
            return if (turn == aiPlayer) -50_000 - depth * 10 else 50_000 + depth * 10
        }
        if (depth <= 0) {
            val canExtend = extLeft > 0 && qNodes != null && qNodes[0] > 0 && legal.any { it.isCapture }
            if (!canExtend) {
                return evaluate(board, aiPlayer, boardSize, floor)
            }
            // Capture-only quiescence extension keeps post-50 AI tactically sharp with bounded cost
            qNodes[0]--
            val capturesOnly = orderMoves(board, legal.filter { it.isCapture }, boardSize)
            val maximizing = turn == aiPlayer
            var alpha = alphaIn
            var beta = betaIn
            var best = evaluate(board, aiPlayer, boardSize, floor)
            for (move in capturesOnly) {
                val outcome = CheckersEngine.applyMove(
                    board = board,
                    move = move,
                    mods = mods,
                    emitEffects = false,
                    boardSize = boardSize,
                    floor = floor,
                    bossMods = bossMods,
                )
                val nextTurn = if (outcome.multiJumpAvailable) turn else turn.opponent()
                val nextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null
                val value = minimax(
                    board = outcome.board,
                    depth = 0,
                    alphaIn = alpha,
                    betaIn = beta,
                    turn = nextTurn,
                    aiPlayer = aiPlayer,
                    forcedPieceId = nextForced,
                    boardSize = boardSize,
                    mods = mods,
                    bossMods = bossMods,
                    floor = floor,
                    extLeft = extLeft - 1,
                    qNodes = qNodes,
                )
                if (maximizing) {
                    if (value > best) best = value
                    if (best > alpha) alpha = best
                } else {
                    if (value < best) best = value
                    if (best < beta) beta = best
                }
                if (beta <= alpha || qNodes[0] <= 0) break
            }
            return best
        }

        val maximizing = turn == aiPlayer
        var alpha = alphaIn
        var beta = betaIn
        var best = if (maximizing) -INF else INF
        val ordered = orderMoves(board, legal, boardSize)

        for (move in ordered) {
            val outcome = CheckersEngine.applyMove(
                board = board,
                move = move,
                mods = mods,
                emitEffects = false,
                boardSize = boardSize,
                floor = floor,
                bossMods = bossMods,
            )
            val nextTurn = if (outcome.multiJumpAvailable) turn else turn.opponent()
            val nextForced = if (outcome.multiJumpAvailable) outcome.movedPieceId else null
            val nextDepth = if (outcome.multiJumpAvailable) depth else depth - 1
            val value = minimax(outcome.board, nextDepth, alpha, beta, nextTurn, aiPlayer, nextForced, boardSize, mods, bossMods, floor, extLeft, qNodes)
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
            if (move.isCapture) {
                priority += 100
                val victim = move.capturedPieceId?.let { pieceById[it] }
                if (victim != null) {
                    if (victim.chessType != ChessPieceType.NONE) priority += 40
                    if (victim.isKing) priority += 30
                    if (victim.shieldCharges == 0) priority += 18
                    if (victim.hasThornMail && p != null && p.shieldCharges == 0 && p.isKing) priority -= 12
                }
            }
            if (p != null && p.chessType == ChessPieceType.NONE && !p.isKing && ((p.owner == Player.RED && move.toRow == 0) || (p.owner == Player.DARK && move.toRow == maxIdx))) {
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
        floor: Int = 1,
    ): Int {
        val maxIdx = boardSize - 1
        val center = maxIdx / 2.0
        val ascended = floor >= RoguelikeScaling.ASCENSION_START_FLOOR
        var score = 0
        for (p in board) {
            var value = when (p.chessType) {
                ChessPieceType.KNIGHT -> if (ascended) 235 else 215
                ChessPieceType.ROOK -> if (ascended) 260 else 240
                ChessPieceType.ASSASSIN -> if (ascended) 255 else 235
                ChessPieceType.NONE -> if (p.isKing) (if (ascended) 205 else 185) else 100
            }
            if (p.shieldCharges > 0) value += (if (ascended) 65 else 55) * p.shieldCharges
            if (p.hasBackstep && !p.isKing && p.chessType == ChessPieceType.NONE) value += 22
            if (p.hasFlyingKing && p.isKing) value += 48
            if (p.hasEmberCapture && p.isKing) value += if (ascended) 60 else 45
            if (p.hasThornMail) value += if (ascended) 45 else 35
            if (p.frozenTurns > 0) value -= 35 * p.frozenTurns

            // Advancement bonus for pawns; center/mobility bonus for Kings and Chess pieces
            if (p.chessType == ChessPieceType.KNIGHT) {
                val centerDist = abs(p.row - center) + abs(p.col - center)
                value += ((maxIdx - centerDist) * 4).toInt()
            } else if (p.chessType == ChessPieceType.ROOK) {
                val centerDist = abs(p.col - center)
                value += ((maxIdx - centerDist) * 2).toInt()
            } else if (!p.isKing) {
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
