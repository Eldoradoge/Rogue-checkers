package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

data class GitHubReleaseInfo(
    val versionName: String,
    val versionCode: Int?,
    val releasePageUrl: String,
    val apkAssetName: String?,
    val apkDownloadUrl: String? = null,
    val apkSizeBytes: Long? = null,
    val apkSha256: String? = null,
    val signingCertSha256: String? = null,
    val title: String,
    val releaseNotes: String,
    val publishedAt: String?,
    val isNewer: Boolean,
) {
    val canSelfUpdate: Boolean get() = !apkDownloadUrl.isNullOrBlank()
}

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int, val checkedRepo: String) : UpdateCheckResult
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

/**
 * GitHub Release self-updater (non-Google-Play sideload edition).
 *
 * Checks `https://api.github.com/repos/<owner>/<repo>/releases/latest` over HTTPS,
 * downloads the `.apk` asset from allowlisted GitHub hosts into app-private cache,
 * verifies the published SHA-256 checksum and package name, saves the player's game,
 * and launches Android's system package installer via a scoped FileProvider URI.
 */
object GitHubUpdateChecker {

    private const val TAG = "GitHubUpdateChecker"
    private const val PREFS_NAME = "rogue_checkers_audio_prefs"
    private const val PREF_GITHUB_REPO = "github_update_repo"
    private const val UPDATES_DIR_NAME = "updates"
    private const val UPDATE_APK_FILENAME = "rogue-checkers-update.apk"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_API_REDIRECTS = 2
    private const val MAX_ASSET_REDIRECTS = 5
    private const val MAX_API_RESPONSE_BYTES = 256 * 1024
    private const val MAX_APK_BYTES = 250L * 1024L * 1024L
    private const val DEFAULT_APK_ASSET_NAME = "rogue-checkers-test.apk"

    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val SHA256_HEX_REGEX = Regex("^[a-fA-F0-9]{64}$")
    private val BODY_VERSION_REGEX = Regex(
        pattern = """\*\*Version:\*\*\s*`?v?([0-9]+(?:\.[0-9]+)*)`?(?:\s*\(build\s*`?([0-9]+)`?\))?""",
        option = RegexOption.IGNORE_CASE,
    )
    private val BODY_APK_SHA256_REGEX = Regex(
        pattern = """\*\*APK SHA-256:\*\*\s*`?([a-fA-F0-9]{64})`?""",
        option = RegexOption.IGNORE_CASE,
    )
    private val BODY_CERT_SHA256_REGEX = Regex(
        pattern = """\*\*Signing Cert SHA-256:\*\*\s*`?([a-fA-F0-9:]{64,95})`?""",
        option = RegexOption.IGNORE_CASE,
    )
    private val GENERIC_VERSION_REGEX = Regex("""v?([0-9]+(?:\.[0-9]+)+)""", RegexOption.IGNORE_CASE)
    private val GENERIC_BUILD_REGEX = Regex("""\bbuild\s*`?([0-9]+)`?""", RegexOption.IGNORE_CASE)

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

        val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
        val jsonText = fetchLatestReleaseJson(apiUrl)
            .getOrElse { err ->
                Log.w(TAG, "GitHub update check failed for $repo: ${err.message}")
                return@withContext UpdateCheckResult.Error(err.message ?: "Could not check GitHub releases.")
            }

        val parsed = parseReleaseJson(
            jsonText = jsonText,
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName,
            fallbackRepoSlug = repo,
        ) ?: return@withContext UpdateCheckResult.Error("Could not parse release metadata from GitHub.")

        if (parsed.isNewer) {
            UpdateCheckResult.UpdateAvailable(parsed, repo)
        } else {
            UpdateCheckResult.UpToDate(currentVersionName, currentVersionCode, repo)
        }
    }

    internal fun parseReleaseJson(
        jsonText: String,
        currentVersionCode: Int,
        currentVersionName: String,
        fallbackRepoSlug: String,
    ): GitHubReleaseInfo? = runCatching {
        val obj = JSONObject(jsonText)
        val tagName = obj.optString("tag_name").trim()
        val title = obj.optString("name").trim().ifBlank { tagName.ifBlank { "Latest Release" } }
        val body = obj.optString("body").trim()
        val publishedAt = obj.optString("published_at").takeIf { it.isNotBlank() }

        val rawHtmlUrl = obj.optString("html_url").takeIf { it.isNotBlank() }
            ?: "https://github.com/$fallbackRepoSlug/releases/latest"
        val safePageUrl = validateGitHubPageUrl(rawHtmlUrl) ?: return@runCatching null

        var apkAssetName: String? = null
        var apkDownloadUrl: String? = null
        var apkSizeBytes: Long? = null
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
                    if (name.equals(DEFAULT_APK_ASSET_NAME, ignoreCase = true)) break
                }
            }
        }

        val bodyMatch = BODY_VERSION_REGEX.find(body)
        val remoteVersionName = bodyMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: GENERIC_VERSION_REGEX.find(title)?.groupValues?.getOrNull(1)
            ?: tagName.takeUnless { it.equals("latest-test", ignoreCase = true) || it.equals("latest", ignoreCase = true) }
                ?.let { GENERIC_VERSION_REGEX.find(it)?.groupValues?.getOrNull(1) }
            ?: currentVersionName

        val remoteVersionCode = bodyMatch?.groupValues?.getOrNull(2)?.toIntOrNull()
            ?: GENERIC_BUILD_REGEX.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: GENERIC_BUILD_REGEX.find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()

        val apkSha256 = BODY_APK_SHA256_REGEX.find(body)?.groupValues?.getOrNull(1)?.lowercase()
            ?.takeIf { SHA256_HEX_REGEX.matches(it) }
        val certSha256 = BODY_CERT_SHA256_REGEX.find(body)?.groupValues?.getOrNull(1)?.uppercase()

        val isNewer = isReleaseNewer(
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName,
            remoteVersionCode = remoteVersionCode,
            remoteVersionName = remoteVersionName,
        )

        val excerpt = body.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(6)
            .joinToString("\n")
            .take(420)

        GitHubReleaseInfo(
            versionName = remoteVersionName,
            versionCode = remoteVersionCode,
            releasePageUrl = safePageUrl,
            apkAssetName = apkAssetName,
            apkDownloadUrl = apkDownloadUrl,
            apkSizeBytes = apkSizeBytes,
            apkSha256 = apkSha256,
            signingCertSha256 = certSha256,
            title = title,
            releaseNotes = excerpt,
            publishedAt = publishedAt,
            isNewer = isNewer,
        )
    }.getOrNull()

    fun isReleaseNewer(
        currentVersionCode: Int,
        currentVersionName: String,
        remoteVersionCode: Int?,
        remoteVersionName: String,
    ): Boolean {
        if (remoteVersionCode != null && remoteVersionCode > 0) {
            if (remoteVersionCode != currentVersionCode) {
                return remoteVersionCode > currentVersionCode
            }
        }
        return compareVersionNames(remoteVersionName, currentVersionName) > 0
    }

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
                    val expectedSha256 = release.apkSha256?.lowercase()
                    if (expectedSha256 != null && !actualSha256.equals(expectedSha256, ignoreCase = true)) {
                        partFile.delete()
                        error("Downloaded APK checksum mismatch. Update aborted for safety.")
                    }

                    if (!partFile.renameTo(finalFile)) {
                        partFile.copyTo(finalFile, overwrite = true)
                        partFile.delete()
                    }

                    val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        context.packageManager.getPackageArchiveInfo(
                            finalFile.absolutePath,
                            PackageManager.PackageInfoFlags.of(0L),
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        context.packageManager.getPackageArchiveInfo(finalFile.absolutePath, 0)
                    }
                    if (archiveInfo == null || archiveInfo.packageName != context.packageName) {
                        finalFile.delete()
                        error("Downloaded APK does not match this app's package name.")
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

    fun launchApkInstaller(context: Context, apkFile: File): Boolean = runCatching {
        if (!apkFile.exists() || apkFile.length() <= 0L) return@runCatching false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.onFailure { err ->
        Log.w(TAG, "Failed launching APK installer: ${err.message}")
    }.getOrDefault(false)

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

    private fun fetchLatestReleaseJson(initialUrl: String): Result<String> = runCatching {
        var currentUrl = validateGitHubApiUrl(initialUrl)
            ?: error("Invalid GitHub API URL.")
        var redirects = 0

        while (redirects <= MAX_API_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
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
