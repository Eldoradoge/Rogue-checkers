package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

object CheckersEngine {
    const val BOARD_SIZE = 8
    const val MAX_BOARD_SIZE = 13
    const val MAX_NO_PROGRESS_PLIES = 48

    private var nextEffectId = 1L
    private var nextRevivedPieceId = 5000

    fun nextEffectId(): Long = nextEffectId++

    fun isDarkSquare(row: Int, col: Int): Boolean = (row + col) % 2 == 1

    fun inBounds(row: Int, col: Int, boardSize: Int = BOARD_SIZE): Boolean =
        row in 0 until boardSize && col in 0 until boardSize

    fun isBossFloor(floor: Int): Boolean = floor > 0 && floor % 5 == 0

    fun isMilestoneBossFloor(floor: Int): Boolean = floor > 0 && floor % 10 == 0

    fun wave2BoardSizeFor(currentSize: Int): Int =
        (currentSize + 2).coerceIn(BOARD_SIZE, MAX_BOARD_SIZE)

    /**
     * Creates the expanded Wave 2 milestone boss board:
     * 1. Generates the escalated Wave 2 enemy army for [newBoardSize].
     * 2. Carries over every surviving player piece (centered & bottom-anchored on the new grid),
     *    preserving King crowns, remaining shield charges, Thorn Mail, Chess types, and perks.
     * 3. Spawns fresh reinforcement pawns (2 on unchanged size, up to 3 when expanded) on open back-rank squares.
     */
    fun createWave2Board(
        floor: Int,
        oldBoard: List<CheckerPiece>,
        oldBoardSize: Int,
        newBoardSize: Int,
        mods: AggregatedModifiers,
        bossMods: AggregatedModifiers,
    ): Pair<List<CheckerPiece>, Int> {
        val targetSize = newBoardSize.coerceIn(BOARD_SIZE, MAX_BOARD_SIZE)
        val wave2Diff = RoguelikeScaling.wave2ForFloor(floor)
        val fresh = createInitialBoard(
            mode = GameMode.ROGUELIKE,
            floor = floor,
            mods = mods,
            boardSize = targetSize,
            bossMods = bossMods,
            difficultyOverride = wave2Diff,
        )
        val darkPieces = fresh.filter { it.owner == Player.DARK }.toMutableList()
        var nextId = (darkPieces.maxOfOrNull { it.id } ?: 0) + 1
        val occupied = darkPieces.map { SquarePos(it.row, it.col) }.toMutableSet()

        val survivingRed = oldBoard
            .filter { it.owner == Player.RED }
            .sortedWith(compareByDescending<CheckerPiece> { it.isKing }.thenBy { it.row }.thenBy { it.col })

        val rowShift = (targetSize - oldBoardSize).coerceAtLeast(0)
        val colShift = ((targetSize - oldBoardSize) / 2).coerceAtLeast(0)
        val centerCol = (targetSize - 1) / 2.0

        val carriedRed = mutableListOf<CheckerPiece>()

        fun nearestFreeSquare(desiredRow: Int, desiredCol: Int, wantDark: Boolean): SquarePos? {
            val candidates = mutableListOf<SquarePos>()
            for (r in 0 until targetSize) {
                for (c in 0 until targetSize) {
                    if (isDarkSquare(r, c) != wantDark) continue
                    val pos = SquarePos(r, c)
                    if (pos !in occupied) candidates += pos
                }
            }
            return candidates.minByOrNull { pos ->
                val dist = abs(pos.row - desiredRow) + abs(pos.col - desiredCol)
                // Gently keep carried pieces in the lower half when resolving collisions
                val halfPenalty = if (pos.row < targetSize / 2) 4 else 0
                dist + halfPenalty
            }
        }

        for (piece in survivingRed) {
            val isLightUnit = piece.chessType != ChessPieceType.NONE
            val wantDark = if (isLightUnit) isDarkSquare(piece.row, piece.col) else true
            val minRow = if (piece.chessType == ChessPieceType.ASSASSIN) 0 else (targetSize / 2).coerceAtLeast(3)
            val desiredRow = (piece.row + rowShift).coerceIn(minRow, targetSize - 1)
            val desiredCol = (piece.col + colShift).coerceIn(0, targetSize - 1)

            val preferredPos = SquarePos(desiredRow, desiredCol)
            val targetPos = if (preferredPos !in occupied && isDarkSquare(desiredRow, desiredCol) == wantDark) {
                preferredPos
            } else {
                nearestFreeSquare(desiredRow, desiredCol, wantDark)
                    ?: nearestFreeSquare(desiredRow, desiredCol, !wantDark)
            } ?: continue

            occupied += targetPos
            carriedRed += piece.copy(
                id = nextId++,
                row = targetPos.row,
                col = targetPos.col,
                frozenTurns = 0, // Clear stale Wave 1 freeze when entering Wave 2
            )
        }

        // Spawn fresh reinforcement pawns on open back-rank dark squares (center outward)
        val reinforcementQuota = if (targetSize > oldBoardSize) 3 else 2
        val reinforceRows = ((targetSize - 1) downTo (targetSize - 3).coerceAtLeast(0))
        val reinforceCoords = reinforceRows.flatMap { row ->
            (0 until targetSize)
                .filter { isDarkSquare(row, it) }
                .sortedWith(compareBy<Int> { abs(it - centerCol) }.thenBy { it })
                .map { SquarePos(row, it) }
        }
        var reinforcementsAdded = 0
        for (pos in reinforceCoords) {
            if (reinforcementsAdded >= reinforcementQuota) break
            if (pos in occupied) continue
            occupied += pos
            carriedRed += CheckerPiece(
                id = nextId++,
                row = pos.row,
                col = pos.col,
                owner = Player.RED,
                shieldCharges = if (reinforcementsAdded == 0 && mods.extraShields > 0) 1 else 0,
                hasBackstep = mods.grantBackstep,
                hasFlyingKing = mods.grantFlyingKing,
                hasEmberCapture = mods.grantEmberCapture || mods.emberForAllPieces,
                hasLeapFriendly = mods.grantLeapFriendly,
            )
            reinforcementsAdded++
        }

        return (darkPieces + carriedRed) to reinforcementsAdded
    }

    fun createInitialBoard(
        mode: GameMode,
        floor: Int = 1,
        mods: AggregatedModifiers = AggregatedModifiers(),
        boardSize: Int = BOARD_SIZE,
        bossMods: AggregatedModifiers = AggregatedModifiers(),
        difficultyOverride: FloorDifficulty? = null,
    ): List<CheckerPiece> = createInitialBoardWithOpeningBlasts(
        mode = mode,
        floor = floor,
        mods = mods,
        boardSize = boardSize,
        bossMods = bossMods,
        difficultyOverride = difficultyOverride,
    ).finalBoard

    fun createInitialBoardWithOpeningBlasts(
        mode: GameMode,
        floor: Int = 1,
        mods: AggregatedModifiers = AggregatedModifiers(),
        boardSize: Int = BOARD_SIZE,
        bossMods: AggregatedModifiers = AggregatedModifiers(),
        difficultyOverride: FloorDifficulty? = null,
    ): OpeningBoardSetup {
        val size = if (mode == GameMode.ROGUELIKE) {
            boardSize.coerceIn(BOARD_SIZE, MAX_BOARD_SIZE)
        } else {
            BOARD_SIZE
        }
        val centerCol = (size - 1) / 2.0
        val pieces = mutableListOf<CheckerPiece>()
        var idCounter = 1

        // DARK pieces (rows 0..2)
        for (row in 0..2) {
            for (col in 0 until size) {
                if (isDarkSquare(row, col)) {
                    pieces += CheckerPiece(id = idCounter++, row = row, col = col, owner = Player.DARK)
                }
            }
        }

        // RED pieces (bottom 3 rows)
        for (row in (size - 3) until size) {
            for (col in 0 until size) {
                if (isDarkSquare(row, col)) {
                    pieces += CheckerPiece(id = idCounter++, row = row, col = col, owner = Player.RED)
                }
            }
        }

        if (mode != GameMode.ROGUELIKE) return OpeningBoardSetup(pieces, pieces, emptyList())

        // Apply extra pawns for player (row immediately ahead of RED's frontline, center outward)
        val redExtraRow = size - 4
        val extraSpawnCoords = (0 until size)
            .filter { isDarkSquare(redExtraRow, it) }
            .sortedWith(compareBy<Int> { abs(it - centerCol) }.thenBy { it })
            .map { SquarePos(redExtraRow, it) }
        var spawned = 0
        for (pos in extraSpawnCoords) {
            if (spawned >= mods.extraPawns) break
            if (pieces.none { it.row == pos.row && it.col == pos.col }) {
                pieces += CheckerPiece(id = idCounter++, row = pos.row, col = pos.col, owner = Player.RED)
                spawned++
            }
        }

        val floorDiff = difficultyOverride ?: RoguelikeScaling.forFloor(floor)

        // Apply extra pawns for enemy (Curse pact + Boss/Ascended modifier roll + post-50 floor scaling)
        val totalEnemyExtraPawns = (mods.enemyExtraPawn + bossMods.extraPawns + floorDiff.enemyExtraPawns).coerceAtMost(8)
        val enemyExtraRow = 3
        val enemyExtraCoords = (0 until size)
            .filter { isDarkSquare(enemyExtraRow, it) }
            .sortedWith(compareBy<Int> { abs(it - centerCol) }.thenByDescending { it })
            .map { SquarePos(enemyExtraRow, it) }
        var enemySpawned = 0
        for (pos in enemyExtraCoords) {
            if (enemySpawned >= totalEnemyExtraPawns) break
            if (pieces.none { it.row == pos.row && it.col == pos.col }) {
                pieces += CheckerPiece(id = idCounter++, row = pos.row, col = pos.col, owner = Player.DARK)
                enemySpawned++
            }
        }

        // Apply Curse player pawn sacrifices from back rank (keeping at least 4 pieces)
        if (mods.playerPawnSacrifice > 0) {
            var sacrificed = 0
            val backCandidates = pieces
                .filter { it.owner == Player.RED }
                .sortedWith(compareByDescending<CheckerPiece> { it.row }.thenByDescending { abs(it.col - centerCol) })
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
            .sortedWith(compareBy<CheckerPiece> { it.row }.thenBy { abs(it.col - centerCol) })
            .map { it.id }
        // Rear-guard fallback: if back-rank pawns were sacrificed, back-rank buffs transfer seamlessly
        // to the surviving rear-most pieces instead of disappearing!
        val redBackrankExact = pieces.filter { it.owner == Player.RED && it.row == size - 1 }
            .sortedBy { abs(it.col - centerCol) }
            .map { it.id }
        val redBackrankIds = if (redBackrankExact.size >= 3 || mods.playerPawnSacrifice == 0) {
            redBackrankExact.ifEmpty {
                pieces.filter { it.owner == Player.RED }
                    .sortedWith(compareByDescending<CheckerPiece> { it.row }.thenBy { abs(it.col - centerCol) })
                    .take(4)
                    .map { it.id }
            }
        } else {
            pieces.filter { it.owner == Player.RED }
                .sortedWith(compareByDescending<CheckerPiece> { it.row }.thenBy { abs(it.col - centerCol) })
                .take(4)
                .map { it.id }
        }
        val redFrontRowIds = pieces.filter { it.owner == Player.RED && (it.row == size - 3 || it.row == size - 4) }
            .map { it.id }
            .toSet()

        val activeSynergies = ModifierSynergies.activeResonances(emptyMap(), mods)

        val crownedIds = buildSet {
            addAll(redFrontlineIds.take(mods.startKings))
            addAll(redBackrankIds.take(mods.startBackRankKings))
        }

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
        // Bloodforged Bastion Synergy: sacrificed pawns forge +2 wards & +1 Thorn Mail on rear-guard survivors!
        if (SynergyResonance.BLOODFORGED_BASTION in activeSynergies && redBackrankIds.isNotEmpty()) {
            for (i in 0 until 2) {
                val targetId = redBackrankIds[i % redBackrankIds.size]
                shieldedCounts[targetId] = (shieldedCounts[targetId] ?: 0) + 1
            }
        }
        val bonusKingWard = mods.kingShields + if (SynergyResonance.SOVEREIGNS_DECREE in activeSynergies) 1 else 0
        if (bonusKingWard > 0 && crownedIds.isNotEmpty()) {
            for (id in crownedIds) {
                shieldedCounts[id] = (shieldedCounts[id] ?: 0) + bonusKingWard
            }
        }

        val thornedIds = buildSet {
            addAll(redFrontlineIds.take(mods.thornTargets))
            addAll(redBackrankIds.take(mods.backRankThorns))
            if (SynergyResonance.BLOODFORGED_BASTION in activeSynergies && redBackrankIds.isNotEmpty()) {
                add(redBackrankIds.first())
            }
        }

        // Apply enemy pawn removals (clamping enemy count >= 1)
        if (mods.enemyPawnRemove > 0) {
            val darkRemovalCandidates = pieces.filter { it.owner == Player.DARK }
                .sortedWith(compareBy<CheckerPiece> { it.row }.thenByDescending { abs(it.col - centerCol) })
                .map { it.id }
            var removed = 0
            for (id in darkRemovalCandidates) {
                if (removed >= mods.enemyPawnRemove) break
                if (pieces.count { it.owner == Player.DARK } <= 1) break
                pieces.removeAll { it.id == id }
                removed++
            }
        }

        // Apply gentler escalating DARK enemy buffs by floor + Curse pacts + Boss-rolled modifiers
        val darkFrontlineIds = pieces.filter { it.owner == Player.DARK }
            .sortedWith(compareByDescending<CheckerPiece> { it.row }.thenBy { abs(it.col - centerCol) })
            .map { it.id }
        val darkBackrankIds = pieces.filter { it.owner == Player.DARK && it.row == 0 }
            .sortedBy { abs(it.col - centerCol) }
            .map { it.id }
        val darkFrontRowIds = pieces.filter { it.owner == Player.DARK && it.row == 2 }
            .map { it.id }
            .toSet()

        val baseEnemyShieldCount = floorDiff.enemyShieldCount
        val baseEnemyKingCount = floorDiff.enemyKingCount
        val baseEnemyThornCount = floorDiff.enemyThornCount
        val enemyBackstep = floorDiff.enemyBackstep || mods.enemyBackstepCurse || bossMods.grantBackstep
        val enemyFlyingKing = floorDiff.enemyFlyingKing || mods.enemyFlyingCurse || bossMods.grantFlyingKing
        val enemyLeapFriendly = floorDiff.enemyLeapFriendly || bossMods.grantLeapFriendly
        val enemyEmber = floorDiff.enemyEmber || mods.enemyEmberCurse || bossMods.grantEmberCapture || bossMods.emberForAllPieces

        val finalEnemyShieldCount = (baseEnemyShieldCount + mods.enemyExtraShield + bossMods.extraShields - mods.enemyShieldStrip).coerceAtLeast(0)
        val finalEnemyKingCount = (baseEnemyKingCount + mods.enemyExtraKing + bossMods.startKings - mods.enemyKingDemote).coerceAtLeast(0)
        val finalEnemyThornCount = (baseEnemyThornCount + mods.enemyExtraThorn + bossMods.thornTargets - mods.enemyThornStrip).coerceAtLeast(0)

        val enemyKingIds = buildSet {
            addAll(darkFrontlineIds.take(finalEnemyKingCount))
            addAll(darkBackrankIds.take(bossMods.startBackRankKings))
        }
        val enemyShieldCounts = mutableMapOf<Int, Int>()
        if (finalEnemyShieldCount > 0 && darkFrontlineIds.isNotEmpty()) {
            for (i in 0 until finalEnemyShieldCount) {
                val targetId = darkFrontlineIds[i % darkFrontlineIds.size]
                enemyShieldCounts[targetId] = (enemyShieldCounts[targetId] ?: 0) + 1
            }
        }
        if (bossMods.shieldFrontRow) {
            for (id in darkFrontRowIds) {
                enemyShieldCounts[id] = (enemyShieldCounts[id] ?: 0) + 1
            }
        }
        if (bossMods.backrankShields > 0 && darkBackrankIds.isNotEmpty()) {
            for (i in 0 until bossMods.backrankShields) {
                val targetId = darkBackrankIds[i % darkBackrankIds.size]
                enemyShieldCounts[targetId] = (enemyShieldCounts[targetId] ?: 0) + 1
            }
        }
        if (bossMods.kingShields > 0 && enemyKingIds.isNotEmpty()) {
            for (id in enemyKingIds) {
                enemyShieldCounts[id] = (enemyShieldCounts[id] ?: 0) + bossMods.kingShields
            }
        }
        val enemyThornIds = buildSet {
            addAll(darkFrontlineIds.take(finalEnemyThornCount))
            addAll(darkBackrankIds.take(bossMods.backRankThorns))
        }
        // Shadow Ambush prioritizes enemy Kings first and freezes for 2 turns!
        val enemyFreezeTargets = if (mods.freezeKingFirst) {
            (darkFrontlineIds.filter { it in enemyKingIds } + darkFrontlineIds.filterNot { it in enemyKingIds })
                .take(mods.freezeOnStart)
        } else {
            darkFrontlineIds.take(mods.freezeOnStart)
        }
        val enemyFrozenIds = enemyFreezeTargets.toSet()
        val enemyFreezeDuration = if (mods.freezeKingFirst) 2 else 1

        // Post-50 enemy opening chill + player Frost Reckoning curse + NPC Soul Reaper boss affix (never freezes whole army)
        val totalPlayerStartFrozen = (floorDiff.enemyOpeningFreeze + mods.playerStartFrozen + bossMods.bossFreezeOnPlayerStart)
            .coerceAtMost((pieces.count { it.owner == Player.RED } - 3).coerceAtLeast(0))
        val playerFrozenIds = redFrontlineIds.take(totalPlayerStartFrozen).toSet()

        val assembled = pieces.map { piece ->
            if (piece.owner == Player.RED) {
                piece.copy(
                    isKing = piece.id in crownedIds,
                    shieldCharges = shieldedCounts[piece.id] ?: 0,
                    hasBackstep = mods.grantBackstep,
                    hasFlyingKing = mods.grantFlyingKing,
                    hasEmberCapture = mods.grantEmberCapture || mods.emberForAllPieces,
                    hasThornMail = piece.id in thornedIds,
                    hasLeapFriendly = mods.grantLeapFriendly,
                    frozenTurns = if (piece.id in playerFrozenIds) 1 else 0,
                )
            } else {
                piece.copy(
                    isKing = piece.id in enemyKingIds,
                    shieldCharges = (enemyShieldCounts[piece.id] ?: 0).coerceAtMost(4),
                    hasBackstep = enemyBackstep,
                    hasFlyingKing = enemyFlyingKing,
                    hasEmberCapture = enemyEmber,
                    hasThornMail = piece.id in enemyThornIds,
                    hasLeapFriendly = enemyLeapFriendly,
                    frozenTurns = if (piece.id in enemyFrozenIds) enemyFreezeDuration else 0,
                )
            }
        }.toMutableList()

        val phalanxActive = SynergyResonance.IMMORTAL_PHALANX in activeSynergies
        val playerChessShields = mods.chessPieceShields + if (phalanxActive) 1 else 0
        val playerChessVault = mods.grantLeapFriendly || phalanxActive

        // Spawn bonus Chess Knights (frontline light squares, center outward)
        if (mods.extraKnights > 0) {
            val preferredRows = listOf(size - 3, size - 2, size - 4).filter { it in 0 until size }
            val knightCoords = preferredRows.flatMap { row ->
                (0 until size)
                    .filter { !isDarkSquare(row, it) }
                    .sortedWith(compareBy<Int> { abs(it - centerCol) }.thenBy { it })
                    .map { SquarePos(row, it) }
            }
            var knightsAdded = 0
            for (pos in knightCoords) {
                if (knightsAdded >= mods.extraKnights) break
                if (assembled.none { it.row == pos.row && it.col == pos.col }) {
                    assembled += CheckerPiece(
                        id = idCounter++,
                        row = pos.row,
                        col = pos.col,
                        owner = Player.RED,
                        shieldCharges = playerChessShields,
                        hasThornMail = mods.chessPieceThorns,
                        hasEmberCapture = mods.emberForAllPieces,
                        hasLeapFriendly = playerChessVault,
                        chessType = ChessPieceType.KNIGHT,
                    )
                    knightsAdded++
                }
            }
            // Fallback: upgrade non-king, non-chess frontline RED pawns if board is packed
            while (knightsAdded < mods.extraKnights) {
                val upgradeIdx = assembled.indexOfFirst {
                    it.owner == Player.RED && !it.isKing && it.chessType == ChessPieceType.NONE
                }
                if (upgradeIdx == -1) break
                val cur = assembled[upgradeIdx]
                assembled[upgradeIdx] = cur.copy(
                    chessType = ChessPieceType.KNIGHT,
                    shieldCharges = cur.shieldCharges + playerChessShields,
                    hasThornMail = cur.hasThornMail || mods.chessPieceThorns,
                    hasLeapFriendly = cur.hasLeapFriendly || playerChessVault,
                )
                knightsAdded++
            }
        }

        // Spawn bonus Chess Rooks (back-rank light squares, outer corners/edges outward)
        if (mods.extraRooks > 0) {
            val preferredRows = listOf(size - 1, size - 2, size - 3).filter { it in 0 until size }
            val rookCoords = preferredRows.flatMap { row ->
                (0 until size)
                    .filter { !isDarkSquare(row, it) }
                    .sortedWith(compareByDescending<Int> { abs(it - centerCol) }.thenBy { it })
                    .map { SquarePos(row, it) }
            }
            var rooksAdded = 0
            for (pos in rookCoords) {
                if (rooksAdded >= mods.extraRooks) break
                if (assembled.none { it.row == pos.row && it.col == pos.col }) {
                    assembled += CheckerPiece(
                        id = idCounter++,
                        row = pos.row,
                        col = pos.col,
                        owner = Player.RED,
                        shieldCharges = playerChessShields,
                        hasThornMail = mods.chessPieceThorns,
                        hasEmberCapture = mods.emberForAllPieces,
                        hasLeapFriendly = playerChessVault,
                        chessType = ChessPieceType.ROOK,
                    )
                    rooksAdded++
                }
            }
            // Fallback: upgrade non-king, non-chess back-rank RED pawns if board is packed
            while (rooksAdded < mods.extraRooks) {
                val upgradeIdx = assembled.indexOfLast {
                    it.owner == Player.RED && !it.isKing && it.chessType == ChessPieceType.NONE
                }
                if (upgradeIdx == -1) break
                val cur = assembled[upgradeIdx]
                assembled[upgradeIdx] = cur.copy(
                    chessType = ChessPieceType.ROOK,
                    shieldCharges = cur.shieldCharges + playerChessShields,
                    hasThornMail = cur.hasThornMail || mods.chessPieceThorns,
                    hasLeapFriendly = cur.hasLeapFriendly || playerChessVault,
                )
                rooksAdded++
            }
        }

        // Spawn Enemy Chess Knights & Rooks (Boss/Ascended roll + post-50 floor scaling + Curse pacts)
        val totalEnemyKnights = (bossMods.extraKnights + floorDiff.enemyExtraKnights + mods.enemyExtraKnight).coerceAtMost(3)
        val totalEnemyRooks = (bossMods.extraRooks + floorDiff.enemyExtraRooks + mods.enemyExtraRook).coerceAtMost(3)
        val enemyChessShields = (bossMods.chessPieceShields + if (floorDiff.isAscended) 1 else 0).coerceAtMost(3)
        val enemyChessThorns = bossMods.chessPieceThorns || (floorDiff.isBoss && floor >= 60)

        if (totalEnemyKnights > 0) {
            val preferredRows = listOf(2, 1, 3).filter { it in 0 until size }
            val knightCoords = preferredRows.flatMap { row ->
                (0 until size)
                    .filter { !isDarkSquare(row, it) }
                    .sortedWith(compareBy<Int> { abs(it - centerCol) }.thenBy { it })
                    .map { SquarePos(row, it) }
            }
            var added = 0
            for (pos in knightCoords) {
                if (added >= totalEnemyKnights) break
                if (assembled.none { it.row == pos.row && it.col == pos.col }) {
                    assembled += CheckerPiece(
                        id = idCounter++,
                        row = pos.row,
                        col = pos.col,
                        owner = Player.DARK,
                        shieldCharges = enemyChessShields,
                        hasThornMail = enemyChessThorns,
                        hasEmberCapture = bossMods.emberForAllPieces || floorDiff.enemyEmberAllPieces,
                        chessType = ChessPieceType.KNIGHT,
                    )
                    added++
                }
            }
        }
        if (totalEnemyRooks > 0) {
            val preferredRows = listOf(0, 1, 2).filter { it in 0 until size }
            val rookCoords = preferredRows.flatMap { row ->
                (0 until size)
                    .filter { !isDarkSquare(row, it) }
                    .sortedWith(compareByDescending<Int> { abs(it - centerCol) }.thenBy { it })
                    .map { SquarePos(row, it) }
            }
            var added = 0
            for (pos in rookCoords) {
                if (added >= totalEnemyRooks) break
                if (assembled.none { it.row == pos.row && it.col == pos.col }) {
                    assembled += CheckerPiece(
                        id = idCounter++,
                        row = pos.row,
                        col = pos.col,
                        owner = Player.DARK,
                        shieldCharges = enemyChessShields,
                        hasThornMail = enemyChessThorns,
                        hasEmberCapture = bossMods.emberForAllPieces || floorDiff.enemyEmberAllPieces,
                        chessType = ChessPieceType.ROOK,
                    )
                    added++
                }
            }
        }

        // Spawn player Backline Assassins on open light squares in the enemy backline (rows 0..1)
        // Uses 8-way stealth steps & ambush jumps, so it cleanly engages dark-square foes without parity clashes!
        if (mods.backlineAssassins > 0) {
            val nightbladeActive = SynergyResonance.NIGHTBLADE_VANGUARD in activeSynergies
            val assassinRows = listOf(0, 1, 2, 3).filter { it in 0 until size }
            val assassinCoords = assassinRows.flatMap { row ->
                (0 until size)
                    .filter { !isDarkSquare(row, it) }
                    .sortedWith(compareBy<Int> { abs(it - centerCol) }.thenBy { it })
                    .map { SquarePos(row, it) }
            }
            var assassinsAdded = 0
            for (pos in assassinCoords) {
                if (assassinsAdded >= mods.backlineAssassins) break
                if (assembled.none { it.row == pos.row && it.col == pos.col }) {
                    assembled += CheckerPiece(
                        id = idCounter++,
                        row = pos.row,
                        col = pos.col,
                        owner = Player.RED,
                        shieldCharges = (1 + playerChessShields + if (nightbladeActive) 1 else 0).coerceAtMost(5),
                        hasThornMail = mods.chessPieceThorns || nightbladeActive,
                        hasEmberCapture = mods.emberForAllPieces || nightbladeActive,
                        hasLeapFriendly = playerChessVault,
                        frozenTurns = 0,
                        chessType = ChessPieceType.ASSASSIN,
                    )
                    assassinsAdded++
                }
            }
        }

        val initialBoard = assembled.toList()
        val blastSteps = mutableListOf<OpeningBlastStep>()

        // Apply opening smite barrage (leaving at least 1 enemy alive)
        if (mods.smiteOnStart > 0) {
            repeat(mods.smiteOnStart) {
                val darkCount = assembled.count { it.owner == Player.DARK }
                val victim = assembled.filter { it.owner == Player.DARK }
                    .minByOrNull { if (it.isKing) 0 else if (it.shieldCharges > 0) 1 else 2 }
                    ?: return@repeat
                val idx = assembled.indexOfFirst { it.id == victim.id }
                if (idx != -1) {
                    val shieldBroken = victim.shieldCharges > 0
                    val destroyed = !shieldBroken && darkCount > 1
                    if (shieldBroken) {
                        assembled[idx] = victim.copy(shieldCharges = victim.shieldCharges - 1)
                    } else if (destroyed) {
                        assembled.removeAt(idx)
                    }
                    if (shieldBroken || destroyed) {
                        val blastLabel = if (shieldBroken) "CRACK!" else "SALVO!"
                        val blastColor = if (shieldBroken) Color(0xFF4CF0FF) else Color(0xFFFFD54F)
                        blastSteps += OpeningBlastStep(
                            targetPieceId = victim.id,
                            row = victim.row,
                            col = victim.col,
                            shieldBroken = shieldBroken,
                            destroyed = destroyed,
                            boardAfter = assembled.toList(),
                            effect = BoardEffect(
                                id = nextEffectId(),
                                row = victim.row,
                                col = victim.col,
                                type = EffectType.CROWN_SMITE,
                                color = blastColor,
                                label = blastLabel,
                            ),
                        )
                    }
                }
            }
        }

        return OpeningBoardSetup(
            initialBoard = initialBoard,
            finalBoard = assembled,
            blastSteps = blastSteps,
        )
    }

    fun getFloorTitle(floor: Int): String = RoguelikeScaling.floorTitle(floor)

    fun getFloorAffixSummary(floor: Int, bossModifierCount: Int = 0): String =
        RoguelikeScaling.floorAffixSummary(floor, bossModifierCount)

    fun getLegalMoves(
        board: List<CheckerPiece>,
        player: Player,
        forcedPieceId: Int? = null,
        boardSize: Int = BOARD_SIZE,
    ): List<CheckerMove> {
        val candidates = if (forcedPieceId != null) {
            board.filter { it.owner == player && it.id == forcedPieceId && it.frozenTurns <= 0 }
        } else {
            board.filter { it.owner == player && it.frozenTurns <= 0 }
        }
        if (candidates.isEmpty()) return emptyList()

        val occupied = HashMap<Int, CheckerPiece>(board.size * 2)
        for (p in board) {
            occupied[p.row * boardSize + p.col] = p
        }

        val captures = mutableListOf<CheckerMove>()
        for (piece in candidates) {
            collectCapturesForPiece(piece, occupied, captures, boardSize)
        }
        if (captures.isNotEmpty() || forcedPieceId != null) {
            return captures
        }

        val simpleMoves = mutableListOf<CheckerMove>()
        for (piece in candidates) {
            collectSimpleMovesForPiece(piece, occupied, simpleMoves, boardSize)
        }
        return simpleMoves
    }

    fun thawPieces(board: List<CheckerPiece>, owner: Player): List<CheckerPiece> =
        board.map { p ->
            if (p.owner == owner && p.frozenTurns > 0) p.copy(frozenTurns = (p.frozenTurns - 1).coerceAtLeast(0))
            else p
        }

    private fun moveDirections(piece: CheckerPiece): List<Pair<Int, Int>> {
        val forward = if (piece.owner == Player.RED) -1 else 1
        return if (piece.isKing || piece.hasBackstep) {
            listOf(forward to -1, forward to 1, -forward to -1, -forward to 1)
        } else {
            listOf(forward to -1, forward to 1)
        }
    }

    private val ROOK_DIRS = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    private val ASSASSIN_DIRS = listOf(
        -1 to -1, -1 to 0, -1 to 1,
        0 to -1,           0 to 1,
        1 to -1,  1 to 0,  1 to 1,
    )
    private val KNIGHT_JUMPS = listOf(
        -2 to -1, -2 to 1,
        -1 to -2, -1 to 2,
        1 to -2, 1 to 2,
        2 to -1, 2 to 1,
    )

    private fun knightPathSquares(fromRow: Int, fromCol: Int, dr: Int, dc: Int): List<Pair<Int, Int>> =
        if (abs(dr) == 2) {
            val stepR = dr / 2
            listOf(
                (fromRow + dr) to fromCol,
                (fromRow + stepR) to (fromCol + dc),
                (fromRow + stepR) to fromCol,
                fromRow to (fromCol + dc),
            )
        } else {
            val stepC = dc / 2
            listOf(
                fromRow to (fromCol + dc),
                (fromRow + dr) to (fromCol + stepC),
                fromRow to (fromCol + stepC),
                (fromRow + dr) to fromCol,
            )
        }

    private fun collectCapturesForPiece(
        piece: CheckerPiece,
        occupied: Map<Int, CheckerPiece>,
        out: MutableList<CheckerMove>,
        boardSize: Int,
    ) {
        when (piece.chessType) {
            ChessPieceType.ROOK -> {
                for ((dr, dc) in ROOK_DIRS) {
                    var r = piece.row + dr
                    var c = piece.col + dc
                    var metEnemy: CheckerPiece? = null
                    while (inBounds(r, c, boardSize)) {
                        val occupant = occupied[r * boardSize + c]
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
                return
            }
            ChessPieceType.KNIGHT -> {
                for ((dr, dc) in KNIGHT_JUMPS) {
                    val landR = piece.row + dr
                    val landC = piece.col + dc
                    if (!inBounds(landR, landC, boardSize)) continue
                    // Must have a blank spot at the end of the Knight's movement step
                    if (occupied[landR * boardSize + landC] != null) continue
                    val pathEnemies = knightPathSquares(piece.row, piece.col, dr, dc)
                        .filter { (pr, pc) -> inBounds(pr, pc, boardSize) }
                        .mapNotNull { (pr, pc) ->
                            val occ = occupied[pr * boardSize + pc]
                            if (occ != null && occ.owner != piece.owner) occ else null
                        }
                    if (pathEnemies.isNotEmpty()) {
                        // Deterministically choose the best target along the step (King > unshielded)
                        val target = pathEnemies.minBy { enemy ->
                            (if (enemy.isKing) 0 else 10) + (if (enemy.shieldCharges == 0) 0 else 5)
                        }
                        out += CheckerMove(
                            pieceId = piece.id,
                            fromRow = piece.row,
                            fromCol = piece.col,
                            toRow = landR,
                            toCol = landC,
                            capturedRow = target.row,
                            capturedCol = target.col,
                            capturedPieceId = target.id,
                        )
                    }
                }
                return
            }
            ChessPieceType.ASSASSIN -> {
                for ((dr, dc) in ASSASSIN_DIRS) {
                    val midR = piece.row + dr
                    val midC = piece.col + dc
                    val landR = piece.row + dr * 2
                    val landC = piece.col + dc * 2
                    if (!inBounds(landR, landC, boardSize)) continue
                    val mid = occupied[midR * boardSize + midC] ?: continue
                    if (mid.owner == piece.owner) continue
                    if (occupied[landR * boardSize + landC] == null) {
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
                return
            }
            ChessPieceType.NONE -> Unit
        }

        val dirs = moveDirections(piece)
        if (piece.isKing && piece.hasFlyingKing) {
            for ((dr, dc) in dirs) {
                var r = piece.row + dr
                var c = piece.col + dc
                var metEnemy: CheckerPiece? = null
                while (inBounds(r, c, boardSize)) {
                    val occupant = occupied[r * boardSize + c]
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
                if (!inBounds(landR, landC, boardSize)) continue
                val mid = occupied[midR * boardSize + midC] ?: continue
                if (mid.owner == piece.owner) continue
                if (occupied[landR * boardSize + landC] == null) {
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
        boardSize: Int,
    ) {
        when (piece.chessType) {
            ChessPieceType.ROOK -> {
                for ((dr, dc) in ROOK_DIRS) {
                    var r = piece.row + dr
                    var c = piece.col + dc
                    while (inBounds(r, c, boardSize)) {
                        if (occupied[r * boardSize + c] != null) break
                        out += CheckerMove(piece.id, piece.row, piece.col, r, c)
                        r += dr
                        c += dc
                    }
                }
                return
            }
            ChessPieceType.KNIGHT -> {
                for ((dr, dc) in KNIGHT_JUMPS) {
                    val toR = piece.row + dr
                    val toC = piece.col + dc
                    if (!inBounds(toR, toC, boardSize)) continue
                    if (occupied[toR * boardSize + toC] == null) {
                        out += CheckerMove(piece.id, piece.row, piece.col, toR, toC)
                    }
                }
                return
            }
            ChessPieceType.ASSASSIN -> {
                for ((dr, dc) in ASSASSIN_DIRS) {
                    val toR = piece.row + dr
                    val toC = piece.col + dc
                    if (!inBounds(toR, toC, boardSize)) continue
                    if (occupied[toR * boardSize + toC] == null) {
                        out += CheckerMove(piece.id, piece.row, piece.col, toR, toC)
                    }
                }
                return
            }
            ChessPieceType.NONE -> Unit
        }

        val dirs = moveDirections(piece)
        if (piece.isKing && piece.hasFlyingKing) {
            for ((dr, dc) in dirs) {
                var r = piece.row + dr
                var c = piece.col + dc
                while (inBounds(r, c, boardSize)) {
                    if (occupied[r * boardSize + c] != null) break
                    out += CheckerMove(piece.id, piece.row, piece.col, r, c)
                    r += dr
                    c += dc
                }
            }
        } else {
            for ((dr, dc) in dirs) {
                val toR = piece.row + dr
                val toC = piece.col + dc
                if (!inBounds(toR, toC, boardSize)) continue
                if (occupied[toR * boardSize + toC] == null) {
                    out += CheckerMove(piece.id, piece.row, piece.col, toR, toC)
                }
            }
        }

        // Acrobat's Vault: non-capturing leap over an adjacent friendly piece onto an empty dark square
        if (piece.hasLeapFriendly) {
            for ((dr, dc) in dirs) {
                val midR = piece.row + dr
                val midC = piece.col + dc
                val landR = piece.row + dr * 2
                val landC = piece.col + dc * 2
                if (!inBounds(landR, landC, boardSize)) continue
                val mid = occupied[midR * boardSize + midC] ?: continue
                if (mid.owner != piece.owner) continue
                if (occupied[landR * boardSize + landC] == null) {
                    out += CheckerMove(piece.id, piece.row, piece.col, landR, landC)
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
        boardSize: Int = BOARD_SIZE,
        floor: Int = 1,
        bossMods: AggregatedModifiers = AggregatedModifiers(),
        enemyCapturesSoFar: Int = 0,
    ): MoveOutcome {
        val floorDiff = if (floor > 1) RoguelikeScaling.forFloor(floor) else null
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
        val smiteSteps = if (emitEffects) mutableListOf<SmiteStrikeStep>() else null
        var revivedCount = 0
        var crownSmiteCount = 0
        var frozenCount = 0
        var summonedCount = 0
        var kingCaptureReviveTriggered = false

        val playerCrownRow = mods.pawnPromotionRowShift.coerceIn(0, 2)
        val enemyCrownRowShift = floorDiff?.enemyPromotionRowShift ?: 0

        if (!move.isCapture) {
            val shouldCrown = attacker.chessType == ChessPieceType.NONE &&
                !attacker.isKing &&
                isCrownRow(attacker.owner, move.toRow, playerCrownRow, boardSize, enemyCrownRowShift)
            var moved = attacker.copy(
                row = move.toRow,
                col = move.toCol,
                isKing = attacker.isKing || shouldCrown,
            )
            var bonusScore = 0
            if (shouldCrown && attacker.owner == Player.RED) {
                moved = moved.copy(
                    shieldCharges = moved.shieldCharges + mods.shieldOnCrown,
                    hasThornMail = moved.hasThornMail || mods.thornOnCrown,
                )
                bonusScore += 150
            } else if (shouldCrown && attacker.owner == Player.DARK && floorDiff?.enemyCrownWard == true) {
                moved = moved.copy(shieldCharges = (moved.shieldCharges + 1).coerceAtMost(3))
            }
            nextBoard[attackerIndex] = moved
            if (shouldCrown) {
                val crownSynergies = ModifierSynergies.activeResonances(emptyMap(), mods)
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.CROWNED, Color(0xFFF0C66B), label = "REGENT!"))
                if (attacker.owner == Player.RED) {
                    if (mods.shieldOnCrown > 0) {
                        effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "+WARD!"))
                    }
                    if (mods.wardAllKingsOnCrown) {
                        applyWardToAllKings(nextBoard, Player.RED, effects)
                    }
                    if (mods.spawnPawnOnCrown > 0) {
                        summonedCount += summonFriendlyPawns(nextBoard, mods.spawnPawnOnCrown, mods, effects, boardSize = boardSize)
                    }
                    val totalCrownSmites = mods.burnEnemyOnCrown + if (SynergyResonance.SOVEREIGNS_DECREE in crownSynergies) 1 else 0
                    if (totalCrownSmites > 0) {
                        val smiteRes = applyCrownSmite(nextBoard, totalCrownSmites, effects, smiteSteps, label = if (mods.burnEnemyOnCrown == 0) "DECREE!" else "SMITE!")
                        crownSmiteCount = smiteRes.first
                        bonusScore += smiteRes.second
                    }
                } else if (floorDiff?.enemyCrownSummon == true && nextBoard.count { it.owner == Player.DARK } < 14) {
                    summonEnemyPawn(nextBoard, floorDiff, bossMods, effects, boardSize)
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
                summonedCount = summonedCount,
                smiteSteps = smiteSteps ?: emptyList(),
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

        // Carapace: post-50 Boss Kings & Chess pieces resist single-hit Pierce by losing 2 wards instead of instant-slay!
        val targetHasCarapace = target.owner == Player.DARK &&
            floorDiff?.enemyBossCarapace == true &&
            (target.isKing || target.chessType != ChessPieceType.NONE) &&
            target.shieldCharges > 1
        // Armor Piercer ignores enemy shield charges completely when RED attacks (cracks 2 vs Carapace)!
        val pierceBypass = attacker.owner == Player.RED && mods.pierceShield && target.shieldCharges > 0 && !targetHasCarapace
        val pierceCarapaceCrack = attacker.owner == Player.RED && mods.pierceShield && targetHasCarapace

        // Shield blocks capture unless pierced: defender loses 1 charge (or 2 with Pierce vs Carapace), attacker stays put, turn ends!
        if (target.shieldCharges > 0 && !pierceBypass) {
            val shieldLoss = if (pierceCarapaceCrack) 2 else 1
            var updatedTarget = target.copy(shieldCharges = (target.shieldCharges - shieldLoss).coerceAtLeast(0))
            var bonusScore = if (attacker.owner == Player.RED) 40 else 0
            var emberKills = 0

            // Dispel Sigil: breaking an enemy King's shield demotes it to a pawn
            if (attacker.owner == Player.RED && mods.demoteOnShieldBreak && updatedTarget.isKing) {
                updatedTarget = updatedTarget.copy(isKing = false)
                effects?.add(BoardEffect(nextEffectId(), target.row, target.col, EffectType.CROWN_SMITE, Color(0xFFA97AE8), label = "DISPEL!"))
            }

            // Frost Ward: enemy attacker attacking RED shielded piece gets frozen!
            if (target.owner == Player.RED && mods.freezeOnShieldBreak) {
                val attIdx = nextBoard.indexOfFirst { it.id == attacker.id }
                if (attIdx != -1) {
                    nextBoard[attIdx] = attacker.copy(frozenTurns = attacker.frozenTurns.coerceAtLeast(1))
                    frozenCount++
                    effects?.add(BoardEffect(nextEffectId(), attacker.row, attacker.col, EffectType.SHIELD_BREAK, Color(0xFF7DD3FC), label = "FROZEN!"))
                }
            }

            // Vampiric Fang: stealing a shield charge on cracking an enemy shield
            if (attacker.owner == Player.RED && mods.vampireStealShield) {
                val attIdx = nextBoard.indexOfFirst { it.id == attacker.id }
                if (attIdx != -1) {
                    val curAtt = nextBoard[attIdx]
                    nextBoard[attIdx] = curAtt.copy(shieldCharges = curAtt.shieldCharges + 1)
                    effects?.add(BoardEffect(nextEffectId(), curAtt.row, curAtt.col, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "STOLEN!"))
                }
            }

            nextBoard[targetIndex] = updatedTarget
            effects?.add(
                BoardEffect(
                    nextEffectId(),
                    target.row,
                    target.col,
                    EffectType.SHIELD_BREAK,
                    Color(0xFF63A8E8),
                    label = if (pierceCarapaceCrack) "CARAPACE -2!" else "WARDED!",
                ),
            )

            // Tempest Shield: defending ward blast hits an adjacent enemy!
            var enemyCaptured = 0
            if (target.owner == Player.RED && mods.emberOnDefendBlock) {
                val blastRes = applyAdjacentEmberBlast(nextBoard, target.row, target.col, Player.RED, 1, effects, label = "TEMPEST!")
                emberKills += blastRes.first
                enemyCaptured += blastRes.first
                bonusScore += blastRes.second
            }

            // Shatter Blast / Cinder Wave: cracking an enemy shield blasts adjacent enemies (scaling with Ember Range & Infernal Pyre!)
            if (attacker.owner == Player.RED && mods.emberOnShieldBreak) {
                val infernalOnBreak = SynergyResonance.INFERNAL_PYRE in ModifierSynergies.activeResonances(emptyMap(), mods)
                val maxTargets = mods.emberRange.coerceAtLeast(1) + if (infernalOnBreak) 1 else 0
                val shieldDmg = if (infernalOnBreak) 2 else 1
                val blastRes = applyAdjacentEmberBlast(
                    nextBoard,
                    target.row,
                    target.col,
                    attacker.owner,
                    maxTargets,
                    effects,
                    label = if (infernalOnBreak) "INFERNO!" else "SHATTER!",
                    shieldDamage = shieldDmg,
                )
                emberKills += blastRes.first
                enemyCaptured += blastRes.first
                bonusScore += blastRes.second
            }

            return MoveOutcome(
                board = nextBoard,
                movedPieceId = attacker.id,
                wasCapture = true,
                shieldBlocked = true,
                enemyCapturedCount = enemyCaptured,
                playerLostCount = 0,
                crowned = false,
                emberKills = emberKills,
                thornTriggered = false,
                revivedCount = 0,
                crownSmiteCount = 0,
                multiJumpAvailable = false,
                effects = effects ?: emptyList(),
                bonusScore = bonusScore,
                frozenCount = frozenCount,
            )
        }

        // Standard capture succeeds (or pierced straight through shield!)
        val shouldCrown = attacker.chessType == ChessPieceType.NONE &&
            !attacker.isKing &&
            isCrownRow(attacker.owner, move.toRow, playerCrownRow, boardSize, enemyCrownRowShift)
        var movedAttacker = attacker.copy(
            row = move.toRow,
            col = move.toCol,
            isKing = attacker.isKing || shouldCrown,
        )
        if (pierceBypass) {
            effects?.add(BoardEffect(nextEffectId(), target.row, target.col, EffectType.SHIELD_BREAK, Color(0xFFD84359), label = "PIERCE!"))
        }
        if (attacker.owner == Player.RED && mods.vampireStealShield && target.shieldCharges > 0) {
            movedAttacker = movedAttacker.copy(shieldCharges = movedAttacker.shieldCharges + 1)
            effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "STOLEN!"))
        }
        if (shouldCrown && attacker.owner == Player.RED) {
            movedAttacker = movedAttacker.copy(
                shieldCharges = movedAttacker.shieldCharges + mods.shieldOnCrown,
                hasThornMail = movedAttacker.hasThornMail || mods.thornOnCrown,
            )
        } else if (shouldCrown && attacker.owner == Player.DARK && floorDiff?.enemyCrownWard == true) {
            movedAttacker = movedAttacker.copy(shieldCharges = (movedAttacker.shieldCharges + 1).coerceAtMost(3))
        }
        if (isMultiJumpContinuation && attacker.owner == Player.RED) {
            if (mods.fortifyOnMultiJump > 0) {
                movedAttacker = movedAttacker.copy(shieldCharges = movedAttacker.shieldCharges + mods.fortifyOnMultiJump)
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "+WARD!"))
            }
            if (mods.thornOnMultiJump && !movedAttacker.hasThornMail) {
                movedAttacker = movedAttacker.copy(hasThornMail = true)
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.THORN_STRIKE, Color(0xFFD84359), label = "+THORN!"))
            }
        }
        nextBoard[attackerIndex] = movedAttacker
        nextBoard.removeAt(targetIndex)
        effects?.add(BoardEffect(nextEffectId(), target.row, target.col, EffectType.CAPTURE, Color(0xFFD84359)))

        val activeSynergies = ModifierSynergies.activeResonances(emptyMap(), mods)
        var enemyCaptured = if (target.owner == Player.DARK) 1 else 0
        var playerLost = if (target.owner == Player.RED) 1 else 0
        var bonusScore = if (attacker.owner == Player.RED) {
            120 + (if (shouldCrown) 150 else 0)
        } else 0

        // Eclipse Piercer Synergy: piercing a ward blasts 1 adjacent enemy too!
        if (pierceBypass && SynergyResonance.ECLIPSE_PIERCER in activeSynergies) {
            val blastRes = applyAdjacentEmberBlast(nextBoard, target.row, target.col, Player.RED, 1, effects, label = "ECLIPSE!")
            enemyCaptured += blastRes.first
            bonusScore += blastRes.second
        }

        // Pierce + Shatter Blast fix: piercing through a ward also triggers emberOnShieldBreak!
        if (pierceBypass && mods.emberOnShieldBreak) {
            val infernalOnBreak = SynergyResonance.INFERNAL_PYRE in activeSynergies
            val maxTargets = mods.emberRange.coerceAtLeast(1) + if (infernalOnBreak) 1 else 0
            val shieldDmg = if (infernalOnBreak) 2 else 1
            val blastRes = applyAdjacentEmberBlast(
                nextBoard,
                target.row,
                target.col,
                Player.RED,
                maxTargets,
                effects,
                label = if (infernalOnBreak) "INFERNO!" else "SHATTER!",
                shieldDamage = shieldDmg,
            )
            enemyCaptured += blastRes.first
            bonusScore += blastRes.second
        }

        // Glacial Execution Synergy: capturing a frozen foe detonates an Ember blast!
        if (attacker.owner == Player.RED && target.frozenTurns > 0 && SynergyResonance.GLACIAL_EXECUTION in activeSynergies) {
            val blastRes = applyAdjacentEmberBlast(nextBoard, target.row, target.col, Player.RED, 1, effects, label = "GLACIAL!")
            enemyCaptured += blastRes.first
            bonusScore += blastRes.second
        }

        // Phantom Tempest Synergy: multi-jump grants +1 ward and freezes 1 adjacent foe!
        if (isMultiJumpContinuation && attacker.owner == Player.RED && SynergyResonance.PHANTOM_TEMPEST in activeSynergies) {
            val attIdxNow = nextBoard.indexOfFirst { it.id == movedAttacker.id }
            if (attIdxNow != -1) {
                movedAttacker = nextBoard[attIdxNow].copy(shieldCharges = nextBoard[attIdxNow].shieldCharges + 1)
                nextBoard[attIdxNow] = movedAttacker
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "PHANTOM!"))
            }
            val chillTarget = nextBoard
                .filter { it.owner == Player.DARK && it.frozenTurns == 0 && abs(it.row - move.toRow) <= 2 && abs(it.col - move.toCol) <= 2 }
                .minByOrNull { abs(it.row - move.toRow) + abs(it.col - move.toCol) }
            if (chillTarget != null) {
                val fIdx = nextBoard.indexOfFirst { it.id == chillTarget.id }
                if (fIdx != -1) {
                    nextBoard[fIdx] = chillTarget.copy(frozenTurns = 1)
                    frozenCount++
                    effects?.add(BoardEffect(nextEffectId(), chillTarget.row, chillTarget.col, EffectType.SHIELD_BREAK, Color(0xFF7DD3FC), label = "CHILL!"))
                }
            }
        }

        // Solar Lance: King captures smite an enemy anywhere on the board
        if (attacker.owner == Player.RED && attacker.isKing && mods.kingCaptureSmite > 0) {
            val smiteRes = applyCrownSmite(nextBoard, mods.kingCaptureSmite, effects, smiteSteps, label = "LANCE!")
            crownSmiteCount += smiteRes.first
            enemyCaptured += smiteRes.first
            bonusScore += smiteRes.second
        }

        // Giant Slayer: capturing an enemy King or Chess piece blasts 1 adjacent foe & grants +1 ward
        if (attacker.owner == Player.RED && mods.slayEliteBlast && (target.isKing || target.chessType != ChessPieceType.NONE)) {
            val attIdxNow = nextBoard.indexOfFirst { it.id == movedAttacker.id }
            if (attIdxNow != -1) {
                movedAttacker = nextBoard[attIdxNow].copy(shieldCharges = nextBoard[attIdxNow].shieldCharges + 1)
                nextBoard[attIdxNow] = movedAttacker
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "SLAY+!"))
            }
            val blastRes = applyAdjacentEmberBlast(nextBoard, move.toRow, move.toCol, Player.RED, 1, effects, label = "SLAY!")
            enemyCaptured += blastRes.first
            bonusScore += blastRes.second
        }

        // Crimson Ambush: Chess & Assassin captures fire smite bolt(s)
        if (attacker.owner == Player.RED && attacker.chessType != ChessPieceType.NONE && mods.eliteCaptureSmite > 0) {
            val smiteRes = applyCrownSmite(nextBoard, mods.eliteCaptureSmite, effects, smiteSteps, label = "AMBUSH!")
            crownSmiteCount += smiteRes.first
            enemyCaptured += smiteRes.first
            bonusScore += smiteRes.second
        }

        // Nightblade Vanguard Synergy: Backline Assassin captures blast 1 adjacent enemy!
        if (attacker.owner == Player.RED && attacker.chessType == ChessPieceType.ASSASSIN && SynergyResonance.NIGHTBLADE_VANGUARD in activeSynergies) {
            val blastRes = applyAdjacentEmberBlast(nextBoard, move.toRow, move.toCol, Player.RED, 1, effects, label = "NIGHTBLADE!")
            enemyCaptured += blastRes.first
            bonusScore += blastRes.second
        }

        // Rime Shatter: capturing a frozen enemy triggers a smite bolt against another foe!
        if (attacker.owner == Player.RED && mods.smiteOnFrozenCapture && target.frozenTurns > 0) {
            val smiteRes = applyCrownSmite(nextBoard, 1, effects, smiteSteps, label = "RIME!")
            crownSmiteCount += smiteRes.first
            enemyCaptured += smiteRes.first
            bonusScore += smiteRes.second
        }

        // Shockwave Leap: multi-jump continuation blasts 1 adjacent enemy!
        if (isMultiJumpContinuation && attacker.owner == Player.RED && mods.emberOnMultiJump) {
            val blastRes = applyAdjacentEmberBlast(nextBoard, move.toRow, move.toCol, Player.RED, 1, effects, label = "SHOCK!")
            enemyCaptured += blastRes.first
            bonusScore += blastRes.second
        }

        // Chronos Bell: multi-jump continuation freezes adjacent foe(s)!
        if (isMultiJumpContinuation && attacker.owner == Player.RED && mods.freezeOnMultiJump > 0) {
            val nearby = nextBoard
                .filter { it.owner == Player.DARK && it.frozenTurns == 0 && abs(it.row - move.toRow) <= 2 && abs(it.col - move.toCol) <= 2 }
                .sortedBy { abs(it.row - move.toRow) + abs(it.col - move.toCol) }
                .take(mods.freezeOnMultiJump)
            for (foe in nearby) {
                val fIdx = nextBoard.indexOfFirst { it.id == foe.id }
                if (fIdx != -1) {
                    nextBoard[fIdx] = foe.copy(frozenTurns = 1)
                    frozenCount++
                    effects?.add(BoardEffect(nextEffectId(), foe.row, foe.col, EffectType.SHIELD_BREAK, Color(0xFF7DD3FC), label = "FROZEN!"))
                }
            }
        }

        if (isMultiJumpContinuation && attacker.owner == Player.RED && mods.chainSmiteCount > 0) {
            val smiteRes = applyCrownSmite(nextBoard, mods.chainSmiteCount, effects, smiteSteps, label = "ZAP!")
            crownSmiteCount += smiteRes.first
            enemyCaptured += smiteRes.first
            bonusScore += smiteRes.second
        }

        if (shouldCrown) {
            effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.CROWNED, Color(0xFFF0C66B), label = "REGENT!"))
            if (attacker.owner == Player.RED) {
                if (mods.shieldOnCrown > 0) {
                    effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "+WARD!"))
                }
                if (mods.wardAllKingsOnCrown) {
                    applyWardToAllKings(nextBoard, Player.RED, effects)
                }
                if (mods.spawnPawnOnCrown > 0) {
                    summonedCount += summonFriendlyPawns(nextBoard, mods.spawnPawnOnCrown, mods, effects, boardSize = boardSize)
                }
                if (mods.burnEnemyOnCrown > 0) {
                    val smiteRes = applyCrownSmite(nextBoard, mods.burnEnemyOnCrown, effects, smiteSteps)
                    crownSmiteCount += smiteRes.first
                    enemyCaptured += smiteRes.first
                    bonusScore += smiteRes.second
                }
            } else if (floorDiff?.enemyCrownSummon == true && nextBoard.count { it.owner == Player.DARK } < 14) {
                summonEnemyPawn(nextBoard, floorDiff, bossMods, effects, boardSize)
            }
        }

        // Royal Levy: slaying an enemy King immediately crowns your furthest-forward pawn with ALL crown buffs!
        if (attacker.owner == Player.RED && target.isKing && mods.crownOnKingSlay) {
            val candidatePawn = nextBoard
                .filter { it.owner == Player.RED && !it.isKing && it.chessType == ChessPieceType.NONE }
                .minByOrNull { it.row }
            if (candidatePawn != null) {
                val pIdx = nextBoard.indexOfFirst { it.id == candidatePawn.id }
                if (pIdx != -1) {
                    nextBoard[pIdx] = candidatePawn.copy(
                        isKing = true,
                        shieldCharges = candidatePawn.shieldCharges + mods.shieldOnCrown,
                        hasThornMail = candidatePawn.hasThornMail || mods.thornOnCrown,
                    )
                    effects?.add(BoardEffect(nextEffectId(), candidatePawn.row, candidatePawn.col, EffectType.CROWNED, Color(0xFFF0C66B), label = "LEVY!"))
                    if (mods.wardAllKingsOnCrown) {
                        applyWardToAllKings(nextBoard, Player.RED, effects)
                    }
                    if (mods.spawnPawnOnCrown > 0) {
                        summonedCount += summonFriendlyPawns(nextBoard, mods.spawnPawnOnCrown, mods, effects, boardSize = boardSize)
                    }
                    val totalLevySmites = mods.burnEnemyOnCrown + if (SynergyResonance.SOVEREIGNS_DECREE in activeSynergies) 1 else 0
                    if (totalLevySmites > 0) {
                        val smiteRes = applyCrownSmite(nextBoard, totalLevySmites, effects, smiteSteps, label = "DECREE!")
                        crownSmiteCount += smiteRes.first
                        enemyCaptured += smiteRes.first
                        bonusScore += smiteRes.second
                    }
                }
            }
        }

        // Post-50 Enemy Ward Regen / NPC Crimson Tithe every N DARK captures
        val effectiveDarkWardEvery = listOfNotNull(
            floorDiff?.enemyWardRegenEvery?.takeIf { it > 0 },
            bossMods.bossWardOnCaptureEvery.takeIf { it > 0 },
        ).minOrNull() ?: 0
        if (attacker.owner == Player.DARK && effectiveDarkWardEvery > 0) {
            val darkCapNow = enemyCapturesSoFar + 1
            if (darkCapNow % effectiveDarkWardEvery == 0) {
                val idxNow = nextBoard.indexOfFirst { it.id == movedAttacker.id }
                if (idxNow != -1 && nextBoard[idxNow].shieldCharges < 3) {
                    movedAttacker = nextBoard[idxNow].copy(shieldCharges = nextBoard[idxNow].shieldCharges + 1)
                    nextBoard[idxNow] = movedAttacker
                    effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFFA97AE8), label = "TITHE!"))
                }
            }
        }

        // NPC Abyssal Levy: summon a dark pawn on the back rank every N dark captures
        if (attacker.owner == Player.DARK && bossMods.bossSpawnPawnOnCaptureEvery > 0 && floorDiff != null) {
            val darkCapNow = enemyCapturesSoFar + 1
            if (darkCapNow % bossMods.bossSpawnPawnOnCaptureEvery == 0 && nextBoard.count { it.owner == Player.DARK } < 20) {
                summonEnemyPawn(nextBoard, floorDiff, bossMods, effects, boardSize)
            }
        }

        // Post-50 Enemy Frost Touch on King capture (capped so player is never stun-locked!)
        val enemyHasFrost = floorDiff?.enemyFrostOnKingCapture == true || bossMods.freezeOnCapture > 0
        if (attacker.owner == Player.DARK && attacker.isKing && enemyHasFrost) {
            val alreadyFrozenPlayerCount = nextBoard.count { it.owner == Player.RED && it.frozenTurns > 0 }
            if (alreadyFrozenPlayerCount < 2) {
                val nearbyPlayer = nextBoard
                    .filter { it.owner == Player.RED && it.frozenTurns == 0 && abs(it.row - move.toRow) <= 2 && abs(it.col - move.toCol) <= 2 }
                    .minByOrNull { abs(it.row - move.toRow) + abs(it.col - move.toCol) }
                if (nearbyPlayer != null) {
                    val fIdx = nextBoard.indexOfFirst { it.id == nearbyPlayer.id }
                    if (fIdx != -1) {
                        nextBoard[fIdx] = nearbyPlayer.copy(frozenTurns = 1)
                        effects?.add(BoardEffect(nextEffectId(), nearbyPlayer.row, nearbyPlayer.col, EffectType.SHIELD_BREAK, Color(0xFF7DD3FC), label = "CHILL!"))
                    }
                }
            }
        }

        // Shield regeneration every N player captures (extra stacked sources add +1 bonus ward charge!)
        if (attacker.owner == Player.RED && mods.shieldOnCaptureEvery > 0) {
            val totalCapNow = playerCapturesSoFar + 1
            if (totalCapNow % mods.shieldOnCaptureEvery == 0) {
                val idxNow = nextBoard.indexOfFirst { it.id == movedAttacker.id }
                if (idxNow != -1) {
                    val wardBonus = 1 + mods.extraShieldIntervalStacks
                    movedAttacker = nextBoard[idxNow].copy(shieldCharges = nextBoard[idxNow].shieldCharges + wardBonus)
                    nextBoard[idxNow] = movedAttacker
                    effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = if (wardBonus > 1) "+$wardBonus WARD!" else "+WARD!"))
                }
            }
        }

        // Necromancy / Endless Legion: summon pawn every N captures (extra stacked sources summon +1 bonus pawn!)
        if (attacker.owner == Player.RED && mods.spawnPawnOnCaptureEvery > 0) {
            val totalCapNow = playerCapturesSoFar + 1
            if (totalCapNow % mods.spawnPawnOnCaptureEvery == 0) {
                summonedCount += summonFriendlyPawns(nextBoard, 1 + mods.extraSummonIntervalStacks, mods, effects, boardSize = boardSize)
            }
        }

        // Regicide Grace: slaying an enemy King raises a fresh pawn immediately
        if (attacker.owner == Player.RED && target.isKing && mods.kingCaptureRevive) {
            val raised = summonFriendlyPawns(nextBoard, 1, mods, effects, label = "REBORN!", boardSize = boardSize)
            if (raised > 0) {
                summonedCount += raised
                kingCaptureReviveTriggered = true
            }
        }

        // Frostbite Touch: freeze adjacent enemy pieces after capturing
        if (attacker.owner == Player.RED && mods.freezeOnCapture > 0) {
            val nearbyEnemies = nextBoard
                .filter { it.owner == Player.DARK && it.frozenTurns == 0 && abs(it.row - move.toRow) <= 2 && abs(it.col - move.toCol) <= 2 }
                .sortedBy { abs(it.row - move.toRow) + abs(it.col - move.toCol) }
                .take(mods.freezeOnCapture)
            for (foe in nearbyEnemies) {
                val fIdx = nextBoard.indexOfFirst { it.id == foe.id }
                if (fIdx != -1) {
                    nextBoard[fIdx] = foe.copy(frozenTurns = 1)
                    frozenCount++
                    effects?.add(BoardEffect(nextEffectId(), foe.row, foe.col, EffectType.SHIELD_BREAK, Color(0xFF7DD3FC), label = "FROZEN!"))
                }
            }
        }

        // Ember Capture (Splash Blast) for Kings, or all pieces when emberForAllPieces is active
        var emberKills = 0
        val enemyAllEmber = floorDiff?.enemyEmberAllPieces == true || bossMods.emberForAllPieces
        val canEmber = movedAttacker.hasEmberCapture &&
            (attacker.isKing || (attacker.owner == Player.RED && mods.emberForAllPieces) || (attacker.owner == Player.DARK && enemyAllEmber))
        if (canEmber) {
            val infernalActive = attacker.owner == Player.RED && SynergyResonance.INFERNAL_PYRE in activeSynergies
            val maxTargets = if (attacker.owner == Player.RED) {
                (mods.emberRange.coerceAtLeast(1) + if (infernalActive) 1 else 0)
            } else 1
            val shieldCrack = if (infernalActive) 2 else 1
            val blastRes = applyAdjacentEmberBlast(
                nextBoard,
                move.toRow,
                move.toCol,
                attacker.owner,
                maxTargets,
                effects,
                label = if (infernalActive) "INFERNO!" else "PYRE!",
                shieldDamage = shieldCrack,
            )
            emberKills = blastRes.first
            enemyCaptured += if (attacker.owner == Player.RED) blastRes.first else 0
            playerLost += if (attacker.owner == Player.DARK) blastRes.first else 0
            bonusScore += if (attacker.owner == Player.RED) blastRes.second else 0
        }

        // Martyr's Banner / Crimson Spite: when a RED piece is slain, detonate on an adjacent enemy
        if (target.owner == Player.RED && mods.martyrExplode) {
            val blastRes = applyAdjacentEmberBlast(nextBoard, target.row, target.col, Player.RED, 1, effects, label = "MARTYR!")
            enemyCaptured += blastRes.first
            bonusScore += blastRes.second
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
                    if (movedAttacker.owner == Player.DARK) {
                        enemyCaptured++
                    } else {
                        playerLost++
                        // Fix: Martyr's Banner / Crimson Spite also detonates when a RED attacker falls to enemy Thorn Mail!
                        if (mods.martyrExplode) {
                            val blastRes = applyAdjacentEmberBlast(nextBoard, move.toRow, move.toCol, Player.RED, 1, effects, label = "MARTYR!")
                            enemyCaptured += blastRes.first
                            bonusScore += blastRes.second
                        }
                    }
                }
                effects?.add(BoardEffect(nextEffectId(), move.toRow, move.toCol, EffectType.THORN_STRIKE, Color(0xFFD84359), label = "THORNS!"))
            }
            // Thornstorm Citadel Synergy: RED Thorn Mail retaliation also blasts 1 adjacent enemy!
            if (target.owner == Player.RED && SynergyResonance.THORNSTORM_CITADEL in activeSynergies) {
                val blastRes = applyAdjacentEmberBlast(nextBoard, move.toRow, move.toCol, Player.RED, 1, effects, label = "BRAMBLE!")
                enemyCaptured += blastRes.first
                bonusScore += blastRes.second
            }
        }

        // Soul Revive when RED piece(s) are destroyed and revivesRemaining > 0 (supports multi-loss clashes!)
        if (playerLost > 0 && revivesRemaining > 0 && emitEffects) {
            val toRevive = minOf(playerLost, revivesRemaining)
            val raised = summonFriendlyPawns(nextBoard, toRevive, mods, effects, label = "REVIVED!", boardSize = boardSize)
            revivedCount += raised
        }

        // Assassin contract fulfilled: once it captures a piece, it vanishes in a puff of smoke!
        // Does not count as a killed piece (no Martyr detonation, no Soul Revive consumed).
        if (attackerAlive && attacker.chessType == ChessPieceType.ASSASSIN) {
            val assnIdx = nextBoard.indexOfFirst { it.id == movedAttacker.id }
            if (assnIdx != -1) {
                nextBoard.removeAt(assnIdx)
                attackerAlive = false
                effects?.add(
                    BoardEffect(
                        id = nextEffectId(),
                        row = move.toRow,
                        col = move.toCol,
                        type = EffectType.SMOKE_VANISH,
                        color = Color(0xFFB79CFF),
                        label = "VANISH!",
                    ),
                )
            }
        }

        // In classic American checkers, promotion ends the turn immediately even if another capture exists.
        val multiJump = attackerAlive && !shouldCrown &&
            getLegalMoves(nextBoard, movedAttacker.owner, forcedPieceId = movedAttacker.id, boardSize = boardSize).isNotEmpty()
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
            frozenCount = frozenCount,
            summonedCount = summonedCount,
            kingCaptureReviveTriggered = kingCaptureReviveTriggered,
            smiteSteps = smiteSteps ?: emptyList(),
        )
    }

    private fun summonFriendlyPawns(
        board: MutableList<CheckerPiece>,
        count: Int,
        mods: AggregatedModifiers,
        effects: MutableList<BoardEffect>?,
        label: String = "RAISED!",
        boardSize: Int = BOARD_SIZE,
    ): Int {
        val legionActive = SynergyResonance.LEGION_RISING in ModifierSynergies.activeResonances(emptyMap(), mods)
        var raised = 0
        repeat(count) {
            val openSquare = findOpenBackRankSquare(board, Player.RED, boardSize) ?: return raised
            board += CheckerPiece(
                id = nextRevivedPieceId++,
                row = openSquare.row,
                col = openSquare.col,
                owner = Player.RED,
                shieldCharges = (if (mods.extraShields > 0) 1 else 0) + (if (legionActive) 1 else 0),
                hasBackstep = mods.grantBackstep,
                hasFlyingKing = mods.grantFlyingKing,
                hasEmberCapture = mods.grantEmberCapture || mods.emberForAllPieces,
                hasThornMail = legionActive,
                hasLeapFriendly = mods.grantLeapFriendly,
            )
            raised++
            effects?.add(
                BoardEffect(
                    nextEffectId(),
                    openSquare.row,
                    openSquare.col,
                    EffectType.REVIVE,
                    Color(0xFF2EA878),
                    label = if (legionActive) "LEGION!" else label,
                ),
            )
        }
        return raised
    }

    private fun applyAdjacentEmberBlast(
        board: MutableList<CheckerPiece>,
        centerRow: Int,
        centerCol: Int,
        attackerOwner: Player,
        maxTargets: Int,
        effects: MutableList<BoardEffect>?,
        label: String = "PYRE!",
        shieldDamage: Int = 1,
    ): Pair<Int, Int> {
        var kills = 0
        var score = 0
        val adjacentEnemies = board
            .filter { it.owner != attackerOwner && abs(it.row - centerRow) <= 1 && abs(it.col - centerCol) <= 1 }
            .sortedBy { abs(it.row - centerRow) + abs(it.col - centerCol) }
            .take(maxTargets)
        for (adjacentEnemy in adjacentEnemies) {
            val adjIdx = board.indexOfFirst { it.id == adjacentEnemy.id }
            if (adjIdx != -1) {
                if (adjacentEnemy.shieldCharges > 0) {
                    val left = (adjacentEnemy.shieldCharges - shieldDamage).coerceAtLeast(0)
                    board[adjIdx] = adjacentEnemy.copy(shieldCharges = left)
                    effects?.add(BoardEffect(nextEffectId(), adjacentEnemy.row, adjacentEnemy.col, EffectType.SHIELD_BREAK, Color(0xFF63A8E8), label = if (shieldDamage > 1) "CRACK -$shieldDamage!" else "CRACK!"))
                } else {
                    board.removeAt(adjIdx)
                    kills++
                    if (attackerOwner == Player.RED) score += 180
                }
                effects?.add(BoardEffect(nextEffectId(), adjacentEnemy.row, adjacentEnemy.col, EffectType.EMBER_BLAST, Color(0xFFE87A38), label = label))
            }
        }
        return kills to score
    }

    private fun applyCrownSmite(
        board: MutableList<CheckerPiece>,
        charges: Int,
        effects: MutableList<BoardEffect>?,
        smiteSteps: MutableList<SmiteStrikeStep>? = null,
        label: String = "SMITE!",
    ): Pair<Int, Int> {
        var kills = 0
        var score = 0
        val boltColor = when (label) {
            "ZAP!", "RIME!" -> Color(0xFF4CF0FF)
            "LANCE!", "DECREE!" -> Color(0xFFFFE066)
            else -> Color(0xFFFFA03A)
        }
        repeat(charges) {
            val victim = board.filter { it.owner == Player.DARK }
                .minByOrNull { if (it.isKing) 0 else 1 } ?: return kills to score
            val idx = board.indexOfFirst { it.id == victim.id }
            if (idx != -1) {
                val preStrikePiece = victim.copy()
                val shieldBroken = victim.shieldCharges > 0
                if (shieldBroken) {
                    board[idx] = victim.copy(shieldCharges = victim.shieldCharges - 1)
                    effects?.add(BoardEffect(nextEffectId(), victim.row, victim.col, EffectType.SHIELD_BREAK, Color(0xFF63A8E8)))
                    score += 60
                } else {
                    board.removeAt(idx)
                    kills++
                    score += 180
                }
                val smiteEffectId = nextEffectId()
                effects?.add(BoardEffect(smiteEffectId, victim.row, victim.col, EffectType.CROWN_SMITE, boltColor, label = label))
                smiteSteps?.add(
                    SmiteStrikeStep(
                        targetPiece = preStrikePiece,
                        shieldBroken = shieldBroken,
                        destroyed = !shieldBroken,
                        label = label,
                        effectId = smiteEffectId,
                        color = boltColor,
                    ),
                )
            }
        }
        return kills to score
    }

    private fun findOpenBackRankSquare(
        board: List<CheckerPiece>,
        owner: Player,
        boardSize: Int = BOARD_SIZE,
    ): SquarePos? {
        val occupied = board.map { SquarePos(it.row, it.col) }.toSet()
        val rows = if (owner == Player.RED) {
            listOf(boardSize - 1, boardSize - 2, boardSize - 3)
        } else {
            listOf(0, 1, 2)
        }
        for (row in rows) {
            for (col in 0 until boardSize) {
                if (isDarkSquare(row, col)) {
                    val pos = SquarePos(row, col)
                    if (pos !in occupied) return pos
                }
            }
        }
        return null
    }

    private fun applyWardToAllKings(
        board: MutableList<CheckerPiece>,
        owner: Player,
        effects: MutableList<BoardEffect>?,
    ) {
        for (i in board.indices) {
            val p = board[i]
            if (p.owner == owner && p.isKing) {
                board[i] = p.copy(shieldCharges = (p.shieldCharges + 1).coerceAtMost(4))
                effects?.add(BoardEffect(nextEffectId(), p.row, p.col, EffectType.SHIELD_GAIN, Color(0xFF63A8E8), label = "OATH!"))
            }
        }
    }

    private fun summonEnemyPawn(
        board: MutableList<CheckerPiece>,
        floorDiff: FloorDifficulty,
        bossMods: AggregatedModifiers,
        effects: MutableList<BoardEffect>?,
        boardSize: Int,
    ) {
        val openSquare = findOpenBackRankSquare(board, Player.DARK, boardSize) ?: return
        board += CheckerPiece(
            id = nextRevivedPieceId++,
            row = openSquare.row,
            col = openSquare.col,
            owner = Player.DARK,
            shieldCharges = if (floorDiff.isAscended) 1 else 0,
            hasBackstep = floorDiff.enemyBackstep || bossMods.grantBackstep,
            hasFlyingKing = floorDiff.enemyFlyingKing || bossMods.grantFlyingKing,
            hasEmberCapture = floorDiff.enemyEmber || bossMods.grantEmberCapture || bossMods.emberForAllPieces,
            hasLeapFriendly = floorDiff.enemyLeapFriendly || bossMods.grantLeapFriendly,
        )
        effects?.add(BoardEffect(nextEffectId(), openSquare.row, openSquare.col, EffectType.REVIVE, Color(0xFFA97AE8), label = "REINFORCE!"))
    }

    private fun isCrownRow(
        owner: Player,
        row: Int,
        playerCrownRow: Int = 0,
        boardSize: Int = BOARD_SIZE,
        enemyCrownRowShift: Int = 0,
    ): Boolean =
        (owner == Player.RED && row <= playerCrownRow) ||
            (owner == Player.DARK && row >= (boardSize - 1 - enemyCrownRowShift.coerceIn(0, 1)))

    fun evaluateWinner(
        board: List<CheckerPiece>,
        nextTurn: Player,
        noProgressPlies: Int,
        boardSize: Int = BOARD_SIZE,
    ): Pair<Boolean, Player?> {
        val redCount = board.count { it.owner == Player.RED }
        val darkCount = board.count { it.owner == Player.DARK }
        if (redCount == 0 && darkCount == 0) return true to null
        if (redCount == 0) return true to Player.DARK
        if (darkCount == 0) return true to Player.RED
        val legal = getLegalMoves(board, nextTurn, boardSize = boardSize)
        if (legal.isEmpty()) {
            // If player still has frozen pieces, turn will thaw & skip rather than ending the match
            val hasFrozen = board.any { it.owner == nextTurn && it.frozenTurns > 0 }
            if (!hasFrozen) {
                return true to nextTurn.opponent()
            }
        }
        if (noProgressPlies >= MAX_NO_PROGRESS_PLIES) {
            return true to null
        }
        return false to null
    }
}
