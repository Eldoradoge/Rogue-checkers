package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

@Keep
@IgnoreExtraProperties
data class CloudSaveSnapshot(
    val userId: String = "",
    val savedAtMillis: Long = 0L,
    val displayName: String = "Tactician",
    val coins: Int = 0,
    val bestRogueFloor: Int = 0,
    val totalWins: Int = 0,
    val payloadJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CloudSaveState(
    val linkedUid: String? = null,
    val linkedEmail: String? = null,
    val lastLocalSaveMillis: Long = 0L,
    val lastCloudSaveMillis: Long = 0L,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
)

private tailrec fun Context?.findActivityForAuth(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForAuth()
    else -> null
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

/**
 * Optional Google Account cloud save manager using Jetpack Credential Manager and Firestore.
 * Supports linking a Google account, switching accounts, uploading full account snapshots,
 * and newest-save-wins reconciliation against the local account cache file.
 */
class CloudSaveManager(private val appContext: Context) {

    val isCloudConfigured: Boolean
        get() = BuildConfig.GOOGLE_SERVICES_ENABLED &&
            runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)

    private val auth: FirebaseAuth get() = Firebase.auth

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            appContext.getString(R.string.firestore_database_id),
        )
    }

    val currentUser: FirebaseUser?
        get() = if (isCloudConfigured) runCatching { auth.currentUser }.getOrNull() else null

    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun requireUserId(): String {
        if (!isCloudConfigured) {
            throw IllegalStateException("Cloud save is not configured in this build.")
        }
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please link a Google account before accessing cloud saves.")
    }

    private fun cloudSaveDoc(uid: String) =
        db.collection("users").document(uid).collection("cloudSave").document("latest")

    /**
     * Silent auto sign-in on startup for users who previously linked a Google account.
     * Uses a single GetGoogleIdOption per Credential Manager request.
     */
    fun attemptAutoSignIn(
        context: Context,
        scope: CoroutineScope,
        onSignedIn: (FirebaseUser) -> Unit,
        onUnavailable: () -> Unit,
    ) {
        if (!isCloudConfigured) {
            onUnavailable()
            return
        }
        val existing = currentUser
        if (existing != null) {
            onSignedIn(existing)
            return
        }
        val activity = context.findActivityForAuth() ?: run {
            onUnavailable()
            return
        }
        val clientId = resolveWebClientId(context) ?: run {
            onUnavailable()
            return
        }
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    val user = result.user
                    if (user != null) onSignedIn(user) else onUnavailable()
                } else {
                    onUnavailable()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnavailable()
            }
        }
    }

    /**
     * Interactive Google Sign-In picker used for both "Link Google Account" and "Switch Account".
     * Always uses GetSignInWithGoogleOption as the single option per GetCredentialRequest.
     */
    fun signInWithGoogle(
        context: Context,
        scope: CoroutineScope,
        clearPreviousSelection: Boolean,
        onSuccess: (FirebaseUser) -> Unit,
        onCancelled: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!isCloudConfigured) {
            onError("Google Cloud Save is unavailable in this build (google-services.json not included).")
            return
        }
        val activity = context.findActivityForAuth() ?: run {
            onError("Unable to launch Google Sign-In without an Activity context.")
            return
        }
        val clientId = resolveWebClientId(context) ?: run {
            onError("Google Sign-In configuration missing: default_web_client_id not found.")
            return
        }
        val credentialManager = CredentialManager.create(context)
        scope.launch {
            try {
                if (clearPreviousSelection) {
                    try {
                        credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    } catch (e: Exception) {
                        Log.w("Auth", "Could not clear credential state before switch: ${e.message}")
                    }
                }
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    val user = result.user
                    if (user != null) {
                        onSuccess(user)
                    } else {
                        onError("Google Sign-In returned no user account.")
                    }
                } else {
                    onError("Unexpected credential type received.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onError(e.localizedMessage ?: "Google Sign-In failed.")
            }
        }
    }

    fun signOut(
        context: Context,
        scope: CoroutineScope,
        onComplete: () -> Unit,
    ) {
        val credentialManager = CredentialManager.create(context)
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    if (isCloudConfigured) {
                        runCatching { auth.signOut() }
                    }
                    onComplete()
                }
            }
        }
    }

    suspend fun fetchAccountSave(expectedUid: String? = null): Result<CloudSaveSnapshot?> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (expectedUid != null && uid != expectedUid) {
            return Result.failure(IllegalStateException("Signed-in account changed before fetch."))
        }
        val docRef = cloudSaveDoc(uid)
        val docPath = docRef.path
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(null)
            val data = snap.data ?: return Result.success(null)
            val parsed = CloudSaveSnapshot(
                userId = data["userId"] as? String ?: uid,
                savedAtMillis = (data["savedAtMillis"] as? Number)?.toLong() ?: 0L,
                displayName = (data["displayName"] as? String)?.ifBlank { "Tactician" } ?: "Tactician",
                coins = (data["coins"] as? Number)?.toInt() ?: 0,
                bestRogueFloor = (data["bestRogueFloor"] as? Number)?.toInt() ?: 0,
                totalWins = (data["totalWins"] as? Number)?.toInt() ?: 0,
                payloadJson = data["payloadJson"] as? String ?: "",
                createdAt = snap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            )
            if (parsed.payloadJson.isBlank()) Result.success(null) else Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadAccountSave(
        summary: AccountMetaSummary,
        payloadJson: String,
        savedAtMillis: Long,
    ): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = cloudSaveDoc(uid)
        val docPath = docRef.path
        if (payloadJson.isBlank() || payloadJson.length > MAX_PAYLOAD_CHARS) {
            return Result.failure(IllegalStateException("Save snapshot exceeds cloud size limit."))
        }
        val safeName = summary.displayName.trim().ifBlank { "Tactician" }.take(40)
        val safeCoins = summary.coins.coerceIn(0, 10_000_000)
        val safeFloor = summary.bestRogueFloor.coerceIn(0, 1000)
        val safeWins = summary.totalWins.coerceIn(0, 1_000_000)
        val safeTimestamp = savedAtMillis.coerceAtLeast(0L)

        return try {
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "savedAtMillis" to safeTimestamp,
                        "displayName" to safeName,
                        "coins" to safeCoins,
                        "bestRogueFloor" to safeFloor,
                        "totalWins" to safeWins,
                        "payloadJson" to payloadJson,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "savedAtMillis" to safeTimestamp,
                        "displayName" to safeName,
                        "coins" to safeCoins,
                        "bestRogueFloor" to safeFloor,
                        "totalWins" to safeWins,
                        "payloadJson" to payloadJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(safeTimestamp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        const val MAX_PAYLOAD_CHARS = 450_000
    }
}
