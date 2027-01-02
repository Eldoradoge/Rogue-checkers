package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountCacheManager
import com.example.data.ApkInstallStatusReceiver
import com.example.data.GitHubUpdateChecker
import com.example.data.InstallSessionEvent
import com.example.data.SavedGameSnapshot
import com.example.data.SavedGameStore
import com.example.game.CheckersEngine
import com.example.game.GameMode
import com.example.game.Player
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UpdateAndAutoLoadTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        listOf(
            "rogue_checkers_offline_v1",
            "rogue_checkers_saves_v1",
            "rogue_checkers_achievements_v1",
            "rogue_checkers_combo_skins_v1",
            "rogue_checkers_music_tracks_v1",
            "rogue_checkers_audio_prefs",
            "rogue_checkers_rival_voices_v1",
            "rogue_checkers_rival_skins_v1",
            "rogue_checkers_account_frames_v1",
            "rogue_checkers_waifu_gacha_v1",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
        context.cacheDir.resolve("rogue_checkers_accounts").deleteRecursively()
        context.filesDir.resolve("rogue_checkers_accounts").deleteRecursively()
    }

    @Test
    fun parseReleaseJson_matchesBuildApkWorkflowFormat() {
        val sampleSha = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        val json = """
            {
              "tag_name": "latest-test",
              "name": "Rogue Checkers v13.2 — Latest Test APK",
              "html_url": "https://github.com/alice/rogue-checkers/releases/tag/latest-test",
              "published_at": "2027-01-01T10:00:00Z",
              "body": "Download **rogue-checkers-test.apk** on an Android device.\n\n- **Edition:** M18+ GitHub Edition\n- **Version:** `v13.2` (build `14`)\n- **Commit:** `abc1234`\n- **APK SHA-256:** `$sampleSha`\n- **Signing Cert SHA-256:** `AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99`",
              "assets": [
                {
                  "name": "rogue-checkers-test.apk",
                  "size": 123456,
                  "browser_download_url": "https://github.com/alice/rogue-checkers/releases/download/latest-test/rogue-checkers-test.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubUpdateChecker.parseReleaseJson(
            jsonText = json,
            currentVersionCode = 12,
            currentVersionName = "12.0",
            fallbackRepoSlug = "alice/rogue-checkers",
        )
        assertNotNull(parsed)
        assertEquals("13.2", parsed!!.versionName)
        assertEquals(14, parsed.versionCode)
        assertEquals("rogue-checkers-test.apk", parsed.apkAssetName)
        assertEquals(
            "https://github.com/alice/rogue-checkers/releases/download/latest-test/rogue-checkers-test.apk",
            parsed.apkDownloadUrl,
        )
        assertEquals(123456L, parsed.apkSizeBytes)
        assertEquals(sampleSha, parsed.apkSha256)
        assertTrue(parsed.canSelfUpdate)
        assertEquals("https://github.com/alice/rogue-checkers/releases/tag/latest-test", parsed.releasePageUrl)
        assertTrue(parsed.isNewer)
    }

    @Test
    fun isReleaseNewer_handlesVersionCodeAndSemver() {
        assertTrue(GitHubUpdateChecker.isReleaseNewer(12, "12.0", 13, "12.0"))
        assertFalse(GitHubUpdateChecker.isReleaseNewer(12, "12.0", 12, "12.0"))
        assertFalse(GitHubUpdateChecker.isReleaseNewer(12, "12.0", 11, "13.0"))
        assertTrue(GitHubUpdateChecker.isReleaseNewer(12, "12.0", null, "12.1"))
        assertFalse(GitHubUpdateChecker.isReleaseNewer(12, "12.1", null, "12.0"))
        assertFalse(GitHubUpdateChecker.isReleaseNewer(12, "12.1", null, "12.1"))
    }

    @Test
    fun evaluateIsUpdateNewer_detectsRollingUpdateByHashAndTimestamp() {
        val installedSha = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        val newerSha = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        val installedAt = 1_700_000_000_000L
        val newerAt = installedAt + 5 * 60_000L

        // Same versionCode/versionName, different SHA-256, newer timestamp -> detected as update
        val (isNewerHash, noteHash) = GitHubUpdateChecker.evaluateIsUpdateNewer(
            currentVersionCode = 12,
            currentVersionName = "12.0",
            remoteVersionCode = 12,
            remoteVersionName = "12.0",
            installedApkSha256 = installedSha,
            remoteApkSha256 = newerSha,
            installedUpdatedAtMillis = installedAt,
            remoteAssetUpdatedAtMillis = newerAt,
        )
        assertTrue(isNewerHash)
        assertNotNull(noteHash)

        // Same SHA-256 -> up to date even if timestamp differs
        val (isSameHash, _) = GitHubUpdateChecker.evaluateIsUpdateNewer(
            currentVersionCode = 12,
            currentVersionName = "12.0",
            remoteVersionCode = 12,
            remoteVersionName = "12.0",
            installedApkSha256 = installedSha,
            remoteApkSha256 = installedSha,
            installedUpdatedAtMillis = installedAt,
            remoteAssetUpdatedAtMillis = newerAt,
        )
        assertFalse(isSameHash)

        // Older explicit versionCode -> never prompt downgrade even if SHA-256 differs
        val (isOlderCode, _) = GitHubUpdateChecker.evaluateIsUpdateNewer(
            currentVersionCode = 14,
            currentVersionName = "12.0.2",
            remoteVersionCode = 12,
            remoteVersionName = "12.0",
            installedApkSha256 = installedSha,
            remoteApkSha256 = newerSha,
            installedUpdatedAtMillis = installedAt,
            remoteAssetUpdatedAtMillis = newerAt,
        )
        assertFalse(isOlderCode)

        // No remote SHA-256, newer asset timestamp beyond skew buffer -> detected as update
        val (isNewerTs, noteTs) = GitHubUpdateChecker.evaluateIsUpdateNewer(
            currentVersionCode = 12,
            currentVersionName = "12.0",
            remoteVersionCode = null,
            remoteVersionName = "12.0",
            installedApkSha256 = installedSha,
            remoteApkSha256 = null,
            installedUpdatedAtMillis = installedAt,
            remoteAssetUpdatedAtMillis = newerAt,
        )
        assertTrue(isNewerTs)
        assertNotNull(noteTs)

        // Within 60s skew buffer and no SHA-256 -> up to date
        val (withinSkew, _) = GitHubUpdateChecker.evaluateIsUpdateNewer(
            currentVersionCode = 12,
            currentVersionName = "12.0",
            remoteVersionCode = 12,
            remoteVersionName = "12.0",
            installedApkSha256 = null,
            remoteApkSha256 = null,
            installedUpdatedAtMillis = installedAt,
            remoteAssetUpdatedAtMillis = installedAt + 30_000L,
        )
        assertFalse(withinSkew)
    }

    @Test
    fun parseReleaseJson_supportsAlternateMarkdownAndNativeAssetDigest() {
        val digestHex = "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789"
        val json = """
            {
              "tag_name": "latest-test",
              "name": "Nightly Build",
              "html_url": "https://github.com/alice/rogue-checkers/releases/tag/latest-test",
              "published_at": "2027-01-01T10:00:00Z",
              "body": "**Version**: v12.0.5 (build 17)\nSome release notes here.",
              "assets": [
                {
                  "name": "rogue-checkers-test.apk",
                  "size": 200000,
                  "digest": "sha256:$digestHex",
                  "updated_at": "2027-01-01T10:05:00.123Z",
                  "browser_download_url": "https://github.com/alice/rogue-checkers/releases/download/latest-test/rogue-checkers-test.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubUpdateChecker.parseReleaseJson(
            jsonText = json,
            currentVersionCode = 12,
            currentVersionName = "12.0",
            fallbackRepoSlug = "alice/rogue-checkers",
        )
        assertNotNull(parsed)
        assertEquals("12.0.5", parsed!!.versionName)
        assertEquals(17, parsed.versionCode)
        assertEquals(digestHex, parsed.apkSha256)
        assertTrue(parsed.isNewer)
        assertNotNull(parsed.assetUpdatedAtMillis)
        assertEquals(
            GitHubUpdateChecker.parseIsoTimestampMillis("2027-01-01T10:05:00.123Z"),
            parsed.assetUpdatedAtMillis,
        )
    }

    @Test
    fun parseReleaseJson_supportsVersionCodeAndVersionNameKeyValueFormat() {
        val json = """
            {
              "tag_name": "v14.1.0",
              "name": "Release 14.1.0",
              "html_url": "https://github.com/alice/rogue-checkers/releases/tag/v14.1.0",
              "published_at": "2027-01-02T08:00:00Z",
              "body": "versionName=14.1.0\nversionCode=21",
              "assets": [
                {
                  "name": "app-release.apk",
                  "size": 300000,
                  "browser_download_url": "https://github.com/alice/rogue-checkers/releases/download/v14.1.0/app-release.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubUpdateChecker.parseReleaseJson(
            jsonText = json,
            currentVersionCode = 12,
            currentVersionName = "12.0",
            fallbackRepoSlug = "alice/rogue-checkers",
        )
        assertNotNull(parsed)
        assertEquals("14.1.0", parsed!!.versionName)
        assertEquals(21, parsed.versionCode)
        assertTrue(parsed.isNewer)
    }

    @Test
    fun pickBestReleaseFromList_skipsDraftsAndPicksNewestApkRelease() {
        val listJson = """
            [
              {
                "draft": true,
                "tag_name": "v99.0.0",
                "name": "Draft v99.0.0",
                "html_url": "https://github.com/alice/rogue-checkers/releases/tag/v99.0.0",
                "body": "versionCode=99",
                "assets": [
                  {
                    "name": "rogue-checkers-test.apk",
                    "browser_download_url": "https://github.com/alice/rogue-checkers/releases/download/v99.0.0/rogue-checkers-test.apk"
                  }
                ]
              },
              {
                "draft": false,
                "tag_name": "v12.0",
                "name": "Old Release v12.0",
                "html_url": "https://github.com/alice/rogue-checkers/releases/tag/v12.0",
                "published_at": "2026-12-01T00:00:00Z",
                "body": "**Version:** `v12.0` (build `12`)",
                "assets": [
                  {
                    "name": "rogue-checkers-test.apk",
                    "browser_download_url": "https://github.com/alice/rogue-checkers/releases/download/v12.0/rogue-checkers-test.apk"
                  }
                ]
              },
              {
                "draft": false,
                "tag_name": "v15.0",
                "name": "Notes Only v15.0",
                "html_url": "https://github.com/alice/rogue-checkers/releases/tag/v15.0",
                "published_at": "2027-01-05T00:00:00Z",
                "body": "**Version:** `v15.0` (build `25`)",
                "assets": []
              },
              {
                "draft": false,
                "tag_name": "latest-test",
                "name": "Rolling Test",
                "html_url": "https://github.com/alice/rogue-checkers/releases/tag/latest-test",
                "published_at": "2027-01-03T00:00:00Z",
                "body": "**Version:** `v12.0.5` (build `17`)",
                "assets": [
                  {
                    "name": "rogue-checkers-test.apk",
                    "updated_at": "2027-01-03T00:10:00Z",
                    "browser_download_url": "https://github.com/alice/rogue-checkers/releases/download/latest-test/rogue-checkers-test.apk"
                  }
                ]
              }
            ]
        """.trimIndent()

        val best = GitHubUpdateChecker.pickBestReleaseFromList(
            jsonArrayText = listJson,
            currentVersionCode = 12,
            currentVersionName = "12.0",
            fallbackRepoSlug = "alice/rogue-checkers",
        )
        assertNotNull(best)
        assertEquals("12.0.5", best!!.versionName)
        assertEquals(17, best.versionCode)
        assertTrue(best.canSelfUpdate)
        assertTrue(best.isNewer)
    }

    @Test
    fun parseIsoTimestampMillis_parsesStandardAndFractionalUtc() {
        val base = GitHubUpdateChecker.parseIsoTimestampMillis("2027-01-01T10:00:00Z")
        val frac = GitHubUpdateChecker.parseIsoTimestampMillis("2027-01-01T10:00:00.500Z")
        assertNotNull(base)
        assertNotNull(frac)
        assertEquals(500L, frac!! - base!!)
        assertNull(GitHubUpdateChecker.parseIsoTimestampMillis("not-a-timestamp"))
        assertNull(GitHubUpdateChecker.parseIsoTimestampMillis(null))
    }

    @Test
    fun repoSlugAndUrlValidation_rejectsUnsafeInputs() {
        assertEquals("alice/rogue-checkers", GitHubUpdateChecker.normalizeRepoSlug("https://github.com/alice/rogue-checkers.git"))
        assertEquals("alice/rogue-checkers", GitHubUpdateChecker.normalizeRepoSlug("  alice/rogue-checkers/  "))
        assertNull(GitHubUpdateChecker.normalizeRepoSlug("alice/../evil"))
        assertNull(GitHubUpdateChecker.normalizeRepoSlug("not-a-repo"))
        assertNull(GitHubUpdateChecker.normalizeRepoSlug("https://evil.com/alice/repo"))

        assertEquals(
            "https://github.com/alice/rogue-checkers/releases/latest",
            GitHubUpdateChecker.validateGitHubPageUrl("https://github.com/alice/rogue-checkers/releases/latest"),
        )
        assertNull(GitHubUpdateChecker.validateGitHubPageUrl("http://github.com/alice/rogue-checkers/releases/latest"))
        assertNull(GitHubUpdateChecker.validateGitHubPageUrl("https://evil.com/alice/rogue-checkers/releases/latest"))
        assertNull(GitHubUpdateChecker.validateGitHubPageUrl("https://user:pass@github.com/alice/rogue-checkers"))
        assertNull(GitHubUpdateChecker.validateGitHubPageUrl("javascript:alert(1)"))

        assertEquals(
            "https://objects.githubusercontent.com/github-production-release-asset/123/abc",
            GitHubUpdateChecker.validateApkDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/123/abc"),
        )
        assertNull(GitHubUpdateChecker.validateApkDownloadUrl("http://objects.githubusercontent.com/abc"))
        assertNull(GitHubUpdateChecker.validateApkDownloadUrl("https://evil.com/app.apk"))
        assertNull(GitHubUpdateChecker.validateApkDownloadUrl("https://github.com/alice/../evil.apk"))
    }

    @Test
    fun defaultProfileDoesNotShadowCachedSaveOnLaunch() {
        // Save a real roguelike progress snapshot into AccountCacheManager at t=1000
        val realStore = SavedGameStore(context, "offline_local")
        val board = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 4)
        realStore.save(
            SavedGameSnapshot(
                mode = GameMode.ROGUELIKE,
                isUpgradeDraft = false,
                board = board,
                turn = Player.RED,
                forcedPieceId = null,
                lastMoveFrom = null,
                lastMoveTo = null,
                floor = 4,
                runScore = 450,
                matchScore = 120,
                capturesThisMatch = 3,
                runTotalCaptures = 14,
                runCoinsEarned = 95,
                noProgressPlies = 0,
                activeModifiers = emptyMap(),
                upgradeDraftOptionIds = emptyList(),
                draftRerollsRemaining = 1,
                revivesRemaining = 0,
                totalPlayerCapturesForHeal = 0,
                undoStack = emptyList(),
                savedAtMillis = 1_000L,
            ),
        )
        assertTrue(AccountCacheManager.hasMeaningfulLocalProgress(context))
        val savedCache = AccountCacheManager.saveAccountCacheSync(context, savedAtMillis = 1_000L)
        assertTrue(savedCache.isSuccess)

        // Simulate a fresh install / cleared prefs where ensureProfile wrote an untouched default profile
        // with a NEWER local timestamp
        context.getSharedPreferences("rogue_checkers_saves_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE).edit()
            .putString(
                "profile_json",
                """{"displayName":"Tactician","coins":150,"totalGames":0,"totalWins":0,"bestRogueFloor":0,"bestRogueScore":0,"unlockedBoardSkins":["obsidian_slate"],"unlockedPieceSkins":["tournament_disc"]}""",
            )
            .commit()
        context.getSharedPreferences("rogue_checkers_audio_prefs", Context.MODE_PRIVATE).edit()
            .putLong(AccountCacheManager.PREF_LAST_LOCAL_SAVE_MILLIS, 5_000L)
            .commit()

        assertFalse(AccountCacheManager.hasMeaningfulLocalProgress(context))

        val restored = AccountCacheManager.restoreAccountCacheIfNewerSync(context)
        assertNotNull(restored)
        assertEquals(4, realStore.load(GameMode.ROGUELIKE)?.floor)
    }

    @Test
    fun savedGameStore_recoversLegacyUserIdPrefix() {
        val legacyStore = SavedGameStore(context, "old_uid_123")
        val board = CheckersEngine.createInitialBoard(GameMode.AI_MEDIUM, floor = 0)
        legacyStore.save(
            SavedGameSnapshot(
                mode = GameMode.AI_MEDIUM,
                isUpgradeDraft = false,
                board = board,
                turn = Player.RED,
                forcedPieceId = null,
                lastMoveFrom = null,
                lastMoveTo = null,
                floor = 0,
                runScore = 0,
                matchScore = 80,
                capturesThisMatch = 2,
                runTotalCaptures = 2,
                runCoinsEarned = 20,
                noProgressPlies = 0,
                activeModifiers = emptyMap(),
                upgradeDraftOptionIds = emptyList(),
                draftRerollsRemaining = 1,
                revivesRemaining = 0,
                totalPlayerCapturesForHeal = 0,
                undoStack = emptyList(),
                savedAtMillis = 2_000L,
            ),
        )

        val currentStore = SavedGameStore(context, "offline_local")
        val loaded = currentStore.loadAll()
        assertNotNull(loaded[GameMode.AI_MEDIUM])
        assertEquals(80, loaded[GameMode.AI_MEDIUM]?.matchScore)
    }

    @Test
    fun formatInstallFailureMessage_mapsStatusesClearly() {
        val conflict = GitHubUpdateChecker.formatInstallFailureMessage(
            PackageInstaller.STATUS_FAILURE_CONFLICT,
            "INSTALL_FAILED_UPDATE_INCOMPATIBLE",
        )
        assertTrue(conflict.contains("Signing key conflict", ignoreCase = true))
        assertTrue(conflict.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE"))

        val incompat = GitHubUpdateChecker.formatInstallFailureMessage(
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE,
            null,
        )
        assertTrue(incompat.contains("downgrade", ignoreCase = true))

        val invalid = GitHubUpdateChecker.formatInstallFailureMessage(
            PackageInstaller.STATUS_FAILURE_INVALID,
            null,
        )
        assertTrue(invalid.contains("parse", ignoreCase = true))

        val storage = GitHubUpdateChecker.formatInstallFailureMessage(
            PackageInstaller.STATUS_FAILURE_STORAGE,
            null,
        )
        assertTrue(storage.contains("storage", ignoreCase = true))

        val blocked = GitHubUpdateChecker.formatInstallFailureMessage(
            PackageInstaller.STATUS_FAILURE_BLOCKED,
            null,
        )
        assertTrue(blocked.contains("blocked", ignoreCase = true))

        val aborted = GitHubUpdateChecker.formatInstallFailureMessage(
            PackageInstaller.STATUS_FAILURE_ABORTED,
            null,
        )
        assertTrue(aborted.contains("canceled", ignoreCase = true))
    }

    @Test
    fun pendingInstallApk_persistsOnlyWithinUpdatesCacheDir() {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val validApk = File(updatesDir, "rogue-checkers-update.apk").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        GitHubUpdateChecker.savePendingInstallApk(context, validApk)
        assertEquals(validApk.canonicalPath, GitHubUpdateChecker.getPendingInstallApk(context)?.canonicalPath)

        GitHubUpdateChecker.clearPendingInstallApk(context)
        assertNull(GitHubUpdateChecker.getPendingInstallApk(context))

        // Path outside cacheDir/updates/ must be rejected and cleared
        val outsideFile = File(context.filesDir, "evil.apk").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        GitHubUpdateChecker.savePendingInstallApk(context, outsideFile)
        assertNull(GitHubUpdateChecker.getPendingInstallApk(context))
        outsideFile.delete()
        validApk.delete()
    }

    @Test
    fun apkInstallStatusReceiver_emitsFailureAndIgnoresUnexpectedAction() = runBlocking {
        val receiver = ApkInstallStatusReceiver()
        val deferred = async {
            withTimeoutOrNull(2_000L) {
                GitHubUpdateChecker.installEvents.first()
            }
        }
        // Give collector a moment to subscribe
        kotlinx.coroutines.yield()

        // Unexpected action should be ignored
        receiver.onReceive(
            context,
            Intent("com.evil.WRONG_ACTION").putExtra(
                PackageInstaller.EXTRA_STATUS,
                PackageInstaller.STATUS_SUCCESS,
            ),
        )
        // Valid failure callback should emit Failed with friendly message
        receiver.onReceive(
            context,
            Intent(GitHubUpdateChecker.ACTION_INSTALL_STATUS)
                .putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_CONFLICT)
                .putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, "INSTALL_FAILED_UPDATE_INCOMPATIBLE"),
        )
        val event = deferred.await()
        assertTrue(event is InstallSessionEvent.Failed)
        val failed = event as InstallSessionEvent.Failed
        assertTrue(failed.message.contains("Signing key conflict", ignoreCase = true))
    }
}
