package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "ROGUELIKE",
    val outcome: String = "WIN",
    val score: Long = 0L,
    val floor: Long = 0L,
    val coinsEarned: Long = 0L,
    val captures: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Tactician",
    val mode: String = "ROGUELIKE",
    val score: Long = 0L,
    val floor: Long = 0L,
    val wins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
