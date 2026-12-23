package com.example.game

import androidx.compose.ui.graphics.Color

enum class Player {
    RED,
    DARK;

    fun opponent(): Player = if (this == RED) DARK else RED
}

enum class GameMode(val apiKey: String, val label: String) {
    ROGUELIKE("ROGUELIKE", "Crypt Run"),
    AI_EASY("AI_EASY", "Novice AI"),
    AI_MEDIUM("AI_MEDIUM", "Knight AI"),
    AI_HARD("AI_HARD", "Inquisitor AI"),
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
    GREED("Greed", Color(0xFFC99B3B)),
    CURSE("Curse", Color(0xFFA97AE8)),
}

/**
 * Parameterized, deterministic gameplay effect bundle contributed by each stack of a RogueModifier.
 */
data class ModifierEffect(
    val extraShields: Int = 0,
    val shieldFrontRow: Boolean = false,
    val backrankShields: Int = 0,
    val kingShields: Int = 0,
    val startKings: Int = 0,
    val extraPawns: Int = 0,
    val thornTargets: Int = 0,
    val grantBackstep: Boolean = false,
    val grantFlyingKing: Boolean = false,
    val grantEmberCapture: Boolean = false,
    val emberRange: Int = 0,
    val emberForAllPieces: Boolean = false,
    val thornOnCrown: Boolean = false,
    val shieldOnCrown: Int = 0,
    val burnEnemyOnCrown: Int = 0,
    val shieldOnCaptureEvery: Int = 0,
    val reviveCount: Int = 0,
    val enemyShieldStrip: Int = 0,
    val enemyKingDemote: Int = 0,
    val enemyThornStrip: Int = 0,
    val enemyPawnRemove: Int = 0,
    val playerPawnSacrifice: Int = 0,
    val enemyExtraShield: Int = 0,
    val enemyExtraKing: Int = 0,
    val captureScoreFlat: Int = 0,
    val captureScorePct: Int = 0,
    val kingCaptureBonus: Int = 0,
    val multiJumpBonus: Int = 0,
    val shieldBreakScore: Int = 0,
    val crownScoreFlat: Int = 0,
    val moveScoreFlat: Int = 0,
    val coinBonusPct: Int = 0,
    val winCoinFlat: Int = 0,
    val winScoreFlat: Int = 0,
    val scorePerSurviving: Int = 0,
    val coinPerSurviving: Int = 0,
    val scorePerKingAtWin: Int = 0,
    val coinPerKingAtWin: Int = 0,
    val drawCountsAsWin: Boolean = false,
    val draftRerolls: Int = 0,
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
    val extraPawns: Int = 0,
    val thornTargets: Int = 0,
    val grantBackstep: Boolean = false,
    val grantFlyingKing: Boolean = false,
    val grantEmberCapture: Boolean = false,
    val emberRange: Int = 1,
    val emberForAllPieces: Boolean = false,
    val thornOnCrown: Boolean = false,
    val shieldOnCrown: Int = 0,
    val burnEnemyOnCrown: Int = 0,
    val shieldOnCaptureEvery: Int = 0,
    val reviveCount: Int = 0,
    val enemyShieldStrip: Int = 0,
    val enemyKingDemote: Int = 0,
    val enemyThornStrip: Int = 0,
    val enemyPawnRemove: Int = 0,
    val playerPawnSacrifice: Int = 0,
    val enemyExtraShield: Int = 0,
    val enemyExtraKing: Int = 0,
    val captureScoreFlat: Int = 0,
    val captureScorePct: Int = 0,
    val kingCaptureBonus: Int = 0,
    val multiJumpBonus: Int = 0,
    val shieldBreakScore: Int = 0,
    val crownScoreFlat: Int = 0,
    val moveScoreFlat: Int = 0,
    val coinBonusPct: Int = 0,
    val winCoinFlat: Int = 0,
    val winScoreFlat: Int = 0,
    val scorePerSurviving: Int = 0,
    val coinPerSurviving: Int = 0,
    val scorePerKingAtWin: Int = 0,
    val coinPerKingAtWin: Int = 0,
    val drawCountsAsWin: Boolean = false,
    val draftRerolls: Int = 0,
) {
    companion object {
        fun from(active: Map<String, Int>): AggregatedModifiers {
            var extraShields = 0
            var shieldFrontRow = false
            var backrankShields = 0
            var kingShields = 0
            var startKings = 0
            var extraPawns = 0
            var thornTargets = 0
            var grantBackstep = false
            var grantFlyingKing = false
            var grantEmberCapture = false
            var emberRange = 1
            var emberForAllPieces = false
            var thornOnCrown = false
            var shieldOnCrown = 0
            var burnEnemyOnCrown = 0
            var shieldOnCaptureEvery = 0
            var reviveCount = 0
            var enemyShieldStrip = 0
            var enemyKingDemote = 0
            var enemyThornStrip = 0
            var enemyPawnRemove = 0
            var playerPawnSacrifice = 0
            var enemyExtraShield = 0
            var enemyExtraKing = 0
            var captureScoreFlat = 0
            var captureScorePct = 0
            var kingCaptureBonus = 0
            var multiJumpBonus = 0
            var shieldBreakScore = 0
            var crownScoreFlat = 0
            var moveScoreFlat = 0
            var coinBonusPct = 0
            var winCoinFlat = 0
            var winScoreFlat = 0
            var scorePerSurviving = 0
            var coinPerSurviving = 0
            var scorePerKingAtWin = 0
            var coinPerKingAtWin = 0
            var drawCountsAsWin = false
            var draftRerolls = 0

            for ((id, stacks) in active) {
                if (stacks <= 0) continue
                val mod = RogueModifierCatalog.getById(id) ?: continue
                val e = mod.effect
                extraShields += e.extraShields * stacks
                if (e.shieldFrontRow) shieldFrontRow = true
                backrankShields += e.backrankShields * stacks
                kingShields += e.kingShields * stacks
                startKings += e.startKings * stacks
                extraPawns += e.extraPawns * stacks
                thornTargets += e.thornTargets * stacks
                if (e.grantBackstep) grantBackstep = true
                if (e.grantFlyingKing) grantFlyingKing = true
                if (e.grantEmberCapture) grantEmberCapture = true
                emberRange += e.emberRange * stacks
                if (e.emberForAllPieces) emberForAllPieces = true
                if (e.thornOnCrown) thornOnCrown = true
                shieldOnCrown += e.shieldOnCrown * stacks
                burnEnemyOnCrown += e.burnEnemyOnCrown * stacks
                if (e.shieldOnCaptureEvery > 0) {
                    shieldOnCaptureEvery = if (shieldOnCaptureEvery == 0) e.shieldOnCaptureEvery
                    else minOf(shieldOnCaptureEvery, e.shieldOnCaptureEvery)
                }
                reviveCount += e.reviveCount * stacks
                enemyShieldStrip += e.enemyShieldStrip * stacks
                enemyKingDemote += e.enemyKingDemote * stacks
                enemyThornStrip += e.enemyThornStrip * stacks
                enemyPawnRemove += e.enemyPawnRemove * stacks
                playerPawnSacrifice += e.playerPawnSacrifice * stacks
                enemyExtraShield += e.enemyExtraShield * stacks
                enemyExtraKing += e.enemyExtraKing * stacks
                captureScoreFlat += e.captureScoreFlat * stacks
                captureScorePct += e.captureScorePct * stacks
                kingCaptureBonus += e.kingCaptureBonus * stacks
                multiJumpBonus += e.multiJumpBonus * stacks
                shieldBreakScore += e.shieldBreakScore * stacks
                crownScoreFlat += e.crownScoreFlat * stacks
                moveScoreFlat += e.moveScoreFlat * stacks
                coinBonusPct += e.coinBonusPct * stacks
                winCoinFlat += e.winCoinFlat * stacks
                winScoreFlat += e.winScoreFlat * stacks
                scorePerSurviving += e.scorePerSurviving * stacks
                coinPerSurviving += e.coinPerSurviving * stacks
                scorePerKingAtWin += e.scorePerKingAtWin * stacks
                coinPerKingAtWin += e.coinPerKingAtWin * stacks
                if (e.drawCountsAsWin) drawCountsAsWin = true
                draftRerolls += e.draftRerolls * stacks
            }

            return AggregatedModifiers(
                extraShields = extraShields,
                shieldFrontRow = shieldFrontRow,
                backrankShields = backrankShields,
                kingShields = kingShields,
                startKings = startKings.coerceAtMost(8),
                extraPawns = extraPawns.coerceAtMost(4),
                thornTargets = thornTargets,
                grantBackstep = grantBackstep,
                grantFlyingKing = grantFlyingKing,
                grantEmberCapture = grantEmberCapture,
                emberRange = emberRange.coerceIn(1, 4),
                emberForAllPieces = emberForAllPieces,
                thornOnCrown = thornOnCrown,
                shieldOnCrown = shieldOnCrown,
                burnEnemyOnCrown = burnEnemyOnCrown,
                shieldOnCaptureEvery = shieldOnCaptureEvery,
                reviveCount = reviveCount,
                enemyShieldStrip = enemyShieldStrip,
                enemyKingDemote = enemyKingDemote,
                enemyThornStrip = enemyThornStrip,
                enemyPawnRemove = enemyPawnRemove,
                playerPawnSacrifice = playerPawnSacrifice.coerceAtMost(4),
                enemyExtraShield = enemyExtraShield,
                enemyExtraKing = enemyExtraKing,
                captureScoreFlat = captureScoreFlat,
                captureScorePct = captureScorePct,
                kingCaptureBonus = kingCaptureBonus,
                multiJumpBonus = multiJumpBonus,
                shieldBreakScore = shieldBreakScore,
                crownScoreFlat = crownScoreFlat,
                moveScoreFlat = moveScoreFlat,
                coinBonusPct = coinBonusPct,
                winCoinFlat = winCoinFlat,
                winScoreFlat = winScoreFlat,
                scorePerSurviving = scorePerSurviving,
                coinPerSurviving = coinPerSurviving,
                scorePerKingAtWin = scorePerKingAtWin,
                coinPerKingAtWin = coinPerKingAtWin,
                drawCountsAsWin = drawCountsAsWin,
                draftRerolls = draftRerolls,
            )
        }
    }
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
}

data class BoardEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val type: EffectType,
    val color: Color,
    val label: String? = null,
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
)

enum class SkinTier(val label: String, val accentColor: Color) {
    STANDARD("Standard", Color(0xFF9E96B0)),
    MASTERWORK("Masterwork", Color(0xFF63A8E8)),
    LEGENDARY("Legendary", Color(0xFFF0C66B)),
    MYTHIC("Mythic", Color(0xFFE84370)),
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
)
