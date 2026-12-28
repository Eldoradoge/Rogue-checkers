package com.example

import com.example.achievements.AchievementCatalog
import com.example.game.AccountFrameCatalog
import com.example.game.ComboSkinCatalog
import com.example.game.MusicTrackCatalog
import com.example.game.SkinCatalog
import com.example.game.SkinTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HighTierUnlocksAndFramesTest {

    @Test
    fun allCatalogIdsAreUnique() {
        val boardIds = SkinCatalog.boardSkins.map { it.id }
        val pieceIds = SkinCatalog.pieceSkins.map { it.id }
        val comboIds = ComboSkinCatalog.comboSkins.map { it.id }
        val musicIds = MusicTrackCatalog.tracks.map { it.id }
        val frameIds = AccountFrameCatalog.frames.map { it.id }

        assertEquals(boardIds.size, boardIds.toSet().size)
        assertEquals(pieceIds.size, pieceIds.toSet().size)
        assertEquals(comboIds.size, comboIds.toSet().size)
        assertEquals(musicIds.size, musicIds.toSet().size)
        assertEquals(frameIds.size, frameIds.toSet().size)
    }

    @Test
    fun ascendantAndEternalTiersExistWithHigherPricesAndFloors() {
        val maxMythicBoard = SkinCatalog.boardSkins.filter { it.tier == SkinTier.MYTHIC && it.costCoins > 0 }.maxOf { it.costCoins }
        val minAscBoard = SkinCatalog.boardSkins.filter { it.tier == SkinTier.ASCENDANT && it.costCoins > 0 }.minOf { it.costCoins }
        val minEternalBoard = SkinCatalog.boardSkins.filter { it.tier == SkinTier.ETERNAL && it.costCoins > 0 }.minOf { it.costCoins }
        assertTrue(minAscBoard > maxMythicBoard)
        assertTrue(minEternalBoard > minAscBoard)

        assertTrue(SkinCatalog.pieceSkins.any { it.tier == SkinTier.ASCENDANT && it.unlockFloor >= 25 })
        assertTrue(SkinCatalog.pieceSkins.any { it.tier == SkinTier.ETERNAL && it.unlockFloor >= 75 })
        assertTrue(ComboSkinCatalog.comboSkins.any { it.tier == SkinTier.ASCENDANT && it.costCoins >= 12000 })
        assertTrue(ComboSkinCatalog.comboSkins.any { it.tier == SkinTier.ETERNAL && it.costCoins >= 32000 })
        assertTrue(MusicTrackCatalog.tracks.any { it.tier == SkinTier.ASCENDANT && it.costCoins >= 10500 })
        assertTrue(MusicTrackCatalog.tracks.any { it.tier == SkinTier.ETERNAL && it.costCoins >= 26000 })
    }

    @Test
    fun accountFrameCatalogIncludesDefaultShopAndAchievementFrames() {
        assertEquals(AccountFrameCatalog.DEFAULT_FRAME_ID, AccountFrameCatalog.frames.first().id)
        assertEquals(0, AccountFrameCatalog.frames.first().costCoins)
        assertTrue(AccountFrameCatalog.frames.size >= 12)
        assertTrue(AccountFrameCatalog.frames.count { it.costCoins >= 25000 } >= 2)
        assertTrue(AccountFrameCatalog.frames.count { it.unlockAchievementId != null } >= 8)
    }

    @Test
    fun bigObjectiveAchievementsPointToValidRewards() {
        val expected = listOf(
            "rogue_score_25000",
            "rogue_score_100000",
            "synergy_master",
            "curse_pact_5",
            "capture_100_career",
            "rogue_floor_25",
            "rogue_floor_50",
            "rogue_asc_2",
            "rogue_asc_3",
            "rogue_floor_100",
            "ai_trifecta",
            "veteran_10",
        )
        expected.forEach { id ->
            val def = AchievementCatalog.getById(id)
            assertNotNull("Missing achievement $id", def)
            assertTrue("Achievement $id should grant a reward", def!!.isSecretReward)
            def.rewardFrameId?.let { fId ->
                assertEquals(fId, AccountFrameCatalog.getFrame(fId).id)
            }
            def.rewardBoardSkinId?.let { bId ->
                assertEquals(bId, SkinCatalog.getBoardSkin(bId).id)
            }
            def.rewardComboSkinId?.let { cId ->
                assertEquals(cId, ComboSkinCatalog.getComboSkin(cId).id)
            }
            def.rewardMusicTrackId?.let { mId ->
                assertEquals(mId, MusicTrackCatalog.getTrack(mId).id)
            }
        }
    }
}
