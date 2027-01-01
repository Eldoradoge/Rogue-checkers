package com.example.game

import androidx.compose.ui.graphics.Color

enum class Player {
    RED,
    DARK;

    fun opponent(): Player = if (this == RED) DARK else RED
}

enum class GameMode(val apiKey: String, val label: String) {
    ROGUELIKE("ROGUELIKE", "Crypt Run"),
    AI_EASY("AI_EASY", "Novice CPU"),
    AI_MEDIUM("AI_MEDIUM", "Knight CPU"),
    AI_HARD("AI_HARD", "Inquisitor CPU"),
    LOCAL_PVP("LOCAL_PVP", "Duel (2P)");

    val isVsAi: Boolean get() = this != LOCAL_PVP
    val isRanked: Boolean get() = this != LOCAL_PVP
}

enum class UpgradeRarity(val label: String, val accentColor: Color, val weight: Int) {
    COMMON("COMMON", Color(0xFF7CAFD8), 46),
    RARE("RARE", Color(0xFFC99B3B), 30),
    EPIC("EPIC", Color(0xFFA97AE8), 16),
    RELIC("RELIC", Color(0xFFD84359), 8),
}

enum class ModifierCategory(val label: String, val accentColor: Color) {
    BLADE("Blade", Color(0xFFD84359)),
    AEGIS("Aegis", Color(0xFF63A8E8)),
    ROYALTY("Royalty", Color(0xFFF0C66B)),
    SHADOW("Shadow", Color(0xFF2EA878)),
    ARCANA("Arcana", Color(0xFF56C2D6)),
    CURSE("Curse", Color(0xFFA97AE8)),
}

/**
 * Pure tactical gameplay effect bundle contributed by each stack of a RogueModifier.
 * Score and Sovereign gains are never granted directly by modifiers; they scale
 * from capture combos, consecutive match wins, and active Curse stacks.
 */
data class ModifierEffect(
    val extraShields: Int = 0,
    val shieldFrontRow: Boolean = false,
    val backrankShields: Int = 0,
    val kingShields: Int = 0,
    val startKings: Int = 0,
    val startBackRankKings: Int = 0,
    val extraPawns: Int = 0,
    val thornTargets: Int = 0,
    val backRankThorns: Int = 0,
    val grantBackstep: Boolean = false,
    val grantFlyingKing: Boolean = false,
    val grantLeapFriendly: Boolean = false,
    val grantEmberCapture: Boolean = false,
    val emberRange: Int = 0,
    val emberForAllPieces: Boolean = false,
    val emberOnShieldBreak: Boolean = false,
    val thornOnCrown: Boolean = false,
    val shieldOnCrown: Int = 0,
    val burnEnemyOnCrown: Int = 0,
    val spawnPawnOnCrown: Int = 0,
    val pawnPromotionRowShift: Int = 0,
    val shieldOnCaptureEvery: Int = 0,
    val spawnPawnOnCaptureEvery: Int = 0,
    val fortifyOnMultiJump: Int = 0,
    val thornOnMultiJump: Boolean = false,
    val chainSmiteCount: Int = 0,
    val pierceShield: Boolean = false,
    val vampireStealShield: Boolean = false,
    val demoteOnShieldBreak: Boolean = false,
    val kingCaptureRevive: Boolean = false,
    val martyrExplode: Boolean = false,
    val freezeOnCapture: Int = 0,
    val freezeOnShieldBreak: Boolean = false,
    val freezeOnStart: Int = 0,
    val smiteOnStart: Int = 0,
    val reviveCount: Int = 0,
    val enemyShieldStrip: Int = 0,
    val enemyKingDemote: Int = 0,
    val enemyThornStrip: Int = 0,
    val enemyPawnRemove: Int = 0,
    val playerPawnSacrifice: Int = 0,
    val enemyExtraShield: Int = 0,
    val enemyExtraKing: Int = 0,
    val enemyExtraPawn: Int = 0,
    val enemyExtraThorn: Int = 0,
    val enemyBackstepCurse: Boolean = false,
    val enemyFlyingCurse: Boolean = false,
    val enemyEmberCurse: Boolean = false,
    val drawCountsAsWin: Boolean = false,
    val draftRerolls: Int = 0,
    val altarExtraChoices: Int = 0,
    val rerollCostDiscount: Int = 0,
    val extraBoardColumns: Int = 0,
    val rewardBonusPct: Int = 0,
    val extraKnights: Int = 0,
    val extraRooks: Int = 0,
    val kingCaptureSmite: Int = 0,
    val emberOnMultiJump: Boolean = false,
    val slayEliteBlast: Boolean = false,
    val wardAllKingsOnCrown: Boolean = false,
    val emberOnDefendBlock: Boolean = false,
    val chessPieceShields: Int = 0,
    val chessPieceThorns: Boolean = false,
    val crownOnKingSlay: Boolean = false,
    val freezeKingFirst: Boolean = false,
    val smiteOnFrozenCapture: Boolean = false,
    val freezeOnMultiJump: Int = 0,
    val enemyExtraKnight: Int = 0,
    val enemyExtraRook: Int = 0,
    val playerStartFrozen: Int = 0,
    val bossWardOnCaptureEvery: Int = 0,
    val bossFreezeOnPlayerStart: Int = 0,
    val bossSpawnPawnOnCaptureEvery: Int = 0,
    val backlineAssassins: Int = 0,
    val eliteCaptureSmite: Int = 0,
)

data class RogueModifier(
    val id: String,
    val title: String,
    val shortTag: String,
    val description: String,
    val category: ModifierCategory,
    val rarity: UpgradeRarity,
    val maxStacks: Int = 3,
    val effect: ModifierEffect,
)

data class AggregatedModifiers(
    val extraShields: Int = 0,
    val shieldFrontRow: Boolean = false,
    val backrankShields: Int = 0,
    val kingShields: Int = 0,
    val startKings: Int = 0,
    val startBackRankKings: Int = 0,
    val extraPawns: Int = 0,
    val thornTargets: Int = 0,
    val backRankThorns: Int = 0,
    val grantBackstep: Boolean = false,
    val grantFlyingKing: Boolean = false,
    val grantLeapFriendly: Boolean = false,
    val grantEmberCapture: Boolean = false,
    val emberRange: Int = 1,
    val emberForAllPieces: Boolean = false,
    val emberOnShieldBreak: Boolean = false,
    val thornOnCrown: Boolean = false,
    val shieldOnCrown: Int = 0,
    val burnEnemyOnCrown: Int = 0,
    val spawnPawnOnCrown: Int = 0,
    val pawnPromotionRowShift: Int = 0,
    val shieldOnCaptureEvery: Int = 0,
    val spawnPawnOnCaptureEvery: Int = 0,
    val fortifyOnMultiJump: Int = 0,
    val thornOnMultiJump: Boolean = false,
    val chainSmiteCount: Int = 0,
    val pierceShield: Boolean = false,
    val vampireStealShield: Boolean = false,
    val demoteOnShieldBreak: Boolean = false,
    val kingCaptureRevive: Boolean = false,
    val martyrExplode: Boolean = false,
    val freezeOnCapture: Int = 0,
    val freezeOnShieldBreak: Boolean = false,
    val freezeOnStart: Int = 0,
    val smiteOnStart: Int = 0,
    val reviveCount: Int = 0,
    val enemyShieldStrip: Int = 0,
    val enemyKingDemote: Int = 0,
    val enemyThornStrip: Int = 0,
    val enemyPawnRemove: Int = 0,
    val playerPawnSacrifice: Int = 0,
    val enemyExtraShield: Int = 0,
    val enemyExtraKing: Int = 0,
    val enemyExtraPawn: Int = 0,
    val enemyExtraThorn: Int = 0,
    val enemyBackstepCurse: Boolean = false,
    val enemyFlyingCurse: Boolean = false,
    val enemyEmberCurse: Boolean = false,
    val drawCountsAsWin: Boolean = false,
    val draftRerolls: Int = 0,
    val altarExtraChoices: Int = 0,
    val rerollCostDiscount: Int = 0,
    val extraBoardColumns: Int = 0,
    val rewardBonusPct: Int = 0,
    val extraKnights: Int = 0,
    val extraRooks: Int = 0,
    val kingCaptureSmite: Int = 0,
    val emberOnMultiJump: Boolean = false,
    val slayEliteBlast: Boolean = false,
    val wardAllKingsOnCrown: Boolean = false,
    val emberOnDefendBlock: Boolean = false,
    val chessPieceShields: Int = 0,
    val chessPieceThorns: Boolean = false,
    val crownOnKingSlay: Boolean = false,
    val freezeKingFirst: Boolean = false,
    val smiteOnFrozenCapture: Boolean = false,
    val freezeOnMultiJump: Int = 0,
    val enemyExtraKnight: Int = 0,
    val enemyExtraRook: Int = 0,
    val playerStartFrozen: Int = 0,
    val bossWardOnCaptureEvery: Int = 0,
    val bossFreezeOnPlayerStart: Int = 0,
    val bossSpawnPawnOnCaptureEvery: Int = 0,
    val backlineAssassins: Int = 0,
    val eliteCaptureSmite: Int = 0,
    val extraShieldIntervalStacks: Int = 0,
    val extraSummonIntervalStacks: Int = 0,
) {
    companion object {
        fun from(active: Map<String, Int>): AggregatedModifiers {
            var extraShields = 0
            var shieldFrontRow = false
            var backrankShields = 0
            var kingShields = 0
            var startKings = 0
            var startBackRankKings = 0
            var extraPawns = 0
            var thornTargets = 0
            var backRankThorns = 0
            var grantBackstep = false
            var grantFlyingKing = false
            var grantLeapFriendly = false
            var grantEmberCapture = false
            var emberRange = 1
            var emberForAllPieces = false
            var emberOnShieldBreak = false
            var thornOnCrown = false
            var shieldOnCrown = 0
            var burnEnemyOnCrown = 0
            var spawnPawnOnCrown = 0
            var pawnPromotionRowShift = 0
            var shieldOnCaptureEvery = 0
            var spawnPawnOnCaptureEvery = 0
            var fortifyOnMultiJump = 0
            var thornOnMultiJump = false
            var chainSmiteCount = 0
            var pierceShield = false
            var vampireStealShield = false
            var demoteOnShieldBreak = false
            var kingCaptureRevive = false
            var martyrExplode = false
            var freezeOnCapture = 0
            var freezeOnShieldBreak = false
            var freezeOnStart = 0
            var smiteOnStart = 0
            var reviveCount = 0
            var enemyShieldStrip = 0
            var enemyKingDemote = 0
            var enemyThornStrip = 0
            var enemyPawnRemove = 0
            var playerPawnSacrifice = 0
            var enemyExtraShield = 0
            var enemyExtraKing = 0
            var enemyExtraPawn = 0
            var enemyExtraThorn = 0
            var enemyBackstepCurse = false
            var enemyFlyingCurse = false
            var enemyEmberCurse = false
            var drawCountsAsWin = false
            var draftRerolls = 0
            var altarExtraChoices = 0
            var rerollCostDiscount = 0
            var extraBoardColumns = 0
            var rewardBonusPct = 0
            var extraKnights = 0
            var extraRooks = 0
            var kingCaptureSmite = 0
            var emberOnMultiJump = false
            var slayEliteBlast = false
            var wardAllKingsOnCrown = false
            var emberOnDefendBlock = false
            var chessPieceShields = 0
            var chessPieceThorns = false
            var crownOnKingSlay = false
            var freezeKingFirst = false
            var smiteOnFrozenCapture = false
            var freezeOnMultiJump = 0
            var enemyExtraKnight = 0
            var enemyExtraRook = 0
            var playerStartFrozen = 0
            var bossWardOnCaptureEvery = 0
            var bossFreezeOnPlayerStart = 0
            var bossSpawnPawnOnCaptureEvery = 0
            var backlineAssassins = 0
            var eliteCaptureSmite = 0
            var shieldIntervalSources = 0
            var summonIntervalSources = 0

            for ((id, stacks) in active) {
                if (stacks <= 0) continue
                val mod = RogueModifierCatalog.getById(id) ?: continue
                val e = mod.effect
                extraShields += e.extraShields * stacks
                if (e.shieldFrontRow) shieldFrontRow = true
                backrankShields += e.backrankShields * stacks
                kingShields += e.kingShields * stacks
                startKings += e.startKings * stacks
                startBackRankKings += e.startBackRankKings * stacks
                extraPawns += e.extraPawns * stacks
                thornTargets += e.thornTargets * stacks
                backRankThorns += e.backRankThorns * stacks
                if (e.grantBackstep) grantBackstep = true
                if (e.grantFlyingKing) grantFlyingKing = true
                if (e.grantLeapFriendly) grantLeapFriendly = true
                if (e.grantEmberCapture) grantEmberCapture = true
                emberRange += e.emberRange * stacks
                if (e.emberForAllPieces) emberForAllPieces = true
                if (e.emberOnShieldBreak) emberOnShieldBreak = true
                if (e.thornOnCrown) thornOnCrown = true
                shieldOnCrown += e.shieldOnCrown * stacks
                burnEnemyOnCrown += e.burnEnemyOnCrown * stacks
                spawnPawnOnCrown += e.spawnPawnOnCrown * stacks
                pawnPromotionRowShift += e.pawnPromotionRowShift * stacks
                if (e.shieldOnCaptureEvery > 0) {
                    shieldIntervalSources += stacks
                    shieldOnCaptureEvery = if (shieldOnCaptureEvery == 0) e.shieldOnCaptureEvery
                    else minOf(shieldOnCaptureEvery, e.shieldOnCaptureEvery)
                }
                if (e.spawnPawnOnCaptureEvery > 0) {
                    summonIntervalSources += stacks
                    spawnPawnOnCaptureEvery = if (spawnPawnOnCaptureEvery == 0) e.spawnPawnOnCaptureEvery
                    else minOf(spawnPawnOnCaptureEvery, e.spawnPawnOnCaptureEvery)
                }
                fortifyOnMultiJump += e.fortifyOnMultiJump * stacks
                if (e.thornOnMultiJump) thornOnMultiJump = true
                chainSmiteCount += e.chainSmiteCount * stacks
                if (e.pierceShield) pierceShield = true
                if (e.vampireStealShield) vampireStealShield = true
                if (e.demoteOnShieldBreak) demoteOnShieldBreak = true
                if (e.kingCaptureRevive) kingCaptureRevive = true
                if (e.martyrExplode) martyrExplode = true
                freezeOnCapture += e.freezeOnCapture * stacks
                if (e.freezeOnShieldBreak) freezeOnShieldBreak = true
                freezeOnStart += e.freezeOnStart * stacks
                smiteOnStart += e.smiteOnStart * stacks
                reviveCount += e.reviveCount * stacks
                enemyShieldStrip += e.enemyShieldStrip * stacks
                enemyKingDemote += e.enemyKingDemote * stacks
                enemyThornStrip += e.enemyThornStrip * stacks
                enemyPawnRemove += e.enemyPawnRemove * stacks
                playerPawnSacrifice += e.playerPawnSacrifice * stacks
                enemyExtraShield += e.enemyExtraShield * stacks
                enemyExtraKing += e.enemyExtraKing * stacks
                enemyExtraPawn += e.enemyExtraPawn * stacks
                enemyExtraThorn += e.enemyExtraThorn * stacks
                if (e.enemyBackstepCurse) enemyBackstepCurse = true
                if (e.enemyFlyingCurse) enemyFlyingCurse = true
                if (e.enemyEmberCurse) enemyEmberCurse = true
                if (e.drawCountsAsWin) drawCountsAsWin = true
                draftRerolls += e.draftRerolls * stacks
                altarExtraChoices += e.altarExtraChoices * stacks
                rerollCostDiscount += e.rerollCostDiscount * stacks
                extraBoardColumns += e.extraBoardColumns * stacks
                rewardBonusPct += e.rewardBonusPct * stacks
                extraKnights += e.extraKnights * stacks
                extraRooks += e.extraRooks * stacks
                kingCaptureSmite += e.kingCaptureSmite * stacks
                if (e.emberOnMultiJump) emberOnMultiJump = true
                if (e.slayEliteBlast) slayEliteBlast = true
                if (e.wardAllKingsOnCrown) wardAllKingsOnCrown = true
                if (e.emberOnDefendBlock) emberOnDefendBlock = true
                chessPieceShields += e.chessPieceShields * stacks
                if (e.chessPieceThorns) chessPieceThorns = true
                if (e.crownOnKingSlay) crownOnKingSlay = true
                if (e.freezeKingFirst) freezeKingFirst = true
                if (e.smiteOnFrozenCapture) smiteOnFrozenCapture = true
                freezeOnMultiJump += e.freezeOnMultiJump * stacks
                enemyExtraKnight += e.enemyExtraKnight * stacks
                enemyExtraRook += e.enemyExtraRook * stacks
                playerStartFrozen += e.playerStartFrozen * stacks
                if (e.bossWardOnCaptureEvery > 0) {
                    bossWardOnCaptureEvery = if (bossWardOnCaptureEvery == 0) e.bossWardOnCaptureEvery else minOf(bossWardOnCaptureEvery, e.bossWardOnCaptureEvery)
                }
                bossFreezeOnPlayerStart += e.bossFreezeOnPlayerStart * stacks
                if (e.bossSpawnPawnOnCaptureEvery > 0) {
                    bossSpawnPawnOnCaptureEvery = if (bossSpawnPawnOnCaptureEvery == 0) e.bossSpawnPawnOnCaptureEvery else minOf(bossSpawnPawnOnCaptureEvery, e.bossSpawnPawnOnCaptureEvery)
                }
                backlineAssassins += e.backlineAssassins * stacks
                eliteCaptureSmite += e.eliteCaptureSmite * stacks
            }

            return AggregatedModifiers(
                extraShields = extraShields.coerceAtMost(8),
                shieldFrontRow = shieldFrontRow,
                backrankShields = backrankShields.coerceAtMost(6),
                kingShields = kingShields.coerceAtMost(3),
                startKings = startKings.coerceAtMost(5),
                startBackRankKings = startBackRankKings.coerceAtMost(3),
                extraPawns = extraPawns.coerceAtMost(3),
                thornTargets = thornTargets.coerceAtMost(6),
                backRankThorns = backRankThorns.coerceAtMost(4),
                grantBackstep = grantBackstep,
                grantFlyingKing = grantFlyingKing,
                grantLeapFriendly = grantLeapFriendly,
                grantEmberCapture = grantEmberCapture,
                emberRange = emberRange.coerceIn(1, 3),
                emberForAllPieces = emberForAllPieces,
                emberOnShieldBreak = emberOnShieldBreak,
                thornOnCrown = thornOnCrown,
                shieldOnCrown = shieldOnCrown.coerceAtMost(2),
                burnEnemyOnCrown = burnEnemyOnCrown.coerceAtMost(2),
                spawnPawnOnCrown = spawnPawnOnCrown.coerceAtMost(2),
                pawnPromotionRowShift = pawnPromotionRowShift.coerceIn(0, 2),
                shieldOnCaptureEvery = shieldOnCaptureEvery,
                spawnPawnOnCaptureEvery = spawnPawnOnCaptureEvery,
                fortifyOnMultiJump = fortifyOnMultiJump.coerceAtMost(2),
                thornOnMultiJump = thornOnMultiJump,
                chainSmiteCount = chainSmiteCount.coerceAtMost(2),
                pierceShield = pierceShield,
                vampireStealShield = vampireStealShield,
                demoteOnShieldBreak = demoteOnShieldBreak,
                kingCaptureRevive = kingCaptureRevive,
                martyrExplode = martyrExplode,
                freezeOnCapture = freezeOnCapture.coerceAtMost(2),
                freezeOnShieldBreak = freezeOnShieldBreak,
                freezeOnStart = freezeOnStart.coerceAtMost(2),
                smiteOnStart = smiteOnStart.coerceAtMost(2),
                reviveCount = reviveCount.coerceAtMost(2),
                enemyShieldStrip = enemyShieldStrip,
                enemyKingDemote = enemyKingDemote,
                enemyThornStrip = enemyThornStrip,
                enemyPawnRemove = enemyPawnRemove,
                playerPawnSacrifice = playerPawnSacrifice.coerceAtMost(4),
                enemyExtraShield = enemyExtraShield,
                enemyExtraKing = enemyExtraKing,
                enemyExtraPawn = enemyExtraPawn.coerceAtMost(4),
                enemyExtraThorn = enemyExtraThorn,
                enemyBackstepCurse = enemyBackstepCurse,
                enemyFlyingCurse = enemyFlyingCurse,
                enemyEmberCurse = enemyEmberCurse,
                drawCountsAsWin = drawCountsAsWin,
                draftRerolls = draftRerolls.coerceAtMost(5),
                altarExtraChoices = altarExtraChoices.coerceAtMost(2),
                rerollCostDiscount = rerollCostDiscount,
                extraBoardColumns = extraBoardColumns.coerceIn(0, 5),
                rewardBonusPct = rewardBonusPct.coerceAtLeast(0),
                extraKnights = extraKnights.coerceIn(0, 2),
                extraRooks = extraRooks.coerceIn(0, 2),
                kingCaptureSmite = kingCaptureSmite.coerceAtMost(2),
                emberOnMultiJump = emberOnMultiJump,
                slayEliteBlast = slayEliteBlast,
                wardAllKingsOnCrown = wardAllKingsOnCrown,
                emberOnDefendBlock = emberOnDefendBlock,
                chessPieceShields = chessPieceShields.coerceAtMost(3),
                chessPieceThorns = chessPieceThorns,
                crownOnKingSlay = crownOnKingSlay,
                freezeKingFirst = freezeKingFirst,
                smiteOnFrozenCapture = smiteOnFrozenCapture,
                freezeOnMultiJump = freezeOnMultiJump.coerceAtMost(2),
                enemyExtraKnight = enemyExtraKnight.coerceAtMost(3),
                enemyExtraRook = enemyExtraRook.coerceAtMost(3),
                playerStartFrozen = playerStartFrozen.coerceAtMost(2),
                bossWardOnCaptureEvery = bossWardOnCaptureEvery,
                bossFreezeOnPlayerStart = bossFreezeOnPlayerStart.coerceAtMost(2),
                bossSpawnPawnOnCaptureEvery = bossSpawnPawnOnCaptureEvery,
                backlineAssassins = backlineAssassins.coerceIn(0, 2),
                eliteCaptureSmite = eliteCaptureSmite.coerceIn(0, 2),
                extraShieldIntervalStacks = (shieldIntervalSources - 1).coerceIn(0, 3),
                extraSummonIntervalStacks = (summonIntervalSources - 1).coerceIn(0, 2),
            )
        }
    }
}

enum class ChessPieceType {
    NONE,
    KNIGHT,
    ROOK,
    ASSASSIN,
}

data class CheckerPiece(
    val id: Int,
    val row: Int,
    val col: Int,
    val owner: Player,
    val isKing: Boolean = false,
    val shieldCharges: Int = 0,
    val hasBackstep: Boolean = false,
    val hasFlyingKing: Boolean = false,
    val hasEmberCapture: Boolean = false,
    val hasThornMail: Boolean = false,
    val hasLeapFriendly: Boolean = false,
    val frozenTurns: Int = 0,
    val chessType: ChessPieceType = ChessPieceType.NONE,
)

data class SquarePos(val row: Int, val col: Int)

data class CheckerMove(
    val pieceId: Int,
    val fromRow: Int,
    val fromCol: Int,
    val toRow: Int,
    val toCol: Int,
    val capturedRow: Int? = null,
    val capturedCol: Int? = null,
    val capturedPieceId: Int? = null,
) {
    val isCapture: Boolean get() = capturedPieceId != null
}

enum class EffectType {
    CAPTURE,
    SHIELD_BREAK,
    SHIELD_GAIN,
    EMBER_BLAST,
    THORN_STRIKE,
    CROWNED,
    CROWN_SMITE,
    REVIVE,
    MULTI_JUMP,
    SMOKE_VANISH,
    TILE_LAVA,
    TILE_RUNE,
    TILE_PORTAL,
    TILE_WARNING,
}

data class BoardEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val type: EffectType,
    val color: Color,
    val label: String? = null,
    val delayMs: Long = 0L,
)

data class SmiteStrikeStep(
    val targetPiece: CheckerPiece,
    val shieldBroken: Boolean,
    val destroyed: Boolean,
    val label: String,
    val effectId: Long,
    val color: Color = Color(0xFF4CF0FF),
)

data class OpeningBlastStep(
    val targetPieceId: Int,
    val row: Int,
    val col: Int,
    val shieldBroken: Boolean,
    val destroyed: Boolean,
    val boardAfter: List<CheckerPiece>,
    val effect: BoardEffect,
)

data class OpeningBoardSetup(
    val initialBoard: List<CheckerPiece>,
    val finalBoard: List<CheckerPiece>,
    val blastSteps: List<OpeningBlastStep>,
)

data class MoveOutcome(
    val board: List<CheckerPiece>,
    val movedPieceId: Int,
    val wasCapture: Boolean,
    val shieldBlocked: Boolean,
    val enemyCapturedCount: Int,
    val playerLostCount: Int,
    val crowned: Boolean,
    val emberKills: Int,
    val thornTriggered: Boolean,
    val revivedCount: Int,
    val crownSmiteCount: Int,
    val multiJumpAvailable: Boolean,
    val effects: List<BoardEffect>,
    val bonusScore: Int,
    val frozenCount: Int = 0,
    val summonedCount: Int = 0,
    val kingCaptureReviveTriggered: Boolean = false,
    val smiteSteps: List<SmiteStrikeStep> = emptyList(),
)

enum class SkinTier(val label: String, val accentColor: Color) {
    STANDARD("Standard", Color(0xFF9E96B0)),
    MASTERWORK("Masterwork", Color(0xFF63A8E8)),
    LEGENDARY("Legendary", Color(0xFFF0C66B)),
    MYTHIC("Mythic", Color(0xFFE84370)),
    ASCENDANT("Ascendant", Color(0xFF38BDF8)),
    ETERNAL("Eternal", Color(0xFFFF7AD9)),
}

enum class BoardSkinStyle {
    SLATE,
    WOOD,
    FELT,
    FROST,
    VELVET,
    MARBLE,
    RUNE_RING,
    HELLFORGE,
    NIGHT_CIRCUIT,
    ORBITAL,
    ASHEN_CHURCH,
    STARLIT_VALE,
    VERDANT_FOREST,
    ABYSSAL_TEMPEST,
    EMBER_SANCTUARY,
    YANDERE_HEART,
    VELVET_BOUDOIR,
    CRIMSON_LACE,
}

enum class PieceSkinStyle {
    CLASSIC,
    RIVETED,
    MARBLE,
    SUNBURST,
    NEON,
    JEWEL,
    GRACE_SIGIL,
    ARGENT_CORE,
    CHROME_RONIN,
    SPARTAN_CREST,
    HUNTER_LANTERN,
    TRIAD_RELIC,
    SYLVAN_AMBER,
    STORM_LEVIATHAN,
    PHOENIX_HEART,
    YANDERE_HEART,
    CORSET_JEWEL,
    SUCCUBUS_KISS,
}

data class BoardSkin(
    val id: String,
    val name: String,
    val description: String,
    val soundLabel: String,
    val costCoins: Int,
    val unlockFloor: Int = 0,
    val tier: SkinTier = SkinTier.STANDARD,
    val isHidden: Boolean = false,
    val isAnimated: Boolean = false,
    val isYandereExclusive: Boolean = false,
    val unlockAchievementId: String? = null,
    val darkSquare: Color,
    val lightSquare: Color,
    val frameColor: Color,
    val frameAccent: Color,
    val validMoveColor: Color,
    val style: BoardSkinStyle,
)

data class PieceSkin(
    val id: String,
    val name: String,
    val description: String,
    val soundLabel: String,
    val costCoins: Int,
    val unlockFloor: Int = 0,
    val tier: SkinTier = SkinTier.STANDARD,
    val isHidden: Boolean = false,
    val isAnimated: Boolean = false,
    val isYandereExclusive: Boolean = false,
    val unlockAchievementId: String? = null,
    val redPrimary: Color,
    val redRim: Color,
    val darkPrimary: Color,
    val darkRim: Color,
    val crownColor: Color,
    val style: PieceSkinStyle,
)

data class GameOutcomeInfo(
    val winner: Player?, // null = draw
    val mode: GameMode,
    val floor: Int,
    val matchScore: Int,
    val runScore: Int,
    val coinsEarned: Int,
    val captures: Int,
    val isFinalRunLoss: Boolean,
    val comboBonusScore: Int = 0,
    val comboBonusCoins: Int = 0,
    val winStreak: Int = 0,
    val streakBonusScore: Int = 0,
    val streakBonusCoins: Int = 0,
    val curseStacks: Int = 0,
    val curseMultiplier: Double = 1.0,
    val boardBonusStacks: Int = 0,
    val boardBonusPct: Int = 0,
    val boardSize: Int = CheckersEngine.BOARD_SIZE,
    val totalMultiplier: Double = 1.0,
    val aiConcededReason: String? = null,
    val aiConcededTitle: String? = null,
    val aiConcededDetail: String? = null,
    val ascensionBonusPct: Int = 0,
    val ascensionLabel: String = "",
    val isMilestoneWave2Victory: Boolean = false,
    val hasNextDraft: Boolean = true,
    val isBossDraftBoosted: Boolean = false,
    val nextDraftFloor: Int = 0,
    val bossWave: Int = 1,
    val totalBossWaves: Int = 1,
)
