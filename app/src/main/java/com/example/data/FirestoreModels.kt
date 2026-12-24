package com.example.data

import androidx.annotation.Keep

@Keep
data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "Tactician",
    val coins: Long = 0L,
    val bestRogueScore: Long = 0L,
    val bestRogueFloor: Long = 0L,
    val totalWins: Long = 0L,
    val totalGames: Long = 0L,
    val unlockedBoardSkins: List<String> = listOf("obsidian_slate"),
    val unlockedPieceSkins: List<String> = listOf("tournament_disc"),
    val equippedBoardSkin: String = "obsidian_slate",
    val equippedPieceSkin: String = "tournament_disc",
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
)

@Keep
data class MatchRecord(
    val id: String = "",
    val userId: String = "",
    val mode: String = "ROGUELIKE",
    val outcome: String = "WIN",
    val score: Long = 0L,
    val floor: Long = 0L,
    val coinsEarned: Long = 0L,
    val captures: Long = 0L,
    val createdAt: Long? = null,
)

@Keep
data class LeaderboardEntry(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "Tactician",
    val mode: String = "ROGUELIKE",
    val score: Long = 0L,
    val floor: Long = 0L,
    val wins: Long = 0L,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
)
