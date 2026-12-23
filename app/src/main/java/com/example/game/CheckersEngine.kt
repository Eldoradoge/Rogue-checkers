package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

object CheckersEngine {
    const val BOARD_SIZE = 8
    const val MAX_NO_PROGRESS_PLIES = 48

    private var nextEffectId = 1L
    private var nextRevivedPieceId = 5000

    fun nextEffectId(): Long = nextEffectId++

    fun isDarkSquare(row: Int, col: Int): Boolean = (row + col) % 2 == 1

    fun inBounds(row: Int, col: Int): Boolean = row in 0 until BOARD_SIZE && col in 0 until BOARD_SIZE

    fun createInitialBoard(
        mode: GameMode,
        floor: Int = 1,
        mods: AggregatedModifiers = AggregatedModifiers(),
    ): List<CheckerPiece> {
        var pieces = mutableListOf<CheckerPiece>()
        var idCounter = 1

        // DARK pieces (rows 0..2)
        for (row in 0..2) {
            for (col in 0 until BOARD_SIZE) {
                if (isDarkSquare(row, col)) {
                    pieces += CheckerPiece(id = idCounter++, row = row, col = col, owner = Player.DARK)
                }
            }
        }

        // RED pieces (rows 5..7)
        for (row in 5..7) {
            for (col in 0 until BOARD_SIZE) {
                if (isDarkSquare(row, col)) {
                    pieces += CheckerPiece(id = idCounter++, row = row, col = col, owner = Player.RED)
                }
            }
        }

        if (mode != GameMode.ROGUELIKE) return pieces

        // Apply extra pawns for player
        val extraSpawnCoords = listOf(SquarePos(4, 3), SquarePos(4, 5), SquarePos(4, 1), SquarePos(4, 7))
        var spawned = 0
        for (pos in extraSpawnCoords) {
            if (spawned >= mods.extraPawns) break
            if (pieces.none { it.row == pos.row && it.col == pos.col }) {
                pieces += CheckerPiece(id = idCounter++, row = pos.row, col = pos.col, owner = Player.RED)
                spawned++
            }
        }

        // Apply Curse player pawn sacrifices from back rank (keeping at least 4 pieces)
        if (mods.playerPawnSacrifice > 0) {
            var sacrificed = 0
            val backCandidates = pieces
                .filter { it.owner == Player.RED }
                .sortedWith(compareByDescending<CheckerPiece> { it.row }.thenByDescending { abs(it.col - 3.5) })
                .map { it.id }
            for (id in backCandidates) {
                if (sacrificed >= mods.playerPawnSacrifice) break
                if (pieces.count { it.owner == Player.RED } <= 4) break
                pieces.removeAll { it.id == id }
                sacrificed++
            }
        }

        // Prioritize frontline RED pieces (lowest row index first, center favored)
        val redFrontlineIds = pieces.filter { it.owner == Player.RED }
            .sortedWith(compareBy<CheckerPiece> { it.row }.thenBy { abs(it.col - 3.5) })
            .map { it.id }
        val redBackrankIds = pieces.filter { it.owner == Player.RED && it.row == 7 }
            .sortedBy { abs(it.col - 3.5) }
            .map { it.id }
        val redFrontRowIds = pieces.filter { it.owner == Player.RED && it.row == 5 }
            .map { it.id }
            .toSet()

        val crownedIds = redFrontlineIds.take(mods.startKings).toSet()

        val shieldedCounts = mutableMapOf<Int, Int>()
        if (mods.extraShields > 0 && redFrontlineIds.isNotEmpty()) {
            for (i in 0 until mods.extraShields) {
                val targetId = redFrontlineIds[i % redFrontlineIds.size]
                shieldedCounts[targetId] = (shieldedCounts[targetId] ?: 0) + 1
            }
        }
        if (mods.shieldFrontRow) {
            for (id in redFrontRowIds) {
                shieldedCounts[id] = (shieldedCounts[id] ?: 0) + 1
            }
        }
        if (mods.backrankShields > 0 && redBackrankIds.isNotEmpty()) {
            for (i in 0 until mods.backrankShields) {
                val targetId = redBackrankIds[i % redBackrankIds.size]
                shieldedCounts[targetId] = (shieldedCounts[targetId] ?: 0) + 1
            }
        }
        if (mods.kingShields > 0 && crownedIds.isNotEmpty()) {
            for (id in crownedIds) {
                shieldedCounts[id] = (shieldedCounts[id] ?: 0) + mods.kingShields
            }
        }

        val thornedIds = redFrontlineIds.take(mods.thornTargets).toSet()

        // Apply Shadow enemy pawn removals (clamping enemy count >= 1)
        if (mods.enemyPawnRemove > 0) {
            val darkRemovalCandidates = pieces.filter { it.owner == Player.DARK }
                .sortedWith(compareBy<CheckerPiece> { it.row }.thenByDescending { abs(it.col - 3.5) })
                .map { it.id }
            var removed = 0
            for (id in darkRemovalCandidates) {
                if (removed >= mods.enemyPawnRemove) break
                if (pieces.count { it.owner == Player.DARK } <= 1) break
                pieces.removeAll { it.id == id }
                removed++
            }
        }

        // Apply escalating DARK enemy buffs by floor + Curse pacts, then subtract player strips/demotes
        val darkFrontlineIds = pieces.filter { it.owner == Player.DARK }
            .sortedWith(compareByDescending<CheckerPiece> { it.row }.thenBy { abs(it.col - 3.5) })
            .map { it.id }

        val baseEnemyShieldCount = when {
            floor <= 1 -> 0
            floor == 2 -> 2
            floor == 3 -> 3
            floor == 4 -> 3
            else -> (floor - 1).coerceAtMost(8)
        }
        val baseEnemyKingCount = when {
            floor <= 2 -> 0
            floor in 3..4 -> 1
            floor in 5..6 -> 2
            else -> 3.coerceAtMost(floor - 3)
        }
        val baseEnemyThornCount = when {
            floor <= 3 -> 0
            floor == 4 -> 2
            else -> (floor - 2).coerceAtMost(5)
        }
        val enemyBackstep = floor >= 5
        val enemyFlyingKing = floor >= 6
        val enemyEmber = floor >= 7

        val finalEnemyShieldCount = (baseEnemyShieldCount + mods.enemyExtraShield - mods.enemyShieldStrip).coerceAtLeast(0)
        val finalEnemyKingCount = (baseEnemyKingCount + mods.enemyExtraKing - mods.enemyKingDemote).coerceAtLeast(0)
        val finalEnemyThornCount = (baseEnemyThornCount - mods.enemyThornStrip).coerceAtLeast(0)

        val enemyShieldedIds = darkFrontlineIds.take(finalEnemyShieldCount).toSet()
        val enemyKingIds = darkFrontlineIds.take(finalEnemyKingCount).toSet()
        val enemyThornIds = darkFrontlineIds.take(finalEnemyThornCount).toSet()

        return pieces.map { piece ->
            if (piece.owner == Player.RED) {
                piece.copy(
                    isKing = piece.id in crownedIds,
                    shieldCharges = shieldedCounts[piece.id] ?: 0,
                    hasBackstep = mods.grantBackstep,
                    hasFlyingKing = mods.grantFlyingKing,
                    hasEmberCapture = mods.grantEmberCapture || mods.emberForAllPieces,
                    hasThornMail = piece.id in thornedIds,
                )
            } else {
                piece.copy(
                    isKing = piece.id in enemyKingIds,
                    shieldCharges = if (piece.id in enemyShieldedIds) 1 else 0,
                    hasBackstep = enemyBackstep,
                    hasFlyingKing = enemyFlyingKing,
                    hasEmberCapture = enemyEmber,
                    hasThornMail = piece.id in enemyThornIds,
                )
            }
        }
    }

    fun getFloorTitle(floor: Int): String = when (floor) {
        1 -> "Crypt Acolyte"
        2 -> "Iron Bellringer"
        3 -> "Ash Confessor"
        4 -> "Obsidian Knight"
        5 -> "Candle Warden"
        6 -> "Lantern Lancer"
        7 -> "Vesper Sovereign"
        else -> "Lord of the Crypt $floor"
    }

    fun getFloorAffixSummary(floor: Int): String = when {
        floor <= 1 -> "Unwarded crypt guard"
        floor == 2 -> "Foe: 2 Wardens"
        floor == 3 -> "Foe: 3 Wardens • 1 Regent"
        floor == 4 -> "Foe: 3 Wardens • 1 Regent • 2 Thorns"
        floor == 5 -> "Foe: 4 Wardens • 2 Regents • Backstep"
        floor == 6 -> "Foe: 5 Wardens • 2 Spectral Regents"
        else -> "Foe: ${(floor - 1).coerceAtMost(8)} Wards • ${3.coerceAtMost(floor - 3)} Lancers • Pyre"
    }

    fun getLegalMoves(
        board: List<CheckerPiece>,
        player: Player,
        forcedPieceId: Int? = null,
    ): List<CheckerMove> {
        val candidates = if (forcedPieceId != null) {
            board.filter { it.owner == player && it.id == forcedPieceId }
        } else {
            board.filter { it.owner == player }
        }
        if (candidates.isEmpty()) return emptyList()

        val occupied = HashMap<Int, CheckerPiece>(board.size * 2)
        for (p in board) {
            occupied[p.row * BOARD_SIZE + p.col] = p
        }

        val captures = mutableListOf<CheckerMove>()
        for (piece in candidates) {
            collectCapturesForPiece(piece, occupied, captures)
        }
        if (captures.isNotEmpty() || forcedPieceId != null) {
            return captures
        }

        val simpleMoves = mutableListOf<CheckerMove>()
        for (piece in candidates) {
            collectSimpleMovesForPiece(piece, occupied, simpleMoves)
        }
        return simpleMoves
    }

    private fun moveDirections(piece: CheckerPiece): List<Pair<Int, Int>> {
        val forward = if (piece.owner == Player.RED) -1 else 1
        return if (piece.isKing || piece.hasBackstep) {
            listOf(forward to -1, forward to 1, -forward to -1, -forward to 1)
        } else {
            listOf(forward to -1, forward to 1)
        }
    }

    private fun collectCapturesForPiece(
        piece: CheckerPiece,
        occupied: Map<Int, CheckerPiece>,
        out: MutableList<CheckerMove>,
    ) {
        val dirs = moveDirections(piece)
        if (piece.isKing && piece.hasFlyingKing) {
            for ((dr, dc) in dirs) {
                var r = piece.row + dr
                var c = piece.col + dc
                var metEnemy: CheckerPiece? = null
                while (inBounds(r, c)) {
                    val occupant = occupied[r * BOARD_SIZE + c]
                    if (occupant == null) {
                        if (metEnemy != null) {
                            out += CheckerMove(
                                pieceId = piece.id,
                                fromRow = piece.row,
                                fromCol = piece.col,
                                toRow = r,
                                toCol = c,
                                capturedRow = metEnemy.row,
                                capturedCol = metEnemy.col,
                                capturedPieceId = metEnemy.id,
                            )
                        }
                    } else if (occupant.owner == piece.owner) {
                        break
                    } else {
                        if (metEnemy != null) break
                        metEnemy = occupant
                    }
                    r += dr
                    c += dc
                }
            }
        } else {
            for ((dr, dc) in dirs) {
                val midR = piece.row + dr
                val midC = piece.col + dc
                val landR = piece.row + dr * 2
                val landC = piece.col + dc * 2
                if (!inBounds(landR, landC)) continue
                val mid = occupied[midR * BOARD_SIZE + midC] ?: continue
                if (mid.owner == piece.owner) continue
                if (occupied[landR * BOARD_SIZE + landC] == null) {
                    out += CheckerMove(
                        pieceId = piece.id,
                        fromRow = piece.row,
                        fromCol = piece.col,
                        toRow = landR,
                        toCol = landC,
                        capturedRow = mid.row,
                        capturedCol = mid.col,
                        capturedPieceId = mid.id,
                    )
                }
            }
        }
    }

    private fun collectSimpleMovesForPiece(
        piece: CheckerPiece,
        occupied: Map<Int, CheckerPiece>,
        out: MutableList<CheckerMove>,
    ) {
        val dirs = moveDirections(piece)
        if (piece.isKing && piece.hasFlyingKing) {
            for ((dr, dc) in dirs) {
                var r = piece.row + dr
                var c = piece.col + dc
                while (inBounds(r, c)) {
                    if (occupied[r * BOARD_SIZE + c] != null) break
                    out += CheckerMove(piece.id, piece.row, piece.col, r, c)
                    r += dr
                    c += dc
                }
            }
        } else {
            for ((dr, dc) in dirs) {
                val toR = piece.row + dr
                val toC = piece.col + dc
                if (!inBounds(toR, toC)) continue
                if (occupied[toR * BOARD_SIZE + toC] == null) {
                    out += CheckerMove(piece.id, piece.row, piece.col, toR, toC)
                }
            }
        }
    }

    fun applyMove(
        board: List<CheckerPiece>,
        move: CheckerMove,
        mods: AggregatedModifiers = AggregatedModifiers(),
        playerCapturesSoFar: Int = 0,
        revivesRemaining: Int = 0,
        isMultiJumpContinuation: Boolean = false,
        emitEffects: Boolean = true,
    ): MoveOutcome {
        val nextBoard = board.toMutableList()
        val attackerIndex = nextBoard.indexOfFirst { it.id == move.pieceId }
        if (attackerIndex == -1) {
            return MoveOutcome(
                board = board,
                movedPieceId = move.pieceId,
                wasCapture = false,
                shieldBlocked = false,
                enemyCapturedCount = 0,
                playerLostCount = 0,
                crowned = false,
                emberKills = 0,
                thornTriggered = false,
                revivedCount = 0,
                crownSmiteCount = 0,
                multiJumpAvailable = false,
                effects = emptyList(),
                bonusScore = 0,
            )
        }

        val attacker = nextBoard[attackerIndex]
        val effects = if (emitEffects) mutableListOf<BoardEffect>() else null
        var revivedCount = 0
        var crownSmiteCount = 0

        if (!move.isCapture) {
            val shouldCrown = !attacker.isKing && isCrownRow(attacker.owner, move.toRow)
            var moved = attacker.copy(
                row = move.toRow,
                col = move.toCol,
                isKing = attacker.isKing || shouldCrown,
            )
            var bonusScore = if (attacker.owner == Player.RED) mods.moveScoreFlat else 0
            if (shouldCrown && attacker.owner == Player.RED) {
                moved = moved.copy(
                    shieldCharges = moved.shieldCharges + mods.shieldOnCrown,
                    hasThornMail = moved.hasThornMail || mods.thornOnCrown,
                )
                bonusScore += 150 + mods.crownScoreFlat
            }
            nextBoard[attackerIndex] = moved
            if (shouldCrown) {
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.CROWNED, Color(0xFFF0C66B), label = "REGENT!"))
                if (attacker.owner == Player.RED && mods.shieldOnCrown > 0) {
                    effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "+WARD!"))
                }
                if (attacker.owner == Player.RED && mods.burnEnemyOnCrown > 0) {
                    val smiteRes = applyCrownSmite(nextBoard, mods.burnEnemyOnCrown, effects)
                    crownSmiteCount = smiteRes.first
                    bonusScore += smiteRes.second
                }
            }
            return MoveOutcome(
                board = nextBoard,
                movedPieceId = moved.id,
                wasCapture = false,
                shieldBlocked = false,
                enemyCapturedCount = crownSmiteCount,
                playerLostCount = 0,
                crowned = shouldCrown,
                emberKills = 0,
                thornTriggered = false,
                revivedCount = 0,
                crownSmiteCount = crownSmiteCount,
                multiJumpAvailable = false,
                effects = effects ?: emptyList(),
                bonusScore = bonusScore,
            )
        }

        val targetIndex = nextBoard.indexOfFirst { it.id == move.capturedPieceId }
        if (targetIndex == -1) {
            return MoveOutcome(
                board = board,
                movedPieceId = move.pieceId,
                wasCapture = false,
                shieldBlocked = false,
                enemyCapturedCount = 0,
                playerLostCount = 0,
                crowned = false,
                emberKills = 0,
                thornTriggered = false,
                revivedCount = 0,
                crownSmiteCount = 0,
                multiJumpAvailable = false,
                effects = emptyList(),
                bonusScore = 0,
            )
        }
        val target = nextBoard[targetIndex]

        // Shield blocks capture: defender loses 1 charge, attacker stays put, turn ends!
        if (target.shieldCharges > 0) {
            nextBoard[targetIndex] = target.copy(shieldCharges = target.shieldCharges - 1)
            effects?.add(BoardEffect(nextEffectId(), target.row, target.col, EffectType.SHIELD_BREAK, Color(0xFF63A8E8), label = "WARDED!"))
            return MoveOutcome(
                board = nextBoard,
                movedPieceId = attacker.id,
                wasCapture = true,
                shieldBlocked = true,
                enemyCapturedCount = 0,
                playerLostCount = 0,
                crowned = false,
                emberKills = 0,
                thornTriggered = false,
                revivedCount = 0,
                crownSmiteCount = 0,
                multiJumpAvailable = false,
                effects = effects ?: emptyList(),
                bonusScore = if (attacker.owner == Player.RED) 40 + mods.shieldBreakScore else 0,
            )
        }

        // Standard capture succeeds
        val shouldCrown = !attacker.isKing && isCrownRow(attacker.owner, move.toRow)
        var movedAttacker = attacker.copy(
            row = move.toRow,
            col = move.toCol,
            isKing = attacker.isKing || shouldCrown,
        )
        if (shouldCrown && attacker.owner == Player.RED) {
            movedAttacker = movedAttacker.copy(
                shieldCharges = movedAttacker.shieldCharges + mods.shieldOnCrown,
                hasThornMail = movedAttacker.hasThornMail || mods.thornOnCrown,
            )
        }
        nextBoard[attackerIndex] = movedAttacker
        nextBoard.removeAt(targetIndex)
        effects?.add(BoardEffect(nextEffectId(), target.row, target.col, EffectType.CAPTURE, Color(0xFFD84359)))

        var enemyCaptured = if (target.owner == Player.DARK) 1 else 0
        var playerLost = if (target.owner == Player.RED) 1 else 0

        var bonusScore = 0
        if (attacker.owner == Player.RED) {
            val baseCap = 120 + mods.captureScoreFlat
            val pctBonus = (baseCap * mods.captureScorePct) / 100
            bonusScore = baseCap + pctBonus
            if (target.isKing) bonusScore += mods.kingCaptureBonus
            if (isMultiJumpContinuation) bonusScore += mods.multiJumpBonus
            if (shouldCrown) bonusScore += 150 + mods.crownScoreFlat
        }
        if (shouldCrown) {
            effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.CROWNED, Color(0xFFF0C66B), label = "REGENT!"))
            if (attacker.owner == Player.RED && mods.shieldOnCrown > 0) {
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "+WARD!"))
            }
            if (attacker.owner == Player.RED && mods.burnEnemyOnCrown > 0) {
                val smiteRes = applyCrownSmite(nextBoard, mods.burnEnemyOnCrown, effects)
                crownSmiteCount = smiteRes.first
                enemyCaptured += crownSmiteCount
                bonusScore += smiteRes.second
            }
        }

        // Shield regeneration every N player captures
        if (attacker.owner == Player.RED && mods.shieldOnCaptureEvery > 0) {
            val totalCapNow = playerCapturesSoFar + 1
            if (totalCapNow % mods.shieldOnCaptureEvery == 0) {
                val idxNow = nextBoard.indexOfFirst { it.id == movedAttacker.id }
                if (idxNow != -1) {
                    movedAttacker = movedAttacker.copy(shieldCharges = movedAttacker.shieldCharges + 1)
                    nextBoard[idxNow] = movedAttacker
                    effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "+WARD!"))
                }
            }
        }

        // Ember Capture (Splash Blast) for Kings, or all pieces when emberForAllPieces is active
        var emberKills = 0
        val canEmber = movedAttacker.hasEmberCapture &&
            (attacker.isKing || (attacker.owner == Player.RED && mods.emberForAllPieces))
        if (canEmber) {
            val maxTargets = if (attacker.owner == Player.RED) mods.emberRange.coerceAtLeast(1) else 1
            val adjacentEnemies = nextBoard
                .filter { it.owner != attacker.owner && abs(it.row - move.toRow) <= 1 && abs(it.col - move.toCol) <= 1 }
                .sortedBy { abs(it.row - move.toRow) + abs(it.col - move.toCol) }
                .take(maxTargets)
            for (adjacentEnemy in adjacentEnemies) {
                val adjIdx = nextBoard.indexOfFirst { it.id == adjacentEnemy.id }
                if (adjIdx != -1) {
                    if (adjacentEnemy.shieldCharges > 0) {
                        nextBoard[adjIdx] = adjacentEnemy.copy(shieldCharges = adjacentEnemy.shieldCharges - 1)
                        effects?.add(BoardEffect(nextEffectId(), adjacentEnemy.row, adjacentEnemy.col, EffectType.SHIELD_BREAK, Color(0xFF63A8E8), label = "CRACK!"))
                        if (attacker.owner == Player.RED) bonusScore += mods.shieldBreakScore
                    } else {
                        nextBoard.removeAt(adjIdx)
                        emberKills++
                        if (adjacentEnemy.owner == Player.DARK) enemyCaptured++ else playerLost++
                        if (attacker.owner == Player.RED) bonusScore += 180
                    }
                    effects?.add(BoardEffect(nextEffectId(), adjacentEnemy.row, adjacentEnemy.col, EffectType.EMBER_BLAST, Color(0xFFE87A38), label = "PYRE!"))
                }
            }
        }

        // Thorn Mail Counter-Strike when defender is destroyed
        var thornTriggered = false
        var attackerAlive = true
        if (target.hasThornMail) {
            thornTriggered = true
            val attIdxNow = nextBoard.indexOfFirst { it.id == movedAttacker.id }
            if (attIdxNow != -1) {
                if (movedAttacker.shieldCharges > 0) {
                    movedAttacker = movedAttacker.copy(shieldCharges = movedAttacker.shieldCharges - 1)
                    nextBoard[attIdxNow] = movedAttacker
                    effects?.add(BoardEffect(nextEffectId(), movedAttacker.row, movedAttacker.col, EffectType.SHIELD_BREAK, Color(0xFF63A8E8), label = "WARDED!"))
                } else {
                    nextBoard.removeAt(attIdxNow)
                    attackerAlive = false
                    if (movedAttacker.owner == Player.DARK) enemyCaptured++ else playerLost++
                }
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.THORN_STRIKE, Color(0xFFD84359), label = "THORNS!"))
            }
        }

        // Soul Revive when a RED piece is destroyed and revivesRemaining > 0
        if (playerLost > 0 && revivesRemaining > 0 && emitEffects) {
            val openBackSquare = findOpenBackRankSquare(nextBoard, Player.RED)
            if (openBackSquare != null) {
                nextBoard += CheckerPiece(
                    id = nextRevivedPieceId++,
                    row = openBackSquare.row,
                    col = openBackSquare.col,
                    owner = Player.RED,
                    shieldCharges = if (mods.extraShields > 0) 1 else 0,
                    hasBackstep = mods.grantBackstep,
                    hasFlyingKing = mods.grantFlyingKing,
                    hasEmberCapture = mods.grantEmberCapture || mods.emberForAllPieces,
                )
                revivedCount++
                effects?.add(BoardEffect(nextEffectId(), openBackSquare.row, openBackSquare.col, EffectType.REVIVE, Color(0xFF2EA878), label = "REVIVED!"))
            }
        }

        // In classic American checkers, promotion ends the turn immediately even if another capture exists.
        val multiJump = attackerAlive && !shouldCrown &&
            getLegalMoves(nextBoard, movedAttacker.owner, forcedPieceId = movedAttacker.id).isNotEmpty()
        if (multiJump || isMultiJumpContinuation) {
            effects?.add(
                BoardEffect(
                    nextEffectId(),
                    move.toRow,
                    move.toCol,
                    EffectType.MULTI_JUMP,
                    Color(0xFFF0C66B),
                    label = if (isMultiJumpContinuation) "CHAIN!" else "DOUBLE!",
                ),
            )
        }

        return MoveOutcome(
            board = nextBoard,
            movedPieceId = movedAttacker.id,
            wasCapture = true,
            shieldBlocked = false,
            enemyCapturedCount = enemyCaptured,
            playerLostCount = playerLost,
            crowned = shouldCrown,
            emberKills = emberKills,
            thornTriggered = thornTriggered,
            revivedCount = revivedCount,
            crownSmiteCount = crownSmiteCount,
            multiJumpAvailable = multiJump,
            effects = effects ?: emptyList(),
            bonusScore = bonusScore,
        )
    }

    private fun applyCrownSmite(
        board: MutableList<CheckerPiece>,
        charges: Int,
        effects: MutableList<BoardEffect>?,
    ): Pair<Int, Int> {
        var kills = 0
        var score = 0
        repeat(charges) {
            val victim = board.filter { it.owner == Player.DARK }
                .minByOrNull { if (it.isKing) 0 else 1 } ?: return kills to score
            val idx = board.indexOfFirst { it.id == victim.id }
            if (idx != -1) {
                if (victim.shieldCharges > 0) {
                    board[idx] = victim.copy(shieldCharges = victim.shieldCharges - 1)
                    effects?.add(BoardEffect(nextEffectId(), victim.row, victim.col, EffectType.SHIELD_BREAK, Color(0xFF63A8E8)))
                    score += 60
                } else {
                    board.removeAt(idx)
                    kills++
                    score += 180
                }
                effects?.add(BoardEffect(nextEffectId(), victim.row, victim.col, EffectType.CROWN_SMITE, Color(0xFFFFA03A), label = "SMITE!"))
            }
        }
        return kills to score
    }

    private fun findOpenBackRankSquare(board: List<CheckerPiece>, owner: Player): SquarePos? {
        val occupied = board.map { SquarePos(it.row, it.col) }.toSet()
        val rows = if (owner == Player.RED) listOf(7, 6, 5) else listOf(0, 1, 2)
        for (row in rows) {
            for (col in 0 until BOARD_SIZE) {
                if (isDarkSquare(row, col)) {
                    val pos = SquarePos(row, col)
                    if (pos !in occupied) return pos
                }
            }
        }
        return null
    }

    private fun isCrownRow(owner: Player, row: Int): Boolean =
        (owner == Player.RED && row == 0) || (owner == Player.DARK && row == BOARD_SIZE - 1)

    fun evaluateWinner(board: List<CheckerPiece>, nextTurn: Player, noProgressPlies: Int): Pair<Boolean, Player?> {
        val redCount = board.count { it.owner == Player.RED }
        val darkCount = board.count { it.owner == Player.DARK }
        if (redCount == 0 && darkCount == 0) return true to null
        if (redCount == 0) return true to Player.DARK
        if (darkCount == 0) return true to Player.RED
        if (getLegalMoves(board, nextTurn).isEmpty()) {
            return true to nextTurn.opponent()
        }
        if (noProgressPlies >= MAX_NO_PROGRESS_PLIES) {
            return true to null
        }
        return false to null
    }
}
