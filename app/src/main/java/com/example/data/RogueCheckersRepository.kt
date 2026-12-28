package com.example.data

import com.example.game.GameMode
import kotlinx.coroutines.flow.Flow

/**
 * Shared contract for player profile, cosmetics, match history, and personal-best storage.
 * Implemented by [LocalGameRepository] for the standalone offline edition.
 */
interface RogueCheckersRepository {
    fun observeProfile(userId: String): Flow<UserProfile?>

    suspend fun ensureProfile(userId: String, initialDisplayName: String?): Result<UserProfile>

    suspend fun updateDisplayName(newName: String): Result<Unit>

    suspend fun deleteAccountData(): Result<Unit>

    suspend fun unlockAndEquipBoardSkin(
        skinId: String,
        costCoins: Long,
        currentProfile: UserProfile,
        alreadyUnlocked: Boolean,
    ): Result<Unit>

    suspend fun unlockAndEquipPieceSkin(
        skinId: String,
        costCoins: Long,
        currentProfile: UserProfile,
        alreadyUnlocked: Boolean,
    ): Result<Unit>

    suspend fun grantAchievementSkins(
        boardSkinIds: List<String>,
        pieceSkinIds: List<String>,
        currentProfile: UserProfile,
    ): Result<Unit>

    suspend fun spendCoins(
        costCoins: Long,
        currentProfile: UserProfile,
    ): Result<Unit>

    suspend fun grantCoins(
        amountCoins: Long,
    ): Result<Unit>

    suspend fun recordMatchResult(
        mode: GameMode,
        won: Boolean,
        draw: Boolean,
        score: Long,
        floor: Long,
        coinsEarned: Long,
        captures: Long,
        profile: UserProfile,
    ): Result<Unit>

    fun observeLeaderboard(mode: GameMode): Flow<List<LeaderboardEntry>>

    fun observeRecentMatches(userId: String): Flow<List<MatchRecord>>
}
