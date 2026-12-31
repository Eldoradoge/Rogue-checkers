package com.example.game

/**
 * Represents an animated "Climb the Tower" transition shown between Roguelike floors
 * when the player selects a modifier at the Altar and ascends to the next level.
 */
data class TowerClimbEvent(
    val id: Long,
    val fromFloor: Int,
    val toFloor: Int,
    val floorTitle: String,
    val isBossFloor: Boolean,
    val ascensionLabel: String,
    val synergyUnlocked: String? = null,
    val difficultyLabel: String = "Knight",
    val decadeTier: Int = 0,
    val decadeBonusPct: Int = 0,
    val realm: RogueRealm = RogueRealm.TOWER,
    val transitionKind: RealmTransitionKind = RealmTransitionKind.TOWER_ASCENT,
    val durationMs: Long = 2250L,
)

/**
 * Animated phase-change banner and zoom-out cue triggered on every 10th Roguelike floor
 * when Wave 1 is cleared and the arena expands for Boss Wave 2.
 */
data class BossWaveTransitionEvent(
    val id: Long,
    val floor: Int,
    val fromBoardSize: Int,
    val toBoardSize: Int,
    val extraAffixName: String? = null,
    val reinforcementsAdded: Int = 0,
    val durationMs: Long = 2200L,
)
