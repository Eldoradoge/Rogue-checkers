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
    val durationMs: Long = 2250L,
)
