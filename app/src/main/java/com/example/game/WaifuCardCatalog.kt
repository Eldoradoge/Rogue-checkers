package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.R
import kotlin.random.Random

/**
 * Rarity tiers for Season 1 Sovereign Maidens collectible cards.
 * Attire progresses tastefully from heavy gothic vanguard armor down to
 * light scout gear, ceremonial court gowns, and ethereal celestial vestments.
 */
enum class WaifuRarity(
    val displayName: String,
    val attireTierLabel: String,
    val dropRatePct: Double,
    val duplicateRefundCoins: Long,
    val accentColor: Color,
    val glowColor: Color,
    val sortOrder: Int,
    val isSecret: Boolean = false,
) {
    COMMON(
        displayName = "Common",
        attireTierLabel = "Plate Vanguard",
        dropRatePct = 57.92,
        duplicateRefundCoins = 1_500L,
        accentColor = Color(0xFF9BA7B4),
        glowColor = Color(0xFF5D6A78),
        sortOrder = 0,
    ),
    RARE(
        displayName = "Rare",
        attireTierLabel = "Scout Brigandine",
        dropRatePct = 27.0,
        duplicateRefundCoins = 3_500L,
        accentColor = Color(0xFF3CC48D),
        glowColor = Color(0xFF1F7A55),
        sortOrder = 1,
    ),
    EPIC(
        displayName = "Epic",
        attireTierLabel = "Court Ceremonial",
        dropRatePct = 11.0,
        duplicateRefundCoins = 7_500L,
        accentColor = Color(0xFFB36CFF),
        glowColor = Color(0xFF6B2CB8),
        sortOrder = 2,
    ),
    LEGENDARY(
        displayName = "Legendary",
        attireTierLabel = "Starlight Vestment",
        dropRatePct = 3.4,
        duplicateRefundCoins = 15_000L,
        accentColor = Color(0xFFFFB53D),
        glowColor = Color(0xFFC47100),
        sortOrder = 3,
    ),
    MYTHIC(
        displayName = "Mythic",
        attireTierLabel = "Celestial Sovereign",
        dropRatePct = 0.6,
        duplicateRefundCoins = 30_000L,
        accentColor = Color(0xFFFF5A9E),
        glowColor = Color(0xFFB81D65),
        sortOrder = 4,
    ),
    RELIC(
        displayName = "Relic",
        attireTierLabel = "Secret Relic",
        dropRatePct = 0.08,
        duplicateRefundCoins = 60_000L,
        accentColor = Color(0xFF4CF0FF),
        glowColor = Color(0xFF0E6C85),
        sortOrder = 5,
        isSecret = true,
    ),
}

enum class WaifuElement(
    val displayName: String,
    val tintColor: Color,
) {
    PYRE("Pyre", Color(0xFFFF6D42)),
    AEGIS("Aegis", Color(0xFF4CA8FF)),
    CROWN("Crown", Color(0xFFFFCB47)),
    SHADOW("Shadow", Color(0xFF9B7BFF)),
    ARCANA("Arcana", Color(0xFF3CE0C8)),
    ECLIPSE("Eclipse", Color(0xFFFF558B)),
}

/**
 * Tangible Roguelike bonuses granted while a card is equipped in the binder.
 */
data class WaifuBoost(
    val summary: String,
    val bonusShields: Int = 0,
    val bonusStartKings: Int = 0,
    val bonusExtraPawns: Int = 0,
    val bonusKnights: Int = 0,
    val bonusRooks: Int = 0,
    val bonusAssassins: Int = 0,
    val bonusRevives: Int = 0,
    val bonusEmberAll: Boolean = false,
    val bonusPierce: Boolean = false,
    val bonusBackstep: Boolean = false,
    val bonusFlyingKing: Boolean = false,
    val bonusLeapFriendly: Boolean = false,
    val bonusFreeRerolls: Int = 0,
    val bonusAltarChoices: Int = 0,
    val bonusRewardPct: Int = 0,
    val bonusOpeningSmite: Int = 0,
    val bonusOpeningFreeze: Int = 0,
    val bonusThornTargets: Int = 0,
    val bonusKingCaptureSmite: Int = 0,
    val bonusEliteCaptureSmite: Int = 0,
    val bonusShieldOnCrown: Int = 0,
    val bonusBurnOnCrown: Int = 0,
) {
    fun detailLines(): List<String> = buildList {
        if (bonusRewardPct > 0) add("+$bonusRewardPct% Roguelike Coin & Score Loot")
        if (bonusShields > 0) add("+$bonusShields Opening Shield(s)")
        if (bonusExtraPawns > 0) add("+$bonusExtraPawns Extra Pawn(s)")
        if (bonusStartKings > 0) add("+$bonusStartKings Starting King(s)")
        if (bonusKnights > 0) add("+$bonusKnights Royal Knight(s)")
        if (bonusRooks > 0) add("+$bonusRooks Bastion Rook(s)")
        if (bonusAssassins > 0) add("+$bonusAssassins Backline Assassin(s)")
        if (bonusRevives > 0) add("+$bonusRevives Revive Charge(s) / Floor")
        if (bonusOpeningSmite > 0) add("Smite $bonusOpeningSmite Foe(s) on Floor Start")
        if (bonusOpeningFreeze > 0) add("Freeze $bonusOpeningFreeze Foe(s) on Floor Start")
        if (bonusThornTargets > 0) add("+$bonusThornTargets Thorned Piece(s)")
        if (bonusShieldOnCrown > 0) add("+$bonusShieldOnCrown Shield(s) on Crown")
        if (bonusBurnOnCrown > 0) add("Burn $bonusBurnOnCrown Foe(s) on Crown")
        if (bonusKingCaptureSmite > 0) add("King Captures Smite $bonusKingCaptureSmite Foe(s)")
        if (bonusEliteCaptureSmite > 0) add("Elite Captures Smite $bonusEliteCaptureSmite Foe(s)")
        if (bonusEmberAll) add("Ember Splash on All Captures")
        if (bonusPierce) add("Pierce Enemy Shields")
        if (bonusBackstep) add("Pawns Gain Backstep")
        if (bonusFlyingKing) add("Kings Gain Flying Range")
        if (bonusLeapFriendly) add("Leap Over Friendly Pieces")
        if (bonusFreeRerolls > 0) add("+$bonusFreeRerolls Free Altar Reroll(s)")
        if (bonusAltarChoices > 0) add("+$bonusAltarChoices Altar Draft Choice(s)")
    }
}

data class WaifuCard(
    val id: String,
    val cardNumber: Int,
    val season: Int,
    val name: String,
    val title: String,
    val rarity: WaifuRarity,
    val element: WaifuElement,
    val portraitKey: String,
    val isChase: Boolean,
    val pullWeight: Int,
    val attireDescription: String,
    val boost: WaifuBoost,
    val isSecret: Boolean = false,
) {
    val formattedNumber: String
        get() = if (isSecret) "R${cardNumber.toString().padStart(2, '0')}" else "#${cardNumber.toString().padStart(3, '0')}"
}

data class WaifuPullResult(
    val card: WaifuCard,
    val isNew: Boolean,
    val coinsRefunded: Long,
    val triggeredPity: Boolean = false,
)

data class WaifuRollOutcome(
    val results: List<WaifuPullResult>,
    val updatedPityCounter: Int,
    val totalRefundCoins: Long,
)

/**
 * Season 1: Sovereign Maidens — 100 collectible anime cards.
 * - Single Pull: 10,000 Sovereigns
 * - 10× Pull: 90,000 Sovereigns (10% discount from 100,000)
 * - Duplicate pulls automatically convert into Sovereign coins.
 * - Hard pity guarantees a Mythic card on the 50th pull without one.
 */
object WaifuCardCatalog {
    const val SEASON_NUMBER = 1
    const val SEASON_TITLE = "Season 1 • Sovereign Maidens"
    const val SINGLE_PULL_COST = 10_000L
    const val TEN_PULL_COST = 90_000L
    const val PITY_LIMIT = 50

    fun costForPullCount(count: Int): Long = when (count) {
        10 -> TEN_PULL_COST
        else -> count.toLong().coerceAtLeast(1L) * SINGLE_PULL_COST
    }

    fun portraitResFor(card: WaifuCard): Int = when (card.portraitKey) {
        "vanguard" -> R.drawable.img_waifu_vanguard_1798493922939
        "scout" -> R.drawable.img_waifu_scout_1798493923988
        "court" -> R.drawable.img_waifu_court_1798493924221
        "celestial" -> R.drawable.img_waifu_celestial_1798493923752
        "aurelia" -> R.drawable.img_rival_aurelia_1798339319506
        "carmilla" -> R.drawable.img_rival_carmilla_1798339320294
        "celeste" -> R.drawable.img_rival_celeste_1798339321482
        "vespera" -> R.drawable.img_rival_vespera_1798339320063
        "relic_ribbon" -> R.drawable.img_waifu_relic_ribbon_1798494918208
        "relic_nature" -> R.drawable.img_waifu_relic_nature_1798494918854
        else -> R.drawable.img_waifu_vanguard_1798493922939
    }

    /** Listed 100-card checklist for Season 1. */
    val season1Cards: List<WaifuCard> by lazy { buildSeason1Cards() }

    /** Two secret unlisted Relic Rare cards for Season 1. */
    val secretRelicCards: List<WaifuCard> by lazy { buildSecretRelicCards() }

    /** Full summonable pool including the 100 listed cards and secret Relics. */
    val allSummonableCards: List<WaifuCard> by lazy { season1Cards + secretRelicCards }

    private val cardsById: Map<String, WaifuCard> by lazy {
        allSummonableCards.associateBy { it.id }
    }

    private val cardsByRarity: Map<WaifuRarity, List<WaifuCard>> by lazy {
        allSummonableCards.groupBy { it.rarity }
    }

    private val totalWeightByRarity: Map<WaifuRarity, Int> by lazy {
        cardsByRarity.mapValues { (_, list) -> list.sumOf { it.pullWeight } }
    }

    fun getById(id: String?): WaifuCard? = id?.let { cardsById[it] }

    /**
     * Exact single-pull drop percentage for an individual card before pity.
     */
    fun exactCardRatePct(card: WaifuCard): Double {
        val totalWeight = totalWeightByRarity[card.rarity]?.takeIf { it > 0 } ?: return 0.0
        return card.rarity.dropRatePct * (card.pullWeight.toDouble() / totalWeight.toDouble())
    }

    /**
     * Applies an equipped card's Roguelike bonuses on top of aggregated floor modifiers.
     */
    fun applyBoost(base: AggregatedModifiers, card: WaifuCard?): AggregatedModifiers {
        val b = card?.boost ?: return base
        return base.copy(
            extraShields = base.extraShields + b.bonusShields,
            startKings = base.startKings + b.bonusStartKings,
            extraPawns = base.extraPawns + b.bonusExtraPawns,
            extraKnights = base.extraKnights + b.bonusKnights,
            extraRooks = base.extraRooks + b.bonusRooks,
            backlineAssassins = base.backlineAssassins + b.bonusAssassins,
            reviveCount = base.reviveCount + b.bonusRevives,
            grantEmberCapture = base.grantEmberCapture || b.bonusEmberAll,
            emberForAllPieces = base.emberForAllPieces || b.bonusEmberAll,
            pierceShield = base.pierceShield || b.bonusPierce,
            grantBackstep = base.grantBackstep || b.bonusBackstep,
            grantFlyingKing = base.grantFlyingKing || b.bonusFlyingKing,
            grantLeapFriendly = base.grantLeapFriendly || b.bonusLeapFriendly,
            draftRerolls = base.draftRerolls + b.bonusFreeRerolls,
            altarExtraChoices = base.altarExtraChoices + b.bonusAltarChoices,
            rewardBonusPct = base.rewardBonusPct + b.bonusRewardPct,
            smiteOnStart = base.smiteOnStart + b.bonusOpeningSmite,
            freezeOnStart = base.freezeOnStart + b.bonusOpeningFreeze,
            thornTargets = base.thornTargets + b.bonusThornTargets,
            kingCaptureSmite = base.kingCaptureSmite + b.bonusKingCaptureSmite,
            eliteCaptureSmite = base.eliteCaptureSmite + b.bonusEliteCaptureSmite,
            shieldOnCrown = base.shieldOnCrown + b.bonusShieldOnCrown,
            burnEnemyOnCrown = base.burnEnemyOnCrown + b.bonusBurnOnCrown,
        )
    }

    /**
     * Rolls [count] cards using exact rarity percentages, weighted chase odds,
     * a guaranteed EPIC+ slot on 10× pulls if none rolled naturally, and hard
     * pity guaranteeing a MYTHIC card on the [PITY_LIMIT]th pull.
     * Duplicate pulls of already-owned cards convert directly into Sovereign coins.
     */
    fun rollPulls(
        count: Int,
        alreadyOwnedIds: Set<String>,
        currentPity: Int,
        random: Random = Random.Default,
    ): WaifuRollOutcome {
        val ownedTracker = alreadyOwnedIds.toMutableSet()
        val results = mutableListOf<WaifuPullResult>()
        var pity = currentPity.coerceAtLeast(0)
        var totalRefund = 0L

        repeat(count.coerceAtLeast(1)) { index ->
            pity += 1
            val forcedMythic = pity >= PITY_LIMIT
            val forceEpicOnLastTenPull = count == 10 &&
                index == 9 &&
                results.none { it.card.rarity.sortOrder >= WaifuRarity.EPIC.sortOrder }

            val rarity = when {
                forcedMythic -> WaifuRarity.MYTHIC
                forceEpicOnLastTenPull -> rollEpicPlusRarity(random)
                else -> rollRarity(random)
            }
            val card = pickWeightedCard(rarity, random)
            if (rarity == WaifuRarity.MYTHIC) pity = 0

            val isNew = ownedTracker.add(card.id)
            val refund = if (isNew) 0L else card.rarity.duplicateRefundCoins
            totalRefund += refund
            results += WaifuPullResult(
                card = card,
                isNew = isNew,
                coinsRefunded = refund,
                triggeredPity = forcedMythic,
            )
        }

        return WaifuRollOutcome(
            results = results,
            updatedPityCounter = pity,
            totalRefundCoins = totalRefund,
        )
    }

    private fun rollRarity(random: Random): WaifuRarity {
        val roll = random.nextDouble(0.0, 100.0)
        var cumulative = 0.0
        for (rarity in WaifuRarity.entries) {
            cumulative += rarity.dropRatePct
            if (roll < cumulative) return rarity
        }
        return WaifuRarity.COMMON
    }

    private fun rollEpicPlusRarity(random: Random): WaifuRarity {
        val epicPlus = listOf(WaifuRarity.EPIC, WaifuRarity.LEGENDARY, WaifuRarity.MYTHIC, WaifuRarity.RELIC)
        val total = epicPlus.sumOf { it.dropRatePct }
        val roll = random.nextDouble(0.0, total)
        var cumulative = 0.0
        for (rarity in epicPlus) {
            cumulative += rarity.dropRatePct
            if (roll < cumulative) return rarity
        }
        return WaifuRarity.EPIC
    }

    private fun pickWeightedCard(rarity: WaifuRarity, random: Random): WaifuCard {
        val pool = cardsByRarity[rarity] ?: season1Cards
        val totalWeight = pool.sumOf { it.pullWeight }.coerceAtLeast(1)
        var target = random.nextInt(totalWeight)
        for (card in pool) {
            if (target < card.pullWeight) return card
            target -= card.pullWeight
        }
        return pool.last()
    }

    private fun buildSeason1Cards(): List<WaifuCard> {
        val cards = mutableListOf<WaifuCard>()
        var number = 1

        // ── COMMON (40 cards, 58.0% total — Plate Vanguard full gothic armor) ──
        val commonSpecs = listOf(
            Triple("Seraphina", "Iron Wall Squire", WaifuElement.AEGIS),
            Triple("Valeria", "Crimson Gatekeeper", WaifuElement.PYRE),
            Triple("Isolde", "Ashford Halberdier", WaifuElement.AEGIS),
            Triple("Brunhilde", "Oaken Bastion", WaifuElement.CROWN),
            Triple("Klara", "Citadel Lancer", WaifuElement.AEGIS),
            Triple("Helga", "Hearthfire Guard", WaifuElement.PYRE),
            Triple("Beatrix", "Gilded Banneret", WaifuElement.CROWN),
            Triple("Mireille", "Watchtower Sentry", WaifuElement.SHADOW),
            Triple("Freya", "Frostpike Shield", WaifuElement.ARCANA),
            Triple("Astrid", "Northern Phalanx", WaifuElement.AEGIS),
            Triple("Camille", "Sanctum Halberd", WaifuElement.CROWN),
            Triple("Helena", "Sunsteel Novice", WaifuElement.PYRE),
            Triple("Ingrid", "Stormwall Knight", WaifuElement.AEGIS),
            Triple("Liselotte", "Silverthorn Guard", WaifuElement.ECLIPSE),
            Triple("Margaux", "Bellwether Warden", WaifuElement.CROWN),
            Triple("Nadia", "Emberforged Page", WaifuElement.PYRE),
            Triple("Odette", "Moatkeeper Sentinel", WaifuElement.ARCANA),
            Triple("Petra", "Granite Bulwark", WaifuElement.AEGIS),
            Triple("Rosalind", "Rose-Iron Lancer", WaifuElement.ECLIPSE),
            Triple("Sigrid", "Blackiron Herald", WaifuElement.SHADOW),
            Triple("Tamsin", "Rampart Archer", WaifuElement.SHADOW),
            Triple("Ursula", "Brimstone Shield", WaifuElement.PYRE),
            Triple("Vivienne", "Crowned Vanguard", WaifuElement.CROWN),
            Triple("Wanda", "Keepblade Recruit", WaifuElement.AEGIS),
            Triple("Yvette", "Starward Squire", WaifuElement.ARCANA),
            Triple("Zelda", "Runesteel Guard", WaifuElement.ARCANA),
            Triple("Adeline", "Vowkeeper Knight", WaifuElement.CROWN),
            Triple("Brigitte", "Cinderwall Pikeman", WaifuElement.PYRE),
            Triple("Colette", "Duskiron Sentry", WaifuElement.SHADOW),
            Triple("Dahlia", "Thornplate Warden", WaifuElement.ECLIPSE),
            Triple("Elinor", "Highgate Shield", WaifuElement.AEGIS),
            Triple("Fiora", "Ambercrest Lancer", WaifuElement.PYRE),
            Triple("Giselle", "Marble Bastion", WaifuElement.CROWN),
            Triple("Hilda", "Ironclad Steward", WaifuElement.AEGIS),
            Triple("Jolene", "Nightwatch Guard", WaifuElement.SHADOW),
            Triple("Katrin", "Vaultkeeper Plate", WaifuElement.CROWN),
            Triple("Leona", "Dawnshield Maiden", WaifuElement.PYRE),
            Triple("Melina", "Frostward Page", WaifuElement.ARCANA),
            Triple("Noelle", "Chantry Sentinel", WaifuElement.ECLIPSE),
            Triple("Ophelia", "Paleiron Lancer", WaifuElement.ARCANA),
        )
        commonSpecs.forEachIndexed { idx, (name, title, elem) ->
            val boost = when (idx % 5) {
                0 -> WaifuBoost("+1 Shield • +3% Loot", bonusShields = 1, bonusRewardPct = 3)
                1 -> WaifuBoost("+1 Pawn • +2% Loot", bonusExtraPawns = 1, bonusRewardPct = 2)
                2 -> WaifuBoost("+1 Thorn • +3% Loot", bonusThornTargets = 1, bonusRewardPct = 3)
                3 -> WaifuBoost("+1 Freeze Start • +2% Loot", bonusOpeningFreeze = 1, bonusRewardPct = 2)
                else -> WaifuBoost("+5% Loot • +1 Shield on Crown", bonusRewardPct = 5, bonusShieldOnCrown = 1)
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = name,
                title = title,
                rarity = WaifuRarity.COMMON,
                element = elem,
                portraitKey = if (idx % 7 == 6) "aurelia" else "vanguard",
                isChase = false,
                pullWeight = 10,
                attireDescription = "Full heavy gothic steel plate with layered gauntlets and heraldic cape.",
                boost = boost,
            )
        }

        // ── RARE (28 cards, 27.0% total — Scout Brigandine light leather & cloak) ──
        val rareSpecs = listOf(
            Triple("Aelith", "Briarwood Outrider", WaifuElement.SHADOW),
            Triple("Celine", "Lantern Trailblazer", WaifuElement.PYRE),
            Triple("Delphine", "Velvet Dagger", WaifuElement.SHADOW),
            Triple("Evangeline", "Silverleaf Scout", WaifuElement.ARCANA),
            Triple("Faye", "Galewing Courier", WaifuElement.ARCANA),
            Triple("Greta", "Crimson Hawk", WaifuElement.PYRE),
            Triple("Hannah", "Citadel Ranger", WaifuElement.AEGIS),
            Triple("Iris", "Twilight Tracker", WaifuElement.SHADOW),
            Triple("Juliette", "Moonmoss Rogue", WaifuElement.ECLIPSE),
            Triple("Kaia", "Emberveil Archer", WaifuElement.PYRE),
            Triple("Linnea", "Frostbriar Blade", WaifuElement.ARCANA),
            Triple("Maeve", "Hollowstep Spy", WaifuElement.SHADOW),
            Triple("Nora", "Brasswing Lancer", WaifuElement.CROWN),
            Triple("Phoebe", "Sunridge Scout", WaifuElement.CROWN),
            Triple("Quinn", "Obsidian Fang", WaifuElement.SHADOW),
            Triple("Rhea", "Saffron Skirmisher", WaifuElement.PYRE),
            Triple("Sable", "Ravencloak Shade", WaifuElement.ECLIPSE),
            Triple("Talia", "Aegis Duelist", WaifuElement.AEGIS),
            Triple("Vesper", "Duskpath Runner", WaifuElement.SHADOW),
            Triple("Wren", "Whispering Bolt", WaifuElement.ARCANA),
            Triple("Xena", "Ironfeather Guide", WaifuElement.AEGIS),
            Triple("Ysolde", "Scarlet Trickster", WaifuElement.ECLIPSE),
            Triple("Zara", "Guildmaster Scout", WaifuElement.CROWN),
            Triple("Annette", "Lacewind Blade", WaifuElement.ARCANA),
            // 4 Rare chase cards (weight 5)
            Triple("Kestrel", "Midnight Backstab", WaifuElement.SHADOW),
            Triple("Mirabel", "Gilded Shadow", WaifuElement.CROWN),
            Triple("Saffira", "Sapphire Corsair", WaifuElement.ARCANA),
            Triple("Cinder", "Ashbloom Viper", WaifuElement.PYRE),
        )
        rareSpecs.forEachIndexed { idx, (name, title, elem) ->
            val isChase = idx >= 24
            val boost = when {
                isChase && idx % 2 == 0 -> WaifuBoost(
                    "+1 Assassin • +6% Loot",
                    bonusAssassins = 1,
                    bonusRewardPct = 6,
                )
                isChase -> WaifuBoost(
                    "+1 Free Reroll • +8% Loot",
                    bonusFreeRerolls = 1,
                    bonusRewardPct = 8,
                )
                idx % 4 == 0 -> WaifuBoost("+1 Knight • +5% Loot", bonusKnights = 1, bonusRewardPct = 5)
                idx % 4 == 1 -> WaifuBoost("+1 Shield • +1 Thorn • +4% Loot", bonusShields = 1, bonusThornTargets = 1, bonusRewardPct = 4)
                idx % 4 == 2 -> WaifuBoost("Backstep • +6% Loot", bonusBackstep = true, bonusRewardPct = 6)
                else -> WaifuBoost("+1 Opening Smite • +5% Loot", bonusOpeningSmite = 1, bonusRewardPct = 5)
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = name,
                title = title,
                rarity = WaifuRarity.RARE,
                element = elem,
                portraitKey = when {
                    idx % 6 == 5 -> "vespera"
                    idx % 8 == 7 -> "carmilla"
                    else -> "scout"
                },
                isChase = isChase,
                pullWeight = if (isChase) 5 else 10,
                attireDescription = "Supple leather brigandine, agile thigh boots, and a hooded forest cloak.",
                boost = boost,
            )
        }

        // ── EPIC (18 cards, 11.0% total — Court Ceremonial velvet & lace gown) ──
        val epicSpecs = listOf(
            Triple("Anastasia", "Velvet Duchess", WaifuElement.CROWN),
            Triple("Belladonna", "Nocturne Cantor", WaifuElement.ECLIPSE),
            Triple("Cordelia", "Amethyst Oracle", WaifuElement.ARCANA),
            Triple("Desiree", "Roseglass Mystic", WaifuElement.ECLIPSE),
            Triple("Esmeralda", "Gilded Enchantress", WaifuElement.CROWN),
            Triple("Florentia", "Candlelit Countess", WaifuElement.PYRE),
            Triple("Genevieve", "Opal Archivist", WaifuElement.ARCANA),
            Triple("Hortense", "Bastion Matriarch", WaifuElement.AEGIS),
            Triple("Isabeau", "Phantom Violinist", WaifuElement.SHADOW),
            Triple("Josephine", "Imperial Confidant", WaifuElement.CROWN),
            Triple("Katarina", "Crimson Masquerade", WaifuElement.PYRE),
            Triple("Lucretia", "Moonlit Alchemist", WaifuElement.ARCANA),
            Triple("Morgana", "Nightveil Sorceress", WaifuElement.SHADOW),
            Triple("Natasha", "Frostsilk Baroness", WaifuElement.AEGIS),
            // 4 Epic chase cards (weight 3)
            Triple("Octavia", "Sovereign's Hand", WaifuElement.CROWN),
            Triple("Persephone", "Ashen Waltz", WaifuElement.ECLIPSE),
            Triple("Ravenna", "Cursed Velvet", WaifuElement.SHADOW),
            Triple("Sybilla", "Astral Cardweaver", WaifuElement.ARCANA),
        )
        epicSpecs.forEachIndexed { idx, (name, title, elem) ->
            val isChase = idx >= 14
            val boost = when {
                isChase && idx == 14 -> WaifuBoost(
                    "+1 King • +1 Free Reroll • +12% Loot",
                    bonusStartKings = 1,
                    bonusFreeRerolls = 1,
                    bonusRewardPct = 12,
                )
                isChase && idx == 15 -> WaifuBoost(
                    "Ember All • +1 Burn on Crown • +12% Loot",
                    bonusEmberAll = true,
                    bonusBurnOnCrown = 1,
                    bonusRewardPct = 12,
                )
                isChase && idx == 16 -> WaifuBoost(
                    "+1 Assassin • Pierce • +10% Loot",
                    bonusAssassins = 1,
                    bonusPierce = true,
                    bonusRewardPct = 10,
                )
                isChase -> WaifuBoost(
                    "+1 Altar Choice • +1 Free Reroll • +12% Loot",
                    bonusAltarChoices = 1,
                    bonusFreeRerolls = 1,
                    bonusRewardPct = 12,
                )
                idx % 4 == 0 -> WaifuBoost("+1 Rook • +2 Shields • +8% Loot", bonusRooks = 1, bonusShields = 2, bonusRewardPct = 8)
                idx % 4 == 1 -> WaifuBoost("Pierce • +1 Opening Smite • +9% Loot", bonusPierce = true, bonusOpeningSmite = 1, bonusRewardPct = 9)
                idx % 4 == 2 -> WaifuBoost("Leap Friendly • +1 Knight • +8% Loot", bonusLeapFriendly = true, bonusKnights = 1, bonusRewardPct = 8)
                else -> WaifuBoost("+2 Opening Freeze • +1 Thorn • +9% Loot", bonusOpeningFreeze = 2, bonusThornTargets = 1, bonusRewardPct = 9)
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = name,
                title = title,
                rarity = WaifuRarity.EPIC,
                element = elem,
                portraitKey = when (idx % 4) {
                    0 -> "court"
                    1 -> "carmilla"
                    2 -> "court"
                    else -> "celeste"
                },
                isChase = isChase,
                pullWeight = if (isChase) 3 else 10,
                attireDescription = "Fitted velvet ceremonial gown embroidered with gold filigree and lace mantilla.",
                boost = boost,
            )
        }

        // ── LEGENDARY (10 cards, 3.4% total — Starlight Vestment ethereal silk) ──
        val legendarySpecs = listOf(
            Triple("Aurelia Prime", "Sunspire Empress", WaifuElement.CROWN),
            Triple("Carmilla Vex", "Scarlet Nocturne", WaifuElement.PYRE),
            Triple("Celeste Dawn", "Prism Seraphim", WaifuElement.ARCANA),
            Triple("Vespera Noct", "Velvet Eclipse", WaifuElement.SHADOW),
            Triple("Elysia", "Starweave Saint", WaifuElement.ARCANA),
            Triple("Lyra", "Aurora Valkyrie", WaifuElement.AEGIS),
            Triple("Seraiah", "Cinder Halo", WaifuElement.PYRE),
            // 3 Legendary chase cards (weight 3)
            Triple("Thalassa", "Moonpearl Sovereign", WaifuElement.AEGIS),
            Triple("Umbrael", "Nightblade Matron", WaifuElement.SHADOW),
            Triple("Valenis", "Crown of Thorns", WaifuElement.ECLIPSE),
        )
        legendarySpecs.forEachIndexed { idx, (name, title, elem) ->
            val isChase = idx >= 7
            val boost = when {
                isChase && idx == 7 -> WaifuBoost(
                    "+1 Revive • +3 Shields • Flying King • +18% Loot",
                    bonusRevives = 1,
                    bonusShields = 3,
                    bonusFlyingKing = true,
                    bonusRewardPct = 18,
                )
                isChase && idx == 8 -> WaifuBoost(
                    "+2 Assassins • Elite Smite • Pierce • +18% Loot",
                    bonusAssassins = 2,
                    bonusEliteCaptureSmite = 1,
                    bonusPierce = true,
                    bonusRewardPct = 18,
                )
                isChase -> WaifuBoost(
                    "Ember All • King Smite • +2 Thorns • +20% Loot",
                    bonusEmberAll = true,
                    bonusKingCaptureSmite = 1,
                    bonusThornTargets = 2,
                    bonusRewardPct = 20,
                )
                idx % 3 == 0 -> WaifuBoost(
                    "+1 King • +1 Knight • +2 Shields • +15% Loot",
                    bonusStartKings = 1,
                    bonusKnights = 1,
                    bonusShields = 2,
                    bonusRewardPct = 15,
                )
                idx % 3 == 1 -> WaifuBoost(
                    "Ember All • +1 Opening Smite • +15% Loot",
                    bonusEmberAll = true,
                    bonusOpeningSmite = 1,
                    bonusRewardPct = 15,
                )
                else -> WaifuBoost(
                    "+1 Rook • Flying King • +1 Free Reroll • +15% Loot",
                    bonusRooks = 1,
                    bonusFlyingKing = true,
                    bonusFreeRerolls = 1,
                    bonusRewardPct = 15,
                )
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = name,
                title = title,
                rarity = WaifuRarity.LEGENDARY,
                element = elem,
                portraitKey = when (idx % 5) {
                    0 -> "aurelia"
                    1 -> "carmilla"
                    2 -> "celeste"
                    3 -> "vespera"
                    else -> "celestial"
                },
                isChase = isChase,
                pullWeight = if (isChase) 3 else 10,
                attireDescription = "Weightless starlight silk vestment accented with crystal pauldrons and glowing veil.",
                boost = boost,
            )
        }

        // ── MYTHIC (4 chase cards, 0.6% total — Celestial Sovereign astral robe) ──
        val mythicSpecs = listOf(
            WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = "Solstice Aethel",
                title = "Goddess of Dawn",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.CROWN,
                portraitKey = "celestial",
                isChase = true,
                pullWeight = 3,
                attireDescription = "Radiant sunlit celestial robe draped in floating gold runes and starlight halo.",
                boost = WaifuBoost(
                    summary = "+2 Kings • +3 Shields • +1 Revive • +25% Loot",
                    bonusStartKings = 2,
                    bonusShields = 3,
                    bonusRevives = 1,
                    bonusShieldOnCrown = 2,
                    bonusRewardPct = 25,
                ),
            ),
            WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = "Noctis Seraph",
                title = "Eclipse Empress",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.ECLIPSE,
                portraitKey = "carmilla",
                isChase = true,
                pullWeight = 3,
                attireDescription = "Iridescent rose-gold silk mantle framed by crescent wings and astral ribbons.",
                boost = WaifuBoost(
                    summary = "+2 Assassins • Ember All • Pierce • +25% Loot",
                    bonusAssassins = 2,
                    bonusEmberAll = true,
                    bonusPierce = true,
                    bonusEliteCaptureSmite = 1,
                    bonusRewardPct = 25,
                ),
            ),
            // Ultra-chase Mythics (weight 1 each — 0.075% individual rate!)
            WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = "Lumia Astralis",
                title = "Crown of Eternity",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.ARCANA,
                portraitKey = "celestial",
                isChase = true,
                pullWeight = 1,
                attireDescription = "Luminous gossamer astral gown woven from moonlight, crystal wings, and halo.",
                boost = WaifuBoost(
                    summary = "Flying King • +2 Rerolls • +1 Altar Choice • +30% Loot",
                    bonusFlyingKing = true,
                    bonusBackstep = true,
                    bonusFreeRerolls = 2,
                    bonusAltarChoices = 1,
                    bonusOpeningFreeze = 2,
                    bonusOpeningSmite = 2,
                    bonusRewardPct = 30,
                ),
            ),
            WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number,
                season = SEASON_NUMBER,
                name = "Regalia Primordia",
                title = "Sovereign Zero",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.PYRE,
                portraitKey = "aurelia",
                isChase = true,
                pullWeight = 1,
                attireDescription = "Mythic pearl-and-rose sovereign vestments crowned by twin celestial halos.",
                boost = WaifuBoost(
                    summary = "+1 King • +1 Knight • +1 Rook • +1 Assassin • +35% Loot",
                    bonusStartKings = 1,
                    bonusKnights = 1,
                    bonusRooks = 1,
                    bonusAssassins = 1,
                    bonusRevives = 1,
                    bonusKingCaptureSmite = 1,
                    bonusRewardPct = 35,
                ),
            ),
        )
        cards += mythicSpecs
        return cards
    }

    private fun buildSecretRelicCards(): List<WaifuCard> = listOf(
        WaifuCard(
            id = "s1_r01",
            cardNumber = 1,
            season = SEASON_NUMBER,
            name = "Vaelora Astralis",
            title = "Secret Relic • Sovereign of Ribbons",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.CROWN,
            portraitKey = "relic_ribbon",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Heirloom ivory-and-gold royal gown woven with luminous floating celestial ribbons and radiant filigree.",
            boost = WaifuBoost(
                summary = "+2 Kings • Flying King • +1 Revive • +2 Rerolls • +45% Loot",
                bonusStartKings = 2,
                bonusFlyingKing = true,
                bonusBackstep = true,
                bonusRevives = 1,
                bonusFreeRerolls = 2,
                bonusAltarChoices = 1,
                bonusShieldOnCrown = 2,
                bonusRewardPct = 45,
            ),
            isSecret = true,
        ),
        WaifuCard(
            id = "s1_r02",
            cardNumber = 2,
            season = SEASON_NUMBER,
            name = "Sylphira Verdant",
            title = "Secret Relic • Empress of Blooms",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.AEGIS,
            portraitKey = "relic_nature",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Enchanted emerald couture ballgown braided with luminous roses, gilded ivy vines, and moonlit fireflies.",
            boost = WaifuBoost(
                summary = "+2 Assassins • +4 Shields • Ember All • Pierce • +1 Revive • +45% Loot",
                bonusAssassins = 2,
                bonusShields = 4,
                bonusThornTargets = 2,
                bonusEmberAll = true,
                bonusPierce = true,
                bonusRevives = 1,
                bonusOpeningSmite = 2,
                bonusRewardPct = 45,
            ),
            isSecret = true,
        ),
    )
}
