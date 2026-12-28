package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.game.GameMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/**
 * Purely device-local implementation of [RogueCheckersRepository] used for the standalone
 * offline edition (no Google Sign-In, Firebase Auth, Firestore, or network required).
 */
class LocalGameRepository(
    context: Context,
    private val localUserId: String = DEFAULT_USER_ID,
) : RogueCheckersRepository {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()

    private val profileFlow = MutableStateFlow(loadProfileOrNull() ?: defaultProfile())
    private val matchesFlow = MutableStateFlow(loadMatches())
    private val leaderboardFlow = MutableStateFlow(loadLeaderboards())

    private fun sanitizeDisplayName(raw: String?): String {
        val cleaned = (raw ?: DEFAULT_NAME)
            .substringBefore("@")
            .trim()
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .take(40)
        return cleaned.ifBlank { DEFAULT_NAME }
    }

    private fun defaultProfile(displayName: String = DEFAULT_NAME): UserProfile = UserProfile(
        id = localUserId,
        userId = localUserId,
        displayName = sanitizeDisplayName(displayName),
        coins = INITIAL_COINS,
        bestRogueScore = 0L,
        bestRogueFloor = 0L,
        totalWins = 0L,
        totalGames = 0L,
        unlockedBoardSkins = listOf(DEFAULT_BOARD_SKIN),
        unlockedPieceSkins = listOf(DEFAULT_PIECE_SKIN),
        equippedBoardSkin = DEFAULT_BOARD_SKIN,
        equippedPieceSkin = DEFAULT_PIECE_SKIN,
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis(),
    )

    override fun observeProfile(userId: String): Flow<UserProfile?> =
        profileFlow.asStateFlow()

    override suspend fun ensureProfile(userId: String, initialDisplayName: String?): Result<UserProfile> {
        return synchronized(lock) {
            val existing = loadProfileOrNull()
            val profile = existing ?: defaultProfile(initialDisplayName ?: DEFAULT_NAME).also {
                saveProfileLocked(it)
            }
            profileFlow.value = profile
            Result.success(profile)
        }
    }

    override suspend fun updateDisplayName(newName: String): Result<Unit> {
        return runCatching {
            val safeName = sanitizeDisplayName(newName)
            require(safeName.length in 1..40) { "Display name must be 1 to 40 characters." }
            synchronized(lock) {
                val updated = profileFlow.value.copy(
                    displayName = safeName,
                    updatedAt = System.currentTimeMillis(),
                )
                saveProfileLocked(updated)
                profileFlow.value = updated

                // Keep personal-best leaderboard entries in sync with the updated title.
                val updatedBoards = leaderboardFlow.value.mapValues { (_, entry) ->
                    entry.copy(displayName = safeName, updatedAt = System.currentTimeMillis())
                }
                saveLeaderboardsLocked(updatedBoards)
                leaderboardFlow.value = updatedBoards
            }
        }
    }

    override suspend fun deleteAccountData(): Result<Unit> {
        return runCatching {
            synchronized(lock) {
                prefs.edit(commit = true) {
                    remove(KEY_PROFILE)
                    remove(KEY_MATCHES)
                    remove(KEY_LEADERBOARDS)
                }
                val fresh = defaultProfile()
                saveProfileLocked(fresh)
                profileFlow.value = fresh
                matchesFlow.value = emptyList()
                leaderboardFlow.value = emptyMap()
            }
        }
    }

    fun reloadFromDisk() {
        synchronized(lock) {
            profileFlow.value = loadProfileOrNull() ?: defaultProfile()
            matchesFlow.value = loadMatches()
            leaderboardFlow.value = loadLeaderboards()
        }
    }

    override suspend fun unlockAndEquipBoardSkin(
        skinId: String,
        costCoins: Long,
        currentProfile: UserProfile,
        alreadyUnlocked: Boolean,
    ): Result<Unit> {
        return runCatching {
            require(skinId.isNotBlank() && skinId.length <= 40) { "Invalid board skin ID." }
            synchronized(lock) {
                val latest = profileFlow.value
                val isUnlocked = alreadyUnlocked || skinId in latest.unlockedBoardSkins
                val updatedUnlocked = if (isUnlocked) {
                    latest.unlockedBoardSkins
                } else {
                    check(latest.coins >= costCoins) { "Not enough coins." }
                    (latest.unlockedBoardSkins + skinId).distinct().take(20)
                }
                val newCoins = if (isUnlocked) latest.coins else (latest.coins - costCoins).coerceAtLeast(0L)
                val updated = latest.copy(
                    coins = newCoins,
                    unlockedBoardSkins = updatedUnlocked,
                    equippedBoardSkin = skinId,
                    updatedAt = System.currentTimeMillis(),
                )
                saveProfileLocked(updated)
                profileFlow.value = updated
            }
        }
    }

    override suspend fun unlockAndEquipPieceSkin(
        skinId: String,
        costCoins: Long,
        currentProfile: UserProfile,
        alreadyUnlocked: Boolean,
    ): Result<Unit> {
        return runCatching {
            require(skinId.isNotBlank() && skinId.length <= 40) { "Invalid piece skin ID." }
            synchronized(lock) {
                val latest = profileFlow.value
                val isUnlocked = alreadyUnlocked || skinId in latest.unlockedPieceSkins
                val updatedUnlocked = if (isUnlocked) {
                    latest.unlockedPieceSkins
                } else {
                    check(latest.coins >= costCoins) { "Not enough coins." }
                    (latest.unlockedPieceSkins + skinId).distinct().take(20)
                }
                val newCoins = if (isUnlocked) latest.coins else (latest.coins - costCoins).coerceAtLeast(0L)
                val updated = latest.copy(
                    coins = newCoins,
                    unlockedPieceSkins = updatedUnlocked,
                    equippedPieceSkin = skinId,
                    updatedAt = System.currentTimeMillis(),
                )
                saveProfileLocked(updated)
                profileFlow.value = updated
            }
        }
    }

    override suspend fun grantAchievementSkins(
        boardSkinIds: List<String>,
        pieceSkinIds: List<String>,
        currentProfile: UserProfile,
    ): Result<Unit> {
        if (boardSkinIds.isEmpty() && pieceSkinIds.isEmpty()) return Result.success(Unit)
        return runCatching {
            synchronized(lock) {
                val latest = profileFlow.value
                val updatedBoards = if (boardSkinIds.isNotEmpty()) {
                    (latest.unlockedBoardSkins + boardSkinIds).distinct().take(20)
                } else {
                    latest.unlockedBoardSkins
                }
                val updatedPieces = if (pieceSkinIds.isNotEmpty()) {
                    (latest.unlockedPieceSkins + pieceSkinIds).distinct().take(20)
                } else {
                    latest.unlockedPieceSkins
                }
                val updated = latest.copy(
                    unlockedBoardSkins = updatedBoards,
                    unlockedPieceSkins = updatedPieces,
                    updatedAt = System.currentTimeMillis(),
                )
                saveProfileLocked(updated)
                profileFlow.value = updated
            }
        }
    }

    override suspend fun spendCoins(
        costCoins: Long,
        currentProfile: UserProfile,
    ): Result<Unit> {
        return runCatching {
            require(costCoins >= 0L) { "Invalid cost." }
            synchronized(lock) {
                val latest = profileFlow.value
                check(latest.coins >= costCoins) { "Not enough coins." }
                val updated = latest.copy(
                    coins = (latest.coins - costCoins).coerceAtLeast(0L),
                    updatedAt = System.currentTimeMillis(),
                )
                saveProfileLocked(updated)
                profileFlow.value = updated
            }
        }
    }

    override suspend fun grantCoins(amountCoins: Long): Result<Unit> {
        return runCatching {
            require(amountCoins >= 0L) { "Invalid coin amount." }
            if (amountCoins == 0L) return@runCatching
            synchronized(lock) {
                val latest = profileFlow.value
                val updated = latest.copy(
                    coins = (latest.coins + amountCoins).coerceAtMost(999_999_999L),
                    updatedAt = System.currentTimeMillis(),
                )
                saveProfileLocked(updated)
                profileFlow.value = updated
            }
        }
    }

    override suspend fun recordMatchResult(
        mode: GameMode,
        won: Boolean,
        draw: Boolean,
        score: Long,
        floor: Long,
        coinsEarned: Long,
        captures: Long,
        profile: UserProfile,
    ): Result<Unit> {
        return runCatching {
            val clampedScore = score.coerceIn(0L, 10_000_000L)
            val clampedFloor = floor.coerceIn(0L, 1_000L)
            val clampedCoins = coinsEarned.coerceIn(0L, 100_000L)
            val clampedCaptures = captures.coerceIn(0L, 1_000L)
            val outcomeStr = when {
                won -> "WIN"
                draw -> "DRAW"
                else -> "LOSS"
            }
            val now = System.currentTimeMillis()

            synchronized(lock) {
                val latest = profileFlow.value
                val newBestScore = if (mode == GameMode.ROGUELIKE) {
                    maxOf(latest.bestRogueScore, clampedScore)
                } else {
                    latest.bestRogueScore
                }
                val newBestFloor = if (mode == GameMode.ROGUELIKE) {
                    maxOf(latest.bestRogueFloor, clampedFloor)
                } else {
                    latest.bestRogueFloor
                }
                val updatedProfile = latest.copy(
                    coins = (latest.coins + clampedCoins).coerceIn(0L, 10_000_000L),
                    bestRogueScore = newBestScore,
                    bestRogueFloor = newBestFloor,
                    totalWins = (latest.totalWins + if (won) 1L else 0L).coerceAtMost(1_000_000L),
                    totalGames = (latest.totalGames + 1L).coerceAtMost(1_000_000L),
                    updatedAt = now,
                )
                saveProfileLocked(updatedProfile)
                profileFlow.value = updatedProfile

                val newMatch = MatchRecord(
                    id = "local_${System.currentTimeMillis()}",
                    userId = localUserId,
                    mode = mode.apiKey,
                    outcome = outcomeStr,
                    score = clampedScore,
                    floor = clampedFloor,
                    coinsEarned = clampedCoins,
                    captures = clampedCaptures,
                    createdAt = now,
                )
                val updatedMatches = (listOf(newMatch) + matchesFlow.value).take(MAX_MATCHES)
                saveMatchesLocked(updatedMatches)
                matchesFlow.value = updatedMatches

                if (mode.isRanked && (clampedScore > 0L || won)) {
                    val currentBoards = leaderboardFlow.value.toMutableMap()
                    val prev = currentBoards[mode.apiKey]
                    val safeName = sanitizeDisplayName(updatedProfile.displayName)
                    val nextEntry = if (prev == null) {
                        LeaderboardEntry(
                            id = "${localUserId}_${mode.apiKey}",
                            userId = localUserId,
                            displayName = safeName,
                            mode = mode.apiKey,
                            score = clampedScore,
                            floor = clampedFloor,
                            wins = if (won) 1L else 0L,
                            createdAt = now,
                            updatedAt = now,
                        )
                    } else {
                        prev.copy(
                            displayName = safeName,
                            score = maxOf(prev.score, clampedScore),
                            floor = maxOf(prev.floor, clampedFloor),
                            wins = (prev.wins + if (won) 1L else 0L).coerceAtMost(1_000_000L),
                            updatedAt = now,
                        )
                    }
                    currentBoards[mode.apiKey] = nextEntry
                    saveLeaderboardsLocked(currentBoards)
                    leaderboardFlow.value = currentBoards
                }
            }
        }
    }

    override fun observeLeaderboard(mode: GameMode): Flow<List<LeaderboardEntry>> =
        leaderboardFlow.map { map ->
            val entry = map[mode.apiKey]
            if (entry != null) listOf(entry) else emptyList()
        }

    override fun observeRecentMatches(userId: String): Flow<List<MatchRecord>> =
        matchesFlow.asStateFlow()

    private fun loadProfileOrNull(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val boardSkins = readStringList(obj.optJSONArray("unlockedBoardSkins"))
                .ifEmpty { listOf(DEFAULT_BOARD_SKIN) }
            val pieceSkins = readStringList(obj.optJSONArray("unlockedPieceSkins"))
                .ifEmpty { listOf(DEFAULT_PIECE_SKIN) }
            UserProfile(
                id = localUserId,
                userId = localUserId,
                displayName = sanitizeDisplayName(obj.optString("displayName", DEFAULT_NAME)),
                coins = obj.optLong("coins", INITIAL_COINS).coerceAtLeast(0L),
                bestRogueScore = obj.optLong("bestRogueScore", 0L).coerceAtLeast(0L),
                bestRogueFloor = obj.optLong("bestRogueFloor", 0L).coerceAtLeast(0L),
                totalWins = obj.optLong("totalWins", 0L).coerceAtLeast(0L),
                totalGames = obj.optLong("totalGames", 0L).coerceAtLeast(0L),
                unlockedBoardSkins = boardSkins,
                unlockedPieceSkins = pieceSkins,
                equippedBoardSkin = obj.optString("equippedBoardSkin", DEFAULT_BOARD_SKIN)
                    .ifBlank { DEFAULT_BOARD_SKIN },
                equippedPieceSkin = obj.optString("equippedPieceSkin", DEFAULT_PIECE_SKIN)
                    .ifBlank { DEFAULT_PIECE_SKIN },
                createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
            )
        }.getOrNull()
    }

    private fun saveProfileLocked(profile: UserProfile) {
        val obj = JSONObject().apply {
            put("displayName", profile.displayName)
            put("coins", profile.coins)
            put("bestRogueScore", profile.bestRogueScore)
            put("bestRogueFloor", profile.bestRogueFloor)
            put("totalWins", profile.totalWins)
            put("totalGames", profile.totalGames)
            put("unlockedBoardSkins", JSONArray(profile.unlockedBoardSkins))
            put("unlockedPieceSkins", JSONArray(profile.unlockedPieceSkins))
            put("equippedBoardSkin", profile.equippedBoardSkin)
            put("equippedPieceSkin", profile.equippedPieceSkin)
            put("createdAtMillis", profile.createdAt ?: System.currentTimeMillis())
            put("updatedAtMillis", profile.updatedAt ?: System.currentTimeMillis())
        }
        prefs.edit(commit = true) { putString(KEY_PROFILE, obj.toString()) }
    }

    private fun loadMatches(): List<MatchRecord> {
        val raw = prefs.getString(KEY_MATCHES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        MatchRecord(
                            id = obj.optString("id", "local_$i"),
                            userId = localUserId,
                            mode = obj.optString("mode", GameMode.ROGUELIKE.apiKey),
                            outcome = obj.optString("outcome", "WIN"),
                            score = obj.optLong("score", 0L),
                            floor = obj.optLong("floor", 0L),
                            coinsEarned = obj.optLong("coinsEarned", 0L),
                            captures = obj.optLong("captures", 0L),
                            createdAt = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        )
                    )
                }
            }.take(MAX_MATCHES)
        }.getOrDefault(emptyList())
    }

    private fun saveMatchesLocked(matches: List<MatchRecord>) {
        val arr = JSONArray()
        matches.take(MAX_MATCHES).forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("mode", m.mode)
                    put("outcome", m.outcome)
                    put("score", m.score)
                    put("floor", m.floor)
                    put("coinsEarned", m.coinsEarned)
                    put("captures", m.captures)
                    put("createdAtMillis", m.createdAt ?: System.currentTimeMillis())
                }
            )
        }
        prefs.edit(commit = true) { putString(KEY_MATCHES, arr.toString()) }
    }

    private fun loadLeaderboards(): Map<String, LeaderboardEntry> {
        val raw = prefs.getString(KEY_LEADERBOARDS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, LeaderboardEntry>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val modeKey = keys.next()
                val item = obj.optJSONObject(modeKey) ?: continue
                result[modeKey] = LeaderboardEntry(
                    id = "${localUserId}_$modeKey",
                    userId = localUserId,
                    displayName = sanitizeDisplayName(item.optString("displayName", DEFAULT_NAME)),
                    mode = modeKey,
                    score = item.optLong("score", 0L),
                    floor = item.optLong("floor", 0L),
                    wins = item.optLong("wins", 0L),
                    createdAt = item.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAt = item.optLong("updatedAtMillis", System.currentTimeMillis()),
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun saveLeaderboardsLocked(leaderboards: Map<String, LeaderboardEntry>) {
        val obj = JSONObject()
        leaderboards.forEach { (modeKey, entry) ->
            obj.put(
                modeKey,
                JSONObject().apply {
                    put("displayName", entry.displayName)
                    put("score", entry.score)
                    put("floor", entry.floor)
                    put("wins", entry.wins)
                    put("createdAtMillis", entry.createdAt ?: System.currentTimeMillis())
                    put("updatedAtMillis", entry.updatedAt ?: System.currentTimeMillis())
                },
            )
        }
        prefs.edit(commit = true) { putString(KEY_LEADERBOARDS, obj.toString()) }
    }

    private fun readStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }

    companion object {
        const val DEFAULT_USER_ID = "offline_local"
        private const val PREFS_NAME = "rogue_checkers_offline_v1"
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_MATCHES = "matches_json"
        private const val KEY_LEADERBOARDS = "leaderboards_json"
        private const val DEFAULT_NAME = "Tactician"
        private const val INITIAL_COINS = 150L
        private const val DEFAULT_BOARD_SKIN = "obsidian_slate"
        private const val DEFAULT_PIECE_SKIN = "tournament_disc"
        private const val MAX_MATCHES = 20
    }
}
