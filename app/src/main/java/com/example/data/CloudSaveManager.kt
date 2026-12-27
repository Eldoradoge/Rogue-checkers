package com.example.data

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class GoogleAccountIdentity(
    val accountKey: String,
    val email: String,
)

data class CloudSaveSnapshot(
    val accountKey: String = "",
    val savedAtMillis: Long = 0L,
    val displayName: String = "Tactician",
    val coins: Int = 0,
    val bestRogueFloor: Int = 0,
    val totalWins: Int = 0,
    val payloadJson: String = "",
    val avatarBase64: String? = null,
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

sealed interface DriveAuthStepResult {
    data class Authorized(val accessToken: String) : DriveAuthStepResult
    data class ResolutionRequired(val intentSender: android.content.IntentSender) : DriveAuthStepResult
    data class Failed(val message: String) : DriveAuthStepResult
}

class DriveUnauthorizedException(message: String) : IOException(message)

private tailrec fun Context?.findActivityForAuth(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForAuth()
    else -> null
}

/**
 * Direct Google Account email + private Google Drive (`drive.appdata`) cloud save manager.
 *
 * Uses Google Identity `AuthorizationClient` (no Google Play Games Services or Firebase required).
 * Every player who links their Google account gets their own private `rogue_checkers_save.json`
 * inside their own Google Drive app-data folder, inaccessible to other users or apps.
 *
 * OAuth access tokens are kept strictly in memory and never persisted to disk.
 */
class CloudSaveManager(private val appContext: Context) {

    private val authClient: AuthorizationClient
        get() = Identity.getAuthorizationClient(appContext)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedAccessToken: String? = null

    @Volatile
    private var cachedAccountEmail: String? = null

    val currentAccessToken: String? get() = cachedAccessToken

    fun hasCachedTokenFor(email: String?): Boolean {
        val token = cachedAccessToken
        return !token.isNullOrBlank() && (email.isNullOrBlank() || email.equals(cachedAccountEmail, ignoreCase = true))
    }

    fun cacheAuthorizedSession(token: String, email: String?) {
        cachedAccessToken = token
        if (!email.isNullOrBlank()) {
            cachedAccountEmail = email
        }
    }

    fun clearInMemoryToken() {
        cachedAccessToken = null
        cachedAccountEmail = null
    }

    fun buildScopes(): List<Scope> = listOf(
        Scope(SCOPE_EMAIL),
        Scope(SCOPE_DRIVE_APPDATA),
    )

    /**
     * Launches the zero-permission system Google account chooser so users can pick which
     * Google account to link or switch to.
     */
    fun buildAccountPickerIntent(currentEmail: String? = null): Intent {
        val preselected = currentEmail?.takeIf { it.isNotBlank() }?.let { Account(it, GOOGLE_ACCOUNT_TYPE) }
        return AccountManager.newChooseAccountIntent(
            preselected,
            null,
            arrayOf(GOOGLE_ACCOUNT_TYPE),
            null,
            null,
            null,
            null,
        )
    }

    /**
     * Requests OAuth authorization for Google email + private Google Drive appDataFolder.
     * - If the user already granted permission, returns [DriveAuthStepResult.Authorized] silently.
     * - Otherwise returns [DriveAuthStepResult.ResolutionRequired] so the UI launches Google's
     *   official permission prompt via `StartIntentSenderForResult`.
     */
    fun authorizeDrive(
        context: Context,
        accountEmail: String? = null,
        onResult: (DriveAuthStepResult) -> Unit,
    ) {
        val client = context.findActivityForAuth()?.let { Identity.getAuthorizationClient(it) } ?: authClient
        val builder = AuthorizationRequest.builder()
            .setRequestedScopes(buildScopes())
        if (!accountEmail.isNullOrBlank()) {
            builder.setAccount(Account(accountEmail, GOOGLE_ACCOUNT_TYPE))
        }

        client.authorize(builder.build())
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pending = result.pendingIntent
                    if (pending != null) {
                        onResult(DriveAuthStepResult.ResolutionRequired(pending.intentSender))
                    } else {
                        onResult(DriveAuthStepResult.Failed("Google permission prompt could not be opened."))
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        cacheAuthorizedSession(token, accountEmail)
                        onResult(DriveAuthStepResult.Authorized(token))
                    } else {
                        onResult(DriveAuthStepResult.Failed("Google did not return an access token."))
                    }
                }
            }
            .addOnFailureListener { err ->
                val message = describeAuthException(err)
                Log.w(TAG, "Google Drive authorization failed: $message", err)
                onResult(DriveAuthStepResult.Failed(message))
            }
    }

    fun extractAuthorizationResult(
        context: Context,
        data: Intent?,
        resultCode: Int = Activity.RESULT_OK,
    ): Result<String> {
        if (data == null && resultCode != Activity.RESULT_OK) {
            return Result.failure(IllegalStateException("USER_CANCELLED"))
        }
        return runCatching {
            val client = context.findActivityForAuth()?.let { Identity.getAuthorizationClient(it) } ?: authClient
            val authResult: AuthorizationResult = client.getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            check(!token.isNullOrBlank()) { "Google authorization did not grant an access token." }
            cachedAccessToken = token
            token
        }.recoverCatching { err ->
            Log.w(TAG, "extractAuthorizationResult failed (resultCode=$resultCode, hasData=${data != null}): ${err.message}", err)
            if (err is ApiException) {
                throw IllegalStateException(describeAuthException(err), err)
            }
            if (resultCode != Activity.RESULT_OK) {
                throw IllegalStateException("USER_CANCELLED", err)
            }
            throw err
        }
    }

    private fun describeAuthException(err: Throwable): String {
        if (err is ApiException) {
            return when (err.statusCode) {
                CommonStatusCodes.DEVELOPER_ERROR ->
                    "Google OAuth setup mismatch (code 10). Verify package com.aistudio.roguecheckers.kxrqvn, SHA-1, and enabled Drive API in Google Cloud Console."
                CommonStatusCodes.NETWORK_ERROR ->
                    "Network error while contacting Google. Check your connection and try again."
                CommonStatusCodes.CANCELED, 12501 ->
                    "USER_CANCELLED"
                12500 ->
                    "Google sign-in failed (code 12500). If the OAuth consent screen is in Testing mode, add your email as a Test User or publish it to Production."
                12502 ->
                    "Google authorization is already in progress. Please wait a moment and try again."
                CommonStatusCodes.SIGN_IN_REQUIRED ->
                    "Please select a Google account to link Drive saves."
                else ->
                    "Google Drive auth failed (code ${err.statusCode}): ${err.localizedMessage ?: "unexpected error"}"
            }
        }
        return err.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Google authorization failed. Please check Google Play Services and try again."
    }

    fun clearCachedServerToken(onComplete: () -> Unit = {}) {
        val token = cachedAccessToken
        clearInMemoryToken()
        if (token.isNullOrBlank()) {
            onComplete()
            return
        }
        val request = ClearTokenRequest.builder().setToken(token).build()
        authClient.clearToken(request)
            .addOnCompleteListener { onComplete() }
    }

    fun revokeDriveAccess(
        context: Context,
        accountEmail: String?,
        onComplete: () -> Unit,
    ) {
        val token = cachedAccessToken
        clearInMemoryToken()
        val client = context.findActivityForAuth()?.let { Identity.getAuthorizationClient(it) } ?: authClient

        val doRevoke: () -> Unit = {
            if (!accountEmail.isNullOrBlank()) {
                val revokeReq = RevokeAccessRequest.builder()
                    .setAccount(Account(accountEmail, GOOGLE_ACCOUNT_TYPE))
                    .setScopes(buildScopes())
                    .build()
                client.revokeAccess(revokeReq)
                    .addOnCompleteListener { onComplete() }
            } else {
                onComplete()
            }
        }

        if (!token.isNullOrBlank()) {
            client.clearToken(ClearTokenRequest.builder().setToken(token).build())
                .addOnCompleteListener { doRevoke() }
        } else {
            doRevoke()
        }
    }

    /**
     * Fetches the authenticated Google user's verified email address and stable account ID (`sub`).
     */
    suspend fun fetchUserInfo(accessToken: String): Result<GoogleAccountIdentity> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(USERINFO_URL)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 401) {
                    clearInMemoryToken()
                    return@withContext Result.failure(DriveUnauthorizedException("Google session expired. Please re-link."))
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException(parseGoogleApiError(body, "Could not read Google account email (${response.code}).")))
                }
                val json = JSONObject(body)
                val email = json.optString("email").trim()
                val sub = json.optString("sub").trim()
                val accountKey = when {
                    sub.isNotBlank() -> "gdrive_$sub"
                    email.isNotBlank() -> "gdrive_${email.lowercase().replace(Regex("[^a-z0-9]"), "_")}"
                    else -> error("Google account email was not returned. Make sure email permission is allowed.")
                }
                cachedAccountEmail = email.ifBlank { cachedAccountEmail }
                Result.success(GoogleAccountIdentity(accountKey = accountKey, email = email))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reads `rogue_checkers_save.json` from the signed-in user's private Google Drive `appDataFolder`.
     * Returns `Result.success(null)` if the user does not have a save file yet.
     */
    suspend fun fetchAccountSave(accessToken: String): Result<CloudSaveSnapshot?> = withContext(Dispatchers.IO) {
        try {
            val fileId = findSaveFileId(accessToken) ?: return@withContext Result.success(null)
            val downloadUrl = "$DRIVE_FILES_URL/$fileId".toHttpUrl().newBuilder()
                .addQueryParameter("alt", "media")
                .build()

            val request = Request.Builder()
                .url(downloadUrl)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 401) {
                    clearInMemoryToken()
                    return@withContext Result.failure(DriveUnauthorizedException("Google Drive permission expired. Tap Sync Now to reconnect."))
                }
                if (response.code == 404) {
                    return@withContext Result.success(null)
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException(parseGoogleApiError(body, "Could not download Drive save (${response.code}).")))
                }
                val root = JSONObject(body)
                if (root.optString("format") != SAVE_FORMAT_ID) {
                    return@withContext Result.success(null)
                }
                val payload = root.optString("payloadJson")
                if (payload.isBlank()) return@withContext Result.success(null)

                Result.success(
                    CloudSaveSnapshot(
                        accountKey = root.optString("accountKey"),
                        savedAtMillis = root.optLong("savedAtMillis", 0L),
                        displayName = root.optString("displayName").ifBlank { "Tactician" },
                        coins = root.optInt("coins", 0),
                        bestRogueFloor = root.optInt("bestRogueFloor", 0),
                        totalWins = root.optInt("totalWins", 0),
                        payloadJson = payload,
                        avatarBase64 = root.optString("avatarBase64").takeIf { it.isNotBlank() },
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Uploads (creates or updates) `rogue_checkers_save.json` in the signed-in user's private
     * Google Drive `appDataFolder`.
     */
    suspend fun uploadAccountSave(
        accessToken: String,
        accountKey: String,
        summary: AccountMetaSummary,
        payloadJson: String,
        savedAtMillis: Long,
        avatarBase64: String? = null,
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            if (payloadJson.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Save snapshot is empty."))
            }
            val safeTimestamp = savedAtMillis.coerceAtLeast(0L)
            val safeName = summary.displayName.trim().ifBlank { "Tactician" }.take(40)
            val saveEnvelope = JSONObject().apply {
                put("format", SAVE_FORMAT_ID)
                put("version", SAVE_FORMAT_VERSION)
                put("accountKey", accountKey)
                put("savedAtMillis", safeTimestamp)
                put("displayName", safeName)
                put("coins", summary.coins.coerceIn(0, 10_000_000))
                put("bestRogueFloor", summary.bestRogueFloor.coerceIn(0, 1000))
                put("totalWins", summary.totalWins.coerceIn(0, 1_000_000))
                put("payloadJson", payloadJson)
                if (!avatarBase64.isNullOrBlank() && avatarBase64.length <= MAX_AVATAR_BASE64_CHARS) {
                    put("avatarBase64", avatarBase64)
                }
            }.toString()

            val existingFileId = findSaveFileId(accessToken)
            val jsonMediaType = "application/json; charset=UTF-8".toMediaType()

            val request = if (existingFileId != null) {
                val updateUrl = "$DRIVE_UPLOAD_URL/$existingFileId".toHttpUrl().newBuilder()
                    .addQueryParameter("uploadType", "media")
                    .build()
                Request.Builder()
                    .url(updateUrl)
                    .header("Authorization", "Bearer $accessToken")
                    .patch(saveEnvelope.toRequestBody(jsonMediaType))
                    .build()
            } else {
                val metadataJson = JSONObject().apply {
                    put("name", DRIVE_SAVE_FILE_NAME)
                    put("mimeType", "application/json")
                    put("parents", org.json.JSONArray().put("appDataFolder"))
                }.toString()
                val createUrl = DRIVE_UPLOAD_URL.toHttpUrl().newBuilder()
                    .addQueryParameter("uploadType", "multipart")
                    .build()
                val multipart = MultipartBody.Builder()
                    .setType("multipart/related".toMediaType())
                    .addPart(metadataJson.toRequestBody(jsonMediaType))
                    .addPart(saveEnvelope.toRequestBody(jsonMediaType))
                    .build()
                Request.Builder()
                    .url(createUrl)
                    .header("Authorization", "Bearer $accessToken")
                    .post(multipart)
                    .build()
            }

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 401) {
                    clearInMemoryToken()
                    return@withContext Result.failure(DriveUnauthorizedException("Google Drive permission expired. Tap Sync Now to reconnect."))
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IOException(parseGoogleApiError(body, "Could not upload Drive save (${response.code}).")))
                }
                Result.success(safeTimestamp)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun findSaveFileId(accessToken: String): String? {
        val listUrl = DRIVE_FILES_URL.toHttpUrl().newBuilder()
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("q", "name = '$DRIVE_SAVE_FILE_NAME' and trashed = false")
            .addQueryParameter("fields", "files(id,name,modifiedTime,size)")
            .addQueryParameter("orderBy", "modifiedTime desc")
            .addQueryParameter("pageSize", "10")
            .build()

        val request = Request.Builder()
            .url(listUrl)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (response.code == 401) {
                clearInMemoryToken()
                throw DriveUnauthorizedException("Google Drive permission expired. Tap Sync Now to reconnect.")
            }
            if (!response.isSuccessful) {
                throw IOException(parseGoogleApiError(body, "Could not check Google Drive saves (${response.code})."))
            }
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.optJSONObject(0)?.optString("id")?.takeIf { it.isNotBlank() }
        }
    }

    private fun parseGoogleApiError(rawBody: String, fallback: String): String {
        return runCatching {
            val errObj = JSONObject(rawBody).optJSONObject("error") ?: return fallback
            val msg = errObj.optString("message").trim()
            if (msg.isNotBlank()) msg else fallback
        }.getOrDefault(fallback)
    }

    companion object {
        private const val TAG = "GoogleDriveCloudSave"
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
        const val SCOPE_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
        const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"

        private const val USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_URL = "https://www.googleapis.com/upload/drive/v3/files"

        const val DRIVE_SAVE_FILE_NAME = "rogue_checkers_save.json"
        private const val SAVE_FORMAT_ID = "rogue_checkers_gdrive_save"
        private const val SAVE_FORMAT_VERSION = 1
        private const val MAX_AVATAR_BASE64_CHARS = 280_000
    }
}
