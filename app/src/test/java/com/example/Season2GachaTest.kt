package com.example

import com.example.data.WaifuGachaState
import com.example.data.WaifuGachaStore
import com.example.game.AggregatedModifiers
import com.example.game.CheckersEngine
import com.example.game.GameMode
import com.example.game.Player
import com.example.game.WaifuCardCatalog
import com.example.game.WaifuRarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class Season2GachaTest {

    @Test
    fun season2Has100ListedChessCardsAnd6HiddenRelics() {
        val listed = WaifuCardCatalog.season2Cards
        val relics = WaifuCardCatalog.season2SecretRelics
        val pool = WaifuCardCatalog.summonableCardsFor(WaifuCardCatalog.SEASON_2_NUMBER)

        assertEquals(100, listed.size)
        assertEquals(100, listed.map { it.id }.toSet().size)
        assertEquals((1..100).toList(), listed.map { it.cardNumber })
        assertTrue(listed.all { it.season == WaifuCardCatalog.SEASON_2_NUMBER && !it.isSecret })

        assertEquals(40, listed.count { it.rarity == WaifuRarity.COMMON })
        assertEquals(28, listed.count { it.rarity == WaifuRarity.RARE })
        assertEquals(18, listed.count { it.rarity == WaifuRarity.EPIC })
        assertEquals(10, listed.count { it.rarity == WaifuRarity.LEGENDARY })
        assertEquals(4, listed.count { it.rarity == WaifuRarity.MYTHIC })

        assertEquals(6, relics.size)
        assertEquals(6, relics.map { it.id }.toSet().size)
        assertTrue(relics.all { it.season == WaifuCardCatalog.SEASON_2_NUMBER && it.isSecret && it.rarity == WaifuRarity.RELIC })
        assertTrue(relics.none { it.id in listed.map { c -> c.id } })

        // Zero ID overlap with Season 1
        val s1Ids = WaifuCardCatalog.summonableCardsFor(WaifuCardCatalog.SEASON_NUMBER).map { it.id }.toSet()
        assertTrue(pool.none { it.id in s1Ids })

        // Exact rates within Season 2 sum to 100%
        assertEquals(106, pool.size)
        val sumRates = pool.sumOf { WaifuCardCatalog.exactCardRatePct(it) }
        assertEquals(100.0, sumRates, 0.0001)

        // All Season 2 portraits map cleanly to valid drawable resource IDs
        pool.forEach { card ->
            assertNotEquals("Missing portrait for ${card.id}", 0, WaifuCardCatalog.portraitResFor(card))
            assertEquals(card, WaifuCardCatalog.getById(card.id))
        }
    }

    @Test
    fun rollingIsScopedToSelectedSeasonAndRespectsIndependentPity() {
        val s2Roll = WaifuCardCatalog.rollPulls(
            count = 10,
            alreadyOwnedIds = emptySet(),
            currentPity = 0,
            season = WaifuCardCatalog.SEASON_2_NUMBER,
            random = Random(99),
        )
        assertEquals(10, s2Roll.results.size)
        assertTrue(s2Roll.results.all { it.card.season == WaifuCardCatalog.SEASON_2_NUMBER })
        assertTrue(s2Roll.results.any { it.card.rarity.sortOrder >= WaifuRarity.EPIC.sortOrder })

        val s1Roll = WaifuCardCatalog.rollPulls(
            count = 10,
            alreadyOwnedIds = emptySet(),
            currentPity = 0,
            season = WaifuCardCatalog.SEASON_NUMBER,
            random = Random(99),
        )
        assertTrue(s1Roll.results.all { it.card.season == WaifuCardCatalog.SEASON_NUMBER })

        // Hard pity on Season 2 yields a Season 2 Mythic and resets pity to 0
        val pityRoll = WaifuCardCatalog.rollPulls(
            count = 1,
            alreadyOwnedIds = emptySet(),
            currentPity = WaifuCardCatalog.PITY_LIMIT - 1,
            season = WaifuCardCatalog.SEASON_2_NUMBER,
            random = Random(13),
        )
        assertEquals(WaifuCardCatalog.SEASON_2_NUMBER, pityRoll.results.single().card.season)
        assertEquals(WaifuRarity.MYTHIC, pityRoll.results.single().card.rarity)
        assertTrue(pityRoll.results.single().triggeredPity)
        assertEquals(0, pityRoll.updatedPityCounter)
    }

    @Test
    fun gachaStorePersistsSeason2CardsAndIndependentPity() {
        val context = RuntimeEnvironment.getApplication()
        val store = WaifuGachaStore(context, userId = "s2_test_user")
        store.clear()

        val s1Card = WaifuCardCatalog.season1Cards.first()
        val s2Card = WaifuCardCatalog.season2Cards.first()
        val s2Relic = WaifuCardCatalog.season2SecretRelics.first()

        val initial = WaifuGachaState(
            ownedIds = setOf(s1Card.id, s2Card.id, s2Relic.id),
            ownedCounts = mapOf(s1Card.id to 2, s2Card.id to 3, s2Relic.id to 1),
            equippedCardId = s2Relic.id,
            totalPulls = 22,
            pityCounter = 7,
            pityCounterS2 = 19,
            duplicateCoinsConverted = 12_500L,
        )
        store.save(initial)
        val loaded = store.load()

        assertEquals(setOf(s1Card.id, s2Card.id, s2Relic.id), loaded.ownedIds)
        assertEquals(3, loaded.countFor(s2Card.id))
        assertEquals(s2Relic.id, loaded.equippedCardId)
        assertEquals(7, loaded.pityFor(WaifuCardCatalog.SEASON_NUMBER))
        assertEquals(19, loaded.pityFor(WaifuCardCatalog.SEASON_2_NUMBER))
        assertEquals(1, loaded.uniqueOwnedCountFor(WaifuCardCatalog.SEASON_NUMBER))
        assertEquals(1, loaded.uniqueOwnedCountFor(WaifuCardCatalog.SEASON_2_NUMBER))
        assertEquals(2, loaded.totalUniqueListedOwnedCount)
        assertEquals(200, loaded.totalListedCardCount)
        assertEquals(0, loaded.secretRelicsOwnedCountFor(WaifuCardCatalog.SEASON_NUMBER))
        assertEquals(1, loaded.secretRelicsOwnedCountFor(WaifuCardCatalog.SEASON_2_NUMBER))
        assertEquals(1, loaded.totalSecretRelicsOwnedCount)

        // Ensure equipping a Season 2 Secret Relic produces a valid Roguelike board
        val boosted = WaifuCardCatalog.applyBoost(AggregatedModifiers(), loaded.equippedCard)
        val board = CheckersEngine.createInitialBoard(
            mode = GameMode.ROGUELIKE,
            floor = 1,
            mods = boosted,
            boardSize = CheckersEngine.BOARD_SIZE,
        )
        assertFalse(board.isEmpty())
        assertTrue(board.any { it.owner == Player.RED })
        assertTrue(board.any { it.owner == Player.DARK })
        store.clear()
    }
}
