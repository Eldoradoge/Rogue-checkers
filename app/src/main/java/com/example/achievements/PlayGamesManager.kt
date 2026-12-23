package com.example.achievements

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.UserProfile
import com.example.game.GameMode
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayGamesReadiness(
    val hasValidProjectId: Boolean = false,
    val configuredAchievements: Int = 0,
    val totalAchievements: Int = AchievementCatalog.all.size,
    val configuredLeaderboards: Int = 0,
    val totalLeaderboards: Int = 4,
) {
    val isFullyConfigured: Boolean
        get() = hasValidProjectId &&
            configuredAchievements == totalAchievements &&
            configuredLeaderboards == totalLeaderboards
}

data class PlayGamesStatus(
    val isConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val playerName: String? = null,
    val statusMessage: String = "Checking Google Play Games…",
    val readiness: PlayGamesReadiness = PlayGamesReadiness(),
)

/**
 * Safe, launch-ready wrapper around Google Play Games Services v2.
 * Gracefully degrades while Play Console APP_ID, achievement IDs, or leaderboard IDs
 * remain placeholders, so development builds never crash while keeping full live sync ready.
 */
class PlayGamesManager(context: Context) {

    private val appContext = context.applicationContext
    private val projectId = appContext.getString(R.string.game_services_project_id).trim()
    val isConfigured: Boolean = projectId.length >= 6 &&
        projectId.all { it.isDigit() } &&
        (projectId.toLongOrNull() ?: 0L) > 0L

    private val rankedLeaderboardResMap: Map<GameMode, Int> = mapOf(
        GameMode.ROGUELIKE to R.string.leaderboard_roguelike,
        GameMode.AI_EASY to R.string.leaderboard_ai_easy,
        GameMode.AI_MEDIUM to R.string.leaderboard_ai_medium,
        GameMode.AI_HARD to R.string.leaderboard_ai_hard,
    )

    val readiness: PlayGamesReadiness = PlayGamesReadiness(
        hasValidProjectId = isConfigured,
        configuredAchievements = AchievementCatalog.all.count { isRemoteIdValid(it.playGamesIdRes) },
        totalAchievements = AchievementCatalog.all.size,
        configuredLeaderboards = rankedLeaderboardResMap.values.count { isRemoteIdValid(it) },
        totalLeaderboards = rankedLeaderboardResMap.size,
    )

    private val _status = MutableStateFlow(
        PlayGamesStatus(
            isConfigured = isConfigured,
            isSignedIn = false,
            statusMessage = when {
                readiness.isFullyConfigured -> "Ready to link with Google Play Games"
                isConfigured -> "Play Games linked (${readiness.configuredAchievements}/${readiness.totalAchievements} trophies, ${readiness.configuredLeaderboards}/${readiness.totalLeaderboards} boards mapped)"
                else -> "Add Play Console Games App ID to enable live cloud sync"
            },
            readiness = readiness,
        ),
    )
    val status: StateFlow<PlayGamesStatus> = _status.asStateFlow()

    init {
        if (isConfigured) {
            runCatching {
                PlayGamesSdk.initialize(appContext)
            }.onFailure { err ->
                Log.w(TAG, "PlayGamesSdk.initialize failed", err)
            }
        }
    }

    private fun isRemoteIdValid(resId: Int): Boolean {
        val raw = runCatching { appContext.getString(resId).trim() }.getOrDefault("")
        return raw.isNotEmpty() && !raw.startsWith("REPLACE_")
    }

    private fun remoteLeaderboardId(mode: GameMode): String? {
        val resId = rankedLeaderboardResMap[mode] ?: return null
        val raw = runCatching { appContext.getString(resId).trim() }.getOrDefault("")
        return raw.takeIf { it.isNotEmpty() && !it.startsWith("REPLACE_") }
    }

    fun checkAuth(activity: Activity) {
        if (!isConfigured) return
        runCatching {
            val signInClient = PlayGames.getGamesSignInClient(activity)
            signInClient.isAuthenticated.addOnCompleteListener { task ->
                val authed = task.isSuccessful && task.result?.isAuthenticated == true
                if (authed) {
                    fetchCurrentPlayer(activity)
                } else {
                    _status.value = PlayGamesStatus(
                        isConfigured = true,
                        isSignedIn = false,
                        statusMessage = "Tap Link Account to sign in with Google Play Games",
                        readiness = readiness,
                    )
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Play Games auth check failed", err)
        }
    }

    fun signIn(activity: Activity, onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        if (!isConfigured) {
            onComplete(false, "Play Games ID not yet configured in Play Console.")
            return
        }
        runCatching {
            PlayGames.getGamesSignInClient(activity).signIn().addOnCompleteListener { task ->
                val authed = task.isSuccessful && task.result?.isAuthenticated == true
                if (authed) {
                    fetchCurrentPlayer(activity)
                    onComplete(true, "Linked with Google Play Games!")
                } else {
                    _status.value = PlayGamesStatus(
                        isConfigured = true,
                        isSignedIn = false,
                        statusMessage = "Could not sign in to Google Play Games",
                        readiness = readiness,
                    )
                    onComplete(false, "Sign-in cancelled or unavailable.")
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Play Games sign-in failed", err)
            onComplete(false, err.message ?: "Play Games sign-in unavailable.")
        }
    }

    fun unlockAchievement(activity: Activity?, achievement: AchievementDef): Boolean {
        if (!isConfigured || activity == null || !_status.value.isSignedIn) return false
        val remoteId = appContext.getString(achievement.playGamesIdRes).trim()
        if (remoteId.isEmpty() || remoteId.startsWith("REPLACE_")) return false
        return runCatching {
            PlayGames.getAchievementsClient(activity).unlock(remoteId)
            true
        }.onFailure { err ->
            Log.w(TAG, "Failed to sync achievement ${achievement.id} to Play Games", err)
        }.getOrDefault(false)
    }

    /**
     * Unlocks all locally earned achievements whose Play Games IDs are configured.
     * Returns the number of achievements actually submitted to Play Games.
     */
    fun syncAllUnlocked(activity: Activity?, unlockedIds: Set<String>): Int {
        if (!isConfigured || activity == null || !_status.value.isSignedIn) return 0
        var syncedCount = 0
        unlockedIds.forEach { id ->
            val def = AchievementCatalog.getById(id) ?: return@forEach
            if (unlockAchievement(activity, def)) syncedCount++
        }
        return syncedCount
    }

    fun submitScore(activity: Activity?, mode: GameMode, score: Long): Boolean {
        if (!isConfigured || activity == null || !_status.value.isSignedIn) return false
        if (!mode.isRanked || score <= 0L) return false
        val remoteId = remoteLeaderboardId(mode) ?: return false
        return runCatching {
            PlayGames.getLeaderboardsClient(activity).submitScore(remoteId, score)
            true
        }.onFailure { err ->
            Log.w(TAG, "Failed to submit score for ${mode.apiKey} to Play Games", err)
        }.getOrDefault(false)
    }

    fun syncBestScores(activity: Activity?, profile: UserProfile): Int {
        if (!isConfigured || activity == null || !_status.value.isSignedIn) return 0
        var count = 0
        if (profile.bestRogueScore > 0L && submitScore(activity, GameMode.ROGUELIKE, profile.bestRogueScore)) {
            count++
        }
        return count
    }

    fun openAchievementsUi(activity: Activity, onUnavailable: (String) -> Unit) {
        if (!isConfigured) {
            onUnavailable("Link your Play Console Games App ID to open the native Play Games overlay.")
            return
        }
        if (!_status.value.isSignedIn) {
            signIn(activity) { ok, msg ->
                if (ok) openAchievementsUi(activity, onUnavailable)
                else onUnavailable(msg)
            }
            return
        }
        runCatching {
            PlayGames.getAchievementsClient(activity).achievementsIntent
                .addOnSuccessListener { intent ->
                    runCatching { activity.startActivity(intent) }
                        .onFailure { onUnavailable("Could not launch Play Games Achievements.") }
                }
                .addOnFailureListener {
                    onUnavailable("Play Games Achievements overlay unavailable on this device.")
                }
        }.onFailure {
            onUnavailable("Play Games Achievements overlay unavailable.")
        }
    }

    fun openLeaderboardUi(
        activity: Activity,
        mode: GameMode? = null,
        onUnavailable: (String) -> Unit,
    ) {
        if (!isConfigured) {
            onUnavailable("Link your Play Console Games App ID to open Play Games Leaderboards.")
            return
        }
        if (!_status.value.isSignedIn) {
            signIn(activity) { ok, msg ->
                if (ok) openLeaderboardUi(activity, mode, onUnavailable)
                else onUnavailable(msg)
            }
            return
        }
        runCatching {
            val client = PlayGames.getLeaderboardsClient(activity)
            val remoteId = mode?.let(::remoteLeaderboardId)
            val task = if (remoteId != null) {
                client.getLeaderboardIntent(remoteId)
            } else {
                client.allLeaderboardsIntent
            }
            task.addOnSuccessListener { intent ->
                runCatching { activity.startActivity(intent) }
                    .onFailure { onUnavailable("Could not launch Play Games Leaderboards.") }
            }.addOnFailureListener {
                onUnavailable("Play Games Leaderboards overlay unavailable on this device.")
            }
        }.onFailure {
            onUnavailable("Play Games Leaderboards overlay unavailable.")
        }
    }

    private fun fetchCurrentPlayer(activity: Activity) {
        runCatching {
            PlayGames.getPlayersClient(activity).currentPlayer
                .addOnSuccessListener { player ->
                    _status.value = PlayGamesStatus(
                        isConfigured = true,
                        isSignedIn = true,
                        playerName = player.displayName,
                        statusMessage = "Synced as ${player.displayName}",
                        readiness = readiness,
                    )
                }
                .addOnFailureListener {
                    _status.value = PlayGamesStatus(
                        isConfigured = true,
                        isSignedIn = true,
                        statusMessage = "Linked to Google Play Games",
                        readiness = readiness,
                    )
                }
        }
    }

    private companion object {
        const val TAG = "PlayGamesManager"
    }
}
