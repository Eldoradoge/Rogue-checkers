package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException

data class CloudSaveSnapshot(
    val savedAtMillis: Long = 0L,
    val displayName: String = "Tactician",
    val coins: Int = 0,
    val bestRogueFloor: Int = 0,
    val totalWins: Int = 0,
    val payloadJson: String = "",
    val avatarBase64: String? = null,
    val iconType: String = AccountCacheManager.SAVE_ICON_TYPE,
)

data class CloudSaveState(
    val linkedUri: String? = null,
    val linkedFileName: String? = null,
    val linkedProviderLabel: String? = null,
    val lastLocalSaveMillis: Long = 0L,
    val lastCloudSaveMillis: Long = 0L,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
) {
    val isLinked: Boolean get() = !linkedUri.isNullOrBlank()
}

data class LinkedCloudDriveInfo(
    val uriString: String,
    val fileName: String,
    val providerLabel: String,
)

/**
 * Zero-permission, provider-agnostic Cloud Drive save manager built on Android's
 * Storage Access Framework (SAF).
 *
 * Works with Google Drive, OneDrive, Dropbox, Proton Drive, Nextcloud, and local/SD storage
 * without requiring OAuth, Google Cloud Console setup, SHA-1 registration, Firebase, or
 * INTERNET permission. When the chosen provider grants persistable URI permission,
 * Rogue Checkers automatically updates that linked save file on close and syncs newest-save-wins.
 */
class CloudSaveManager(private val appContext: Context) {

    private val prefs = appContext.getSharedPreferences(
        AccountCacheManager.AUDIO_PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun getLinkedCloudFile(): LinkedCloudDriveInfo? {
        val uri = prefs.getString(PREF_LINKED_URI, null)?.takeIf { it.isNotBlank() } ?: return null
        val name = prefs.getString(PREF_LINKED_NAME, null)?.takeIf { it.isNotBlank() } ?: DEFAULT_SAVE_FILE_NAME
        val provider = prefs.getString(PREF_LINKED_PROVIDER, null)?.takeIf { it.isNotBlank() } ?: "Cloud Drive"
        return LinkedCloudDriveInfo(uriString = uri, fileName = name, providerLabel = provider)
    }

    fun saveLinkedCloudFile(uri: Uri): LinkedCloudDriveInfo {
        val persistable = persistUriPermission(uri)
        val fileName = resolveDisplayName(uri)
        val provider = resolveProviderLabel(uri)
        val info = LinkedCloudDriveInfo(
            uriString = uri.toString(),
            fileName = fileName,
            providerLabel = provider,
        )
        if (persistable) {
            prefs.edit()
                .putString(PREF_LINKED_URI, info.uriString)
                .putString(PREF_LINKED_NAME, info.fileName)
                .putString(PREF_LINKED_PROVIDER, info.providerLabel)
                .commit()
        }
        return info
    }

    fun clearLinkedCloudFile() {
        val existingUri = prefs.getString(PREF_LINKED_URI, null)
        if (!existingUri.isNullOrBlank()) {
            runCatching {
                val parsed = Uri.parse(existingUri)
                appContext.contentResolver.releasePersistableUriPermission(
                    parsed,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        prefs.edit()
            .remove(PREF_LINKED_URI)
            .remove(PREF_LINKED_NAME)
            .remove(PREF_LINKED_PROVIDER)
            .remove(AccountCacheManager.PREF_LAST_CLOUD_SAVE_MILLIS)
            .commit()
    }

    fun hasPersistablePermission(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            val target = Uri.parse(uriString)
            appContext.contentResolver.persistedUriPermissions.any { it.uri == target && it.isReadPermission }
        }.getOrDefault(false)
    }

    private fun persistUriPermission(uri: Uri): Boolean {
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        return runCatching {
            appContext.contentResolver.takePersistableUriPermission(uri, rwFlags)
            true
        }.getOrElse {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                true
            }.getOrElse { err ->
                Log.w(TAG, "Provider did not grant persistable permission for $uri: ${err.message}")
                false
            }
        }
    }

    suspend fun writeSaveToUri(
        uri: Uri,
        summary: AccountMetaSummary,
        payloadJson: String,
        savedAtMillis: Long,
        avatarBase64: String? = null,
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            if (payloadJson.isBlank()) {
                error("Save snapshot is empty.")
            }
            val safeTimestamp = savedAtMillis.coerceAtLeast(0L)
            val safeName = summary.displayName.trim().ifBlank { "Tactician" }.take(40)
            val envelope = JSONObject().apply {
                put("format", SAVE_FORMAT_ID)
                put("version", SAVE_FORMAT_VERSION)
                put("iconType", AccountCacheManager.SAVE_ICON_TYPE)
                put("savedAtMillis", safeTimestamp)
                put("displayName", safeName)
                put("coins", summary.coins.coerceIn(0, 10_000_000))
                put("bestRogueFloor", summary.bestRogueFloor.coerceIn(0, 1000))
                put("totalWins", summary.totalWins.coerceIn(0, 1_000_000))
                put("payloadJson", payloadJson)
                if (!avatarBase64.isNullOrBlank() && avatarBase64.length <= MAX_AVATAR_BASE64_CHARS) {
                    put("avatarBase64", avatarBase64)
                }
            }.toString().toByteArray(Charsets.UTF_8)

            val stream = runCatching {
                appContext.contentResolver.openOutputStream(uri, "wt")
            }.getOrNull() ?: appContext.contentResolver.openOutputStream(uri, "w")
                ?: throw IOException("Selected cloud drive location is read-only or unavailable.")

            stream.use { out ->
                out.write(envelope)
                out.flush()
            }
            safeTimestamp
        }
    }

    suspend fun readSaveFromUri(uri: Uri): Result<CloudSaveSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = appContext.contentResolver.openInputStream(uri)
                ?: throw IOException("Could not open selected save file.")
            val raw = stream.use { input ->
                val bytes = input.readBytes()
                if (bytes.isEmpty()) error("Selected save file is empty.")
                if (bytes.size > MAX_SAVE_FILE_BYTES) error("Selected save file is too large.")
                String(bytes, Charsets.UTF_8)
            }
            val root = JSONObject(raw)
            val format = root.optString("format")
            val supportedFormats = setOf(
                SAVE_FORMAT_ID,
                "rogue_checkers_account_cache",
                "rogue_checkers_gdrive_save",
            )
            require(format in supportedFormats) {
                "That file is not a Rogue Checkers save file."
            }
            val payload = root.optString("payloadJson")
            require(payload.isNotBlank()) { "Save file is missing game data." }
            // Verify nested JSON contains stores map before accepting
            require(JSONObject(payload).optJSONObject("stores") != null) {
                "Save file format is corrupted or incomplete."
            }
            CloudSaveSnapshot(
                savedAtMillis = root.optLong("savedAtMillis", 0L),
                displayName = root.optString("displayName").ifBlank { "Tactician" },
                coins = root.optInt("coins", 0),
                bestRogueFloor = root.optInt("bestRogueFloor", 0),
                totalWins = root.optInt("totalWins", 0),
                payloadJson = payload,
                avatarBase64 = root.optString("avatarBase64").takeIf { it.isNotBlank() },
                iconType = root.optString("iconType", AccountCacheManager.SAVE_ICON_TYPE)
                    .ifBlank { AccountCacheManager.SAVE_ICON_TYPE },
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        return runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else null
            }
        }.getOrNull() ?: DEFAULT_SAVE_FILE_NAME
    }

    private fun resolveProviderLabel(uri: Uri): String {
        val authority = uri.authority.orEmpty().lowercase()
        return when {
            authority.contains("apps.docs") || authority.contains("google") -> "Google Drive"
            authority.contains("skydrive") || authority.contains("onedrive") || authority.contains("microsoft") -> "OneDrive"
            authority.contains("dropbox") -> "Dropbox"
            authority.contains("proton") -> "Proton Drive"
            authority.contains("nextcloud") || authority.contains("owncloud") -> "Nextcloud"
            authority.contains("box.android") -> "Box"
            authority.contains("externalstorage") || authority.contains("downloads") -> "Device Storage"
            else -> "Cloud Drive"
        }
    }

    companion object {
        private const val TAG = "CloudSaveManager"
        const val DEFAULT_SAVE_FILE_NAME = "rogue_checkers_save.json"
        const val PREF_LINKED_URI = "cloud_save_uri"
        const val PREF_LINKED_NAME = "cloud_save_file_name"
        const val PREF_LINKED_PROVIDER = "cloud_save_provider"

        private const val SAVE_FORMAT_ID = "rogue_checkers_cloud_save"
        private const val SAVE_FORMAT_VERSION = 1
        private const val MAX_SAVE_FILE_BYTES = 5 * 1024 * 1024
        private const val MAX_AVATAR_BASE64_CHARS = 350_000
    }
}
