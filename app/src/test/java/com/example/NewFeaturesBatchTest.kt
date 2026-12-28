package com.example

import com.example.achievements.AchievementCatalog
import com.example.achievements.AchievementCategory
import com.example.achievements.AchievementProgress
import com.example.audio.RivalCutInEvent
import com.example.audio.RivalMood
import com.example.audio.RivalSpeaker
import com.example.audio.RivalVoiceBank
import com.example.audio.armorBreakStageForLosses
import com.example.audio.armorIntegrityFraction
import com.example.game.AccountFrameCatalog
import com.example.game.CheckersAi
import com.example.game.CheckersEngine
import com.example.game.ComboSkinCatalog
import com.example.game.GameMode
import com.example.game.MusicTrackCatalog
import com.example.game.Player
import com.example.game.RivalSkinCatalog
import com.example.game.RogueModifierCatalog
import com.example.game.RoguelikeScaling
import com.example.game.SkinCatalog
import com.example.game.SynergyResonance
import com.example.game.TowerClimbEvent
import com.example.game.UpgradeRarity
import com.example.ui.components.lewdAnimeColorMatrix
import com.example.ui.components.mangaInkColorMatrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewFeaturesBatchTest {

    @Test
    fun npcOnlyModifiers_areExcludedFromPlayerDraftAndAvailableForBossRolls() {
        val enemyOnly = RogueModifierCatalog.enemyOnlyModifiers
        assertEquals(12, enemyOnly.size)

        val playerPoolIds = RogueModifierCatalog.all.map { it.id }.toSet()
        enemyOnly.forEach { mod ->
            assertFalse("Enemy-only modifier ${mod.id} must not be in player pool", mod.id in playerPoolIds)
            assertTrue(RogueModifierCatalog.isEnemyOnly(mod.id))
            assertNotNull("Enemy-only modifier ${mod.id} must resolve via getById", RogueModifierCatalog.getById(mod.id))
        }

        // Verify none leak into draftChoices across multiple floors
        for (floor in listOf(2, 10, 25, 50, 75)) {
            val draft = RogueModifierCatalog.draftChoices(activeModifiers = emptyMap(), floor = floor, count = 5)
            draft.forEach { choice ->
                assertFalse("Draft leaked enemy-only modifier ${choice.id}", RogueModifierCatalog.isEnemyOnly(choice.id))
            }
        }

        // Verify boss rolls can actually select enemy-only modifiers
        var sawEnemyOnly = false
        for (attempt in 0 until 25) {
            val rolled = RogueModifierCatalog.rollBossModifiers(floor = 60)
            if (rolled.keys.any { RogueModifierCatalog.isEnemyOnly(it) }) {
                sawEnemyOnly = true
                break
            }
        }
        assertTrue("Expected rollBossModifiers(60) to pick at least one NPC-only modifier", sawEnemyOnly)
    }

    @Test
    fun accountFramesAndAchievements_haveExpectedCountsAndValidLinks() {
        val frames = AccountFrameCatalog.frames
        assertEquals(32, frames.size)
        assertEquals(frames.size, frames.map { it.id }.toSet().size)

        val achievements = AchievementCatalog.all
        val expectedRelics = RogueModifierCatalog.all.count { it.rarity == UpgradeRarity.RELIC }
        val expectedSynergies = SynergyResonance.entries.size
        assertEquals(46 + 16 + expectedSynergies + expectedRelics + 18, achievements.size)
        assertEquals(achievements.size, achievements.map { it.id }.toSet().size)

        // All 4 categories populated
        AchievementCategory.entries.forEach { category ->
            assertTrue(
                "Category $category should contain achievements",
                achievements.any { it.category == category },
            )
        }

        // Verify every frame reward on achievements resolves to a real frame
        achievements.mapNotNull { it.rewardFrameId }.forEach { frameId ->
            assertTrue("Missing frame $frameId", frames.any { it.id == frameId })
        }

        // Verify all 10 crazy-hard Roguelike feat IDs exist and grant frames
        val featIds = listOf(
            "feat_triple_jump_turn",
            "feat_pierce_shielded_king",
            "feat_triple_elim_move",
            "feat_flawless_boss",
            "feat_one_piece_win",
            "feat_combo_10_chain",
            "feat_curse_10_clear",
            "feat_inquisitor_floor_25",
            "feat_king_hunter_3",
            "feat_grand_board_synergy",
        )
        featIds.forEach { id ->
            val def = AchievementCatalog.getById(id)
            assertNotNull("Missing feat achievement $id", def)
            assertNotNull("Feat $id must award a frame", def?.rewardFrameId)
        }
    }

    @Test
    fun achievementProgress_tracksHardAiWinsDefaultZero() {
        val progress = AchievementProgress()
        assertEquals(0, progress.hardAiWins)
    }

    @Test
    fun checkersAi_supportsSharedRoguelikeDifficulty() {
        val board = CheckersEngine.createInitialBoard(GameMode.ROGUELIKE, floor = 1)
        for (diff in listOf(GameMode.AI_EASY, GameMode.AI_MEDIUM, GameMode.AI_HARD)) {
            val move = CheckersAi.chooseMove(
                board = board,
                aiPlayer = Player.DARK,
                mode = GameMode.ROGUELIKE,
                floor = 1,
                roguelikeDifficulty = diff,
            )
            assertNotNull("AI should find a legal move for $diff", move)
        }
    }

    @Test
    fun towerClimbEvent_constructsCleanly() {
        val ev = TowerClimbEvent(
            id = 42L,
            fromFloor = 4,
            toFloor = 5,
            floorTitle = CheckersEngine.getFloorTitle(5),
            isBossFloor = CheckersEngine.isBossFloor(5),
            ascensionLabel = "",
            synergyUnlocked = "Aegis Resonance",
            difficultyLabel = "Inquisitor",
        )
        assertEquals(5, ev.toFloor)
        assertEquals("Inquisitor", ev.difficultyLabel)
    }

    @Test
    fun armorBreakHelpersAndMangaCutInModel_behaveProperly() {
        assertEquals(0, armorBreakStageForLosses(0))
        assertEquals(1, armorBreakStageForLosses(1))
        assertEquals(1, armorBreakStageForLosses(2))
        assertEquals(2, armorBreakStageForLosses(3))
        assertEquals(3, armorBreakStageForLosses(6))
        assertEquals(4, armorBreakStageForLosses(9))
        assertEquals(4, armorBreakStageForLosses(15))

        assertEquals(1.0f, armorIntegrityFraction(0), 0.001f)
        assertEquals(0.08f, armorIntegrityFraction(12), 0.001f)

        val playerLine = RivalVoiceBank.armorBreakLine(RivalSpeaker.PLAYER, 2)
        val oppLine = RivalVoiceBank.armorBreakLine(RivalSpeaker.OPPONENT, 3)
        assertTrue(playerLine.isNotBlank())
        assertTrue(oppLine.isNotBlank())

        val cutIn = RivalCutInEvent(
            speaker = RivalSpeaker.OPPONENT,
            text = oppLine,
            badge = "ARMOR BREAK",
            mood = RivalMood.BLUSHING,
            armorBroken = true,
            armorBreakStage = 3,
            victimSpeaker = RivalSpeaker.OPPONENT,
        )
        assertTrue(cutIn.armorBroken)
        assertEquals(3, cutIn.armorBreakStage)
        assertEquals(RivalSpeaker.OPPONENT, cutIn.victimSpeaker)

        for (stage in 0..4) {
            val matrix = mangaInkColorMatrix(stage)
            assertEquals(20, matrix.values.size)
        }
    }

    @Test
    fun yandereExclusiveUnlocks_arePresentUniqueAnimatedAndFilterable() {
        val yandereFrames = AccountFrameCatalog.frames.filter { it.isYandereExclusive }
        val yandereBoards = SkinCatalog.boardSkins.filter { it.isYandereExclusive }
        val yanderePieces = SkinCatalog.pieceSkins.filter { it.isYandereExclusive }

        assertEquals(6, yandereFrames.size)
        assertEquals(4, yandereBoards.size)
        assertEquals(4, yanderePieces.size)

        assertTrue(yandereFrames.all { it.isAnimated && it.costCoins >= 20000 })
        assertTrue(yandereBoards.all { it.isAnimated && it.costCoins >= 20000 })
        assertTrue(yanderePieces.all { it.isAnimated && it.costCoins >= 20000 })

        val normalFrames = AccountFrameCatalog.frames.filter { !it.isYandereExclusive }
        val normalBoards = SkinCatalog.boardSkins.filter { !it.isYandereExclusive }
        val normalPieces = SkinCatalog.pieceSkins.filter { !it.isYandereExclusive }

        assertEquals(26, normalFrames.size)
        assertTrue(normalBoards.none { it.isYandereExclusive })
        assertTrue(normalPieces.none { it.isYandereExclusive })
    }

    @Test
    fun lewdRivalVariants_areHighCostYandereExclusiveWithLewdAnimeFrames() {
        val lewdRivals = RivalSkinCatalog.rivalSkins.filter { it.isLewdVariant }
        assertEquals(4, lewdRivals.size)
        assertTrue(lewdRivals.all { it.isYandereExclusive && it.price >= 30000L })

        val playerLewd = RivalSkinCatalog.playerRivals.filter { it.isLewdVariant }
        val opponentLewd = RivalSkinCatalog.opponentRivals.filter { it.isLewdVariant }
        assertEquals(2, playerLewd.size)
        assertEquals(2, opponentLewd.size)

        val standardRivals = RivalSkinCatalog.rivalSkins.filter { !it.isYandereExclusive }
        assertEquals(4, standardRivals.size)
        assertTrue(standardRivals.none { it.isLewdVariant })

        for (stage in 0..4) {
            val matrix = lewdAnimeColorMatrix(stage)
            assertEquals(20, matrix.values.size)
        }
    }

    @Test
    fun topTierPlaysRelicsAndSynergies_allHaveAchievementsAndValidUnlocks() {
        val playIds = listOf(
            "play_quad_jump_turn",
            "play_penta_elim_move",
            "play_combo_12_chain",
            "play_combo_15_chain",
            "play_combo_20_chain",
            "play_flying_king_triple",
            "play_frost_shatter_combo",
            "play_thorn_kill_king",
            "play_revive_and_win",
            "play_coronation_smite",
            "play_chess_assassin",
            "play_triple_crown_match",
            "play_full_board_sweep",
            "play_sp_combo_6",
            "play_pvp_combo_5",
            "play_back_from_brink",
        )
        playIds.forEach { id ->
            val def = AchievementCatalog.getById(id)
            assertNotNull("Missing play/combo achievement $id", def)
            assertTrue("Play/combo $id must grant a new unlock", def?.isSecretReward == true)
        }

        // Verify all synergy combinations have achievements
        SynergyResonance.entries.forEach { syn ->
            val def = AchievementCatalog.getById("synergy_${syn.id}")
            assertNotNull("Missing synergy achievement for ${syn.id}", def)
            assertTrue(def?.isSynergyCombo == true)
        }

        // Verify every player-obtainable RELIC modifier has an achievement
        RogueModifierCatalog.all
            .filter { it.rarity == UpgradeRarity.RELIC }
            .forEach { mod ->
                val def = AchievementCatalog.getById("relic_mod_${mod.id}")
                assertNotNull("Missing relic achievement for ${mod.id}", def)
                assertTrue(def?.isRelicModifier == true)
            }

        // Verify every reward ID across all achievements resolves to a real catalog item
        val boardsById = SkinCatalog.boardSkins.associateBy { it.id }
        val piecesById = SkinCatalog.pieceSkins.associateBy { it.id }
        val combosById = ComboSkinCatalog.comboSkins.associateBy { it.id }
        val tracksById = MusicTrackCatalog.tracks.associateBy { it.id }
        val framesById = AccountFrameCatalog.frames.associateBy { it.id }

        AchievementCatalog.all.forEach { ach ->
            ach.rewardBoardSkinId?.let { assertNotNull("Missing board $it", boardsById[it]) }
            ach.rewardPieceSkinId?.let { assertNotNull("Missing piece $it", piecesById[it]) }
            ach.rewardComboSkinId?.let { assertNotNull("Missing combo $it", combosById[it]) }
            ach.rewardMusicTrackId?.let { assertNotNull("Missing music $it", tracksById[it]) }
            ach.rewardFrameId?.let { assertNotNull("Missing frame $it", framesById[it]) }
        }
    }

    @Test
    fun everyTenFloors_progressivelyIncreasesNpcDifficultyAndAiBudget() {
        val milestones = listOf(1, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 110)
        for (i in 0 until milestones.lastIndex) {
            val lower = RoguelikeScaling.forFloor(milestones[i])
            val higher = RoguelikeScaling.forFloor(milestones[i + 1])
            assertTrue(
                "Expected decadeTier at floor ${higher.floor} > floor ${lower.floor}",
                higher.decadeTier > lower.decadeTier,
            )
            assertTrue(
                "Expected threatRating at floor ${higher.floor} (${higher.threatRating}) > floor ${lower.floor} (${lower.threatRating})",
                higher.threatRating > lower.threatRating,
            )
            assertTrue(
                "Expected shieldCount at floor ${higher.floor} >= floor ${lower.floor}",
                higher.enemyShieldCount >= lower.enemyShieldCount,
            )
            val (lowExt, lowNodes) = RoguelikeScaling.aiQuiescenceBudget(lower.floor, boardSize = 8)
            val (highExt, highNodes) = RoguelikeScaling.aiQuiescenceBudget(higher.floor, boardSize = 8)
            assertTrue("Expected AI extension plies non-decreasing", highExt >= lowExt)
            assertTrue("Expected AI node budget non-decreasing", highNodes >= lowNodes)
        }
        val ev = TowerClimbEvent(
            id = 99L,
            fromFloor = 19,
            toFloor = 20,
            floorTitle = CheckersEngine.getFloorTitle(20),
            isBossFloor = true,
            ascensionLabel = RoguelikeScaling.forFloor(20).shortBadge,
            decadeTier = RoguelikeScaling.forFloor(20).decadeTier,
            decadeBonusPct = RoguelikeScaling.forFloor(20).decadeBonusPct,
        )
        assertEquals(2, ev.decadeTier)
        assertEquals(10, ev.decadeBonusPct)
    }
}
