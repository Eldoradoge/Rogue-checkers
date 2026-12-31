package com.example.game

/**
 * Post-50 Ascension progression tiers for Crypt Run (Roguelike mode).
 * Keeps floors 1–50 smooth and familiar while layering exciting, fair tactical
 * twists, stacked enemy affixes, and boosted rewards on Floors 51+.
 */
enum class AscensionTier(
    val displayName: String,
    val shortLabel: String,
    val baseRewardBonusPct: Int,
) {
    NONE("Standard Crypt", "", 0),
    ASCENSION_I("Risen Sanctum", "ASC I", 20),
    ASCENSION_II("Eclipse Citadel", "ASC II", 45),
    ASCENSION_III("Crimson Abyss", "ASC III", 75),
    PARAGON("Eternity Throne", "PARAGON", 100),
}

/**
 * Macro realm of the Roguelike journey:
 * - Floors 1–99: ascend upward through the gothic Tower / Blossom Spire
 * - Floors 100–299: at Floor 100 the tower collapses into the ground and players descend into Hell
 * - Floors 300+: at Floor 300 a portal opens and players battle horizontally through Valhalla
 */
enum class RogueRealm(
    val displayName: String,
    val headerPrefix: String,
) {
    TOWER("The Tower", "CRYPT"),
    HELL("Hell", "HELL"),
    VALHALLA("Valhalla", "VALHALLA"),
}

enum class RealmTransitionKind {
    TOWER_ASCENT,
    TOWER_COLLAPSE,
    HELL_DESCENT,
    VALHALLA_PORTAL,
    VALHALLA_MARCH,
}

/**
 * Complete snapshot of enemy scaling and tactical rules for a given Crypt Run floor.
 */
data class FloorDifficulty(
    val floor: Int,
    val isBoss: Boolean,
    val ascensionTier: AscensionTier,
    val paragonLevel: Int,
    val enemyShieldCount: Int,
    val enemyKingCount: Int,
    val enemyThornCount: Int,
    val enemyExtraPawns: Int,
    val enemyExtraKnights: Int,
    val enemyExtraRooks: Int,
    val enemyBackstep: Boolean,
    val enemyFlyingKing: Boolean,
    val enemyLeapFriendly: Boolean,
    val enemyEmber: Boolean,
    val enemyEmberAllPieces: Boolean,
    val enemyCrownWard: Boolean,
    val enemyCrownSummon: Boolean,
    val enemyFrostOnKingCapture: Boolean,
    val enemyWardRegenEvery: Int,
    val enemyBossCarapace: Boolean,
    val enemyOpeningFreeze: Int,
    val enemyPromotionRowShift: Int,
    val enemyAffixCount: Int,
    val maxAffixStack: Int,
    val rewardBonusPct: Int,
    val decadeTier: Int = 0,
    val decadeBonusPct: Int = 0,
    val aiJitterPenalty: Double = 0.0,
) {
    val isAscended: Boolean get() = ascensionTier != AscensionTier.NONE
    val isEliteFloor: Boolean get() = !isBoss && floor >= 51
    val decadeLabel: String
        get() = if (decadeTier > 0) "TIER ${decadeTier + 1}" else ""
    val threatRating: Int
        get() = (enemyShieldCount * 2) +
            (enemyKingCount * 4) +
            (enemyThornCount * 3) +
            (enemyExtraPawns * 3) +
            (enemyExtraKnights * 6) +
            (enemyExtraRooks * 7) +
            (enemyAffixCount * 5) +
            (decadeTier * 10) +
            (if (enemyBackstep) 2 else 0) +
            (if (enemyFlyingKing) 4 else 0) +
            (if (enemyEmber) 3 else 0) +
            (if (enemyBossCarapace) 6 else 0) +
            (enemyOpeningFreeze * 4)
    val shortBadge: String
        get() = when {
            ascensionTier == AscensionTier.PARAGON && paragonLevel > 1 -> "PARAGON $paragonLevel"
            ascensionTier != AscensionTier.NONE -> ascensionTier.shortLabel
            decadeTier > 0 -> "TIER ${decadeTier + 1}"
            else -> ""
        }
}

object RoguelikeScaling {

    const val ASCENSION_START_FLOOR = 51
    const val HELL_START_FLOOR = 100
    const val VALHALLA_START_FLOOR = 300

    fun realmForFloor(floor: Int): RogueRealm = when {
        floor >= VALHALLA_START_FLOOR -> RogueRealm.VALHALLA
        floor >= HELL_START_FLOOR -> RogueRealm.HELL
        else -> RogueRealm.TOWER
    }

    fun hellDepthFor(floor: Int): Int =
        if (floor < HELL_START_FLOOR) 0 else (floor - HELL_START_FLOOR) + 1

    fun valhallaHallFor(floor: Int): Int =
        if (floor < VALHALLA_START_FLOOR) 0 else (floor - VALHALLA_START_FLOOR) + 1

    fun transitionKindFor(fromFloor: Int, toFloor: Int): RealmTransitionKind = when {
        fromFloor < HELL_START_FLOOR && toFloor >= HELL_START_FLOOR && toFloor < VALHALLA_START_FLOOR ->
            RealmTransitionKind.TOWER_COLLAPSE
        fromFloor < VALHALLA_START_FLOOR && toFloor >= VALHALLA_START_FLOOR ->
            RealmTransitionKind.VALHALLA_PORTAL
        toFloor >= VALHALLA_START_FLOOR ->
            RealmTransitionKind.VALHALLA_MARCH
        toFloor >= HELL_START_FLOOR ->
            RealmTransitionKind.HELL_DESCENT
        else ->
            RealmTransitionKind.TOWER_ASCENT
    }

    fun tierForFloor(floor: Int): AscensionTier = when {
        floor >= 100 -> AscensionTier.PARAGON
        floor >= 81 -> AscensionTier.ASCENSION_III
        floor >= 66 -> AscensionTier.ASCENSION_II
        floor >= 51 -> AscensionTier.ASCENSION_I
        else -> AscensionTier.NONE
    }

    fun paragonLevelFor(floor: Int): Int =
        if (floor < 100) 0 else 1 + (floor - 100) / 10

    fun ascensionRewardBonusPct(floor: Int): Int {
        val tier = tierForFloor(floor)
        if (tier == AscensionTier.NONE) return 0
        val paragonExtra = if (tier == AscensionTier.PARAGON) (paragonLevelFor(floor) - 1) * 20 else 0
        return tier.baseRewardBonusPct + paragonExtra
    }

    fun forFloor(floor: Int): FloorDifficulty {
        val safeFloor = floor.coerceAtLeast(1)
        val isBoss = CheckersEngine.isBossFloor(safeFloor)
        val tier = tierForFloor(safeFloor)
        val paragon = paragonLevelFor(safeFloor)
        val post50Steps = (safeFloor - 50).coerceAtLeast(0)
        val decadeTier = safeFloor / 10
        val decadeBonusPct = decadeTier * 5

        // Smooth base curve PLUS a crisp escalation step every 10 floors (10, 20, 30, ...)
        val baseShields = when {
            safeFloor <= 2 -> 0
            safeFloor in 3..4 -> 1
            safeFloor in 5..6 -> 2
            safeFloor in 7..9 -> 3
            safeFloor in 10..12 -> 4
            safeFloor in 13..15 -> 5
            safeFloor <= 50 -> (5 + (safeFloor - 15) / 3).coerceAtMost(8)
            else -> (8 + (post50Steps + 2) / 4).coerceAtMost(18)
        }
        val shieldCount = (baseShields + decadeTier).coerceAtMost(28)

        val baseKings = when {
            safeFloor <= 4 -> 0
            safeFloor in 5..8 -> 1
            safeFloor in 9..13 -> 2
            safeFloor <= 50 -> (2 + (safeFloor - 13) / 4).coerceAtMost(4)
            else -> (4 + (post50Steps + 4) / 10).coerceAtMost(8)
        }
        val kingCount = (baseKings + decadeTier / 2).coerceAtMost(12)

        val baseThorns = when {
            safeFloor <= 5 -> 0
            safeFloor in 6..9 -> 1
            safeFloor in 10..13 -> 2
            safeFloor <= 50 -> (2 + (safeFloor - 13) / 3).coerceAtMost(5)
            else -> (5 + (post50Steps + 3) / 8).coerceAtMost(10)
        }
        val thornCount = (baseThorns + (decadeTier + 1) / 2).coerceAtMost(14)

        val extraPawns = when {
            safeFloor < 30 -> 0
            safeFloor < 40 -> 1
            safeFloor < 51 -> 1
            safeFloor <= 64 -> 2
            safeFloor <= 79 -> 3
            safeFloor <= 99 -> 4
            else -> (4 + ((safeFloor - 100) / 10)).coerceAtMost(8)
        }

        val extraKnights = when {
            safeFloor <= 54 -> 0
            safeFloor <= 79 -> 1
            isBoss || safeFloor >= 90 -> (2 + ((safeFloor - 90) / 20).coerceAtLeast(0)).coerceAtMost(4)
            else -> 1
        }

        val extraRooks = when {
            safeFloor <= 64 -> 0
            safeFloor <= 89 -> 1
            isBoss || safeFloor >= 100 -> (2 + ((safeFloor - 100) / 20).coerceAtLeast(0)).coerceAtMost(4)
            else -> 1
        }

        val affixCount = when {
            isBoss && safeFloor <= 50 -> ((safeFloor / 5) + 1).coerceIn(2, 4)
            isBoss && safeFloor <= 65 -> 5
            isBoss && safeFloor <= 85 -> 6
            isBoss && safeFloor <= 100 -> 7
            isBoss -> (7 + (paragon - 1).coerceAtMost(3)).coerceAtMost(10)
            safeFloor <= 50 -> 0
            safeFloor <= 65 -> 1
            safeFloor <= 80 -> 2
            safeFloor <= 99 -> 3
            else -> (4 + ((safeFloor - 100) / 20)).coerceAtMost(6)
        }

        val maxAffixStack = when {
            safeFloor >= 100 -> 3
            safeFloor >= 75 -> 2
            else -> 1
        }

        val openingFreeze = when {
            safeFloor >= 85 && isBoss -> 2
            safeFloor >= 55 && isBoss -> 1
            safeFloor >= 70 -> 1
            else -> 0
        }

        val wardRegenEvery = when {
            safeFloor >= 100 -> 3
            safeFloor >= 75 -> 4
            safeFloor >= 40 && isBoss -> 5
            else -> 0
        }

        return FloorDifficulty(
            floor = safeFloor,
            isBoss = isBoss,
            ascensionTier = tier,
            paragonLevel = paragon,
            enemyShieldCount = shieldCount,
            enemyKingCount = kingCount,
            enemyThornCount = thornCount,
            enemyExtraPawns = extraPawns,
            enemyExtraKnights = extraKnights,
            enemyExtraRooks = extraRooks,
            enemyBackstep = safeFloor >= 9,
            enemyFlyingKing = safeFloor >= 12,
            enemyLeapFriendly = safeFloor >= 51,
            enemyEmber = safeFloor >= 15,
            enemyEmberAllPieces = safeFloor >= 75 || (isBoss && safeFloor >= 60),
            enemyCrownWard = safeFloor >= 55,
            enemyCrownSummon = safeFloor >= 70 && (isBoss || safeFloor >= 80),
            enemyFrostOnKingCapture = safeFloor >= 70,
            enemyWardRegenEvery = wardRegenEvery,
            enemyBossCarapace = (isBoss && safeFloor >= 55) || safeFloor >= 66,
            enemyOpeningFreeze = openingFreeze,
            enemyPromotionRowShift = if (safeFloor >= 100) 1 else 0,
            enemyAffixCount = affixCount,
            maxAffixStack = maxAffixStack,
            rewardBonusPct = ascensionRewardBonusPct(safeFloor),
            decadeTier = decadeTier,
            decadeBonusPct = decadeBonusPct,
            aiJitterPenalty = (decadeTier * 0.04).coerceAtMost(0.30),
        )
    }

    /**
     * Wave 2 escalation profile for milestone boss floors (10, 20, 30, ...).
     * Layers slightly tougher defenses, an extra promoted King, +1 extra boss affix,
     * and bonus pawns on top of the floor's base boss profile.
     */
    fun wave2ForFloor(floor: Int): FloorDifficulty {
        val base = forFloor(floor)
        return base.copy(
            isBoss = true,
            enemyShieldCount = (base.enemyShieldCount + 2).coerceAtMost(30),
            enemyKingCount = (base.enemyKingCount + 1).coerceAtMost(14),
            enemyThornCount = (base.enemyThornCount + 1).coerceAtMost(16),
            enemyExtraPawns = (base.enemyExtraPawns + 1).coerceAtMost(9),
            enemyAffixCount = (base.enemyAffixCount + 1).coerceAtMost(11),
            aiJitterPenalty = (base.aiJitterPenalty + 0.05).coerceAtMost(0.35),
        )
    }

    /**
     * Maximum extra search extension (capture quiescence plies) on top of base depth.
     * Escalates every 10 floors starting at Floor 10 while capping safely for mobile performance.
     */
    fun aiQuiescenceBudget(floor: Int, boardSize: Int): Pair<Int, Int> {
        val decadeTier = floor.coerceAtLeast(1) / 10
        val maxExtPlies = when {
            boardSize >= 12 -> 0
            floor >= 80 -> 3
            floor >= 50 -> 2
            floor >= 20 -> 1
            else -> 0
        }
        val maxNodes = when {
            boardSize >= 11 -> (2_500 + decadeTier * 200).coerceAtMost(4_500)
            floor >= 20 -> (2_200 + decadeTier * 700).coerceAtMost(9_500)
            floor >= 10 -> 1_800
            else -> 0
        }
        return maxExtPlies to maxNodes
    }

    fun floorTitle(floor: Int): String = when {
        floor == 5 -> "BOSS • Iron Sovereign"
        floor == 10 -> "BOSS • Hollow Archon"
        floor == 15 -> "BOSS • Obsidian Emperor"
        floor == 25 -> "BOSS • Dusk Regent"
        floor == 50 -> "BOSS • Crypt Monarch"
        floor == 55 -> "ASC I • Risen Paladin"
        floor == 60 -> "ASC I • Rose Inquisitor"
        floor == 65 -> "ASC I • Sanctum Warden"
        floor == 70 -> "ASC II • Eclipse Duchess"
        floor == 75 -> "ASC II • Ash Valkyrie"
        floor == 80 -> "ASC II • Citadel Sovereign"
        floor == 85 -> "ASC III • Crimson Seraph"
        floor == 90 -> "ASC III • Abyssal Matriarch"
        floor == 95 -> "ASC III • Night Empress"
        floor == 100 -> "COLLAPSE • Brimstone Warden"
        floor == 300 -> "PORTAL • Einherjar Sovereign"
        CheckersEngine.isBossFloor(floor) && floor >= VALHALLA_START_FLOOR ->
            "VALHALLA • Valkyrie Lord ${valhallaHallFor(floor)}"
        CheckersEngine.isBossFloor(floor) && floor > HELL_START_FLOOR ->
            "HELL • Archdevil ${hellDepthFor(floor)}"
        CheckersEngine.isBossFloor(floor) -> "BOSS • Dread Lord $floor"
        floor == 1 -> "Crypt Acolyte"
        floor == 2 -> "Iron Bellringer"
        floor == 3 -> "Ash Confessor"
        floor == 4 -> "Obsidian Knight"
        floor == 6 -> "Candle Warden"
        floor == 7 -> "Lantern Lancer"
        floor == 8 -> "Vesper Sovereign"
        floor == 9 -> "Ashen Inquisitor"
        floor >= VALHALLA_START_FLOOR -> "Einherjar Hall ${valhallaHallFor(floor)}"
        floor >= HELL_START_FLOOR -> "Infernal Depth ${hellDepthFor(floor)}"
        floor >= 81 -> "Abyssal Knight $floor"
        floor >= 66 -> "Eclipse Sentinel $floor"
        floor >= 51 -> "Risen Vanguard $floor"
        else -> "Crypt Warden $floor"
    }

    fun floorAffixSummary(floor: Int, rolledAffixCount: Int = 0): String {
        val diff = forFloor(floor)
        val affixNum = if (rolledAffixCount > 0) rolledAffixCount else diff.enemyAffixCount
        return when {
            diff.isBoss && diff.isAscended -> buildString {
                append(diff.shortBadge)
                append(" • BOSS • ")
                append(affixNum)
                append(" Relics")
                if (diff.enemyBossCarapace) append(" • Carapace")
                if (diff.enemyOpeningFreeze > 0) append(" • Chill ${diff.enemyOpeningFreeze}")
                if (diff.enemyExtraKnights > 0 || diff.enemyExtraRooks > 0) {
                    append(" • ")
                    val chess = buildList {
                        if (diff.enemyExtraKnights > 0) add("${diff.enemyExtraKnights}N")
                        if (diff.enemyExtraRooks > 0) add("${diff.enemyExtraRooks}R")
                    }.joinToString("/")
                    append(chess)
                }
            }
            diff.isBoss -> buildString {
                if (diff.decadeLabel.isNotEmpty()) append("${diff.decadeLabel} • ")
                append("BOSS • Rolled $affixNum NPC Relics")
            }
            diff.isAscended -> buildString {
                append(diff.shortBadge)
                if (diff.decadeLabel.isNotEmpty()) append(" • ${diff.decadeLabel}")
                append(" • ")
                append(affixNum)
                append(" Affix")
                if (affixNum != 1) append("es")
                if (diff.enemyBossCarapace) append(" • Carapace")
                if (diff.enemyWardRegenEvery > 0) append(" • Regen/${diff.enemyWardRegenEvery}")
                else if (diff.enemyFrostOnKingCapture) append(" • Frost")
                else if (diff.enemyCrownWard) append(" • Crown Ward")
            }
            floor <= 2 -> "Unwarded crypt guard"
            floor in 3..4 -> "Foe: 1 Warden"
            floor in 6..7 -> "Foe: 2-3 Wardens • 1 Regent"
            floor in 8..9 -> "Foe: 3 Wardens • 1-2 Regents • Backstep"
            floor in 11..14 -> "${diff.decadeLabel} • ${diff.enemyShieldCount} Wards • ${diff.enemyKingCount} Regents • Thorns"
            else -> buildString {
                if (diff.decadeLabel.isNotEmpty()) append("${diff.decadeLabel} • ")
                append("Foe: ${diff.enemyShieldCount} Wards • ${diff.enemyKingCount} Regents • Pyre")
            }
        }
    }
}
