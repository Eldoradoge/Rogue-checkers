package com.example

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.achievements.AchievementStore
import com.example.data.AccountCacheManager
import com.example.data.AccountFrameState
import com.example.data.AccountFrameStore
import com.example.data.ComboSkinState
import com.example.data.ComboSkinStore
import com.example.data.LocalGameRepository
import com.example.data.MusicTrackState
import com.example.data.MusicTrackStore
import com.example.data.RivalSkinStore
import com.example.data.SavedGameStore
import com.example.data.WaifuGachaStore
import com.example.game.AccountFrameCatalog
import com.example.game.CutInDisplayMode
import com.example.game.RivalSkinCatalog
import com.example.ui.RogueCheckersViewModel
import com.example.ui.UiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsToggleTest {

    private lateinit var context: Context

    private companion object {
        const val USER_ID = "offline_local"
        const val YANDERE_BOARD_ID = "yandere_heart"
        const val YANDERE_PIECE_ID = "yandere_heart_pieces"
        const val YANDERE_COMBO_ID = "combo_yandere_heart"
        const val YANDERE_MUSIC_ID = "music_yandere_heart"
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.cacheDir, "rogue_checkers_accounts").deleteRecursively()
        File(context.filesDir, "rogue_checkers_accounts").deleteRecursively()
        listOf(
            "rogue_checkers_offline_v1",
            "rogue_checkers_saves_v1",
            "rogue_checkers_achievements_v1",
            "rogue_checkers_combo_skins_v1",
            "rogue_checkers_music_tracks_v1",
            "rogue_checkers_audio_prefs",
            "rogue_checkers_rival_voices_v1",
            RivalSkinStore.PREFS_NAME,
            "rogue_checkers_account_frames_v1",
            "rogue_checkers_waifu_gacha_v1",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    private fun createViewModel(): RogueCheckersViewModel {
        return RogueCheckersViewModel(
            repository = LocalGameRepository(context, USER_ID),
            savedGameStore = SavedGameStore(context, USER_ID),
            achievementStore = AchievementStore(context, USER_ID),
            comboSkinStore = ComboSkinStore(context, USER_ID),
            musicTrackStore = MusicTrackStore(context, USER_ID),
            currentUserId = USER_ID,
            initialDisplayName = "Tester",
            rivalSkinStore = RivalSkinStore,
            appContext = context,
            accountFrameStore = AccountFrameStore(context, USER_ID),
            waifuGachaStore = WaifuGachaStore(context, USER_ID),
        )
    }

    @Test
    fun `turning yandere mode off disables theme and reverts equipped exclusives while keeping unlocks`() = runBlocking {
        val yanderePlayerRival = RivalSkinCatalog.playerRivals.first { it.isYandereExclusive }
        val yandereOpponentRival = RivalSkinCatalog.opponentRivals.first { it.isYandereExclusive }
        val yandereFrame = AccountFrameCatalog.frames.first { it.isYandereExclusive }

        val repo = LocalGameRepository(context, USER_ID)
        val initialProfile = repo.observeProfile(USER_ID).first()!!
        repo.grantAchievementSkins(
            boardSkinIds = listOf(YANDERE_BOARD_ID),
            pieceSkinIds = listOf(YANDERE_PIECE_ID),
            currentProfile = initialProfile,
        )
        repo.unlockAndEquipBoardSkin(YANDERE_BOARD_ID, 0L, repo.observeProfile(USER_ID).first()!!, alreadyUnlocked = true)
        repo.unlockAndEquipPieceSkin(YANDERE_PIECE_ID, 0L, repo.observeProfile(USER_ID).first()!!, alreadyUnlocked = true)

        val comboStore = ComboSkinStore(context, USER_ID)
        comboStore.save(
            ComboSkinState(
                unlockedIds = setOf(ComboSkinState.DEFAULT_COMBO_SKIN_ID, YANDERE_COMBO_ID),
                equippedId = YANDERE_COMBO_ID,
            ),
        )
        val musicStore = MusicTrackStore(context, USER_ID)
        musicStore.save(
            MusicTrackState(
                unlockedIds = setOf(MusicTrackState.DEFAULT_TRACK_ID, YANDERE_MUSIC_ID),
                equippedId = YANDERE_MUSIC_ID,
            ),
        )
        val frameStore = AccountFrameStore(context, USER_ID)
        frameStore.save(
            AccountFrameState(
                unlockedIds = setOf(AccountFrameState.DEFAULT_FRAME_ID, yandereFrame.id),
                equippedId = yandereFrame.id,
            ),
        )

        RivalSkinStore.unlockRival(context, yanderePlayerRival.id)
        RivalSkinStore.unlockRival(context, yandereOpponentRival.id)
        RivalSkinStore.savePlayerRival(context, yanderePlayerRival.id)
        RivalSkinStore.saveOpponentRival(context, yandereOpponentRival.id)
        RivalSkinStore.saveYandereModeEnabled(context, true)

        val vm = RogueCheckersViewModel(
            repository = repo,
            savedGameStore = SavedGameStore(context, USER_ID),
            achievementStore = AchievementStore(context, USER_ID),
            comboSkinStore = comboStore,
            musicTrackStore = musicStore,
            currentUserId = USER_ID,
            initialDisplayName = "Tester",
            rivalSkinStore = RivalSkinStore,
            appContext = context,
            accountFrameStore = frameStore,
            waifuGachaStore = WaifuGachaStore(context, USER_ID),
        )

        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.isYandereThemeActive())

        vm.setYandereModeEnabled(false)
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(vm.isYandereThemeActive())
        assertFalse(vm.rivalSkinState.value.yandereModeEnabled)
        assertFalse(RivalSkinStore.load(context).yandereModeEnabled)

        // Equipped cosmetics revert to Classic defaults
        assertEquals(RivalSkinCatalog.DEFAULT_PLAYER_RIVAL_ID, vm.rivalSkinState.value.equippedPlayerRivalId)
        assertEquals(RivalSkinCatalog.DEFAULT_OPPONENT_RIVAL_ID, vm.rivalSkinState.value.equippedOpponentRivalId)
        assertEquals(ComboSkinState.DEFAULT_COMBO_SKIN_ID, vm.comboSkinState.value.equippedId)
        assertEquals(MusicTrackState.DEFAULT_TRACK_ID, vm.musicTrackState.value.equippedId)
        assertEquals(AccountFrameState.DEFAULT_FRAME_ID, vm.accountFrameState.value.equippedId)

        val updatedProfile = repo.observeProfile(USER_ID).first()!!
        assertEquals("obsidian_slate", updatedProfile.equippedBoardSkin)
        assertEquals("tournament_disc", updatedProfile.equippedPieceSkin)

        // All unlocked items stay unlocked
        assertTrue(yanderePlayerRival.id in vm.rivalSkinState.value.unlockedRivalIds)
        assertTrue(yandereOpponentRival.id in vm.rivalSkinState.value.unlockedRivalIds)
        assertTrue(YANDERE_COMBO_ID in vm.comboSkinState.value.unlockedIds)
        assertTrue(YANDERE_MUSIC_ID in vm.musicTrackState.value.unlockedIds)
        assertTrue(yandereFrame.id in vm.accountFrameState.value.unlockedIds)
        assertTrue(YANDERE_BOARD_ID in updatedProfile.unlockedBoardSkins)
        assertTrue(YANDERE_PIECE_ID in updatedProfile.unlockedPieceSkins)
    }

    @Test
    fun `settings toggles persist immediately to store and account cache`() {
        // Seed meaningful progress so persistAccountCacheNow writes a cache snapshot
        context.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE)
            .edit()
            .putString("profile_json", """{"displayName":"Tester","coins":5000}""")
            .commit()

        val vm = createViewModel()
        vm.setYandereModeEnabled(true)
        vm.setUiFlirtEnabled(false)
        vm.setCutInDisplayMode(CutInDisplayMode.OFF)
        vm.setBattleTransitionsEnabled(false)
        vm.setYandereModeEnabled(false)
        shadowOf(Looper.getMainLooper()).idle()

        // Clear live prefs and restore from AccountCacheManager snapshot
        context.getSharedPreferences(RivalSkinStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("rogue_checkers_offline_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AccountCacheManager.AUDIO_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()

        val restored = AccountCacheManager.restoreAccountCacheIfNewerSync(context)
        assertTrue(restored != null)

        val reloaded = RivalSkinStore.load(context)
        assertFalse(reloaded.yandereModeEnabled)
        assertFalse(reloaded.uiFlirtEnabled)
        assertEquals(CutInDisplayMode.OFF, reloaded.cutInDisplayMode)
        assertFalse(reloaded.battleTransitionsEnabled)
    }
}
