package com.example

import com.example.game.AggregatedModifiers
import com.example.game.CheckersEngine
import com.example.game.GameMode
import com.example.game.Player
import com.example.game.WaifuCardCatalog
import com.example.game.WaifuRarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WaifuGachaCatalogTest {

    @Test
    fun season1HasExactly100UniqueCardsWithValidRarityDistribution() {
        val cards = WaifuCardCatalog.season1Cards
        assertEquals(100, cards.size)
        assertEquals(100, cards.map { it.id }.toSet().size)
        assertEquals((1..100).toList(), cards.map { it.cardNumber })

        assertEquals(40, cards.count { it.rarity == WaifuRarity.COMMON })
        assertEquals(28, cards.count { it.rarity == WaifuRarity.RARE })
        assertEquals(18, cards.count { it.rarity == WaifuRarity.EPIC })
        assertEquals(10, cards.count { it.rarity == WaifuRarity.LEGENDARY })
        assertEquals(4, cards.count { it.rarity == WaifuRarity.MYTHIC })

        val totalRate = WaifuRarity.entries.sumOf { it.dropRatePct }
        assertEquals(100.0, totalRate, 0.0001)
    }

    @Test
    fun pullPricingAppliesTenPullDiscount() {
        assertEquals(10_000L, WaifuCardCatalog.costForPullCount(1))
        assertEquals(90_000L, WaifuCardCatalog.costForPullCount(10))
        assertEquals(100_000L, 10L * WaifuCardCatalog.costForPullCount(1))
    }

    @Test
    fun chaseCardsHaveHarderDropRatesThanRegularCardsInSameRarity() {
        val mythicCards = WaifuCardCatalog.season1Cards.filter { it.rarity == WaifuRarity.MYTHIC }
        val minMythic = mythicCards.minOf { WaifuCardCatalog.exactCardRatePct(it) }
        val maxMythic = mythicCards.maxOf { WaifuCardCatalog.exactCardRatePct(it) }
        assertTrue("Expected ultra-chase Mythics to be rarer than standard Mythics", minMythic < maxMythic)

        val legRegular = WaifuCardCatalog.season1Cards.first { it.rarity == WaifuRarity.LEGENDARY && !it.isChase }
        val legChase = WaifuCardCatalog.season1Cards.first { it.rarity == WaifuRarity.LEGENDARY && it.isChase }
        assertTrue(WaifuCardCatalog.exactCardRatePct(legChase) < WaifuCardCatalog.exactCardRatePct(legRegular))

        val sumExactRates = WaifuCardCatalog.summonableCardsFor(WaifuCardCatalog.SEASON_NUMBER).sumOf { WaifuCardCatalog.exactCardRatePct(it) }
        assertEquals(100.0, sumExactRates, 0.0001)
    }

    @Test
    fun duplicatePullsConvertDirectlyIntoCoins() {
        val allIds = WaifuCardCatalog.season1Cards.map { it.id }.toSet()
        val outcome = WaifuCardCatalog.rollPulls(
            count = 10,
            alreadyOwnedIds = allIds,
            currentPity = 0,
            random = Random(42),
        )
        assertEquals(10, outcome.results.size)
        outcome.results.forEach { result ->
            assertFalse(result.isNew)
            assertEquals(result.card.rarity.duplicateRefundCoins, result.coinsRefunded)
        }
        assertEquals(outcome.results.sumOf { it.coinsRefunded }, outcome.totalRefundCoins)
        assertTrue(outcome.totalRefundCoins >= 10L * WaifuRarity.COMMON.duplicateRefundCoins)
    }

    @Test
    fun tenPullGuaranteesEpicOrHigher() {
        repeat(25) { seed ->
            val outcome = WaifuCardCatalog.rollPulls(
                count = 10,
                alreadyOwnedIds = emptySet(),
                currentPity = 0,
                random = Random(1000 + seed),
            )
            assertTrue(
                "Expected at least one EPIC+ card on 10x pull (seed=$seed)",
                outcome.results.any { it.card.rarity.sortOrder >= WaifuRarity.EPIC.sortOrder },
            )
        }
    }

    @Test
    fun hardPityGuaranteesMythicOn50thPullAndResets() {
        val outcome = WaifuCardCatalog.rollPulls(
            count = 1,
            alreadyOwnedIds = emptySet(),
            currentPity = WaifuCardCatalog.PITY_LIMIT - 1,
            random = Random(7),
        )
        assertEquals(WaifuRarity.MYTHIC, outcome.results.single().card.rarity)
        assertTrue(outcome.results.single().triggeredPity)
        assertEquals(0, outcome.updatedPityCounter)
    }

    @Test
    fun equippedMythicBoostSpawnsValidRoguelikeBoard() {
        val mythic = WaifuCardCatalog.season1Cards.last { it.rarity == WaifuRarity.MYTHIC }
        val boosted = WaifuCardCatalog.applyBoost(AggregatedModifiers(), mythic)
        assertTrue(boosted.rewardBonusPct >= 35)
        assertTrue(boosted.backlineAssassins >= 1)
        assertTrue(boosted.reviveCount >= 1)

        val board = CheckersEngine.createInitialBoard(
            mode = GameMode.ROGUELIKE,
            floor = 1,
            mods = boosted,
            boardSize = CheckersEngine.BOARD_SIZE,
        )
        assertTrue(board.any { it.owner == Player.RED })
        assertTrue(board.any { it.owner == Player.DARK })
        val redCoords = board.filter { it.owner == Player.RED }.map { it.row to it.col }
        assertEquals("All player pieces must occupy distinct squares", redCoords.size, redCoords.toSet().size)
    }

    @Test
    fun secretRelicCardsUnlistedInChecklistAndApplyCleanly() {
        val secrets = WaifuCardCatalog.secretRelicCards
        assertEquals(6, secrets.size)
        assertTrue(secrets.all { it.isSecret && it.rarity == WaifuRarity.RELIC })
        assertTrue(secrets.none { it.id in WaifuCardCatalog.season1Cards.map { c -> c.id } })
        assertEquals(106, WaifuCardCatalog.summonableCardsFor(WaifuCardCatalog.SEASON_NUMBER).size)
        assertEquals(212, WaifuCardCatalog.allSummonableCards.size)

        val sumAllExactRates = WaifuCardCatalog.summonableCardsFor(WaifuCardCatalog.SEASON_NUMBER).sumOf { WaifuCardCatalog.exactCardRatePct(it) }
        assertEquals(100.0, sumAllExactRates, 0.0001)

        secrets.forEach { relic ->
            assertEquals(relic, WaifuCardCatalog.getById(relic.id))
            assertEquals(60_000L, relic.rarity.duplicateRefundCoins)
            val boosted = WaifuCardCatalog.applyBoost(AggregatedModifiers(), relic)
            assertTrue(boosted.rewardBonusPct >= 45)
            assertTrue(boosted.reviveCount >= 1)
            val board = CheckersEngine.createInitialBoard(
                mode = GameMode.ROGUELIKE,
                floor = 1,
                mods = boosted,
                boardSize = CheckersEngine.BOARD_SIZE,
            )
            assertTrue(board.any { it.owner == Player.RED })
            assertTrue(board.any { it.owner == Player.DARK })
        }
    }

    @Test
    fun gachaAchievementsExistAndSecretsAreHiddenUntilUnlocked() {
        val gachaAchs = com.example.achievements.AchievementCatalog.all.filter {
            it.category == com.example.achievements.AchievementCategory.GACHA
        }
        assertEquals(18, gachaAchs.size)
        assertEquals(gachaAchs.size, gachaAchs.map { it.id }.toSet().size)

        val secretFirst = com.example.achievements.AchievementCatalog.getById("gacha_secret_relic_first")
        val secretAll = com.example.achievements.AchievementCatalog.getById("gacha_secret_relic_all")
        assertTrue(secretFirst?.isHiddenUntilUnlocked == true)
        assertTrue(secretAll?.isHiddenUntilUnlocked == true)

        assertTrue(com.example.achievements.AchievementCatalog.getById("gacha_first_legendary") != null)
        assertTrue(com.example.achievements.AchievementCatalog.getById("gacha_season_1_complete") != null)
        assertTrue(com.example.achievements.AchievementCatalog.getById("gacha_equip_card") != null)
    }

    @Test
    fun noDifferentNamesSharePortrait_sameNameUpgradesAreFoil_topTwoRaritiesAreBeach() {
        val all = WaifuCardCatalog.summonableCardsFor(WaifuCardCatalog.SEASON_NUMBER)

        // No two different character names may share the same portraitKey
        all.groupBy { it.portraitKey }.forEach { (key, cards) ->
            val names = cards.map { it.name }.toSet()
            assertEquals("Portrait '$key' shared across different names: $names", 1, names.size)
        }

        // Every character has at most 1 non-foil base card; all higher/additional editions are foil
        all.groupBy { it.name }.forEach { (name, cards) ->
            val nonFoilCount = cards.count { !it.isFoil }
            assertTrue("Character '$name' has $nonFoilCount non-foil cards (expected <= 1)", nonFoilCount <= 1)
            val higherCards = cards.filter { it.rarity.sortOrder > WaifuRarity.COMMON.sortOrder }
            assertTrue("Upgraded cards for '$name' must be foil", higherCards.all { it.isFoil })
        }

        // Top 2 rarities: 4 Mythic + 2 Beach Relics are Beach Episode variants;
        // 4 Yandere Secret Relics reuse their dedicated portraits as holographic Relic foils.
        val topTwo = all.filter { it.rarity == WaifuRarity.MYTHIC || it.rarity == WaifuRarity.RELIC }
        assertEquals(10, topTwo.size)
        val beachTopTwo = topTwo.filter { it.isBeachVariant }
        assertEquals(6, beachTopTwo.size)
        beachTopTwo.forEach { card ->
            assertTrue("${card.name} (${card.rarity}) must be foil", card.isFoil)
            assertTrue("${card.name} portrait '${card.portraitKey}' must be a beach portrait", card.portraitKey.startsWith("beach_"))
        }
        val yandereRelics = topTwo.filter { it.isSecret && !it.isBeachVariant }
        assertEquals(4, yandereRelics.size)
        assertEquals(setOf("Aurelia", "Carmilla", "Celeste", "Vespera"), yandereRelics.map { it.name }.toSet())
        yandereRelics.forEach { card ->
            assertTrue("${card.name} must be foil", card.isFoil)
            assertTrue("${card.name} must be chase", card.isChase)
            assertEquals("YANDERE RELIC FOIL", card.foilLabel)
        }
    }
}
