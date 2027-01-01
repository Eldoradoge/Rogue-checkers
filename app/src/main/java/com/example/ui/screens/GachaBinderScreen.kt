package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WaifuGachaState
import com.example.game.WaifuCard
import com.example.game.WaifuCardCatalog
import com.example.game.WaifuPullResult
import com.example.game.WaifuRarity
import com.example.ui.components.CoinPill
import com.example.ui.components.DropRatesDialog
import com.example.ui.components.WaifuBinderCardTile
import com.example.ui.components.WaifuCardArtwork
import com.example.ui.components.WaifuCardDetailDialog
import com.example.ui.components.PackOpeningAnimationOverlay
import com.example.ui.components.WaifuPullRevealDialog
import com.example.ui.components.formatCoinCount
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline

private enum class BinderSort(val label: String) {
    NUMBER("Card #"),
    RARITY("Rarity ↓"),
    OWNED_FIRST("Owned First"),
    COPIES("Copies ↓"),
    NAME("Name A–Z"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GachaBinderScreen(
    coins: Long,
    gachaState: WaifuGachaState,
    lastPullResults: List<WaifuPullResult>,
    onPull: (Int, Int) -> Unit,
    onEquipCard: (String?) -> Unit,
    onDismissPullResults: () -> Unit,
    onBack: () -> Unit,
    yandereModeActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var selectedSeason by rememberSaveable { mutableIntStateOf(WaifuCardCatalog.SEASON_NUMBER) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Summon, 1 = Binder (100)
    var showRatesDialog by remember { mutableStateOf(false) }
    var inspectedCardId by remember { mutableStateOf<String?>(null) }
    var rarityFilterName by rememberSaveable { mutableStateOf<String?>(null) }
    val rarityFilter = rarityFilterName?.let { name -> WaifuRarity.entries.firstOrNull { it.name == name } }
    var ownedOnly by rememberSaveable { mutableStateOf(false) }
    var missingOnly by rememberSaveable { mutableStateOf(false) }
    var chaseOnly by rememberSaveable { mutableStateOf(false) }
    var foilOnly by rememberSaveable { mutableStateOf(false) }
    var beachOnly by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortName by rememberSaveable { mutableStateOf(BinderSort.NUMBER.name) }
    val sortMode = BinderSort.entries.firstOrNull { it.name == sortName } ?: BinderSort.NUMBER
    var showRarityBreakdown by rememberSaveable { mutableStateOf(false) }

    val seasonListedCards = remember(selectedSeason) { WaifuCardCatalog.listedCardsFor(selectedSeason) }
    val seasonOwnedCount = gachaState.uniqueOwnedCountFor(selectedSeason)
    val seasonSecretCount = gachaState.secretRelicsOwnedCountFor(selectedSeason)

    if (showRatesDialog) {
        DropRatesDialog(
            onDismiss = { showRatesDialog = false },
            season = selectedSeason,
        )
    }

    val filteredCards = remember(
        selectedSeason,
        rarityFilter,
        ownedOnly,
        missingOnly,
        chaseOnly,
        foilOnly,
        beachOnly,
        searchQuery,
        sortMode,
        gachaState.ownedIds,
        gachaState.ownedCounts,
    ) {
        val discoveredSecrets = WaifuCardCatalog.secretRelicsFor(selectedSeason).filter { it.id in gachaState.ownedIds }
        val pool = discoveredSecrets + WaifuCardCatalog.listedCardsFor(selectedSeason)
        val q = searchQuery.trim().lowercase()
        val matched = pool.filter { card ->
            val owned = card.id in gachaState.ownedIds
            val matchesQuery = q.isEmpty() ||
                card.name.lowercase().contains(q) ||
                card.title.lowercase().contains(q) ||
                card.element.displayName.lowercase().contains(q) ||
                card.rarity.displayName.lowercase().contains(q) ||
                card.boost.summary.lowercase().contains(q) ||
                card.formattedNumber.lowercase().contains(q)
            (rarityFilter == null || card.rarity == rarityFilter) &&
                (!ownedOnly || owned) &&
                (!missingOnly || !owned) &&
                (!chaseOnly || card.isChase) &&
                (!foilOnly || card.isFoil) &&
                (!beachOnly || card.isBeachVariant) &&
                matchesQuery
        }
        when (sortMode) {
            BinderSort.NUMBER -> matched
            BinderSort.RARITY -> matched.sortedWith(
                compareByDescending<WaifuCard> { it.rarity.sortOrder }.thenBy { it.cardNumber },
            )
            BinderSort.OWNED_FIRST -> matched.sortedWith(
                compareByDescending<WaifuCard> { it.id in gachaState.ownedIds }
                    .thenByDescending { it.rarity.sortOrder }
                    .thenBy { it.cardNumber },
            )
            BinderSort.COPIES -> matched.sortedWith(
                compareByDescending<WaifuCard> { gachaState.countFor(it.id) }
                    .thenByDescending { it.rarity.sortOrder }
                    .thenBy { it.cardNumber },
            )
            BinderSort.NAME -> matched.sortedWith(
                compareBy<WaifuCard> { it.name }.thenByDescending { it.rarity.sortOrder },
            )
        }
    }

    val inspectedCard = inspectedCardId?.let(WaifuCardCatalog::getById)
    inspectedCard?.let { card ->
        val isOwned = card.id in gachaState.ownedIds
        val isEquipped = gachaState.equippedCardId == card.id
        val indexInList = filteredCards.indexOfFirst { it.id == card.id }
        val hasPrev = indexInList > 0
        val hasNext = indexInList >= 0 && indexInList < filteredCards.lastIndex
        WaifuCardDetailDialog(
            card = card,
            isOwned = isOwned,
            isEquipped = isEquipped,
            ownedCount = gachaState.countFor(card.id),
            hasPrev = hasPrev,
            hasNext = hasNext,
            onPrev = {
                if (hasPrev) inspectedCardId = filteredCards[indexInList - 1].id
            },
            onNext = {
                if (hasNext) inspectedCardId = filteredCards[indexInList + 1].id
            },
            onEquipToggle = {
                onEquipCard(if (isEquipped) null else card.id)
                inspectedCardId = null
            },
            onDismiss = { inspectedCardId = null },
        )
    }

    var revealedPullBatch by remember { mutableStateOf<List<WaifuPullResult>?>(null) }
    var activeAnimBatch by remember { mutableStateOf<List<WaifuPullResult>?>(null) }
    var animCounter by remember { mutableIntStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(lastPullResults) {
        if (lastPullResults.isEmpty()) {
            activeAnimBatch = null
            revealedPullBatch = null
        } else if (revealedPullBatch !== lastPullResults && activeAnimBatch !== lastPullResults) {
            animCounter += 1
            revealedPullBatch = null
            activeAnimBatch = lastPullResults
        }
    }

    if (lastPullResults.isNotEmpty() && activeAnimBatch === lastPullResults) {
        PackOpeningAnimationOverlay(
            results = lastPullResults,
            yandereModeActive = yandereModeActive,
            animationKey = animCounter,
            onFinished = {
                activeAnimBatch = null
                revealedPullBatch = lastPullResults
            },
        )
    }

    if (lastPullResults.isNotEmpty() && revealedPullBatch === lastPullResults) {
        val nextCost = WaifuCardCatalog.costForPullCount(if (lastPullResults.size == 10) 10 else 1)
        val pullSeason = lastPullResults.firstOrNull()?.card?.season ?: selectedSeason
        WaifuPullRevealDialog(
            results = lastPullResults,
            onEquipCard = { onEquipCard(it.id) },
            onDismiss = onDismissPullResults,
            canPullAgain = coins >= nextCost,
            onPullAgain = { count -> onPull(count, pullSeason) },
        )
    }

    val clearFilters: () -> Unit = {
        rarityFilterName = null
        ownedOnly = false
        missingOnly = false
        chaseOnly = false
        foilOnly = false
        beachOnly = false
        searchQuery = ""
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("gacha_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = WaifuCardCatalog.seasonShortName(selectedSeason),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Season $selectedSeason • $seasonOwnedCount / ${seasonListedCards.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = EmeraldRelic.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("binder_saved_pill"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Binder progress auto-saved",
                                        tint = EmeraldRelic,
                                        modifier = Modifier.size(10.dp),
                                    )
                                    Text(
                                        text = "Saved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldRelic,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                    CoinPill(coins = coins)
                }

                // Season selector pill row (Season 1 • Sovereign Maidens / Season 2 • Grandmaster Court)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WaifuCardCatalog.SUPPORTED_SEASONS.forEach { seasonNum ->
                        val isSelected = selectedSeason == seasonNum
                        val ownedInSeason = gachaState.uniqueOwnedCountFor(seasonNum)
                        val totalInSeason = WaifuCardCatalog.listedCardsFor(seasonNum).size
                        val accent = if (seasonNum == WaifuCardCatalog.SEASON_2_NUMBER) {
                            BrassGoldBright
                        } else {
                            WaifuRarity.MYTHIC.accentColor
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (selectedSeason != seasonNum) {
                                        selectedSeason = seasonNum
                                        if (seasonNum != WaifuCardCatalog.SEASON_NUMBER) {
                                            beachOnly = false
                                        }
                                    }
                                }
                                .testTag("season_selector_$seasonNum"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else ObsidianOutline.copy(alpha = 0.45f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (seasonNum == WaifuCardCatalog.SEASON_2_NUMBER) "S2 • Chess Court" else "S1 • Maidens",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (seasonNum == WaifuCardCatalog.SEASON_2_NUMBER) "Grandmaster Set" else "Original Set",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    text = "$ownedInSeason/$totalInSeason",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Equipped card boost banner (visible across both tabs)
                EquippedCardBanner(
                    card = gachaState.equippedCard,
                    onTap = {
                        gachaState.equippedCard?.let { inspectedCardId = it.id } ?: run { selectedTab = 1 }
                    },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )

                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = BrassGoldBright,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Summon Altar", fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("gacha_tab_summon"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Binder ($seasonOwnedCount/${seasonListedCards.size})", fontWeight = FontWeight.Bold) },
                        icon = { Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("gacha_tab_binder"),
                    )
                }

                if (selectedTab == 0) {
                    SummonAltarTab(
                        season = selectedSeason,
                        coins = coins,
                        gachaState = gachaState,
                        onPull = { count -> onPull(count, selectedSeason) },
                        onOpenRates = { showRatesDialog = true },
                        onInspectFeatured = { inspectedCardId = it.id },
                    )
                } else {
                    BinderGridTab(
                        season = selectedSeason,
                        cards = filteredCards,
                        gachaState = gachaState,
                        seasonOwnedCount = seasonOwnedCount,
                        seasonSecretCount = seasonSecretCount,
                        rarityFilter = rarityFilter,
                        ownedOnly = ownedOnly,
                        missingOnly = missingOnly,
                        chaseOnly = chaseOnly,
                        foilOnly = foilOnly,
                        beachOnly = beachOnly,
                        searchQuery = searchQuery,
                        sortMode = sortMode,
                        showBreakdown = showRarityBreakdown,
                        onSearchQueryChange = { searchQuery = it },
                        onCycleSort = {
                            val entries = BinderSort.entries
                            val nextIdx = (entries.indexOf(sortMode) + 1) % entries.size
                            sortName = entries[nextIdx].name
                        },
                        onToggleBreakdown = { showRarityBreakdown = !showRarityBreakdown },
                        onSelectRarity = { rarity ->
                            rarityFilterName = if (rarityFilter == rarity) null else rarity.name
                        },
                        onToggleOwnedOnly = {
                            ownedOnly = !ownedOnly
                            if (ownedOnly) missingOnly = false
                        },
                        onToggleMissingOnly = {
                            missingOnly = !missingOnly
                            if (missingOnly) ownedOnly = false
                        },
                        onToggleChaseOnly = { chaseOnly = !chaseOnly },
                        onToggleFoilOnly = { foilOnly = !foilOnly },
                        onToggleBeachOnly = { beachOnly = !beachOnly },
                        onClearFilters = clearFilters,
                        onCardClick = { inspectedCardId = it.id },
                    )
                }
            }
        }
    }
}

@Composable
private fun EquippedCardBanner(
    card: WaifuCard?,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onTap)
            .testTag("equipped_waifu_banner"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            card?.rarity?.accentColor?.copy(alpha = 0.7f) ?: ObsidianOutline.copy(alpha = 0.45f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (card != null) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 52.dp)
                        .clip(RoundedCornerShape(6.dp)),
                ) {
                    WaifuCardArtwork(card = card, modifier = Modifier.fillMaxSize())
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EQUIPPED • ${card.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = card.rarity.accentColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = card.boost.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = BrassGoldBright,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "No Card Equipped for Roguelike",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Summon & equip any card to boost every Roguelike floor run.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummonAltarTab(
    season: Int,
    coins: Long,
    gachaState: WaifuGachaState,
    onPull: (Int) -> Unit,
    onOpenRates: () -> Unit,
    onInspectFeatured: (WaifuCard) -> Unit,
) {
    val isSeason2 = season == WaifuCardCatalog.SEASON_2_NUMBER
    val featuredMythics = remember(season) {
        WaifuCardCatalog.listedCardsFor(season).filter { it.rarity == WaifuRarity.MYTHIC }
    }
    val seasonPity = gachaState.pityFor(season)
    val pityProgress = (seasonPity.toFloat() / WaifuCardCatalog.PITY_LIMIT.toFloat()).coerceIn(0f, 1f)
    val pullsUntilMythic = (WaifuCardCatalog.PITY_LIMIT - seasonPity).coerceAtLeast(1)
    val canAffordSingle = coins >= WaifuCardCatalog.SINGLE_PULL_COST
    val canAffordTen = coins >= WaifuCardCatalog.TEN_PULL_COST
    val bannerAccent = if (isSeason2) BrassGoldBright else WaifuRarity.MYTHIC.accentColor
    val bannerColors = if (isSeason2) {
        listOf(Color(0xFF1F2740), Color(0xFF101320))
    } else {
        listOf(Color(0xFF2B1328), Color(0xFF120C18))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Showcase Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianNight,
            border = BorderStroke(1.5.dp, bannerAccent.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.verticalGradient(bannerColors))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSeason2) "SEASON 2 FEATURED CHASE" else "SEASON 1 FEATURED CHASE",
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerAccent,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = if (isSeason2) "Grandmaster Court Mythics" else "Beach Episode Mythics",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isSeason2) {
                                "100 Chess Heroines • 4 Mythic Royals (0.6%) • 6 Hidden Relics"
                            } else {
                                "20 Unique Heroines • Foil Upgrades • 4 Mythic Beach Chase (0.6%)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenRates,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_gacha_rates_button"),
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Odds")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    featuredMythics.forEach { mythic ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onInspectFeatured(mythic) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.74f)
                                    .clip(RoundedCornerShape(10.dp)),
                            ) {
                                WaifuCardArtwork(
                                    card = mythic,
                                    showShimmer = true,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Text(
                                text = mythic.name.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = WaifuRarity.MYTHIC.accentColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Pity & Duplicate Conversion Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Season $season Mythic Pity",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "$seasonPity / ${WaifuCardCatalog.PITY_LIMIT} ($pullsUntilMythic left)",
                        style = MaterialTheme.typography.labelLarge,
                        color = bannerAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LinearProgressIndicator(
                    progress = { pityProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = bannerAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Total Summons: ${gachaState.totalPulls} (${gachaState.totalCopiesOwned} copies)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Dupes: +${formatCoinCount(gachaState.duplicateCoinsConverted)}¢",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldRelic,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Pricing Info + Pull Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1× Summon (10,000 coins)
            Button(
                onClick = { onPull(1) },
                enabled = canAffordSingle,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = BorderStroke(
                    1.5.dp,
                    if (canAffordSingle) BrassGold else ObsidianOutline.copy(alpha = 0.4f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(80.dp)
                    .testTag("summon_single_button"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("Summon 1×", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatCoinCount(WaifuCardCatalog.SINGLE_PULL_COST),
                            style = MaterialTheme.typography.labelLarge,
                            color = BrassGoldBright,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = if (canAffordSingle) "10 separate = 100k" else "Need ${formatCoinCount(WaifuCardCatalog.SINGLE_PULL_COST - coins)}¢",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 10× Summon (90,000 coins — discounted from 100,000!)
            Button(
                onClick = { onPull(10) },
                enabled = canAffordTen,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = Color.Black,
                ),
                modifier = Modifier
                    .weight(1.15f)
                    .height(80.dp)
                    .testTag("summon_ten_button"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Summon 10× (-10%)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "100,000",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black.copy(alpha = 0.55f),
                            textDecoration = TextDecoration.LineThrough,
                        )
                        Icon(
                            Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = formatCoinCount(WaifuCardCatalog.TEN_PULL_COST),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    Text(
                        text = if (canAffordTen) "Guaranteed Epic+ slot" else "Need ${formatCoinCount(WaifuCardCatalog.TEN_PULL_COST - coins)}¢",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Duplicate conversion summary strip
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = EmeraldRelic.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Duplicate pulls auto-convert into Sovereigns: Common +1,500¢ • Rare +3,500¢ • Epic +7,500¢ • Legendary +15,000¢ • Mythic +30,000¢",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(10.dp),
            )
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun BinderGridTab(
    season: Int,
    cards: List<WaifuCard>,
    gachaState: WaifuGachaState,
    seasonOwnedCount: Int,
    seasonSecretCount: Int,
    rarityFilter: WaifuRarity?,
    ownedOnly: Boolean,
    missingOnly: Boolean,
    chaseOnly: Boolean,
    foilOnly: Boolean,
    beachOnly: Boolean,
    searchQuery: String,
    sortMode: BinderSort,
    showBreakdown: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onCycleSort: () -> Unit,
    onToggleBreakdown: () -> Unit,
    onSelectRarity: (WaifuRarity) -> Unit,
    onToggleOwnedOnly: () -> Unit,
    onToggleMissingOnly: () -> Unit,
    onToggleChaseOnly: () -> Unit,
    onToggleFoilOnly: () -> Unit,
    onToggleBeachOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onCardClick: (WaifuCard) -> Unit,
) {
    val listedCards = remember(season) { WaifuCardCatalog.listedCardsFor(season) }
    val secretCards = remember(season) { WaifuCardCatalog.secretRelicsFor(season) }
    val progress = if (listedCards.isEmpty()) 0f else seasonOwnedCount.toFloat() / listedCards.size.toFloat()
    val hasActiveFilters = rarityFilter != null || ownedOnly || missingOnly || chaseOnly ||
        foilOnly || beachOnly || searchQuery.isNotBlank()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = buildString {
                        append("S$season Binder: $seasonOwnedCount / ${listedCards.size}")
                        if (seasonSecretCount > 0) {
                            append(" • +$seasonSecretCount Relic")
                        }
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (seasonSecretCount > 0) WaifuRarity.RELIC.accentColor else BrassGoldBright,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldRelic,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleBreakdown)
                            .testTag("binder_breakdown_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Stats",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = if (showBreakdown) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (showBreakdown) "Hide rarity breakdown" else "Show rarity breakdown",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = BrassGoldBright,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )

            AnimatedVisibility(visible = showBreakdown) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        WaifuRarity.entries
                            .filter { !it.isSecret || seasonSecretCount > 0 }
                            .forEach { rarity ->
                                val pool = if (rarity.isSecret) secretCards else listedCards.filter { it.rarity == rarity }
                                val owned = pool.count { it.id in gachaState.ownedIds }
                                val frac = when {
                                    rarity.isSecret -> 1f
                                    pool.isEmpty() -> 0f
                                    else -> owned.toFloat() / pool.size.toFloat()
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = if (rarity.isSecret) "Relic" else rarity.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = rarity.accentColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(68.dp),
                                    )
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = rarity.accentColor,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    )
                                    Text(
                                        text = if (rarity.isSecret) "$owned" else "$owned/${pool.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(42.dp),
                                    )
                                }
                            }
                    }
                }
            }

            // Modern Search + Sort bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            "Search name, element, or boost…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("binder_search_clear"),
                            ) {
                                Icon(
                                    Icons.Filled.Clear,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrassGold,
                        unfocusedBorderColor = ObsidianOutline.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("binder_search_input"),
                )
                OutlinedButton(
                    onClick = onCycleSort,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("binder_sort_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Sort binder",
                        modifier = Modifier.size(16.dp),
                        tint = BrassGoldBright,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = sortMode.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright,
                        maxLines = 1,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = ownedOnly,
                    onClick = onToggleOwnedOnly,
                    label = { Text("Owned") },
                )
                FilterChip(
                    selected = missingOnly,
                    onClick = onToggleMissingOnly,
                    label = { Text("Missing") },
                )
                FilterChip(
                    selected = chaseOnly,
                    onClick = onToggleChaseOnly,
                    label = { Text("Chase ★") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = WaifuRarity.MYTHIC.accentColor.copy(alpha = 0.25f),
                        selectedLabelColor = WaifuRarity.MYTHIC.accentColor,
                    ),
                )
                FilterChip(
                    selected = foilOnly,
                    onClick = onToggleFoilOnly,
                    label = { Text("Foil") },
                )
                if (season == WaifuCardCatalog.SEASON_NUMBER) {
                    FilterChip(
                        selected = beachOnly,
                        onClick = onToggleBeachOnly,
                        label = { Text("Beach") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF2EDBFF).copy(alpha = 0.24f),
                            selectedLabelColor = Color(0xFF4CF0FF),
                        ),
                    )
                }
                WaifuRarity.entries
                    .filter { !it.isSecret || seasonSecretCount > 0 }
                    .forEach { rarity ->
                        val pool = if (rarity.isSecret) secretCards else listedCards.filter { it.rarity == rarity }
                        val owned = pool.count { it.id in gachaState.ownedIds }
                        FilterChip(
                            selected = rarityFilter == rarity,
                            onClick = { onSelectRarity(rarity) },
                            label = {
                                Text(if (rarity.isSecret) "Relic ★ $owned" else "${rarity.displayName} $owned/${pool.size}")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = rarity.accentColor.copy(alpha = 0.25f),
                                selectedLabelColor = rarity.accentColor,
                            ),
                        )
                    }
            }
        }

        if (cards.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CollectionsBookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(40.dp),
                    )
                    Text(
                        text = if (hasActiveFilters) {
                            "No cards match your search or filters."
                        } else {
                            "Your binder is empty. Pull at the Summon Altar to begin!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (hasActiveFilters) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier.testTag("binder_clear_filters_button"),
                        ) {
                            Text("Clear Filters", color = BrassGoldBright, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 102.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("waifu_binder_grid"),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(cards, key = { it.id }) { card ->
                    WaifuBinderCardTile(
                        card = card,
                        isOwned = card.id in gachaState.ownedIds,
                        isEquipped = gachaState.equippedCardId == card.id,
                        ownedCount = gachaState.countFor(card.id),
                        onClick = { onCardClick(card) },
                    )
                }
            }
        }
    }
}
