package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountCacheManager
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountSaveCartridgeTest {

    private lateinit var context: Context

    private companion object {
        const val FRAMES_PREFS = "rogue_checkers_account_frames_v1"
        const val GACHA_PREFS = "rogue_checkers_waifu_gacha_v1"
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.cacheDir, "rogue_checkers_accounts").deleteRecursively()
        File(context.filesDir, "rogue_checkers_accounts").deleteRecursively()
        listOf(
            "rogue_checkers_offline_v1",
            AccountCacheManager.AUDIO_PREFS_NAME,
            FRAMES_PREFS,
            GACHA_PREFS,
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun `save includes game cartridge icon type plus gacha and frame stores`() {
        context.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE)
            .edit()
            .putString("profile_json", """{"displayName":"Tester","coins":12345}""")
            .commit()
        context.getSharedPreferences(GACHA_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("gacha_state_json", """{"ownedCounts":{"s1_001":2}}""")
            .commit()
        context.getSharedPreferences(FRAMES_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("equipped_frame_id", "frame_ember")
            .commit()

        val saved = AccountCacheManager.saveAccountCacheSync(
            context = context,
            accountKey = "alpha",
            savedAtMillis = 50_000L,
        ).getOrThrow()

        assertEquals(AccountCacheManager.SAVE_ICON_TYPE, saved.iconType)
        val stores = JSONObject(saved.payloadJson).getJSONObject("stores")
        assertTrue(stores.has(GACHA_PREFS))
        assertTrue(stores.has(FRAMES_PREFS))
    }

    @Test
    fun `loadMostRecentAccountCacheSync selects newest save across accounts`() {
        context.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE)
            .edit()
            .putString("profile_json", """{"displayName":"Older","coins":100}""")
            .commit()
        AccountCacheManager.saveAccountCacheSync(
            context = context,
            accountKey = "account_old",
            savedAtMillis = 10_000L,
        ).getOrThrow()

        context.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE)
            .edit()
            .putString("profile_json", """{"displayName":"Newest","coins":9999}""")
            .commit()
        AccountCacheManager.saveAccountCacheSync(
            context = context,
            accountKey = "account_new",
            savedAtMillis = 90_000L,
        ).getOrThrow()

        val newest = AccountCacheManager.loadMostRecentAccountCacheSync(context)
        assertNotNull(newest)
        assertEquals("account_new", newest?.accountKey)
        assertEquals(90_000L, newest?.savedAtMillis)
        assertEquals(AccountCacheManager.SAVE_ICON_TYPE, newest?.iconType)
    }

    @Test
    fun `restoreAccountCacheIfNewerSync restores newest save and skips when up to date`() {
        context.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE)
            .edit()
            .putString("profile_json", """{"displayName":"SavedChamp","coins":55555}""")
            .commit()
        AccountCacheManager.saveAccountCacheSync(
            context = context,
            accountKey = "slot_b",
            savedAtMillis = 75_000L,
        ).getOrThrow()

        // Wipe local prefs to simulate fresh launch / older state
        context.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences(AccountCacheManager.AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()

        val restored = AccountCacheManager.restoreAccountCacheIfNewerSync(context)
        assertNotNull(restored)
        assertEquals("slot_b", restored?.accountKey)
        assertEquals("slot_b", AccountCacheManager.getActiveAccountKey(context))
        assertEquals(55555, AccountCacheManager.extractSummary(context).coins)

        // Second check with same timestamp should be a no-op
        val second = AccountCacheManager.restoreAccountCacheIfNewerSync(context)
        assertNull(second)
    }
}
