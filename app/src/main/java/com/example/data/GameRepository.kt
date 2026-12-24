package com.example.data

import com.example.game.GameMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : RogueCheckersRepository {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun sanitizeDisplayName(raw: String?): String {
        val cleaned = (raw ?: "Tactician")
            .substringBefore("@")
            .trim()
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .take(40)
        return cleaned.ifBlank { "Tactician" }
    }

    override fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureProfile(userId: String, initialDisplayName: String?): Result<UserProfile> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (existing != null) return Result.success(existing)
            }
            val safeName = sanitizeDisplayName(initialDisplayName)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "coins" to 150L,
                "bestRogueScore" to 0L,
                "bestRogueFloor" to 0L,
                "totalWins" to 0L,
                "totalGames" to 0L,
                "unlockedBoardSkins" to listOf("obsidian_slate"),
                "unlockedPieceSkins" to listOf("tournament_disc"),
                "equippedBoardSkin" to "obsidian_slate",
                "equippedPieceSkin" to "tournament_disc",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                    coins = 150L,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateDisplayName(newName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = sanitizeDisplayName(newName)
            require(safeName.length in 1..40) { "Display name must be 1 to 40 characters." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // Keep existing public leaderboard rows in sync with the player's new title
            val rankedModes = GameMode.entries.filter { it.isRanked }
            for (mode in rankedModes) {
                val lbRef = db.collection("leaderboard").document("${uid}_${mode.apiKey}")
                val lbSnap = lbRef.get().await()
                if (lbSnap.exists()) {
                    lbRef.update(
                        mapOf(
                            "displayName" to safeName,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes the signed-in user's Firestore match history, leaderboard entries,
     * user profile document, and Firebase Auth account (required by Google Play Data Safety policy).
     */
    override suspend fun deleteAccountData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)

            // 1. Delete all match history subcollection documents in safe batches
            val matchesRef = userRef.collection("matches")
            docPath = matchesRef.path
            while (true) {
                val batchSnap = matchesRef.limit(200).get().await()
                if (batchSnap.isEmpty) break
                val batch = db.batch()
                batchSnap.documents.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }

            // 2. Delete existing ranked leaderboard entries (check exists first to satisfy owner rule)
            val rankedModes = GameMode.entries.filter { it.isRanked }
            for (mode in rankedModes) {
                val lbRef = db.collection("leaderboard").document("${uid}_${mode.apiKey}")
                docPath = lbRef.path
                val snap = lbRef.get().await()
                if (snap.exists()) {
                    lbRef.delete().await()
                }
            }

            // 3. Delete private profile document
            docPath = userRef.path
            val profileSnap = userRef.get().await()
            if (profileSnap.exists()) {
                userRef.delete().await()
            }

            // 4. Delete Firebase Auth identity
            val currentUser = auth.currentUser
            if (currentUser != null) {
                currentUser.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(
                IllegalStateException(
                    "Your cloud game data was deleted. Please sign out, sign back in, and tap Delete Account again to remove the sign-in link."
                )
            )
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun unlockAndEquipBoardSkin(
        skinId: String,
        costCoins: Long,
        currentProfile: UserProfile,
        alreadyUnlocked: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(skinId.isNotBlank() && skinId.length <= 40) { "Invalid board skin ID." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updatedUnlocked = if (alreadyUnlocked) {
                currentProfile.unlockedBoardSkins
            } else {
                check(currentProfile.coins >= costCoins) { "Not enough coins." }
                (currentProfile.unlockedBoardSkins + skinId).distinct().take(20)
            }
            val newCoins = if (alreadyUnlocked) currentProfile.coins else (currentProfile.coins - costCoins).coerceAtLeast(0L)
            docRef.update(
                mapOf(
                    "coins" to newCoins,
                    "unlockedBoardSkins" to updatedUnlocked,
                    "equippedBoardSkin" to skinId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun unlockAndEquipPieceSkin(
        skinId: String,
        costCoins: Long,
        currentProfile: UserProfile,
        alreadyUnlocked: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(skinId.isNotBlank() && skinId.length <= 40) { "Invalid piece skin ID." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updatedUnlocked = if (alreadyUnlocked) {
                currentProfile.unlockedPieceSkins
            } else {
                check(currentProfile.coins >= costCoins) { "Not enough coins." }
                (currentProfile.unlockedPieceSkins + skinId).distinct().take(20)
            }
            val newCoins = if (alreadyUnlocked) currentProfile.coins else (currentProfile.coins - costCoins).coerceAtLeast(0L)
            docRef.update(
                mapOf(
                    "coins" to newCoins,
                    "unlockedPieceSkins" to updatedUnlocked,
                    "equippedPieceSkin" to skinId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun grantAchievementSkins(
        boardSkinIds: List<String>,
        pieceSkinIds: List<String>,
        currentProfile: UserProfile,
    ): Result<Unit> {
        if (boardSkinIds.isEmpty() && pieceSkinIds.isEmpty()) return Result.success(Unit)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (boardSkinIds.isNotEmpty()) {
                val updated = (currentProfile.unlockedBoardSkins + boardSkinIds).distinct().take(20)
                updates["unlockedBoardSkins"] = updated
            }
            if (pieceSkinIds.isNotEmpty()) {
                val updated = (currentProfile.unlockedPieceSkins + pieceSkinIds).distinct().take(20)
                updates["unlockedPieceSkins"] = updated
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun spendCoins(
        costCoins: Long,
        currentProfile: UserProfile,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(costCoins >= 0L) { "Invalid cost." }
            check(currentProfile.coins >= costCoins) { "Not enough coins." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "coins" to (currentProfile.coins - costCoins).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val clampedScore = score.coerceIn(0L, 10_000_000L)
            val clampedFloor = floor.coerceIn(0L, 1_000L)
            val clampedCoins = coinsEarned.coerceIn(0L, 100_000L)
            val clampedCaptures = captures.coerceIn(0L, 1_000L)
            val outcomeStr = when {
                won -> "WIN"
                draw -> "DRAW"
                else -> "LOSS"
            }

            // 1. Update user profile stats & coins
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val newBestScore = if (mode == GameMode.ROGUELIKE) maxOf(profile.bestRogueScore, clampedScore) else profile.bestRogueScore
            val newBestFloor = if (mode == GameMode.ROGUELIKE) maxOf(profile.bestRogueFloor, clampedFloor) else profile.bestRogueFloor
            userRef.update(
                mapOf(
                    "coins" to (profile.coins + clampedCoins).coerceIn(0L, 10_000_000L),
                    "bestRogueScore" to newBestScore,
                    "bestRogueFloor" to newBestFloor,
                    "totalWins" to (profile.totalWins + if (won) 1L else 0L).coerceAtMost(1_000_000L),
                    "totalGames" to (profile.totalGames + 1L).coerceAtMost(1_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // 2. Append immutable match record
            val matchRef = userRef.collection("matches").document()
            docPath = matchRef.path
            matchRef.set(
                mapOf(
                    "userId" to uid,
                    "mode" to mode.apiKey,
                    "outcome" to outcomeStr,
                    "score" to clampedScore,
                    "floor" to clampedFloor,
                    "coinsEarned" to clampedCoins,
                    "captures" to clampedCaptures,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // 3. Submit to ranked leaderboard (keyed by {uid}_{mode})
            if (mode.isRanked && (clampedScore > 0L || won)) {
                val entryId = "${uid}_${mode.apiKey}"
                val lbRef = db.collection("leaderboard").document(entryId)
                docPath = lbRef.path
                val snap = lbRef.get().await()
                val safeName = sanitizeDisplayName(profile.displayName)
                if (!snap.exists()) {
                    lbRef.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to safeName,
                            "mode" to mode.apiKey,
                            "score" to clampedScore,
                            "floor" to clampedFloor,
                            "wins" to if (won) 1L else 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } else {
                    val prevScore = (snap.getLong("score") ?: 0L)
                    val prevFloor = (snap.getLong("floor") ?: 0L)
                    val prevWins = (snap.getLong("wins") ?: 0L)
                    lbRef.update(
                        mapOf(
                            "displayName" to safeName,
                            "score" to maxOf(prevScore, clampedScore),
                            "floor" to maxOf(prevFloor, clampedFloor),
                            "wins" to (prevWins + if (won) 1L else 0L).coerceAtMost(1_000_000L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override fun observeLeaderboard(mode: GameMode): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .whereEqualTo("mode", mode.apiKey)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<LeaderboardEntry> { it.score }
                            .thenByDescending { it.floor }
                            .thenByDescending { it.wins }
                    ).take(50)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeRecentMatches(userId: String): Flow<List<MatchRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/matches"
        emitAll(
            db.collection("users").document(uid).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }
}
