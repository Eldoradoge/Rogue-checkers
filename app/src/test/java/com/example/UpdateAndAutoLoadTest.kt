package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountCacheManager
import com.example.data.GitHubUpdateChecker
import com.example.data.SavedGameSnapshot
import com.example.data.SavedGameStore
import com.example.game.CheckersEngine
import com.example.game.GameMode
import com.example.game.Player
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
}
