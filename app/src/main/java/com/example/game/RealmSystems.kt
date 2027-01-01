package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.random.Random

/**
 * Interactive special board tiles appearing on playable dark squares in Roguelike mode:
 * - LAVA: Hell signature hazard (cracks 1 Ward or scorches an unshielded piece)
 * - RUNE_AEGIS / RUNE_CROWN / RUNE_SOVEREIGN: Valhalla signature rewards (ward, crown/momentum, smite)
 * - PORTAL: Linked A <-> B squares that warp pieces across the arena
 */
enum class SpecialTileType(
    val displayName: String,
    val shortBadge: String,
    val ruleSummary: String,
) {
    LAVA(
        displayName = "Magma Fissure",
        shortBadge = "LAVA",
        ruleSummary = "Landing here cracks 1 Ward or scorches an unshielded piece. Capturing across it grants a fiery bonus spark!",
    ),
    RUNE_AEGIS(
        displayName = "Aegis Rune",
        shortBadge = "WARD",
        ruleSummary = "One-use rune: landing here grants +1 Ward charge to your piece.",
    ),
    RUNE_CROWN(
        displayName = "Crown Rune",
        shortBadge = "CROWN",
        ruleSummary = "One-use rune: promotes a pawn instantly into a King, or grants +1 Ward to an existing King.",
    ),
    RUNE_SOVEREIGN(
        displayName = "Sovereign Rune",
        shortBadge = "SMITE",
        ruleSummary = "One-use rune: fires a lightning bolt at an enemy piece on the board.",
    ),
    PORTAL(
        displayName = "Rune Portal",
        shortBadge = "GATE",
        ruleSummary = "Linked pair: landing here warps your piece to the matching portal if the exit square is open.",
    ),
}

data class SpecialTile(
    val id: String,
    val row: Int,
    val col: Int,
    val type: SpecialTileType,
    val pairId: Int? = null,
    val warningTurns: Int = 0, // > 0 means telegraphed hazard not yet active
    val consumed: Boolean = false,
)

data class TileResolutionOutcome(
    val board: List<CheckerPiece>,
    val tiles: List<SpecialTile>,
    val effects: List<BoardEffect>,
    val movedPieceId: Int,
    val movedToRow: Int,
    val movedToCol: Int,
    val burnedPieceOwner: Player? = null,
    val burnedPieceDestroyed: Boolean = false,
    val portalWarped: Boolean = false,
    val runeClaimed: SpecialTileType? = null,
    val bonusScore: Int = 0,
    val banner: String? = null,
    val extraEnemySmiteKills: Int = 0,
)

/**
 * Distinct Realm Boss Gimmicks:
 * - Hell (100–299): MAGMA_ERUPTION, SOUL_TITHE, INFERNAL_CHAIN
 * - Valhalla (300+): VALKYRIE_JUDGMENT, BIFROST_SHIFT, HONOR_DUEL
 */
enum class BossGimmickType(
    val displayName: String,
    val realm: RogueRealm,
    val description: String,
) {
    NONE("", RogueRealm.TOWER, ""),
    MAGMA_ERUPTION(
        displayName = "Magma Eruption",
        realm = RogueRealm.HELL,
        description = "Every 2 enemy turns, open squares telegraph for 1 turn before erupting into Magma Fissures.",
    ),
    SOUL_TITHE(
        displayName = "Soul Tithe",
        realm = RogueRealm.HELL,
        description = "Whenever a piece burns on Lava, the boss restores +1 Ward to one of its pieces.",
    ),
    INFERNAL_CHAIN(
        displayName = "Infernal Chain",
        realm = RogueRealm.HELL,
        description = "Two enemy elites are bound by magma chains—slaying one cracks a Ward on the other.",
    ),
    VALKYRIE_JUDGMENT(
        displayName = "Valkyrie Judgment",
        realm = RogueRealm.VALHALLA,
        description = "Every 3 rounds, a lane telegraphs for 1 turn before a golden sky-lance strikes.",
    ),
    BIFROST_SHIFT(
        displayName = "Bifrost Shift",
        realm = RogueRealm.VALHALLA,
        description = "Every 2 rounds, linked Rune Portals shift across the arena to open new flanks.",
    ),
    HONOR_DUEL(
        displayName = "Honor Duel",
        realm = RogueRealm.VALHALLA,
        description = "A marked vanguard King grants +250 bonus score and strips 1 enemy Ward when slain first.",
    ),
}

data class BossGimmickState(
    val activeGimmick: BossGimmickType = BossGimmickType.NONE,
    val turnsUntilTrigger: Int = 2,
    val linkedPieceIds: List<Int> = emptyList(),
    val honorDuelTargetId: Int? = null,
    val honorDuelCompleted: Boolean = false,
    val pendingJudgmentCoords: List<SquarePos> = emptyList(),
)

/**
 * Between-floor Roguelike encounter types.
 */
enum class EncounterType(
    val displayName: String,
    val shortBadge: String,
) {
    ROUTE_FORK("Choose Your Path", "FORK"),
    MERCHANT("Merchant", "SHOP"),
    SHRINE("Shrine", "PACT"),
    FORGE("Soul Forge", "FORGE"),
}

enum class MerchantOfferKind {
    BUY_MODIFIER,
    REMOVE_CURSE,
    ARMY_WARD,
    REROLL_TOKEN,
}

data class MerchantOffer(
    val id: String,
    val title: String,
    val description: String,
    val costCoins: Int,
    val kind: MerchantOfferKind,
    val modifierId: String? = null,
    val purchased: Boolean = false,
)

data class ShrinePactOption(
    val id: String,
    val title: String,
    val upside: String,
    val riskText: String,
    val rewardCoins: Int = 0,
    val bonusModifierId: String? = null,
    val tempPact: TemporaryPact? = null,
    val removeCurse: Boolean = false,
    val grantArmyWard: Boolean = false,
)

enum class ForgeActionKind {
    UPGRADE_MODIFIER,
    TEMPER_WARD,
    TEMPER_THORNS,
    REFORGE_TWO_TO_HIGHER,
}

data class ForgeActionOption(
    val id: String,
    val title: String,
    val description: String,
    val kind: ForgeActionKind,
    val targetModifierId: String? = null,
    val secondaryModifierId: String? = null,
    val resultModifierId: String? = null,
)

data class TemporaryPact(
    val id: String,
    val title: String,
    val description: String,
    val floorsRemaining: Int,
    val rewardBonusPct: Int = 0,
    val enemyExtraShield: Int = 0,
    val bonusStartingLava: Int = 0,
)

data class RouteForkOption(
    val encounterType: EncounterType?, // null means standard Altar Relic Draft
    val title: String,
    val subtitle: String,
    val riskBadge: String,
)

data class ActiveEncounter(
    val type: EncounterType,
    val realm: RogueRealm,
    val floorCleared: Int,
    val title: String,
    val subtitle: String,
    val resolved: Boolean = false,
    val merchantOffers: List<MerchantOffer> = emptyList(),
    val shrineOptions: List<ShrinePactOption> = emptyList(),
    val forgeOptions: List<ForgeActionOption> = emptyList(),
    val forkOptions: List<RouteForkOption> = emptyList(),
    val summaryNote: String? = null,
)

object SpecialTileSystem {

    private var tileEffectIdSeq = 700_000_000L
    private fun nextTileEffectId(): Long = ++tileEffectIdSeq

    /**
     * Generates fair, readable special board tiles tailored to the current realm.
     * Tiles always sit on unoccupied playable dark squares in the middle lanes so
     * Turn 1 never unfairly traps or immediately kills a piece.
     */
    fun generateTilesForFloor(
        floor: Int,
        board: List<CheckerPiece>,
        boardSize: Int,
        extraLavaCount: Int = 0,
        random: Random = Random(floor * 7919L + boardSize * 97L),
    ): List<SpecialTile> {
        val realm = RoguelikeScaling.realmForFloor(floor)
        val occupied = board.map { SquarePos(it.row, it.col) }.toSet()
        val midRowMin = (boardSize / 2 - 2).coerceAtLeast(1)
        val midRowMax = (boardSize / 2 + 1).coerceAtMost(boardSize - 2)
        val openMidSquares = mutableListOf<SquarePos>()
        for (r in midRowMin..midRowMax) {
            for (c in 0 until boardSize) {
                if ((r + c) % 2 == 1 && SquarePos(r, c) !in occupied) {
                    openMidSquares += SquarePos(r, c)
                }
            }
        }
        if (openMidSquares.isEmpty()) return emptyList()
        openMidSquares.shuffle(random)

        val tiles = mutableListOf<SpecialTile>()
        fun takeSquare(): SquarePos? = if (openMidSquares.isNotEmpty()) openMidSquares.removeAt(0) else null

        when (realm) {
            RogueRealm.TOWER -> {
                // Early Tower stays clean; mid/late Tower sprinkles exciting Runes & occasional Portal pair
                if (floor >= 4) {
                    takeSquare()?.let { pos ->
                        val runeType = when (floor % 3) {
                            0 -> SpecialTileType.RUNE_CROWN
                            1 -> SpecialTileType.RUNE_AEGIS
                            else -> SpecialTileType.RUNE_SOVEREIGN
                        }
                        tiles += SpecialTile(
                            id = "rune_${floor}_0",
                            row = pos.row,
                            col = pos.col,
                            type = runeType,
                        )
                    }
                }
                if (floor >= 8 && floor % 2 == 0) {
                    val pA = takeSquare()
                    val pB = takeSquare()
                    if (pA != null && pB != null) {
                        tiles += SpecialTile("portal_${floor}_a", pA.row, pA.col, SpecialTileType.PORTAL, pairId = 1)
                        tiles += SpecialTile("portal_${floor}_b", pB.row, pB.col, SpecialTileType.PORTAL, pairId = 1)
                    }
                }
                if (floor >= 20 && extraLavaCount == 0 && floor % 4 == 0) {
                    takeSquare()?.let { pos ->
                        tiles += SpecialTile("lava_${floor}_0", pos.row, pos.col, SpecialTileType.LAVA)
                    }
                }
            }
            RogueRealm.HELL -> {
                // Hell signature: Magma Fissures dominate the center + occasional Blood Portal pair
                val lavaTarget = (2 + (if (CheckersEngine.isBossFloor(floor)) 1 else 0) + extraLavaCount).coerceAtMost(5)
                repeat(lavaTarget) { idx ->
                    takeSquare()?.let { pos ->
                        tiles += SpecialTile("hell_lava_${floor}_$idx", pos.row, pos.col, SpecialTileType.LAVA)
                    }
                }
                if (floor % 2 == 0 || CheckersEngine.isBossFloor(floor)) {
                    val pA = takeSquare()
                    val pB = takeSquare()
                    if (pA != null && pB != null) {
                        tiles += SpecialTile("hell_portal_${floor}_a", pA.row, pA.col, SpecialTileType.PORTAL, pairId = 2)
                        tiles += SpecialTile("hell_portal_${floor}_b", pB.row, pB.col, SpecialTileType.PORTAL, pairId = 2)
                    }
                }
            }
            RogueRealm.VALHALLA -> {
                // Valhalla signature: Twin Runic Portals + rich Aegis/Crown/Sovereign Runes!
                val pA = takeSquare()
                val pB = takeSquare()
                if (pA != null && pB != null) {
                    tiles += SpecialTile("val_portal_${floor}_a", pA.row, pA.col, SpecialTileType.PORTAL, pairId = 3)
                    tiles += SpecialTile("val_portal_${floor}_b", pB.row, pB.col, SpecialTileType.PORTAL, pairId = 3)
                }
                val runeOrder = listOf(
                    SpecialTileType.RUNE_AEGIS,
                    SpecialTileType.RUNE_SOVEREIGN,
                    SpecialTileType.RUNE_CROWN,
                )
                repeat(2) { idx ->
                    takeSquare()?.let { pos ->
                        tiles += SpecialTile(
                            id = "val_rune_${floor}_$idx",
                            row = pos.row,
                            col = pos.col,
                            type = runeOrder[(floor + idx) % runeOrder.size],
                        )
                    }
                }
            }
        }

        // Shrine pact extra lava hazards apply in any realm
        if (realm != RogueRealm.HELL && extraLavaCount > 0) {
            repeat(extraLavaCount.coerceAtMost(3)) { idx ->
                takeSquare()?.let { pos ->
                    tiles += SpecialTile("pact_lava_${floor}_$idx", pos.row, pos.col, SpecialTileType.LAVA)
                }
            }
        }

        return tiles
    }

    /**
     * Resolves any special tile under the moving piece right after its move/capture completes.
     * Warning tiles (warningTurns > 0) do not trigger yet.
     */
    fun resolveLanding(
        board: List<CheckerPiece>,
        tiles: List<SpecialTile>,
        movedPieceId: Int,
        boardSize: Int,
        wasCapture: Boolean,
        emitEffects: Boolean = true,
    ): TileResolutionOutcome {
        val pieceIndex = board.indexOfFirst { it.id == movedPieceId }
        if (pieceIndex == -1 || tiles.isEmpty()) {
            return TileResolutionOutcome(board, tiles, emptyList(), movedPieceId, -1, -1)
        }
        val piece = board[pieceIndex]
        val tileIndex = tiles.indexOfFirst {
            !it.consumed && it.warningTurns <= 0 && it.row == piece.row && it.col == piece.col
        }
        if (tileIndex == -1) {
            return TileResolutionOutcome(board, tiles, emptyList(), movedPieceId, piece.row, piece.col)
        }

        val tile = tiles[tileIndex]
        val nextBoard = board.toMutableList()
        val nextTiles = tiles.toMutableList()
        val effects = mutableListOf<BoardEffect>()

        return when (tile.type) {
            SpecialTileType.PORTAL -> {
                val exit = nextTiles.firstOrNull {
                    it.id != tile.id && it.type == SpecialTileType.PORTAL && it.pairId == tile.pairId && !it.consumed
                }
                val exitOccupied = exit != null && nextBoard.any { it.row == exit.row && it.col == exit.col }
                if (exit != null && !exitOccupied) {
                    nextBoard[pieceIndex] = piece.copy(row = exit.row, col = exit.col)
                    if (emitEffects) {
                        effects += BoardEffect(
                            id = nextTileEffectId(),
                            row = piece.row,
                            col = piece.col,
                            type = EffectType.TILE_PORTAL,
                            color = Color(0xFF67E8F9),
                            label = "WARP!",
                        )
                        effects += BoardEffect(
                            id = nextTileEffectId(),
                            row = exit.row,
                            col = exit.col,
                            type = EffectType.TILE_PORTAL,
                            color = Color(0xFFE879F9),
                            label = "EXIT!",
                            delayMs = 120L,
                        )
                    }
                    TileResolutionOutcome(
                        board = nextBoard,
                        tiles = nextTiles,
                        effects = effects,
                        movedPieceId = movedPieceId,
                        movedToRow = exit.row,
                        movedToCol = exit.col,
                        portalWarped = true,
                        bonusScore = if (piece.owner == Player.RED) 40 else 0,
                        banner = "Portal warp!",
                    )
                } else {
                    if (emitEffects) {
                        effects += BoardEffect(
                            id = nextTileEffectId(),
                            row = piece.row,
                            col = piece.col,
                            type = EffectType.TILE_PORTAL,
                            color = Color(0xFF94A3B8),
                            label = "BLOCKED",
                        )
                    }
                    TileResolutionOutcome(
                        board = nextBoard,
                        tiles = nextTiles,
                        effects = effects,
                        movedPieceId = movedPieceId,
                        movedToRow = piece.row,
                        movedToCol = piece.col,
                    )
                }
            }

            SpecialTileType.LAVA -> {
                if (piece.shieldCharges > 0) {
                    nextBoard[pieceIndex] = piece.copy(shieldCharges = piece.shieldCharges - 1)
                    if (emitEffects) {
                        effects += BoardEffect(
                            id = nextTileEffectId(),
                            row = piece.row,
                            col = piece.col,
                            type = EffectType.TILE_LAVA,
                            color = Color(0xFFFF6B35),
                            label = "SCORCH -1",
                        )
                    }
                    TileResolutionOutcome(
                        board = nextBoard,
                        tiles = nextTiles,
                        effects = effects,
                        movedPieceId = movedPieceId,
                        movedToRow = piece.row,
                        movedToCol = piece.col,
                        burnedPieceOwner = piece.owner,
                        burnedPieceDestroyed = false,
                        bonusScore = if (wasCapture && piece.owner == Player.RED) 35 else 0,
                        banner = "Magma cracked a Ward!",
                    )
                } else {
                    nextBoard.removeAt(pieceIndex)
                    if (emitEffects) {
                        effects += BoardEffect(
                            id = nextTileEffectId(),
                            row = piece.row,
                            col = piece.col,
                            type = EffectType.TILE_LAVA,
                            color = Color(0xFFFF4500),
                            label = "BURNED!",
                        )
                    }
                    TileResolutionOutcome(
                        board = nextBoard,
                        tiles = nextTiles,
                        effects = effects,
                        movedPieceId = movedPieceId,
                        movedToRow = piece.row,
                        movedToCol = piece.col,
                        burnedPieceOwner = piece.owner,
                        burnedPieceDestroyed = true,
                        bonusScore = if (piece.owner == Player.DARK) 90 else 0,
                        banner = if (piece.owner == Player.DARK) "Enemy burned in magma!" else "Piece burned on Magma Fissure!",
                    )
                }
            }

            SpecialTileType.RUNE_AEGIS -> {
                nextTiles[tileIndex] = tile.copy(consumed = true)
                nextBoard[pieceIndex] = piece.copy(shieldCharges = piece.shieldCharges + 1)
                if (emitEffects) {
                    effects += BoardEffect(
                        id = nextTileEffectId(),
                        row = piece.row,
                        col = piece.col,
                        type = EffectType.TILE_RUNE,
                        color = Color(0xFF60A5FA),
                        label = "+WARD!",
                    )
                }
                TileResolutionOutcome(
                    board = nextBoard,
                    tiles = nextTiles,
                    effects = effects,
                    movedPieceId = movedPieceId,
                    movedToRow = piece.row,
                    movedToCol = piece.col,
                    runeClaimed = SpecialTileType.RUNE_AEGIS,
                    bonusScore = if (piece.owner == Player.RED) 60 else 0,
                    banner = "Aegis Rune granted +1 Ward!",
                )
            }

            SpecialTileType.RUNE_CROWN -> {
                nextTiles[tileIndex] = tile.copy(consumed = true)
                val promoted = !piece.isKing && piece.chessType == ChessPieceType.NONE
                nextBoard[pieceIndex] = if (promoted) {
                    piece.copy(isKing = true)
                } else {
                    piece.copy(shieldCharges = piece.shieldCharges + 1)
                }
                if (emitEffects) {
                    effects += BoardEffect(
                        id = nextTileEffectId(),
                        row = piece.row,
                        col = piece.col,
                        type = EffectType.TILE_RUNE,
                        color = Color(0xFFFFD86B),
                        label = if (promoted) "ASCEND!" else "+WARD!",
                    )
                }
                TileResolutionOutcome(
                    board = nextBoard,
                    tiles = nextTiles,
                    effects = effects,
                    movedPieceId = movedPieceId,
                    movedToRow = piece.row,
                    movedToCol = piece.col,
                    runeClaimed = SpecialTileType.RUNE_CROWN,
                    bonusScore = if (piece.owner == Player.RED) 110 else 0,
                    banner = if (promoted) "Crown Rune promoted a King!" else "Crown Rune fortified a champion!",
                )
            }

            SpecialTileType.RUNE_SOVEREIGN -> {
                nextTiles[tileIndex] = tile.copy(consumed = true)
                var smiteKills = 0
                var bonus = if (piece.owner == Player.RED) 80 else 0
                if (emitEffects) {
                    effects += BoardEffect(
                        id = nextTileEffectId(),
                        row = piece.row,
                        col = piece.col,
                        type = EffectType.TILE_RUNE,
                        color = Color(0xFF4CF0FF),
                        label = "RUNE!",
                    )
                }
                val victim = nextBoard.firstOrNull { it.owner == piece.owner.opponent() }
                if (victim != null) {
                    val vIdx = nextBoard.indexOfFirst { it.id == victim.id }
                    if (vIdx != -1) {
                        if (victim.shieldCharges > 0) {
                            nextBoard[vIdx] = victim.copy(shieldCharges = victim.shieldCharges - 1)
                        } else {
                            nextBoard.removeAt(vIdx)
                            if (piece.owner == Player.RED) {
                                smiteKills = 1
                                bonus += 100
                            }
                        }
                        if (emitEffects) {
                            effects += BoardEffect(
                                id = nextTileEffectId(),
                                row = victim.row,
                                col = victim.col,
                                type = EffectType.CROWN_SMITE,
                                color = Color(0xFF4CF0FF),
                                label = "RUNE BOLT!",
                                delayMs = 150L,
                            )
                        }
                    }
                }
                TileResolutionOutcome(
                    board = nextBoard,
                    tiles = nextTiles,
                    effects = effects,
                    movedPieceId = movedPieceId,
                    movedToRow = piece.row,
                    movedToCol = piece.col,
                    runeClaimed = SpecialTileType.RUNE_SOVEREIGN,
                    bonusScore = bonus,
                    banner = if (smiteKills > 0) "Sovereign Rune smote a foe!" else "Sovereign Rune struck an enemy Ward!",
                    extraEnemySmiteKills = smiteKills,
                )
            }
        }
    }

    /**
     * Quick heuristic delta for AI move evaluation so AI respects special board tiles.
     */
    fun aiLandingHeuristic(
        tiles: List<SpecialTile>,
        row: Int,
        col: Int,
        piece: CheckerPiece?,
    ): Int {
        if (tiles.isEmpty()) return 0
        val tile = tiles.firstOrNull { !it.consumed && it.row == row && it.col == col } ?: return 0
        return when {
            tile.warningTurns > 0 -> -90
            tile.type == SpecialTileType.LAVA -> if ((piece?.shieldCharges ?: 0) > 0) -140 else -420
            tile.type == SpecialTileType.RUNE_SOVEREIGN -> 180
            tile.type == SpecialTileType.RUNE_CROWN -> 160
            tile.type == SpecialTileType.RUNE_AEGIS -> 130
            tile.type == SpecialTileType.PORTAL -> 45
            else -> 0
        }
    }
}

data class BossGimmickTickResult(
    val board: List<CheckerPiece>,
    val tiles: List<SpecialTile>,
    val state: BossGimmickState,
    val effects: List<BoardEffect> = emptyList(),
    val banner: String? = null,
    val bonusScore: Int = 0,
)

object RealmBossGimmickEngine {

    private var gimmickEffectIdSeq = 750_000_000L
    private fun nextFxId(): Long = ++gimmickEffectIdSeq

    fun initForFloor(floor: Int, board: List<CheckerPiece>): BossGimmickState {
        if (!CheckersEngine.isBossFloor(floor)) return BossGimmickState()
        val realm = RoguelikeScaling.realmForFloor(floor)
        val enemies = board.filter { it.owner == Player.DARK }
        return when (realm) {
            RogueRealm.TOWER -> BossGimmickState()
            RogueRealm.HELL -> {
                val pick = when ((floor / 5) % 3) {
                    0 -> BossGimmickType.MAGMA_ERUPTION
                    1 -> BossGimmickType.SOUL_TITHE
                    else -> BossGimmickType.INFERNAL_CHAIN
                }
                val linked = if (pick == BossGimmickType.INFERNAL_CHAIN) {
                    enemies.sortedByDescending { (if (it.isKing) 10 else 0) + it.shieldCharges }
                        .take(2)
                        .map { it.id }
                } else emptyList()
                BossGimmickState(
                    activeGimmick = pick,
                    turnsUntilTrigger = 2,
                    linkedPieceIds = linked,
                )
            }
            RogueRealm.VALHALLA -> {
                val pick = when ((floor / 5) % 3) {
                    0 -> BossGimmickType.VALKYRIE_JUDGMENT
                    1 -> BossGimmickType.BIFROST_SHIFT
                    else -> BossGimmickType.HONOR_DUEL
                }
                val duelTarget = if (pick == BossGimmickType.HONOR_DUEL) {
                    enemies.firstOrNull { it.isKing }?.id ?: enemies.firstOrNull()?.id
                } else null
                BossGimmickState(
                    activeGimmick = pick,
                    turnsUntilTrigger = if (pick == BossGimmickType.VALKYRIE_JUDGMENT) 3 else 2,
                    honorDuelTargetId = duelTarget,
                )
            }
        }
    }

    /**
     * Trigger reactive gimmicks immediately after a capture or Lava burn.
     */
    fun onCombatEvent(
        board: List<CheckerPiece>,
        state: BossGimmickState,
        slainPieceId: Int?,
        burnedOwner: Player?,
        emitEffects: Boolean = true,
    ): BossGimmickTickResult {
        if (state.activeGimmick == BossGimmickType.NONE) {
            return BossGimmickTickResult(board, emptyList(), state)
        }
        val nextBoard = board.toMutableList()
        val effects = mutableListOf<BoardEffect>()
        var nextState = state
        var banner: String? = null
        var bonusScore = 0

        // Hell: Soul Tithe restores +1 Ward to an enemy when a piece burns on Lava
        if (state.activeGimmick == BossGimmickType.SOUL_TITHE && burnedOwner != null) {
            val targetIdx = nextBoard.indexOfFirst { it.owner == Player.DARK }
            if (targetIdx != -1) {
                val foe = nextBoard[targetIdx]
                nextBoard[targetIdx] = foe.copy(shieldCharges = (foe.shieldCharges + 1).coerceAtMost(3))
                if (emitEffects) {
                    effects += BoardEffect(nextFxId(), foe.row, foe.col, EffectType.SHIELD_GAIN, Color(0xFFFF6B35), label = "TITHE!")
                }
                banner = "Soul Tithe restored an enemy Ward!"
            }
        }

        // Hell: Infernal Chain cracks a Ward on the surviving linked piece when its twin dies
        if (state.activeGimmick == BossGimmickType.INFERNAL_CHAIN && slainPieceId != null && slainPieceId in state.linkedPieceIds) {
            val otherId = state.linkedPieceIds.firstOrNull { it != slainPieceId }
            val otherIdx = if (otherId != null) nextBoard.indexOfFirst { it.id == otherId } else -1
            if (otherIdx != -1) {
                val twin = nextBoard[otherIdx]
                if (twin.shieldCharges > 0) {
                    nextBoard[otherIdx] = twin.copy(shieldCharges = twin.shieldCharges - 1)
                } else {
                    nextBoard.removeAt(otherIdx)
                }
                if (emitEffects) {
                    effects += BoardEffect(nextFxId(), twin.row, twin.col, EffectType.TILE_LAVA, Color(0xFFFF4500), label = "CHAIN!")
                }
                banner = "Infernal Chain seared its linked twin!"
                bonusScore += 120
            }
            nextState = nextState.copy(linkedPieceIds = emptyList())
        }

        // Valhalla: Honor Duel rewards +250 score and strips 1 Ward from an enemy on slaying the target
        if (state.activeGimmick == BossGimmickType.HONOR_DUEL && !state.honorDuelCompleted && slainPieceId == state.honorDuelTargetId) {
            bonusScore += 250
            val wardedIdx = nextBoard.indexOfFirst { it.owner == Player.DARK && it.shieldCharges > 0 }
            if (wardedIdx != -1) {
                val foe = nextBoard[wardedIdx]
                nextBoard[wardedIdx] = foe.copy(shieldCharges = foe.shieldCharges - 1)
                if (emitEffects) {
                    effects += BoardEffect(nextFxId(), foe.row, foe.col, EffectType.SHIELD_BREAK, Color(0xFF7BE8FF), label = "DUEL!")
                }
            }
            nextState = nextState.copy(honorDuelCompleted = true)
            banner = "Honor Duel won! +250 bonus score!"
        }

        return BossGimmickTickResult(nextBoard, emptyList(), nextState, effects, banner, bonusScore)
    }

    /**
     * Ticks periodic boss gimmick timers at the start of the player's turn (1 turn per round).
     * Always telegraphs hazards for 1 full turn before activating so players can counterplay!
     */
    fun onRoundStart(
        board: List<CheckerPiece>,
        tiles: List<SpecialTile>,
        state: BossGimmickState,
        boardSize: Int,
        emitEffects: Boolean = true,
    ): BossGimmickTickResult {
        if (state.activeGimmick == BossGimmickType.NONE) {
            return BossGimmickTickResult(board, tiles, state)
        }
        val nextBoard = board.toMutableList()
        val nextTiles = tiles.map { t ->
            if (t.warningTurns > 0) t.copy(warningTurns = (t.warningTurns - 1).coerceAtLeast(0)) else t
        }.toMutableList()
        val effects = mutableListOf<BoardEffect>()
        var banner: String? = null
        var nextState = state

        // Resolve any telegraphed Valkyrie Judgment sky-lances queued last round
        if (state.pendingJudgmentCoords.isNotEmpty()) {
            state.pendingJudgmentCoords.forEach { pos ->
                val idx = nextBoard.indexOfFirst { it.row == pos.row && it.col == pos.col }
                if (idx != -1) {
                    val victim = nextBoard[idx]
                    if (victim.shieldCharges > 0) {
                        nextBoard[idx] = victim.copy(shieldCharges = victim.shieldCharges - 1)
                    } else if (nextBoard.count { it.owner == victim.owner } > 1) {
                        // Never wipe the final piece unfairly via periodic hazard
                        nextBoard.removeAt(idx)
                    }
                    if (emitEffects) {
                        effects += BoardEffect(nextFxId(), pos.row, pos.col, EffectType.CROWN_SMITE, Color(0xFFFFD86B), label = "JUDGMENT!")
                    }
                }
            }
            banner = "Valkyrie Judgment struck the lane!"
            nextState = nextState.copy(pendingJudgmentCoords = emptyList())
        }

        val nextCounter = nextState.turnsUntilTrigger - 1
        if (nextCounter > 0) {
            return BossGimmickTickResult(nextBoard, nextTiles, nextState.copy(turnsUntilTrigger = nextCounter), effects, banner)
        }

        val occupied = nextBoard.map { SquarePos(it.row, it.col) }.toSet()
        val existingTileCoords = nextTiles.filter { !it.consumed }.map { SquarePos(it.row, it.col) }.toSet()

        when (state.activeGimmick) {
            BossGimmickType.MAGMA_ERUPTION -> {
                val candidate = (1 until boardSize - 1).flatMap { r ->
                    (0 until boardSize).map { c -> SquarePos(r, c) }
                }.filter { (it.row + it.col) % 2 == 1 && it !in occupied && it !in existingTileCoords }
                    .shuffled()
                    .firstOrNull()
                if (candidate != null && nextTiles.count { it.type == SpecialTileType.LAVA && !it.consumed } < 6) {
                    nextTiles += SpecialTile(
                        id = "erupt_${System.nanoTime()}",
                        row = candidate.row,
                        col = candidate.col,
                        type = SpecialTileType.LAVA,
                        warningTurns = 1,
                    )
                    if (emitEffects) {
                        effects += BoardEffect(nextFxId(), candidate.row, candidate.col, EffectType.TILE_WARNING, Color(0xFFFF6B35), label = "ERUPT!")
                    }
                    banner = "Magma Fissure erupting next turn!"
                }
                nextState = nextState.copy(turnsUntilTrigger = 2)
            }
            BossGimmickType.BIFROST_SHIFT -> {
                val openTargets = (1 until boardSize - 1).flatMap { r ->
                    (0 until boardSize).map { c -> SquarePos(r, c) }
                }.filter { (it.row + it.col) % 2 == 1 && it !in occupied }
                    .shuffled()
                val portalIndices = nextTiles.mapIndexedNotNull { idx, t -> if (t.type == SpecialTileType.PORTAL) idx else null }
                if (portalIndices.size >= 2 && openTargets.size >= 2) {
                    nextTiles[portalIndices[0]] = nextTiles[portalIndices[0]].copy(row = openTargets[0].row, col = openTargets[0].col)
                    nextTiles[portalIndices[1]] = nextTiles[portalIndices[1]].copy(row = openTargets[1].row, col = openTargets[1].col)
                    if (emitEffects) {
                        effects += BoardEffect(nextFxId(), openTargets[0].row, openTargets[0].col, EffectType.TILE_PORTAL, Color(0xFF7BE8FF), label = "SHIFT!")
                        effects += BoardEffect(nextFxId(), openTargets[1].row, openTargets[1].col, EffectType.TILE_PORTAL, Color(0xFFFFD86B), label = "SHIFT!")
                    }
                    banner = "Bifrost shifted the Rune Portals!"
                }
                nextState = nextState.copy(turnsUntilTrigger = 2)
            }
            BossGimmickType.VALKYRIE_JUDGMENT -> {
                val targetRow = (2 until boardSize - 2).randomOrNull() ?: (boardSize / 2)
                val targetCol = (0 until boardSize).firstOrNull { (targetRow + it) % 2 == 1 && abs(it - boardSize / 2) <= 2 }
                    ?: (if (targetRow % 2 == 0) 1 else 0)
                val pos = SquarePos(targetRow, targetCol)
                if (emitEffects) {
                    effects += BoardEffect(nextFxId(), pos.row, pos.col, EffectType.TILE_WARNING, Color(0xFFFFD86B), label = "AIM!")
                }
                banner = "Valkyrie Judgment telegraphed!"
                nextState = nextState.copy(turnsUntilTrigger = 3, pendingJudgmentCoords = listOf(pos))
            }
            else -> nextState = nextState.copy(turnsUntilTrigger = 2)
        }

        return BossGimmickTickResult(nextBoard, nextTiles, nextState, effects, banner)
    }
}

object RealmEncounterCatalog {

    /**
     * Offers a between-floor Route Fork on every 3rd floor cleared and right before
     * major milestone/realm transition floors (4, 9, 99, 299) so runs have thrilling pacing.
     */
    fun shouldOfferEncounterFork(floorCleared: Int): Boolean {
        if (floorCleared <= 0) return false
        return floorCleared % 3 == 0 || floorCleared == 4 || floorCleared == 9 ||
            floorCleared == 99 || floorCleared == 299
    }

    fun pickEncounterForFloor(floorCleared: Int): EncounterType = when {
        floorCleared == 4 || floorCleared == 9 || floorCleared == 99 || floorCleared == 299 -> EncounterType.FORGE
        floorCleared % 9 == 0 -> EncounterType.MERCHANT
        floorCleared % 6 == 0 -> EncounterType.SHRINE
        else -> EncounterType.MERCHANT
    }

    fun createRouteFork(floorCleared: Int): ActiveEncounter {
        val nextFloor = floorCleared + 1
        val realm = RoguelikeScaling.realmForFloor(nextFloor)
        val special = pickEncounterForFloor(floorCleared)
        val specialTitle = when (special) {
            EncounterType.MERCHANT -> when (realm) {
                RogueRealm.HELL -> "Ashen Broker"
                RogueRealm.VALHALLA -> "Skald Quartermaster"
                RogueRealm.TOWER -> "Wandering Peddler"
            }
            EncounterType.SHRINE -> when (realm) {
                RogueRealm.HELL -> "Blood Shrine"
                RogueRealm.VALHALLA -> "Hall of Oaths"
                RogueRealm.TOWER -> "Sanctum Shrine"
            }
            EncounterType.FORGE -> when (realm) {
                RogueRealm.HELL -> "Brimstone Forge"
                RogueRealm.VALHALLA -> "Einherjar Forge"
                RogueRealm.TOWER -> "Soul Forge"
            }
            EncounterType.ROUTE_FORK -> "Unknown Path"
        }
        val specialSub = when (special) {
            EncounterType.MERCHANT -> "Spend Sovereigns on relics, wards, rerolls, or curse purges"
            EncounterType.SHRINE -> "Accept a bold risk-reward pact or purify your run"
            EncounterType.FORGE -> "Upgrade owned modifiers, temper your army, or reforge relics"
            EncounterType.ROUTE_FORK -> ""
        }
        val riskBadge = when (special) {
            EncounterType.SHRINE -> "HIGH RISK / REWARD"
            EncounterType.FORGE -> "BUILD POWER"
            else -> "TRADE & PREP"
        }
        return ActiveEncounter(
            type = EncounterType.ROUTE_FORK,
            realm = realm,
            floorCleared = floorCleared,
            title = "Crossroads • Floor $nextFloor",
            subtitle = "Choose your stop before entering ${realm.displayName} Floor $nextFloor",
            forkOptions = listOf(
                RouteForkOption(
                    encounterType = null,
                    title = "Relic Altar",
                    subtitle = "Standard draft — pick 1 of your Altar relic choices",
                    riskBadge = "SAFE PICK",
                ),
                RouteForkOption(
                    encounterType = special,
                    title = specialTitle,
                    subtitle = specialSub,
                    riskBadge = riskBadge,
                ),
            ),
        )
    }

    fun createEncounter(
        type: EncounterType,
        floorCleared: Int,
        activeModifiers: Map<String, Int>,
        runCoinsAvailable: Int,
    ): ActiveEncounter {
        val realm = RoguelikeScaling.realmForFloor(floorCleared + 1)
        return when (type) {
            EncounterType.ROUTE_FORK -> createRouteFork(floorCleared)
            EncounterType.MERCHANT -> buildMerchant(realm, floorCleared, activeModifiers)
            EncounterType.SHRINE -> buildShrine(realm, floorCleared, activeModifiers)
            EncounterType.FORGE -> buildForge(realm, floorCleared, activeModifiers)
        }
    }

    private fun buildMerchant(
        realm: RogueRealm,
        floorCleared: Int,
        activeModifiers: Map<String, Int>,
    ): ActiveEncounter {
        val title = when (realm) {
            RogueRealm.HELL -> "Ashen Broker"
            RogueRealm.VALHALLA -> "Skald Quartermaster"
            RogueRealm.TOWER -> "Wandering Peddler"
        }
        val subtitle = when (realm) {
            RogueRealm.HELL -> "Molten bargains forged in the depths of Hell"
            RogueRealm.VALHALLA -> "Blessed supplies for the golden horizon"
            RogueRealm.TOWER -> "Rare goods salvaged from fallen contenders"
        }
        val pickMod = RogueModifierCatalog.draftChoices(activeModifiers, floorCleared + 1, count = 2)
        val hasCurse = activeModifiers.keys.any { id -> RogueModifierCatalog.getById(id)?.category == ModifierCategory.CURSE }
        val basePrice = (45 + floorCleared * 2).coerceAtMost(240)
        val offers = mutableListOf<MerchantOffer>()
        pickMod.firstOrNull()?.let { mod ->
            offers += MerchantOffer(
                id = "m_mod_0",
                title = mod.title,
                description = mod.description,
                costCoins = basePrice,
                kind = MerchantOfferKind.BUY_MODIFIER,
                modifierId = mod.id,
            )
        }
        offers += MerchantOffer(
            id = "m_ward",
            title = "Gilded Aegis Seal",
            description = "Your starting army gains +1 permanent Ward charge each floor this run.",
            costCoins = (basePrice + 25).coerceAtMost(260),
            kind = MerchantOfferKind.ARMY_WARD,
        )
        offers += MerchantOffer(
            id = "m_reroll",
            title = "Fate Dice Bundle",
            description = "Gain +2 extra free Altar reroll tokens for upcoming drafts.",
            costCoins = (basePrice - 15).coerceAtLeast(30),
            kind = MerchantOfferKind.REROLL_TOKEN,
        )
        if (hasCurse) {
            offers += MerchantOffer(
                id = "m_purge",
                title = "Purge a Curse",
                description = "Cleanse 1 active Curse stack from your run immediately.",
                costCoins = (basePrice + 10).coerceAtMost(250),
                kind = MerchantOfferKind.REMOVE_CURSE,
            )
        }
        return ActiveEncounter(
            type = EncounterType.MERCHANT,
            realm = realm,
            floorCleared = floorCleared,
            title = title,
            subtitle = subtitle,
            merchantOffers = offers,
        )
    }

    private fun buildShrine(
        realm: RogueRealm,
        floorCleared: Int,
        activeModifiers: Map<String, Int>,
    ): ActiveEncounter {
        val title = when (realm) {
            RogueRealm.HELL -> "Blood Shrine"
            RogueRealm.VALHALLA -> "Hall of Oaths"
            RogueRealm.TOWER -> "Sanctum Shrine"
        }
        val subtitle = when (realm) {
            RogueRealm.HELL -> "Trade safety for infernal power"
            RogueRealm.VALHALLA -> "Swear an oath for glory and rich bounty"
            RogueRealm.TOWER -> "Accept a blessing, or dare a riskier pact"
        }
        val bonusMod = RogueModifierCatalog.draftChoices(activeModifiers, floorCleared + 1, count = 1).firstOrNull()
        val hasCurse = activeModifiers.keys.any { id -> RogueModifierCatalog.getById(id)?.category == ModifierCategory.CURSE }
        val options = listOf(
            ShrinePactOption(
                id = "s_safe",
                title = if (realm == RogueRealm.VALHALLA) "Skald's Blessing" else "Quiet Ward",
                upside = "Your starting army gains +1 Ward charge this run.",
                riskText = "No downside",
                grantArmyWard = true,
            ),
            ShrinePactOption(
                id = "s_pact",
                title = if (realm == RogueRealm.HELL) "Brimstone Tithe" else "Oath of Valor",
                upside = "+60% loot multiplier & +${60 + floorCleared * 3} Sovereigns" + (bonusMod?.let { " + ${it.title}" } ?: ""),
                riskText = "Next 3 floors: foes gain +1 Ward" + (if (realm == RogueRealm.HELL) " & +1 extra Lava tile" else ""),
                rewardCoins = 60 + floorCleared * 3,
                bonusModifierId = bonusMod?.id,
                tempPact = TemporaryPact(
                    id = "pact_${floorCleared}",
                    title = if (realm == RogueRealm.HELL) "Brimstone Tithe" else "Oath of Valor",
                    description = "+60% rewards; enemies +1 Ward",
                    floorsRemaining = 3,
                    rewardBonusPct = 60,
                    enemyExtraShield = 1,
                    bonusStartingLava = if (realm == RogueRealm.HELL) 1 else 0,
                ),
            ),
            ShrinePactOption(
                id = "s_purge",
                title = if (hasCurse) "Cleanse the Mark" else "Tribute of Coins",
                upside = if (hasCurse) "Remove 1 active Curse stack immediately." else "Claim +${45 + floorCleared * 2} Sovereigns immediately.",
                riskText = "No downside",
                rewardCoins = if (hasCurse) 0 else 45 + floorCleared * 2,
                removeCurse = hasCurse,
            ),
        )
        return ActiveEncounter(
            type = EncounterType.SHRINE,
            realm = realm,
            floorCleared = floorCleared,
            title = title,
            subtitle = subtitle,
            shrineOptions = options,
        )
    }

    private fun buildForge(
        realm: RogueRealm,
        floorCleared: Int,
        activeModifiers: Map<String, Int>,
    ): ActiveEncounter {
        val title = when (realm) {
            RogueRealm.HELL -> "Brimstone Forge"
            RogueRealm.VALHALLA -> "Einherjar Forge"
            RogueRealm.TOWER -> "Soul Forge"
        }
        val subtitle = when (realm) {
            RogueRealm.HELL -> "Melt old steel into sharper relics"
            RogueRealm.VALHALLA -> "Temper champions worthy of Valhalla"
            RogueRealm.TOWER -> "Hone a relic or fortify your vanguard"
        }
        val options = mutableListOf<ForgeActionOption>()
        val upgradeable = activeModifiers.entries.firstOrNull { (id, count) ->
            val mod = RogueModifierCatalog.getById(id)
            mod != null && count < mod.maxStacks
        }?.key?.let(RogueModifierCatalog::getById)
        if (upgradeable != null) {
            options += ForgeActionOption(
                id = "f_upgrade",
                title = "Temper ${upgradeable.title}",
                description = "Add +1 free stack to your owned ${upgradeable.title}.",
                kind = ForgeActionKind.UPGRADE_MODIFIER,
                targetModifierId = upgradeable.id,
            )
        }
        options += ForgeActionOption(
            id = "f_ward",
            title = "Forge Ward Plating",
            description = "Permanently grant +1 starting Ward charge to your army this run.",
            kind = ForgeActionKind.TEMPER_WARD,
        )
        options += ForgeActionOption(
            id = "f_thorns",
            title = "Quench in Thorn Steel",
            description = "Permanently grant Thorn Mail to your vanguard piece each floor.",
            kind = ForgeActionKind.TEMPER_THORNS,
        )
        val lowKeys = activeModifiers.entries
            .filter { (id, _) ->
                val m = RogueModifierCatalog.getById(id)
                m != null && m.rarity != UpgradeRarity.RELIC && m.category != ModifierCategory.CURSE
            }
            .map { it.key }
        if (lowKeys.size >= 2) {
            val highReward = RogueModifierCatalog.all
                .filter { it.rarity == UpgradeRarity.EPIC || it.rarity == UpgradeRarity.RELIC }
                .firstOrNull { it.id !in activeModifiers }
            if (highReward != null) {
                options += ForgeActionOption(
                    id = "f_reforge",
                    title = "Reforge → ${highReward.title}",
                    description = "Sacrifice 2 lower relics to forge ${highReward.rarity.name} ${highReward.title}!",
                    kind = ForgeActionKind.REFORGE_TWO_TO_HIGHER,
                    targetModifierId = lowKeys[0],
                    secondaryModifierId = lowKeys[1],
                    resultModifierId = highReward.id,
                )
            }
        }
        return ActiveEncounter(
            type = EncounterType.FORGE,
            realm = realm,
            floorCleared = floorCleared,
            title = title,
            subtitle = subtitle,
            forgeOptions = options,
        )
    }
}
