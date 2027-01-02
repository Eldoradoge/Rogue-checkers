package com.example.data

import android.app.Activity
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class GitHubReleaseInfo(
    val versionName: String,
    val versionCode: Int?,
    val releasePageUrl: String,
    val apkAssetName: String?,
    val apkDownloadUrl: String? = null,
    val apkSizeBytes: Long? = null,
    val apkSha256: String? = null,
    val signingCertSha256: String? = null,
    val assetUpdatedAtMillis: Long? = null,
    val title: String,
    val releaseNotes: String,
    val publishedAt: String?,
    val isNewer: Boolean,
    val updateDetectionNote: String? = null,
) {
    val canSelfUpdate: Boolean get() = !apkDownloadUrl.isNullOrBlank()
}

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val checkedRepo: String,
        val remoteVersionName: String? = null,
        val remoteVersionCode: Int? = null,
    ) : UpdateCheckResult
    data class UpdateAvailable(val release: GitHubReleaseInfo, val checkedRepo: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

data class ApkDownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val stageLabel: String,
) {
    val fraction: Float?
        get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
}

sealed interface InstallSessionEvent {
    data class NeedsUserAction(val confirmIntent: Intent) : InstallSessionEvent
    data object Succeeded : InstallSessionEvent
    data class Failed(val message: String) : InstallSessionEvent
}

/**
 * GitHub Release self-updater (non-Google-Play sideload edition).
 *
 * Fetches non-cached release metadata from GitHub over HTTPS (checking both
 * `/releases?per_page=10` and `/releases/latest` fallback so rolling tags like
 * `latest-test` are always detected accurately), compares by versionCode,
 * versionName, APK SHA-256 digest (against the currently installed APK), and
 * asset upload timestamp, downloads & verifies the APK, and launches Android's
 * system package installer via a scoped FileProvider URI.
 */
object GitHubUpdateChecker {

    private const val TAG = "GitHubUpdateChecker"
    const val ACTION_INSTALL_STATUS = "com.aistudio.roguecheckers.action.INSTALL_STATUS"
    private const val PREFS_NAME = "rogue_checkers_audio_prefs"
    private const val PREF_GITHUB_REPO = "github_update_repo"
    private const val PREF_CACHED_SOURCE_STAMP = "installed_apk_source_stamp"
    private const val PREF_CACHED_SOURCE_SHA256 = "installed_apk_source_sha256"
    private const val PREF_PENDING_INSTALL_APK = "pending_update_apk_path"
    private const val UPDATES_DIR_NAME = "updates"
    private const val UPDATE_APK_FILENAME = "rogue-checkers-update.apk"

    private val _installEvents = MutableSharedFlow<InstallSessionEvent>(extraBufferCapacity = 4)
    val installEvents: SharedFlow<InstallSessionEvent> = _installEvents.asSharedFlow()

    /**
     * Emits an install event to active UI collectors.
     * Returns `true` only if an active UI collector is subscribed to handle it.
     */
    fun emitInstallEvent(event: InstallSessionEvent): Boolean {
        val hasCollector = _installEvents.subscriptionCount.value > 0
        _installEvents.tryEmit(event)
        return hasCollector
    }
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_API_REDIRECTS = 2
    private const val MAX_ASSET_REDIRECTS = 5
    private const val MAX_API_RESPONSE_BYTES = 512 * 1024
    private const val MAX_APK_BYTES = 250L * 1024L * 1024L
    private const val DEFAULT_APK_ASSET_NAME = "rogue-checkers-test.apk"
    private const val TIMESTAMP_SKEW_BUFFER_MS = 60_000L

    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val SHA256_HEX_REGEX = Regex("^[a-fA-F0-9]{64}$")

    // Matches: "**Version:** `v12.0.5` (build `17`)", "**Version**: v12.0.5 (build 17)", "Version: 12.0.5 (build 17)"
    private val BODY_VERSION_REGEX = Regex(
        pattern = """\*{0,2}version\*{0,2}\s*:\s*\*{0,2}\s*`?v?([0-9]+(?:\.[0-9]+)*)`?(?:\s*[\(\[]\s*build\s*[:#]?\s*`?([0-9]+)`?\s*[\)\]])?""",
        option = RegexOption.IGNORE_CASE,
    )
    private val BODY_VERSION_CODE_REGEX = Regex(
        pattern = """(?:versionCode|build(?:\s*number)?)\s*[:=#]?\s*`?([0-9]+)`?""",
        option = RegexOption.IGNORE_CASE,
    )
    private val BODY_VERSION_NAME_REGEX = Regex(
        pattern = """versionName\s*[:=]\s*`?v?([0-9]+(?:\.[0-9]+)*)`?""",
        option = RegexOption.IGNORE_CASE,
    )
    private val BODY_APK_SHA256_REGEX = Regex(
        pattern = """\*{0,2}APK\s*SHA-?256\*{0,2}\s*:\s*\*{0,2}\s*`?([a-fA-F0-9]{64})`?""",
        option = RegexOption.IGNORE_CASE,
    )
    private val BODY_CERT_SHA256_REGEX = Regex(
        pattern = """\*{0,2}Signing\s*Cert\s*SHA-?256\*{0,2}\s*:\s*\*{0,2}\s*`?([a-fA-F0-9:]{64,95})`?""",
        option = RegexOption.IGNORE_CASE,
    )
    private val GENERIC_VERSION_REGEX = Regex("""v?([0-9]+(?:\.[0-9]+)+)""", RegexOption.IGNORE_CASE)

    fun normalizeRepoSlug(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        if (trimmed.contains("..") || trimmed.contains("//")) return null
        return trimmed.takeIf { REPO_SLUG_REGEX.matches(it) }
    }

    fun getConfiguredRepo(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(PREF_GITHUB_REPO, null)
        return normalizeRepoSlug(saved) ?: ""
    }

    fun setConfiguredRepo(context: Context, rawInput: String): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (rawInput.isBlank()) {
            prefs.edit().remove(PREF_GITHUB_REPO).commit()
            return ""
        }
        val normalized = normalizeRepoSlug(rawInput) ?: return null
        prefs.edit().putString(PREF_GITHUB_REPO, normalized).commit()
        return normalized
    }

    fun validateGitHubPageUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        if (rawUrl.any { it.isWhitespace() || it.code < 0x20 }) return null
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (scheme != "https") return null
        if (uri.userInfo != null) return null
        if (host != "github.com" && host != "www.github.com") return null
        val path = uri.rawPath.orEmpty()
        if (!path.startsWith("/") || path.contains("..")) return null
        return uri.toASCIIString()
    }

    fun validateApkDownloadUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        if (rawUrl.any { it.isWhitespace() || it.code < 0x20 }) return null
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (scheme != "https") return null
        if (uri.userInfo != null) return null
        val allowedHost = host == "github.com" ||
            host == "www.github.com" ||
            host.endsWith(".githubusercontent.com")
        if (!allowedHost) return null
        val path = uri.rawPath.orEmpty()
        if (!path.startsWith("/") || path.contains("..")) return null
        return uri.toASCIIString()
    }

    private fun validateGitHubApiUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        if (rawUrl.any { it.isWhitespace() || it.code < 0x20 }) return null
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() != "https") return null
        if (uri.userInfo != null) return null
        if (uri.host?.lowercase() != "api.github.com") return null
        return uri.toASCIIString()
    }

    suspend fun checkForUpdate(
        context: Context,
        repoOverride: String? = null,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        currentVersionName: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repoRaw = repoOverride ?: getConfiguredRepo(context)
        if (repoRaw.isBlank()) return@withContext UpdateCheckResult.NotConfigured
        val repo = normalizeRepoSlug(repoRaw)
            ?: return@withContext UpdateCheckResult.Error("Invalid GitHub repository format. Use owner/repo.")

        val installedSha256 = getInstalledApkSha256(context)
        val installedUpdatedAtMillis = getInstalledLastUpdateMillis(context)

        // Query releases list first so we never miss a newer APK release even if a rolling tag wasn't flagged --latest.
        val listUrl = "https://api.github.com/repos/$repo/releases?per_page=10"
        val listCandidate = fetchApiJson(listUrl).getOrNull()?.let { listJson ->
            pickBestReleaseFromList(
                jsonArrayText = listJson,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName,
                installedApkSha256 = installedSha256,
                installedUpdatedAtMillis = installedUpdatedAtMillis,
                fallbackRepoSlug = repo,
            )
        }

        val parsed = listCandidate ?: run {
            val latestUrl = "https://api.github.com/repos/$repo/releases/latest"
            val jsonText = fetchApiJson(latestUrl)
                .getOrElse { err ->
                    Log.w(TAG, "GitHub update check failed for $repo: ${err.message}")
                    return@withContext UpdateCheckResult.Error(err.message ?: "Could not check GitHub releases.")
                }
            parseReleaseJson(
                jsonText = jsonText,
                currentVersionCode = currentVersionCode,
                currentVersionName = currentVersionName,
                fallbackRepoSlug = repo,
                installedApkSha256 = installedSha256,
                installedUpdatedAtMillis = installedUpdatedAtMillis,
            )
        } ?: return@withContext UpdateCheckResult.Error("Could not parse release metadata from GitHub.")

        if (parsed.isNewer) {
            UpdateCheckResult.UpdateAvailable(parsed, repo)
        } else {
            UpdateCheckResult.UpToDate(
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                checkedRepo = repo,
                remoteVersionName = parsed.versionName,
                remoteVersionCode = parsed.versionCode,
            )
        }
    }

    internal fun pickBestReleaseFromList(
        jsonArrayText: String,
        currentVersionCode: Int,
        currentVersionName: String,
        fallbackRepoSlug: String,
        installedApkSha256: String? = null,
        installedUpdatedAtMillis: Long? = null,
    ): GitHubReleaseInfo? = runCatching {
        val arr = JSONArray(jsonArrayText)
        val candidates = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false)) continue
                val parsed = parseReleaseObject(
                    obj = obj,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName,
                    fallbackRepoSlug = fallbackRepoSlug,
                    installedApkSha256 = installedApkSha256,
                    installedUpdatedAtMillis = installedUpdatedAtMillis,
                ) ?: continue
                add(parsed)
            }
        }
        if (candidates.isEmpty()) return@runCatching null

        // Prefer releases that include a downloadable APK asset, then rank by newer flag, versionCode, versionName, and upload timestamp.
        candidates.maxWithOrNull(
            compareBy<GitHubReleaseInfo>(
                { it.canSelfUpdate },
                { it.isNewer },
                { it.versionCode ?: -1 },
                { normalizedVersionTuple(it.versionName) },
                { it.assetUpdatedAtMillis ?: 0L },
            ),
        )
    }.getOrNull()

    private fun normalizedVersionTuple(v: String): String {
        val parts = v.trim().removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        return (0 until 5).joinToString(".") { idx ->
            "%06d".format(parts.getOrElse(idx) { 0 }.coerceIn(0, 999_999))
        }
    }

    internal fun parseReleaseJson(
        jsonText: String,
        currentVersionCode: Int,
        currentVersionName: String,
        fallbackRepoSlug: String,
        installedApkSha256: String? = null,
        installedUpdatedAtMillis: Long? = null,
    ): GitHubReleaseInfo? = runCatching {
        parseReleaseObject(
            obj = JSONObject(jsonText),
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName,
            fallbackRepoSlug = fallbackRepoSlug,
            installedApkSha256 = installedApkSha256,
            installedUpdatedAtMillis = installedUpdatedAtMillis,
        )
    }.getOrNull()

    private fun parseReleaseObject(
        obj: JSONObject,
        currentVersionCode: Int,
        currentVersionName: String,
        fallbackRepoSlug: String,
        installedApkSha256: String?,
        installedUpdatedAtMillis: Long?,
    ): GitHubReleaseInfo? {
        val tagName = obj.optString("tag_name").trim()
        val title = obj.optString("name").trim().ifBlank { tagName.ifBlank { "Latest Release" } }
        val body = obj.optString("body").trim()
        val publishedAt = obj.optString("published_at").takeIf { it.isNotBlank() }

        val rawHtmlUrl = obj.optString("html_url").takeIf { it.isNotBlank() }
            ?: "https://github.com/$fallbackRepoSlug/releases/latest"
        val safePageUrl = validateGitHubPageUrl(rawHtmlUrl) ?: return null

        var apkAssetName: String? = null
        var apkDownloadUrl: String? = null
        var apkSizeBytes: Long? = null
        var assetDigestSha256: String? = null
        var assetUpdatedAtMillis: Long? = parseIsoTimestampMillis(publishedAt)

        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                if (name.equals(DEFAULT_APK_ASSET_NAME, ignoreCase = true) || name.endsWith(".apk", ignoreCase = true)) {
                    apkAssetName = name
                    apkDownloadUrl = validateApkDownloadUrl(asset.optString("browser_download_url"))
                    val sz = asset.optLong("size", 0L)
                    apkSizeBytes = sz.takeIf { it > 0L }
                    val rawDigest = asset.optString("digest").trim()
                    if (rawDigest.startsWith("sha256:", ignoreCase = true)) {
                        val hex = rawDigest.substringAfter(":").trim().lowercase(Locale.ROOT)
                        if (SHA256_HEX_REGEX.matches(hex)) {
                            assetDigestSha256 = hex
                        }
                    }
                    val assetTs = parseIsoTimestampMillis(
                        asset.optString("updated_at").takeIf { it.isNotBlank() }
                            ?: asset.optString("created_at").takeIf { it.isNotBlank() },
                    )
                    if (assetTs != null) assetUpdatedAtMillis = assetTs
                    if (name.equals(DEFAULT_APK_ASSET_NAME, ignoreCase = true)) break
                }
            }
        }

        val bodyMatch = BODY_VERSION_REGEX.find(body)
        val remoteVersionName = bodyMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: BODY_VERSION_NAME_REGEX.find(body)?.groupValues?.getOrNull(1)
            ?: GENERIC_VERSION_REGEX.find(title)?.groupValues?.getOrNull(1)
            ?: tagName.takeUnless { it.equals("latest-test", ignoreCase = true) || it.equals("latest", ignoreCase = true) }
                ?.let { GENERIC_VERSION_REGEX.find(it)?.groupValues?.getOrNull(1) }
            ?: currentVersionName

        val remoteVersionCode = bodyMatch?.groupValues?.getOrNull(2)?.toIntOrNull()
            ?: BODY_VERSION_CODE_REGEX.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: BODY_VERSION_CODE_REGEX.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()

        val apkSha256 = BODY_APK_SHA256_REGEX.find(body)?.groupValues?.getOrNull(1)?.lowercase(Locale.ROOT)
            ?.takeIf { SHA256_HEX_REGEX.matches(it) }
            ?: assetDigestSha256
        val certSha256 = BODY_CERT_SHA256_REGEX.find(body)?.groupValues?.getOrNull(1)?.uppercase(Locale.ROOT)

        val (isNewer, detectionNote) = evaluateIsUpdateNewer(
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName,
            remoteVersionCode = remoteVersionCode,
            remoteVersionName = remoteVersionName,
            installedApkSha256 = installedApkSha256,
            remoteApkSha256 = apkSha256,
            installedUpdatedAtMillis = installedUpdatedAtMillis,
            remoteAssetUpdatedAtMillis = assetUpdatedAtMillis,
        )

        val excerpt = body.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(6)
            .joinToString("\n")
            .take(420)

        return GitHubReleaseInfo(
            versionName = remoteVersionName,
            versionCode = remoteVersionCode,
            releasePageUrl = safePageUrl,
            apkAssetName = apkAssetName,
            apkDownloadUrl = apkDownloadUrl,
            apkSizeBytes = apkSizeBytes,
            apkSha256 = apkSha256,
            signingCertSha256 = certSha256,
            assetUpdatedAtMillis = assetUpdatedAtMillis,
            title = title,
            releaseNotes = excerpt,
            publishedAt = publishedAt,
            isNewer = isNewer,
            updateDetectionNote = detectionNote,
        )
    }

    internal fun evaluateIsUpdateNewer(
        currentVersionCode: Int,
        currentVersionName: String,
        remoteVersionCode: Int?,
        remoteVersionName: String,
        installedApkSha256: String? = null,
        remoteApkSha256: String? = null,
        installedUpdatedAtMillis: Long? = null,
        remoteAssetUpdatedAtMillis: Long? = null,
    ): Pair<Boolean, String?> {
        // 1. Explicit higher or lower versionCode wins cleanly.
        if (remoteVersionCode != null && remoteVersionCode > 0 && remoteVersionCode != currentVersionCode) {
            return (remoteVersionCode > currentVersionCode) to if (remoteVersionCode > currentVersionCode) {
                "Newer build ($remoteVersionCode > $currentVersionCode)"
            } else {
                null
            }
        }

        // 2. Semantic versionName comparison when versionCode is absent or equal.
        val nameCmp = compareVersionNames(remoteVersionName, currentVersionName)
        if (nameCmp != 0) {
            return (nameCmp > 0) to if (nameCmp > 0) {
                "Newer version (v$remoteVersionName > v$currentVersionName)"
            } else {
                null
            }
        }

        // 3. Rolling release fallback: if the uploaded APK file is newer AND has a different SHA-256 hash.
        val hashesDiffer = !installedApkSha256.isNullOrBlank() &&
            !remoteApkSha256.isNullOrBlank() &&
            !installedApkSha256.equals(remoteApkSha256, ignoreCase = true)
        val remoteIsNewerTimestamp = installedUpdatedAtMillis != null &&
            installedUpdatedAtMillis > 0L &&
            remoteAssetUpdatedAtMillis != null &&
            remoteAssetUpdatedAtMillis > installedUpdatedAtMillis + TIMESTAMP_SKEW_BUFFER_MS

        if (hashesDiffer && (remoteIsNewerTimestamp || installedUpdatedAtMillis == null || installedUpdatedAtMillis <= 0L)) {
            return true to "Newer APK file detected (SHA-256 changed)"
        }
        if (hashesDiffer && remoteAssetUpdatedAtMillis == null) {
            return true to "Different APK build detected (SHA-256 changed)"
        }
        if (remoteIsNewerTimestamp && remoteApkSha256.isNullOrBlank()) {
            return true to "Newer APK upload timestamp detected"
        }

        return false to null
    }

    fun isReleaseNewer(
        currentVersionCode: Int,
        currentVersionName: String,
        remoteVersionCode: Int?,
        remoteVersionName: String,
    ): Boolean = evaluateIsUpdateNewer(
        currentVersionCode = currentVersionCode,
        currentVersionName = currentVersionName,
        remoteVersionCode = remoteVersionCode,
        remoteVersionName = remoteVersionName,
    ).first

    internal fun compareVersionNames(a: String, b: String): Int {
        val partsA = a.trim().removePrefix("v").removePrefix("V").split(".").mapNotNull { it.toIntOrNull() }
        val partsB = b.trim().removePrefix("v").removePrefix("V").split(".").mapNotNull { it.toIntOrNull() }
        if (partsA.isEmpty() || partsB.isEmpty()) return 0
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    internal fun parseIsoTimestampMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(cleaned)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun getInstalledLastUpdateMillis(context: Context): Long? = runCatching {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        pkgInfo.lastUpdateTime.takeIf { it > 0L }
    }.getOrNull()

    private fun getInstalledApkSha256(context: Context): String? = runCatching {
        val sourcePath = context.applicationInfo.sourceDir ?: return@runCatching null
        val apkFile = File(sourcePath)
        if (!apkFile.exists() || !apkFile.canRead()) return@runCatching null
        val lastUpdate = getInstalledLastUpdateMillis(context) ?: apkFile.lastModified()
        val stamp = "${apkFile.length()}_$lastUpdate"

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(PREF_CACHED_SOURCE_STAMP, null) == stamp) {
            prefs.getString(PREF_CACHED_SOURCE_SHA256, null)
                ?.takeIf { SHA256_HEX_REGEX.matches(it) }
                ?.let { return@runCatching it.lowercase(Locale.ROOT) }
        }

        val digest = MessageDigest.getInstance("SHA-256")
        apkFile.inputStream().use { input ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        val sha = digest.digest().joinToString("") { "%02x".format(it) }
        prefs.edit()
            .putString(PREF_CACHED_SOURCE_STAMP, stamp)
            .putString(PREF_CACHED_SOURCE_SHA256, sha)
            .apply()
        sha
    }.getOrNull()

    fun savePendingInstallApk(context: Context, apkFile: File) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(PREF_PENDING_INSTALL_APK, apkFile.absolutePath).commit()
    }

    fun getPendingInstallApk(context: Context): File? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val path = prefs.getString(PREF_PENDING_INSTALL_APK, null) ?: return null
        val file = File(path)
        val updatesDir = File(context.applicationContext.cacheDir, UPDATES_DIR_NAME).canonicalFile
        val isScoped = runCatching {
            file.canonicalFile.path.startsWith(updatesDir.path + File.separator)
        }.getOrDefault(false)
        return if (isScoped && file.exists() && file.length() > 0L) file else {
            prefs.edit().remove(PREF_PENDING_INSTALL_APK).apply()
            null
        }
    }

    fun clearPendingInstallApk(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(PREF_PENDING_INSTALL_APK).commit()
    }

    fun cleanupOldUpdateApks(context: Context) {
        runCatching {
            val dir = File(context.applicationContext.cacheDir, UPDATES_DIR_NAME)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    fun canInstallUnknownApps(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        )
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        release: GitHubReleaseInfo,
        onProgress: (ApkDownloadProgress) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val initialUrl = validateApkDownloadUrl(release.apkDownloadUrl)
                ?: error("This release does not include a valid GitHub APK download URL.")

            val updatesDir = File(context.applicationContext.cacheDir, UPDATES_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }
            cleanupOldUpdateApks(context)

            val partFile = File(updatesDir, "$UPDATE_APK_FILENAME.part")
            val finalFile = File(updatesDir, UPDATE_APK_FILENAME)

            var currentUrl = initialUrl
            var redirects = 0
            while (redirects <= MAX_ASSET_REDIRECTS) {
                val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = false
                    useCaches = false
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "RogueCheckers/${BuildConfig.VERSION_NAME}")
                }
                try {
                    val code = conn.responseCode
                    if (code in listOf(301, 302, 303, 307, 308)) {
                        if (redirects >= MAX_ASSET_REDIRECTS) error("Too many redirects while downloading APK.")
                        val location = conn.getHeaderField("Location")
                        currentUrl = validateApkDownloadUrl(location)
                            ?: error("Blocked unsafe APK redirect host.")
                        redirects++
                        continue
                    }
                    if (code !in 200..299) error("Download failed (HTTP $code).")

                    val contentLength = conn.contentLengthLong.takeIf { it > 0L }
                        ?: release.apkSizeBytes ?: -1L
                    if (contentLength > MAX_APK_BYTES) {
                        error("Update APK exceeds maximum allowed size.")
                    }

                    val digest = MessageDigest.getInstance("SHA-256")
                    var downloaded = 0L
                    var lastReported = 0L
                    onProgress(ApkDownloadProgress(0L, contentLength, "Downloading update…"))

                    conn.inputStream.use { input ->
                        partFile.outputStream().use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                downloaded += read
                                if (downloaded > MAX_APK_BYTES) {
                                    partFile.delete()
                                    error("Update APK exceeds maximum allowed size.")
                                }
                                digest.update(buf, 0, read)
                                output.write(buf, 0, read)
                                if (downloaded - lastReported >= 64 * 1024L || (contentLength > 0L && downloaded >= contentLength)) {
                                    lastReported = downloaded
                                    onProgress(ApkDownloadProgress(downloaded, contentLength, "Downloading update…"))
                                }
                            }
                            output.fd.sync()
                        }
                    }

                    onProgress(ApkDownloadProgress(downloaded, downloaded, "Verifying update…"))
                    val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                    val expectedSha256 = release.apkSha256?.lowercase(Locale.ROOT)
                    if (expectedSha256 != null && !actualSha256.equals(expectedSha256, ignoreCase = true)) {
                        partFile.delete()
                        error("Downloaded APK checksum mismatch. Update aborted for safety.")
                    }

                    if (!partFile.renameTo(finalFile)) {
                        partFile.copyTo(finalFile, overwrite = true)
                        partFile.delete()
                    }

                    val archiveInfo = getArchivePackageInfoWithSignatures(context, finalFile)
                    if (archiveInfo == null || archiveInfo.packageName != context.packageName) {
                        finalFile.delete()
                        error("Downloaded APK could not be parsed or does not match this app's package name.")
                    }

                    val installedInfo = getInstalledPackageInfoWithSignatures(context)
                    val archiveVersionCode = getPackageVersionCode(archiveInfo)
                    val installedVersionCode = installedInfo?.let { getPackageVersionCode(it) }
                    if (installedVersionCode != null && archiveVersionCode < installedVersionCode) {
                        finalFile.delete()
                        error(
                            "Downloaded build ($archiveVersionCode) is older than installed build ($installedVersionCode). " +
                                "Android blocks downgrades.",
                        )
                    }

                    val installedCerts = installedInfo?.let { extractSigningCertSha256Set(it) }.orEmpty()
                    val archiveCerts = extractSigningCertSha256Set(archiveInfo)
                    if (installedCerts.isNotEmpty() && archiveCerts.isNotEmpty() && installedCerts.intersect(archiveCerts).isEmpty()) {
                        val instShort = installedCerts.first().take(12)
                        val archShort = archiveCerts.first().take(12)
                        finalFile.delete()
                        error(
                            "Signing key mismatch (installed $instShort… vs GitHub $archShort…). " +
                                "Uninstall this copy once and install the GitHub APK directly so future updates work in place.",
                        )
                    }

                    return@runCatching finalFile
                } finally {
                    conn.disconnect()
                }
            }
            error("Too many redirects while downloading APK.")
        }.onFailure { err ->
            Log.w(TAG, "APK download/verify failed: ${err.message}")
        }
    }

    /**
     * Installs [apkFile] using Android's official [PackageInstaller] Session API so the OS copies
     * the APK directly into its staging area and reports exact status/error codes to
     * [ApkInstallStatusReceiver]. Falls back to `ACTION_VIEW` with a `ClipData`-backed
     * [FileProvider] URI if creating the session fails.
     */
    suspend fun installApk(context: Context, apkFile: File): Result<Unit> = withContext(Dispatchers.IO) {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return@withContext Result.failure(IllegalStateException("Update APK file is missing or empty."))
        }

        val sessionResult = runCatching {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setInstallReason(PackageManager.INSTALL_REASON_USER)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                }
            }
            val sessionId = packageInstaller.createSession(params)
            val session = packageInstaller.openSession(sessionId)
            try {
                apkFile.inputStream().use { input ->
                    session.openWrite(UPDATE_APK_FILENAME, 0, apkFile.length()).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                        }
                        session.fsync(output)
                    }
                }
                val statusIntent = Intent(context, ApkInstallStatusReceiver::class.java).apply {
                    action = ACTION_INSTALL_STATUS
                    setPackage(context.packageName)
                }
                val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    statusIntent,
                    piFlags,
                )
                session.commit(pendingIntent.intentSender)
            } catch (err: Throwable) {
                runCatching { session.abandon() }
                throw err
            } finally {
                runCatching { session.close() }
            }
        }

        if (sessionResult.isSuccess) return@withContext Result.success(Unit)

        val sessionErr = sessionResult.exceptionOrNull()
        Log.w(TAG, "PackageInstaller session failed (${sessionErr?.message}), trying ACTION_VIEW fallback.")
        val fallbackResult = withContext(Dispatchers.Main) {
            launchApkInstallerWithResult(context, apkFile)
        }
        if (fallbackResult.isSuccess) return@withContext Result.success(Unit)

        val fallbackErr = fallbackResult.exceptionOrNull()
        val combined = listOfNotNull(
            sessionErr?.message?.takeIf { it.isNotBlank() },
            fallbackErr?.message?.takeIf { it.isNotBlank() },
        ).distinct().joinToString(" / ")
        Result.failure(
            IllegalStateException(
                combined.ifBlank { "Could not start Android's package installer." },
            ),
        )
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        return launchApkInstallerWithResult(context, apkFile).isSuccess
    }

    private fun launchApkInstallerWithResult(context: Context, apkFile: File): Result<Unit> = runCatching {
        if (!apkFile.exists() || apkFile.length() <= 0L) error("Update APK file is missing or empty.")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("Rogue Checkers Update", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }.onFailure { err ->
        Log.w(TAG, "Failed launching APK installer: ${err.message}")
    }

    internal fun formatInstallFailureMessage(status: Int, statusMessage: String?): String {
        val base = when (status) {
            PackageInstaller.STATUS_FAILURE_CONFLICT ->
                "Signing key conflict with the installed app. Uninstall this copy once and install the GitHub APK directly so future updates match."
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                "This APK is incompatible with the installed version or device (possible version downgrade)."
            PackageInstaller.STATUS_FAILURE_INVALID ->
                "Android could not parse the downloaded APK file. Try downloading again or open the GitHub page."
            PackageInstaller.STATUS_FAILURE_STORAGE ->
                "Not enough free storage space to install the update."
            PackageInstaller.STATUS_FAILURE_BLOCKED ->
                "Installation was blocked by Android or Play Protect. Check device security settings or open the GitHub page."
            PackageInstaller.STATUS_FAILURE_ABORTED ->
                "Update installation was canceled."
            else ->
                "Android failed to install the update."
        }
        val cleanDetail = statusMessage?.trim()?.takeIf { it.isNotBlank() }
        return if (cleanDetail != null && !base.contains(cleanDetail, ignoreCase = true)) {
            "$base ($cleanDetail)"
        } else {
            base
        }
    }

    private fun getInstalledPackageInfoWithSignatures(context: Context): PackageInfo? = runCatching {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(flags.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, flags)
        }
    }.getOrNull()

    private fun getArchivePackageInfoWithSignatures(context: Context, apkFile: File): PackageInfo? {
        val pm = context.packageManager
        val primaryFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(primaryFlags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, primaryFlags)
            }
        }.getOrNull()
        if (info != null) return info

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
            }
        }.getOrNull()
    }

    private fun getPackageVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    private fun extractSigningCertSha256Set(info: PackageInfo): Set<String> {
        val bytesList = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo
                if (signingInfo != null) {
                    val signers = if (signingInfo.hasMultipleSigners()) {
                        signingInfo.apkContentsSigners
                    } else {
                        signingInfo.signingCertificateHistory
                    }
                    signers?.forEach { sig -> add(sig.toByteArray()) }
                }
            }
            if (isEmpty()) {
                @Suppress("DEPRECATION")
                info.signatures?.forEach { sig -> add(sig.toByteArray()) }
            }
        }
        return bytesList.mapNotNull { bytes ->
            runCatching {
                MessageDigest.getInstance("SHA-256")
                    .digest(bytes)
                    .joinToString("") { "%02X".format(it) }
            }.getOrNull()
        }.toSet()
    }

    fun openReleasePage(context: Context, releasePageUrl: String): Boolean {
        val safeUrl = validateGitHubPageUrl(releasePageUrl) ?: return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.onFailure { err ->
            Log.w(TAG, "Failed opening release page: ${err.message}")
        }.getOrDefault(false)
    }

    private fun fetchApiJson(initialUrl: String): Result<String> = runCatching {
        var currentUrl = validateGitHubApiUrl(initialUrl)
            ?: error("Invalid GitHub API URL.")
        var redirects = 0

        while (redirects <= MAX_API_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "RogueCheckers/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code in listOf(301, 302, 307, 308)) {
                    if (redirects >= MAX_API_REDIRECTS) error("Too many redirects from GitHub.")
                    val location = conn.getHeaderField("Location")
                    currentUrl = validateGitHubApiUrl(location)
                        ?: error("Blocked unsafe redirect host.")
                    redirects++
                    continue
                }
                if (code == 404) error("No public GitHub release found for this repository.")
                if (code !in 200..299) error("GitHub returned HTTP $code.")

                val stream = conn.inputStream
                val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    val sb = StringBuilder()
                    val buf = CharArray(4096)
                    var total = 0
                    while (true) {
                        val read = reader.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_API_RESPONSE_BYTES) error("Release response exceeded size limit.")
                        sb.append(buf, 0, read)
                    }
                    sb.toString()
                }
                return@runCatching body
            } finally {
                conn.disconnect()
            }
        }
        error("Too many redirects from GitHub.")
    }
}
