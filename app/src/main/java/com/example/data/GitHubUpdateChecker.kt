package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class GitHubReleaseInfo(
    val versionName: String,
    val versionCode: Int?,
    val releasePageUrl: String,
    val apkAssetName: String?,
    val title: String,
    val releaseNotes: String,
    val publishedAt: String?,
    val isNewer: Boolean,
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int, val checkedRepo: String) : UpdateCheckResult
    data class UpdateAvailable(val release: GitHubReleaseInfo, val checkedRepo: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Policy-compliant GitHub Release update checker.
 *
 * Checks `https://api.github.com/repos/<owner>/<repo>/releases/latest` over HTTPS
 * and opens the validated GitHub release page in the system browser via `Intent.ACTION_VIEW`
 * after the app saves player progress. Does not download or install APKs inside the app.
 */
object GitHubUpdateChecker {

    private const val TAG = "GitHubUpdateChecker"
    private const val PREFS_NAME = "rogue_checkers_audio_prefs"
    private const val PREF_GITHUB_REPO = "github_update_repo"
    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 5_000
    private const val MAX_REDIRECTS = 2
    private const val MAX_RESPONSE_BYTES = 256 * 1024
    private const val DEFAULT_APK_ASSET_NAME = "rogue-checkers-test.apk"

    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val BODY_VERSION_REGEX = Regex(
        pattern = """\*\*Version:\*\*\s*`?v?([0-9]+(?:\.[0-9]+)*)`?(?:\s*\(build\s*`?([0-9]+)`?\))?""",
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

    /**
     * Validates that [rawUrl] is strictly an HTTPS URL pointing to `github.com`
     * with no userinfo, fragment abuse, or control characters.
     */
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
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                if (name.equals(DEFAULT_APK_ASSET_NAME, ignoreCase = true) || name.endsWith(".apk", ignoreCase = true)) {
                    apkAssetName = name
                    break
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

    /**
     * Opens the validated GitHub release page in the user's browser using zero extra permissions.
     */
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

        while (redirects <= MAX_REDIRECTS) {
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
                    if (redirects >= MAX_REDIRECTS) error("Too many redirects from GitHub.")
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
                        if (total > MAX_RESPONSE_BYTES) error("Release response exceeded size limit.")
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
