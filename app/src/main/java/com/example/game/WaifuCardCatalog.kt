package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.R
import kotlin.random.Random

/**
 * Rarity tiers for Season 1 Sovereign Maidens collectible cards.
 * Each unique character has dedicated portrait artwork; higher-rarity cards
 * of the same character are explicitly styled as Foil upgrades, and the top
 * two rarities (Mythic & Secret Relic) feature Summer Beach Episode variants.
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
        attireTierLabel = "Vanguard Edition",
        dropRatePct = 57.92,
        duplicateRefundCoins = 1_500L,
        accentColor = Color(0xFF9BA7B4),
        glowColor = Color(0xFF5D6A78),
        sortOrder = 0,
    ),
    RARE(
        displayName = "Rare",
        attireTierLabel = "Prism Foil",
        dropRatePct = 27.0,
        duplicateRefundCoins = 3_500L,
        accentColor = Color(0xFF3CC48D),
        glowColor = Color(0xFF1F7A55),
        sortOrder = 1,
    ),
    EPIC(
        displayName = "Epic",
        attireTierLabel = "Royal Foil",
        dropRatePct = 11.0,
        duplicateRefundCoins = 7_500L,
        accentColor = Color(0xFFB36CFF),
        glowColor = Color(0xFF6B2CB8),
        sortOrder = 2,
    ),
    LEGENDARY(
        displayName = "Legendary",
        attireTierLabel = "Gilded Foil",
        dropRatePct = 3.4,
        duplicateRefundCoins = 15_000L,
        accentColor = Color(0xFFFFB53D),
        glowColor = Color(0xFFC47100),
        sortOrder = 3,
    ),
    MYTHIC(
        displayName = "Mythic",
        attireTierLabel = "Beach Episode Foil",
        dropRatePct = 0.6,
        duplicateRefundCoins = 30_000L,
        accentColor = Color(0xFFFF5A9E),
        glowColor = Color(0xFFB81D65),
        sortOrder = 4,
    ),
    RELIC(
        displayName = "Relic",
        attireTierLabel = "Secret Relic Foil",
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
    val isFoil: Boolean = false,
    val foilLabel: String? = null,
    val isBeachVariant: Boolean = false,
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

private data class CharacterSpec(
    val name: String,
    val title: String,
    val element: WaifuElement,
    val portraitKey: String,
    val attireDescription: String,
)

/**
 * Season 1: Sovereign Maidens — 100 listed collectible cards + 6 unlisted Secret Relics.
 * - Every distinct character name maps 1:1 to its own unique portrait artwork.
 * - Upgraded cards sharing the same character name are explicitly Foil editions.
 * - Mythic features Summer Beach Episode variants; Secret Relics include 2 Beach Relics
 *   and 4 Yandere Relic Foil editions (Aurelia, Carmilla, Celeste, Vespera).
 * - Single Pull: 10,000 Sovereigns | 10× Pull: 90,000 Sovereigns (10% discount).
 */
object WaifuCardCatalog {
    const val SEASON_NUMBER = 1
    const val SEASON_TITLE = "Season 1 • Sovereign Maidens"
    const val SEASON_2_NUMBER = 2
    const val SEASON_2_TITLE = "Season 2 • Grandmaster Court"
    val SUPPORTED_SEASONS = listOf(SEASON_NUMBER, SEASON_2_NUMBER)
    const val SINGLE_PULL_COST = 10_000L
    const val TEN_PULL_COST = 90_000L
    const val PITY_LIMIT = 50

    fun seasonTitleFor(season: Int): String = when (season) {
        SEASON_2_NUMBER -> SEASON_2_TITLE
        else -> SEASON_TITLE
    }

    fun seasonShortName(season: Int): String = when (season) {
        SEASON_2_NUMBER -> "Grandmaster Court"
        else -> "Sovereign Maidens"
    }

    fun costForPullCount(count: Int): Long = when (count) {
        10 -> TEN_PULL_COST
        else -> count.toLong().coerceAtLeast(1L) * SINGLE_PULL_COST
    }

    fun portraitResFor(card: WaifuCard): Int = when (card.portraitKey) {
        // 20 unique listed character portraits
        "vanguard" -> R.drawable.img_waifu_vanguard_1798493922939
        "valeria" -> R.drawable.img_waifu_valeria_1798497902967
        "isolde" -> R.drawable.img_waifu_isolde_1798497905058
        "freya" -> R.drawable.img_waifu_freya_1798497903354
        "brigitte" -> R.drawable.img_waifu_brigitte_1798497920060
        "dahlia" -> R.drawable.img_waifu_dahlia_1798497919132
        "scout" -> R.drawable.img_waifu_scout_1798493923988
        "sable" -> R.drawable.img_waifu_sable_1798497905540
        "iris" -> R.drawable.img_waifu_iris_1798497918185
        "lyra" -> R.drawable.img_waifu_lyra_1798497904996
        "court" -> R.drawable.img_waifu_court_1798493924221
        "katarina" -> R.drawable.img_waifu_katarina_1798497905775
        "morgana" -> R.drawable.img_waifu_morgana_1798497919122
        "natasha" -> R.drawable.img_waifu_natasha_1798497918397
        "elysia" -> R.drawable.img_waifu_elysia_1798497920052
        "aurelia" -> R.drawable.img_rival_aurelia_1798339319506
        "carmilla" -> R.drawable.img_rival_carmilla_1798339320294
        "celeste" -> R.drawable.img_rival_celeste_1798339321482
        "vespera" -> R.drawable.img_rival_vespera_1798339320063
        "celestial" -> R.drawable.img_waifu_celestial_1798493923752
        // Top 2 rarity Beach Episode portraits (4 Mythic + 2 Secret Relic)
        "beach_lumia" -> R.drawable.img_waifu_beach_lumia_1798497934443
        "beach_aurelia" -> R.drawable.img_waifu_beach_aurelia_1798497935095
        "beach_carmilla" -> R.drawable.img_waifu_beach_carmilla_1798497935760
        "beach_vespera" -> R.drawable.img_waifu_beach_vespera_1798497937254
        "beach_relic_vaelora" -> R.drawable.img_waifu_beach_vaelora_1798497936683
        "beach_relic_sylphira" -> R.drawable.img_waifu_beach_sylphira_1798497935965
        // Season 2 Chess-Girl portraits
        "s2_queen" -> R.drawable.img_chess_queen_1798812287041
        "s2_king" -> R.drawable.img_chess_king_clean_1798812301518
        "s2_knight" -> R.drawable.img_chess_knight_1798812288187
        "s2_bishop" -> R.drawable.img_chess_bishop_clean_1798812302994
        "s2_rook" -> R.drawable.img_chess_rook_1798812289244
        else -> R.drawable.img_waifu_vanguard_1798493922939
    }

    /** Listed 100-card checklist for Season 1. */
    val season1Cards: List<WaifuCard> by lazy { buildSeason1Cards() }

    /** Six secret unlisted Relic Rare cards for Season 1 (2 Beach + 4 Yandere Relic Foils). */
    val secretRelicCards: List<WaifuCard> by lazy { buildSecretRelicCards() }

    /** Listed 100-card checklist for Season 2 (Grandmaster Court — Chess Pieces). */
    val season2Cards: List<WaifuCard> by lazy { buildSeason2Cards() }

    /** Six secret unlisted Relic Rare cards for Season 2 (King, Queen, Rook, Bishop, Knight, Pawn). */
    val season2SecretRelics: List<WaifuCard> by lazy { buildSeason2SecretRelics() }

    fun listedCardsFor(season: Int): List<WaifuCard> = when (season) {
        SEASON_2_NUMBER -> season2Cards
        else -> season1Cards
    }

    fun secretRelicsFor(season: Int): List<WaifuCard> = when (season) {
        SEASON_2_NUMBER -> season2SecretRelics
        else -> secretRelicCards
    }

    fun summonableCardsFor(season: Int): List<WaifuCard> =
        listedCardsFor(season) + secretRelicsFor(season)

    /** Full summonable pool across all seasons. */
    val allSummonableCards: List<WaifuCard> by lazy {
        season1Cards + secretRelicCards + season2Cards + season2SecretRelics
    }

    private val cardsById: Map<String, WaifuCard> by lazy {
        allSummonableCards.associateBy { it.id }
    }

    private val cardsBySeasonAndRarity: Map<Int, Map<WaifuRarity, List<WaifuCard>>> by lazy {
        SUPPORTED_SEASONS.associateWith { s ->
            summonableCardsFor(s).groupBy { it.rarity }
        }
    }

    private val totalWeightBySeasonAndRarity: Map<Int, Map<WaifuRarity, Int>> by lazy {
        cardsBySeasonAndRarity.mapValues { (_, byRarity) ->
            byRarity.mapValues { (_, list) -> list.sumOf { it.pullWeight } }
        }
    }

    fun getById(id: String?): WaifuCard? = id?.let { cardsById[it] }

    /** Exact single-pull drop percentage for an individual card before pity. */
    fun exactCardRatePct(card: WaifuCard): Double {
        val totalWeight = totalWeightBySeasonAndRarity[card.season]?.get(card.rarity)?.takeIf { it > 0 } ?: return 0.0
        return card.rarity.dropRatePct * (card.pullWeight.toDouble() / totalWeight.toDouble())
    }

    /** Applies an equipped card's Roguelike bonuses on top of aggregated floor modifiers. */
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
     * pity guaranteeing a MYTHIC card on the [PITY_LIMIT]th pull without one.
     * Duplicate pulls of already-owned cards convert directly into Sovereign coins.
     */
    fun rollPulls(
        count: Int,
        alreadyOwnedIds: Set<String>,
        currentPity: Int,
        season: Int = SEASON_NUMBER,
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
            val card = pickWeightedCard(rarity, season, random)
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

    private fun pickWeightedCard(rarity: WaifuRarity, season: Int, random: Random): WaifuCard {
        val pool = cardsBySeasonAndRarity[season]?.get(rarity) ?: listedCardsFor(season)
        val totalWeight = pool.sumOf { it.pullWeight }.coerceAtLeast(1)
        var target = random.nextInt(totalWeight)
        for (card in pool) {
            if (target < card.pullWeight) return card
            target -= card.pullWeight
        }
        return pool.last()
    }

    /** 20 unique heroines — each guaranteed its own distinct portrait key. */
    private val season1Roster: List<CharacterSpec> = listOf(
        CharacterSpec("Seraphina", "Iron Wall Vanguard", WaifuElement.AEGIS, "vanguard", "Full heavy gothic steel plate with layered gauntlets and heraldic cape."),
        CharacterSpec("Valeria", "Crimson Halberdier", WaifuElement.PYRE, "valeria", "Ember-trimmed crimson plate armor and fur-lined fortress cloak."),
        CharacterSpec("Isolde", "Cathedral Shield-Maiden", WaifuElement.CROWN, "isolde", "Ornate ivory-and-gold plate armor with royal blue heraldic tabard."),
        CharacterSpec("Freya", "Frostspire Valkyrie", WaifuElement.ARCANA, "freya", "Sapphire frost-forged armor with winged circlet and translucent ice cape."),
        CharacterSpec("Brigitte", "Forgeborn Lancer", WaifuElement.PYRE, "brigitte", "Dark-iron and brass smith-knight plate with leather sash and goggles."),
        CharacterSpec("Dahlia", "Rose-Thorn Knight", WaifuElement.ECLIPSE, "dahlia", "Floral-engraved black and crimson gothic plate with rose hairpiece."),
        CharacterSpec("Aelith", "Briarwood Outrider", WaifuElement.SHADOW, "scout", "Supple leather brigandine, agile boots, and hooded emerald cloak."),
        CharacterSpec("Sable", "Midnight Blade", WaifuElement.SHADOW, "sable", "Charcoal leather brigandine with silver buckles and plum scarf."),
        CharacterSpec("Iris", "Moonmoss Ranger", WaifuElement.ARCANA, "iris", "Emerald and bronze scout armor with leaf-trimmed ranger hood."),
        CharacterSpec("Lyra", "Sanctum Harpist", WaifuElement.CROWN, "lyra", "White and brass ceremonial cuirass over a navy tunic and golden sash."),
        CharacterSpec("Anastasia", "Velvet Duchess", WaifuElement.CROWN, "court", "Fitted velvet ceremonial gown embroidered with gold filigree and lace."),
        CharacterSpec("Katarina", "Crimson Duelist", WaifuElement.PYRE, "katarina", "Tailored burgundy velvet coat-dress with gold lace cuffs and gloves."),
        CharacterSpec("Morgana", "Raven Sorceress", WaifuElement.SHADOW, "morgana", "Feathered obsidian-and-violet rune robe with wide-brimmed witch hat."),
        CharacterSpec("Natasha", "Sapphire Ice Duchess", WaifuElement.AEGIS, "natasha", "Royal sapphire velvet gown trimmed with ermine fur and frost brooch."),
        CharacterSpec("Elysia", "Starweave Cleric", WaifuElement.CROWN, "elysia", "White and gold sanctuary vestments framed by a radiant sun-star halo."),
        CharacterSpec("Aurelia", "Sunspire Noble", WaifuElement.CROWN, "aurelia", "Imperial rose-and-gold court uniform adorned with gilded pauldrons."),
        CharacterSpec("Carmilla", "Scarlet Nocturne", WaifuElement.ECLIPSE, "carmilla", "Velvet crimson gothic mantle accented with gilded rose clasps."),
        CharacterSpec("Celeste", "Prism Seraphim", WaifuElement.ARCANA, "celeste", "Prismatic sapphire-and-ivory silk vestments with crystalline accents."),
        CharacterSpec("Vespera", "Velvet Eclipse", WaifuElement.SHADOW, "vespera", "Twilight violet court robes shimmering with silver crescent embroidery."),
        CharacterSpec("Lumia", "Astral Sovereign", WaifuElement.ARCANA, "celestial", "Weightless starlight silk vestment accented with crystal wings and halo."),
    )

    private fun buildSeason1Cards(): List<WaifuCard> {
        val cards = mutableListOf<WaifuCard>()
        var number = 1

        // ── COMMON (40 cards, 57.92% total): 20 Base + 20 Silver Foil Upgrades ──
        season1Roster.forEachIndexed { idx, spec ->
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
                name = spec.name,
                title = spec.title,
                rarity = WaifuRarity.COMMON,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = false,
                pullWeight = 10,
                attireDescription = spec.attireDescription,
                boost = boost,
            )
        }
        season1Roster.forEachIndexed { idx, spec ->
            val boost = when (idx % 5) {
                0 -> WaifuBoost("+1 Shield • +4% Loot", bonusShields = 1, bonusRewardPct = 4)
                1 -> WaifuBoost("+1 Pawn • +4% Loot", bonusExtraPawns = 1, bonusRewardPct = 4)
                2 -> WaifuBoost("+1 Thorn • +4% Loot", bonusThornTargets = 1, bonusRewardPct = 4)
                3 -> WaifuBoost("+1 Freeze Start • +4% Loot", bonusOpeningFreeze = 1, bonusRewardPct = 4)
                else -> WaifuBoost("+6% Loot • +1 Shield on Crown", bonusRewardPct = 6, bonusShieldOnCrown = 1)
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = spec.name,
                title = "${spec.title} (Silver Foil)",
                rarity = WaifuRarity.COMMON,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = false,
                pullWeight = 10,
                attireDescription = "${spec.attireDescription} Finished with shimmering silver foil.",
                boost = boost,
                isFoil = true,
                foilLabel = "SILVER FOIL",
            )
        }

        // ── RARE (28 cards, 27.0% total): 20 Prism Foil + 8 Chase Emerald Foil ──
        season1Roster.forEachIndexed { idx, spec ->
            val boost = when (idx % 4) {
                0 -> WaifuBoost("+1 Knight • +5% Loot", bonusKnights = 1, bonusRewardPct = 5)
                1 -> WaifuBoost("+1 Shield • +1 Thorn • +5% Loot", bonusShields = 1, bonusThornTargets = 1, bonusRewardPct = 5)
                2 -> WaifuBoost("Backstep • +6% Loot", bonusBackstep = true, bonusRewardPct = 6)
                else -> WaifuBoost("+1 Opening Smite • +6% Loot", bonusOpeningSmite = 1, bonusRewardPct = 6)
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = spec.name,
                title = "${spec.title} (Prism Foil)",
                rarity = WaifuRarity.RARE,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = false,
                pullWeight = 10,
                attireDescription = "${spec.attireDescription} Enhanced with emerald-prism foil etching.",
                boost = boost,
                isFoil = true,
                foilLabel = "PRISM FOIL",
            )
        }
        val rareChaseIndices = listOf(6, 7, 8, 9, 11, 12, 15, 16)
        rareChaseIndices.forEachIndexed { pos, idx ->
            val spec = season1Roster[idx]
            val boost = if (pos % 2 == 0) {
                WaifuBoost("+1 Assassin • +7% Loot", bonusAssassins = 1, bonusRewardPct = 7)
            } else {
                WaifuBoost("+1 Free Reroll • +8% Loot", bonusFreeRerolls = 1, bonusRewardPct = 8)
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = spec.name,
                title = "${spec.title} (Emerald Foil)",
                rarity = WaifuRarity.RARE,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = true,
                pullWeight = 5,
                attireDescription = "${spec.attireDescription} Rare chase edition with radiant emerald holographic foil.",
                boost = boost,
                isFoil = true,
                foilLabel = "CHASE FOIL",
            )
        }

        // ── EPIC (18 cards, 11.0% total): 14 Royal Foil + 4 Chase Amethyst Foil ──
        val epicRoster = season1Roster.take(18)
        epicRoster.forEachIndexed { idx, spec ->
            val isChase = idx >= 14
            val boost = when {
                isChase && idx == 14 -> WaifuBoost("+1 King • +1 Free Reroll • +12% Loot", bonusStartKings = 1, bonusFreeRerolls = 1, bonusRewardPct = 12)
                isChase && idx == 15 -> WaifuBoost("Ember All • +1 Burn on Crown • +12% Loot", bonusEmberAll = true, bonusBurnOnCrown = 1, bonusRewardPct = 12)
                isChase && idx == 16 -> WaifuBoost("+1 Assassin • Pierce • +11% Loot", bonusAssassins = 1, bonusPierce = true, bonusRewardPct = 11)
                isChase -> WaifuBoost("+1 Altar Choice • +1 Free Reroll • +12% Loot", bonusAltarChoices = 1, bonusFreeRerolls = 1, bonusRewardPct = 12)
                idx % 4 == 0 -> WaifuBoost("+1 Rook • +2 Shields • +9% Loot", bonusRooks = 1, bonusShields = 2, bonusRewardPct = 9)
                idx % 4 == 1 -> WaifuBoost("Pierce • +1 Opening Smite • +9% Loot", bonusPierce = true, bonusOpeningSmite = 1, bonusRewardPct = 9)
                idx % 4 == 2 -> WaifuBoost("Leap Friendly • +1 Knight • +9% Loot", bonusLeapFriendly = true, bonusKnights = 1, bonusRewardPct = 9)
                else -> WaifuBoost("+2 Opening Freeze • +1 Thorn • +9% Loot", bonusOpeningFreeze = 2, bonusThornTargets = 1, bonusRewardPct = 9)
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = spec.name,
                title = "${spec.title} (${if (isChase) "Amethyst Foil" else "Royal Foil"})",
                rarity = WaifuRarity.EPIC,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = isChase,
                pullWeight = if (isChase) 3 else 10,
                attireDescription = "${spec.attireDescription} Crowned in animated amethyst-and-gold royal foil.",
                boost = boost,
                isFoil = true,
                foilLabel = if (isChase) "AMETHYST FOIL" else "ROYAL FOIL",
            )
        }

        // ── LEGENDARY (10 cards, 3.4% total): 7 Gilded Foil + 3 Chase Rainbow Foil ──
        val legendaryIndices = listOf(0, 1, 3, 9, 10, 12, 14, 15, 16, 19)
        legendaryIndices.forEachIndexed { pos, idx ->
            val spec = season1Roster[idx]
            val isChase = pos >= 7
            val boost = when {
                isChase && pos == 7 -> WaifuBoost("+1 Revive • +3 Shields • Flying King • +18% Loot", bonusRevives = 1, bonusShields = 3, bonusFlyingKing = true, bonusRewardPct = 18)
                isChase && pos == 8 -> WaifuBoost("+2 Assassins • Elite Smite • Pierce • +18% Loot", bonusAssassins = 2, bonusEliteCaptureSmite = 1, bonusPierce = true, bonusRewardPct = 18)
                isChase -> WaifuBoost("Ember All • King Smite • +2 Thorns • +20% Loot", bonusEmberAll = true, bonusKingCaptureSmite = 1, bonusThornTargets = 2, bonusRewardPct = 20)
                pos % 3 == 0 -> WaifuBoost("+1 King • +1 Knight • +2 Shields • +15% Loot", bonusStartKings = 1, bonusKnights = 1, bonusShields = 2, bonusRewardPct = 15)
                pos % 3 == 1 -> WaifuBoost("Ember All • +1 Opening Smite • +15% Loot", bonusEmberAll = true, bonusOpeningSmite = 1, bonusRewardPct = 15)
                else -> WaifuBoost("+1 Rook • Flying King • +1 Free Reroll • +15% Loot", bonusRooks = 1, bonusFlyingKing = true, bonusFreeRerolls = 1, bonusRewardPct = 15)
            }
            cards += WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = spec.name,
                title = "${spec.title} (${if (isChase) "Rainbow Foil" else "Gilded Foil"})",
                rarity = WaifuRarity.LEGENDARY,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = isChase,
                pullWeight = if (isChase) 3 else 10,
                attireDescription = "${spec.attireDescription} Prestigious ${if (isChase) "rainbow" else "gilded"} foil collector edition.",
                boost = boost,
                isFoil = true,
                foilLabel = if (isChase) "RAINBOW FOIL" else "GILDED FOIL",
            )
        }

        // ── MYTHIC (4 chase cards, 0.6% total): Summer Beach Episode Foil Variants ──
        cards += listOf(
            WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = "Aurelia",
                title = "Sunspire Beach Episode",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.CROWN,
                portraitKey = "beach_aurelia",
                isChase = true,
                pullWeight = 3,
                attireDescription = "Sunny resort swimsuit with open white linen cover-up, straw sunhat, and bright parasol.",
                boost = WaifuBoost(
                    summary = "+2 Kings • +3 Shields • +1 Revive • +25% Loot",
                    bonusStartKings = 2,
                    bonusShields = 3,
                    bonusRevives = 1,
                    bonusShieldOnCrown = 2,
                    bonusRewardPct = 25,
                ),
                isFoil = true,
                foilLabel = "BEACH FOIL",
                isBeachVariant = true,
            ),
            WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = "Carmilla",
                title = "Sunset Boardwalk Beach Episode",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.ECLIPSE,
                portraitKey = "beach_carmilla",
                isChase = true,
                pullWeight = 3,
                attireDescription = "Black and ruby ruffled swimsuit with flowing crimson hibiscus kimono cardigan at sunset.",
                boost = WaifuBoost(
                    summary = "+2 Assassins • Ember All • Pierce • +25% Loot",
                    bonusAssassins = 2,
                    bonusEmberAll = true,
                    bonusPierce = true,
                    bonusEliteCaptureSmite = 1,
                    bonusRewardPct = 25,
                ),
                isFoil = true,
                foilLabel = "BEACH FOIL",
                isBeachVariant = true,
            ),
            WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_NUMBER,
                name = "Vespera",
                title = "Moonlit Cove Beach Episode",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.SHADOW,
                portraitKey = "beach_vespera",
                isChase = true,
                pullWeight = 1,
                attireDescription = "Sporty lavender swimsuit and sheer starry sarong wrap on a lantern-lit twilight beach.",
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
                isFoil = true,
                foilLabel = "BEACH FOIL",
                isBeachVariant = true,
            ),
            WaifuCard(
                id = "s1_${number.toString().padStart(3, '0')}",
                cardNumber = number,
                season = SEASON_NUMBER,
                name = "Lumia",
                title = "Starlight Shore Beach Episode",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.ARCANA,
                portraitKey = "beach_lumia",
                isChase = true,
                pullWeight = 1,
                attireDescription = "White-and-gold ruffled swimsuit with flowing starlight pareo wrap and straw sunhat.",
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
                isFoil = true,
                foilLabel = "BEACH FOIL",
                isBeachVariant = true,
            ),
        )
        return cards
    }

    private fun buildSecretRelicCards(): List<WaifuCard> = listOf(
        WaifuCard(
            id = "s1_r01",
            cardNumber = 1,
            season = SEASON_NUMBER,
            name = "Vaelora",
            title = "Secret Relic • Pearl Cove Beach Episode",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.CROWN,
            portraitKey = "beach_relic_vaelora",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Ivory and champagne-gold beach dress-swimsuit draped in floating satin sun-ribbons and shell crown.",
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
            isFoil = true,
            foilLabel = "RELIC BEACH FOIL",
            isBeachVariant = true,
        ),
        WaifuCard(
            id = "s1_r02",
            cardNumber = 2,
            season = SEASON_NUMBER,
            name = "Sylphira",
            title = "Secret Relic • Emerald Lagoon Beach Episode",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.AEGIS,
            portraitKey = "beach_relic_sylphira",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Emerald floral resort swimsuit with open botanical kimono cover-up and hibiscus flower crown.",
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
            isFoil = true,
            foilLabel = "RELIC BEACH FOIL",
            isBeachVariant = true,
        ),
        // ── Yandere Relic Foil Editions (existing portraits + holographic Relic foil) ──
        WaifuCard(
            id = "s1_r03",
            cardNumber = 3,
            season = SEASON_NUMBER,
            name = "Aurelia",
            title = "Yandere Relic • Eternal Devotion",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.CROWN,
            portraitKey = "aurelia",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Imperial rose-and-gold court uniform sealed in holographic crimson-cyan Relic foil.",
            boost = WaifuBoost(
                summary = "+2 Kings • +4 Shields • +1 Revive • King Smite • +45% Loot",
                bonusStartKings = 2,
                bonusShields = 4,
                bonusRevives = 1,
                bonusShieldOnCrown = 2,
                bonusKingCaptureSmite = 1,
                bonusRewardPct = 45,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "YANDERE RELIC FOIL",
        ),
        WaifuCard(
            id = "s1_r04",
            cardNumber = 4,
            season = SEASON_NUMBER,
            name = "Carmilla",
            title = "Yandere Relic • Velvet Vow",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.ECLIPSE,
            portraitKey = "carmilla",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Scarlet gothic mantle with gilded rose clasps steeped in prismatic crimson Relic foil.",
            boost = WaifuBoost(
                summary = "+2 Assassins • Ember All • Pierce • +1 Revive • +45% Loot",
                bonusAssassins = 2,
                bonusEmberAll = true,
                bonusPierce = true,
                bonusEliteCaptureSmite = 1,
                bonusRevives = 1,
                bonusBurnOnCrown = 1,
                bonusRewardPct = 45,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "YANDERE RELIC FOIL",
        ),
        WaifuCard(
            id = "s1_r05",
            cardNumber = 5,
            season = SEASON_NUMBER,
            name = "Celeste",
            title = "Yandere Relic • Shattered Halo",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.ARCANA,
            portraitKey = "celeste",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Prismatic sapphire-and-ivory seraphim vestments illuminated by iridescent diamond Relic foil.",
            boost = WaifuBoost(
                summary = "Flying King • +3 Freeze • +2 Smite • +1 Revive • +45% Loot",
                bonusFlyingKing = true,
                bonusOpeningFreeze = 3,
                bonusOpeningSmite = 2,
                bonusShields = 3,
                bonusRevives = 1,
                bonusFreeRerolls = 2,
                bonusRewardPct = 45,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "YANDERE RELIC FOIL",
        ),
        WaifuCard(
            id = "s1_r06",
            cardNumber = 6,
            season = SEASON_NUMBER,
            name = "Vespera",
            title = "Yandere Relic • Bound Moon",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.SHADOW,
            portraitKey = "vespera",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Twilight violet court robes embroidered with silver crescents under deep eclipse Relic foil.",
            boost = WaifuBoost(
                summary = "Flying King • Backstep • Leap • +2 Rerolls • +1 Revive • +45% Loot",
                bonusFlyingKing = true,
                bonusBackstep = true,
                bonusLeapFriendly = true,
                bonusFreeRerolls = 2,
                bonusAltarChoices = 1,
                bonusRevives = 1,
                bonusOpeningSmite = 2,
                bonusRewardPct = 45,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "YANDERE RELIC FOIL",
        ),
    )

    /** 20 unique Season 2 chess-piece maidens spanning King, Queen, Rook, Bishop, Knight, and Pawn. */
    private val season2Roster: List<CharacterSpec> = listOf(
        // Queens (4)
        CharacterSpec("Seraphine", "Ivory Queen", WaifuElement.CROWN, "s2_queen", "Ornate ivory-and-gold armored royal gown with checkered silk pleats and crystal scepter."),
        CharacterSpec("Octavia", "Checkmate Duchess (Queen)", WaifuElement.ECLIPSE, "s2_queen", "Imperial white-and-gold regal court attire framed by floating marble board petals."),
        CharacterSpec("Ariadne", "Gilded Matriarch (Queen)", WaifuElement.CROWN, "court", "Tailored velvet royal gown embroidered with gold filigree chess motifs."),
        CharacterSpec("Selene", "Silver Gambit (Queen)", WaifuElement.ARCANA, "elysia", "Radiant white-and-gold sanctuary vestments crowned with a crystalline halo."),
        // Kings (3)
        CharacterSpec("Regina", "Ebon Monarch (King)", WaifuElement.CROWN, "s2_king", "Obsidian-and-brass tailored sovereign coat with turret epaulets and checkered cape."),
        CharacterSpec("Berenice", "Castling Sovereign (King)", WaifuElement.AEGIS, "natasha", "Royal sapphire velvet mantle trimmed in ermine with golden crown brooch."),
        CharacterSpec("Marcella", "Iron Crown (King)", WaifuElement.PYRE, "isolde", "Ornate ivory-and-gold plate armor with royal blue heraldic tabard."),
        // Rooks (4)
        CharacterSpec("Brunhilde", "Emerald Citadel (Rook)", WaifuElement.AEGIS, "s2_rook", "Heavy emerald-and-iron fortress plate with castellated turret pauldrons and checkered shield."),
        CharacterSpec("Greta", "Rampart Warden (Rook)", WaifuElement.PYRE, "valeria", "Ember-trimmed crimson plate armor and fortress cloak."),
        CharacterSpec("Sigrid", "Cornerstone Sentinel (Rook)", WaifuElement.AEGIS, "vanguard", "Full heavy gothic steel plate with layered gauntlets and heraldic cape."),
        CharacterSpec("Helena", "Bastion Forge-Keeper (Rook)", WaifuElement.PYRE, "brigitte", "Dark-iron and brass smith-knight armor with leather sash."),
        // Bishops (4)
        CharacterSpec("Calista", "Stained-Glass Oracle (Bishop)", WaifuElement.ARCANA, "s2_bishop", "Sapphire-and-gold cathedral vestments with jeweled mitre and checkered stole."),
        CharacterSpec("Miriam", "Diagonal Seer (Bishop)", WaifuElement.SHADOW, "morgana", "Feathered obsidian-and-violet rune robes steeped in cathedral twilight."),
        CharacterSpec("Evangeline", "Sanctum Confessor (Bishop)", WaifuElement.CROWN, "lyra", "White and brass ceremonial cuirass over a navy tunic and golden sash."),
        CharacterSpec("Thalia", "Frost Mitre (Bishop)", WaifuElement.ARCANA, "freya", "Sapphire frost-forged vestments with winged circlet and ice mantle."),
        // Knights (3)
        CharacterSpec("Valkyrie", "Crimson Charger (Knight)", WaifuElement.PYRE, "s2_knight", "Sleek crimson-and-silver cavalry armor with plumed horse-crest helm and lightning lance."),
        CharacterSpec("Camille", "L-Step Duelist (Knight)", WaifuElement.ECLIPSE, "katarina", "Tailored burgundy velvet coat-dress with gold cuffs and rapier."),
        CharacterSpec("Nadine", "Rose-Fork Lancer (Knight)", WaifuElement.ECLIPSE, "dahlia", "Floral-engraved black and crimson gothic plate with rose crest."),
        // Pawns (2)
        CharacterSpec("Pia", "First-Rank Squire (Pawn)", WaifuElement.SHADOW, "sable", "Charcoal leather brigandine with silver buckles and swift scout scarf."),
        CharacterSpec("Mina", "En Passant Scout (Pawn)", WaifuElement.ARCANA, "iris", "Emerald and bronze outrider gear poised to sprint to the eighth rank."),
    )

    private fun buildSeason2Cards(): List<WaifuCard> {
        val cards = mutableListOf<WaifuCard>()
        var number = 1

        // ── COMMON (40 cards): 20 Base + 20 Silver Foil ──
        season2Roster.forEachIndexed { idx, spec ->
            val boost = when (idx % 5) {
                0 -> WaifuBoost("+1 Pawn • +3% Loot", bonusExtraPawns = 1, bonusRewardPct = 3)
                1 -> WaifuBoost("+1 Shield • +3% Loot", bonusShields = 1, bonusRewardPct = 3)
                2 -> WaifuBoost("+1 Knight • +2% Loot", bonusKnights = 1, bonusRewardPct = 2)
                3 -> WaifuBoost("+1 Freeze Start • +3% Loot", bonusOpeningFreeze = 1, bonusRewardPct = 3)
                else -> WaifuBoost("+5% Loot • +1 Thorn", bonusRewardPct = 5, bonusThornTargets = 1)
            }
            cards += WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = spec.name,
                title = spec.title,
                rarity = WaifuRarity.COMMON,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = false,
                pullWeight = 10,
                attireDescription = spec.attireDescription,
                boost = boost,
            )
        }
        season2Roster.forEachIndexed { idx, spec ->
            val boost = when (idx % 5) {
                0 -> WaifuBoost("+1 Pawn • +4% Loot", bonusExtraPawns = 1, bonusRewardPct = 4)
                1 -> WaifuBoost("+1 Shield • +4% Loot", bonusShields = 1, bonusRewardPct = 4)
                2 -> WaifuBoost("+1 Knight • +4% Loot", bonusKnights = 1, bonusRewardPct = 4)
                3 -> WaifuBoost("+1 Freeze Start • +4% Loot", bonusOpeningFreeze = 1, bonusRewardPct = 4)
                else -> WaifuBoost("+6% Loot • +1 Shield on Crown", bonusRewardPct = 6, bonusShieldOnCrown = 1)
            }
            cards += WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = spec.name,
                title = "${spec.title} (Silver Foil)",
                rarity = WaifuRarity.COMMON,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = false,
                pullWeight = 10,
                attireDescription = "${spec.attireDescription} Finished in shimmering silver board-grid foil.",
                boost = boost,
                isFoil = true,
                foilLabel = "SILVER FOIL",
            )
        }

        // ── RARE (28 cards): 20 Prism Foil + 8 Chase Emerald Foil ──
        season2Roster.forEachIndexed { idx, spec ->
            val boost = when (idx % 4) {
                0 -> WaifuBoost("+1 Rook • +5% Loot", bonusRooks = 1, bonusRewardPct = 5)
                1 -> WaifuBoost("+1 Knight • +1 Shield • +5% Loot", bonusKnights = 1, bonusShields = 1, bonusRewardPct = 5)
                2 -> WaifuBoost("Backstep • +6% Loot", bonusBackstep = true, bonusRewardPct = 6)
                else -> WaifuBoost("+1 Opening Smite • +6% Loot", bonusOpeningSmite = 1, bonusRewardPct = 6)
            }
            cards += WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = spec.name,
                title = "${spec.title} (Prism Foil)",
                rarity = WaifuRarity.RARE,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = false,
                pullWeight = 10,
                attireDescription = "${spec.attireDescription} Enhanced with prism chessboard foil.",
                boost = boost,
                isFoil = true,
                foilLabel = "PRISM FOIL",
            )
        }
        val rareChaseIndices = listOf(0, 4, 7, 11, 15, 16, 18, 19)
        rareChaseIndices.forEachIndexed { pos, idx ->
            val spec = season2Roster[idx]
            val boost = if (pos % 2 == 0) {
                WaifuBoost("+1 Assassin • +8% Loot", bonusAssassins = 1, bonusRewardPct = 8)
            } else {
                WaifuBoost("+1 Free Reroll • +8% Loot", bonusFreeRerolls = 1, bonusRewardPct = 8)
            }
            cards += WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = spec.name,
                title = "${spec.title} (Emerald Foil)",
                rarity = WaifuRarity.RARE,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = true,
                pullWeight = 5,
                attireDescription = "${spec.attireDescription} Rare chase Grandmaster edition in emerald foil.",
                boost = boost,
                isFoil = true,
                foilLabel = "CHASE FOIL",
            )
        }

        // ── EPIC (18 cards): 14 Royal Foil + 4 Chase Amethyst Foil ──
        season2Roster.take(18).forEachIndexed { idx, spec ->
            val isChase = idx >= 14
            val boost = when {
                isChase && idx == 14 -> WaifuBoost("+1 King • +1 Free Reroll • +13% Loot", bonusStartKings = 1, bonusFreeRerolls = 1, bonusRewardPct = 13)
                isChase && idx == 15 -> WaifuBoost("Ember All • +1 Burn on Crown • +13% Loot", bonusEmberAll = true, bonusBurnOnCrown = 1, bonusRewardPct = 13)
                isChase && idx == 16 -> WaifuBoost("+1 Assassin • Pierce • +12% Loot", bonusAssassins = 1, bonusPierce = true, bonusRewardPct = 12)
                isChase -> WaifuBoost("+1 Altar Choice • +1 Free Reroll • +13% Loot", bonusAltarChoices = 1, bonusFreeRerolls = 1, bonusRewardPct = 13)
                idx % 4 == 0 -> WaifuBoost("+1 Rook • +2 Shields • +10% Loot", bonusRooks = 1, bonusShields = 2, bonusRewardPct = 10)
                idx % 4 == 1 -> WaifuBoost("Pierce • +1 Opening Smite • +10% Loot", bonusPierce = true, bonusOpeningSmite = 1, bonusRewardPct = 10)
                idx % 4 == 2 -> WaifuBoost("Leap Friendly • +1 Knight • +10% Loot", bonusLeapFriendly = true, bonusKnights = 1, bonusRewardPct = 10)
                else -> WaifuBoost("+2 Opening Freeze • +1 Thorn • +10% Loot", bonusOpeningFreeze = 2, bonusThornTargets = 1, bonusRewardPct = 10)
            }
            cards += WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = spec.name,
                title = "${spec.title} (${if (isChase) "Amethyst Foil" else "Royal Foil"})",
                rarity = WaifuRarity.EPIC,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = isChase,
                pullWeight = if (isChase) 3 else 10,
                attireDescription = "${spec.attireDescription} Crowned in animated amethyst-and-gold court foil.",
                boost = boost,
                isFoil = true,
                foilLabel = if (isChase) "AMETHYST FOIL" else "ROYAL FOIL",
            )
        }

        // ── LEGENDARY (10 cards): 7 Gilded Foil + 3 Chase Rainbow Foil ──
        val legIndices = listOf(0, 1, 4, 5, 7, 11, 12, 15, 18, 19)
        legIndices.forEachIndexed { pos, idx ->
            val spec = season2Roster[idx]
            val isChase = pos >= 7
            val boost = when {
                isChase && pos == 7 -> WaifuBoost("+1 Revive • +3 Shields • Flying King • +19% Loot", bonusRevives = 1, bonusShields = 3, bonusFlyingKing = true, bonusRewardPct = 19)
                isChase && pos == 8 -> WaifuBoost("+2 Assassins • Elite Smite • Pierce • +19% Loot", bonusAssassins = 2, bonusEliteCaptureSmite = 1, bonusPierce = true, bonusRewardPct = 19)
                isChase -> WaifuBoost("Ember All • King Smite • +2 Thorns • +20% Loot", bonusEmberAll = true, bonusKingCaptureSmite = 1, bonusThornTargets = 2, bonusRewardPct = 20)
                pos % 3 == 0 -> WaifuBoost("+1 King • +1 Knight • +2 Shields • +15% Loot", bonusStartKings = 1, bonusKnights = 1, bonusShields = 2, bonusRewardPct = 15)
                pos % 3 == 1 -> WaifuBoost("Ember All • +1 Opening Smite • +15% Loot", bonusEmberAll = true, bonusOpeningSmite = 1, bonusRewardPct = 15)
                else -> WaifuBoost("+1 Rook • Flying King • +1 Free Reroll • +16% Loot", bonusRooks = 1, bonusFlyingKing = true, bonusFreeRerolls = 1, bonusRewardPct = 16)
            }
            cards += WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = spec.name,
                title = "${spec.title} (${if (isChase) "Rainbow Foil" else "Gilded Foil"})",
                rarity = WaifuRarity.LEGENDARY,
                element = spec.element,
                portraitKey = spec.portraitKey,
                isChase = isChase,
                pullWeight = if (isChase) 3 else 10,
                attireDescription = "${spec.attireDescription} Prestigious ${if (isChase) "rainbow" else "gilded"} Grandmaster foil.",
                boost = boost,
                isFoil = true,
                foilLabel = if (isChase) "RAINBOW FOIL" else "GILDED FOIL",
            )
        }

        // ── MYTHIC (4 chase cards): Grandmaster Sovereign Foil Variants ──
        cards += listOf(
            WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = "Seraphine",
                title = "Grandmaster Ivory Queen",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.CROWN,
                portraitKey = "s2_queen",
                isChase = true,
                pullWeight = 3,
                attireDescription = "Ivory-and-gold armored royal gown blazing in full-spectrum Grandmaster foil.",
                boost = WaifuBoost(
                    summary = "+2 Kings • Flying King • +3 Shields • +28% Loot",
                    bonusStartKings = 2,
                    bonusFlyingKing = true,
                    bonusShields = 3,
                    bonusShieldOnCrown = 2,
                    bonusRewardPct = 28,
                ),
                isFoil = true,
                foilLabel = "GRANDMASTER FOIL",
            ),
            WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = "Regina",
                title = "Grandmaster Ebon Monarch",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.CROWN,
                portraitKey = "s2_king",
                isChase = true,
                pullWeight = 3,
                attireDescription = "Obsidian-and-brass sovereign coat with golden turret pauldrons in mythic prism foil.",
                boost = WaifuBoost(
                    summary = "+2 Kings • +1 Revive • King Smite • +28% Loot",
                    bonusStartKings = 2,
                    bonusRevives = 1,
                    bonusKingCaptureSmite = 1,
                    bonusShields = 2,
                    bonusRewardPct = 28,
                ),
                isFoil = true,
                foilLabel = "GRANDMASTER FOIL",
            ),
            WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number++,
                season = SEASON_2_NUMBER,
                name = "Valkyrie",
                title = "Grandmaster Crimson Charger",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.PYRE,
                portraitKey = "s2_knight",
                isChase = true,
                pullWeight = 1,
                attireDescription = "Crimson-and-silver cavalry plate charged with blazing lightning foil.",
                boost = WaifuBoost(
                    summary = "+2 Knights • +2 Assassins • Ember All • +30% Loot",
                    bonusKnights = 2,
                    bonusAssassins = 2,
                    bonusEmberAll = true,
                    bonusPierce = true,
                    bonusRewardPct = 30,
                ),
                isFoil = true,
                foilLabel = "GRANDMASTER FOIL",
            ),
            WaifuCard(
                id = "s2_${number.toString().padStart(3, '0')}",
                cardNumber = number,
                season = SEASON_2_NUMBER,
                name = "Calista",
                title = "Grandmaster Prism Mitre",
                rarity = WaifuRarity.MYTHIC,
                element = WaifuElement.ARCANA,
                portraitKey = "s2_bishop",
                isChase = true,
                pullWeight = 1,
                attireDescription = "Sapphire cathedral vestments illuminated by stained-glass holographic foil.",
                boost = WaifuBoost(
                    summary = "+2 Opening Freeze • +2 Opening Smite • +2 Rerolls • +32% Loot",
                    bonusOpeningFreeze = 2,
                    bonusOpeningSmite = 2,
                    bonusFreeRerolls = 2,
                    bonusAltarChoices = 1,
                    bonusRevives = 1,
                    bonusRewardPct = 32,
                ),
                isFoil = true,
                foilLabel = "GRANDMASTER FOIL",
            ),
        )
        return cards
    }

    private fun buildSeason2SecretRelics(): List<WaifuCard> = listOf(
        WaifuCard(
            id = "s2_r01",
            cardNumber = 1,
            season = SEASON_2_NUMBER,
            name = "Regina",
            title = "Secret Relic • Checkmate Empress",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.CROWN,
            portraitKey = "s2_king",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Obsidian sovereign monarch sealed in radiant gold-and-cyan Checkmate Relic foil.",
            boost = WaifuBoost(
                summary = "+2 Kings • +4 Shields • +1 Revive • King Smite • +48% Loot",
                bonusStartKings = 2,
                bonusShields = 4,
                bonusRevives = 1,
                bonusKingCaptureSmite = 1,
                bonusShieldOnCrown = 2,
                bonusRewardPct = 48,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "CHECKMATE RELIC",
        ),
        WaifuCard(
            id = "s2_r02",
            cardNumber = 2,
            season = SEASON_2_NUMBER,
            name = "Seraphine",
            title = "Secret Relic • Astral Queen",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.CROWN,
            portraitKey = "s2_queen",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Imperial ivory queen wreathed in holographic starlight chess-grid Relic foil.",
            boost = WaifuBoost(
                summary = "Flying King • +2 Kings • +2 Rerolls • +1 Revive • +48% Loot",
                bonusFlyingKing = true,
                bonusStartKings = 2,
                bonusFreeRerolls = 2,
                bonusAltarChoices = 1,
                bonusRevives = 1,
                bonusBackstep = true,
                bonusRewardPct = 48,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "CHECKMATE RELIC",
        ),
        WaifuCard(
            id = "s2_r03",
            cardNumber = 3,
            season = SEASON_2_NUMBER,
            name = "Brunhilde",
            title = "Secret Relic • Castling Citadel",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.AEGIS,
            portraitKey = "s2_rook",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Emerald fortress sentinel reinforced with iridescent iron-and-gold Relic foil.",
            boost = WaifuBoost(
                summary = "+2 Rooks • +5 Shields • +3 Thorns • +1 Revive • +45% Loot",
                bonusRooks = 2,
                bonusShields = 5,
                bonusThornTargets = 3,
                bonusRevives = 1,
                bonusRewardPct = 45,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "CHECKMATE RELIC",
        ),
        WaifuCard(
            id = "s2_r04",
            cardNumber = 4,
            season = SEASON_2_NUMBER,
            name = "Calista",
            title = "Secret Relic • Diagonal Oracle",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.ARCANA,
            portraitKey = "s2_bishop",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Stained-glass bishop oracle glowing inside prismatic sapphire Relic foil.",
            boost = WaifuBoost(
                summary = "Flying King • +3 Freeze • +2 Smite • +2 Rerolls • +46% Loot",
                bonusFlyingKing = true,
                bonusOpeningFreeze = 3,
                bonusOpeningSmite = 2,
                bonusFreeRerolls = 2,
                bonusRevives = 1,
                bonusRewardPct = 46,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "CHECKMATE RELIC",
        ),
        WaifuCard(
            id = "s2_r05",
            cardNumber = 5,
            season = SEASON_2_NUMBER,
            name = "Valkyrie",
            title = "Secret Relic • Forked Lancer",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.PYRE,
            portraitKey = "s2_knight",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Storm-lit crimson knight leaping out of gilded scarlet Relic foil.",
            boost = WaifuBoost(
                summary = "+2 Knights • +2 Assassins • Ember All • Pierce • +46% Loot",
                bonusKnights = 2,
                bonusAssassins = 2,
                bonusEmberAll = true,
                bonusPierce = true,
                bonusEliteCaptureSmite = 1,
                bonusRevives = 1,
                bonusRewardPct = 46,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "CHECKMATE RELIC",
        ),
        WaifuCard(
            id = "s2_r06",
            cardNumber = 6,
            season = SEASON_2_NUMBER,
            name = "Pia",
            title = "Secret Relic • Eighth-Rank Ascendant",
            rarity = WaifuRarity.RELIC,
            element = WaifuElement.ECLIPSE,
            portraitKey = "s2_queen",
            isChase = true,
            pullWeight = 1,
            attireDescription = "Promoted pawn crowned in full diamond-and-crimson promotion Relic foil.",
            boost = WaifuBoost(
                summary = "+2 Pawns • +1 King • +1 Knight • +1 Rook • +1 Revive • +48% Loot",
                bonusExtraPawns = 2,
                bonusStartKings = 1,
                bonusKnights = 1,
                bonusRooks = 1,
                bonusRevives = 1,
                bonusShieldOnCrown = 2,
                bonusBurnOnCrown = 1,
                bonusRewardPct = 48,
            ),
            isSecret = true,
            isFoil = true,
            foilLabel = "CHECKMATE RELIC",
        ),
    )
}
