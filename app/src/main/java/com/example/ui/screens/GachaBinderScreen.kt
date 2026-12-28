package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.components.WaifuPullRevealDialog
import com.example.ui.components.formatCoinCount
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline

@Composable
fun GachaBinderScreen(
    coins: Long,
    gachaState: WaifuGachaState,
    lastPullResults: List<WaifuPullResult>,
    onPull: (Int) -> Unit,
    onEquipCard: (String?) -> Unit,
    onDismissPullResults: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Summon, 1 = Binder (100)
    var showRatesDialog by remember { mutableStateOf(false) }
    var inspectedCard by remember { mutableStateOf<WaifuCard?>(null) }
    var rarityFilter by remember { mutableStateOf<WaifuRarity?>(null) }
    var ownedOnly by remember { mutableStateOf(false) }
    var chaseOnly by remember { mutableStateOf(false) }

    if (showRatesDialog) {
        DropRatesDialog(onDismiss = { showRatesDialog = false })
    }

    inspectedCard?.let { card ->
        val isOwned = card.id in gachaState.ownedIds
        val isEquipped = gachaState.equippedCardId == card.id
        WaifuCardDetailDialog(
            card = card,
            isOwned = isOwned,
            isEquipped = isEquipped,
            onEquipToggle = {
                onEquipCard(if (isEquipped) null else card.id)
                inspectedCard = null
            },
            onDismiss = { inspectedCard = null },
        )
    }

    if (lastPullResults.isNotEmpty()) {
        WaifuPullRevealDialog(
            results = lastPullResults,
            onEquipCard = { onEquipCard(it.id) },
            onDismiss = onDismissPullResults,
        )
    }

    val filteredCards = remember(rarityFilter, ownedOnly, chaseOnly, gachaState.ownedIds) {
        val discoveredSecrets = WaifuCardCatalog.secretRelicCards.filter { it.id in gachaState.ownedIds }
        val pool = discoveredSecrets + WaifuCardCatalog.season1Cards
        pool.filter { card ->
            (rarityFilter == null || card.rarity == rarityFilter) &&
                (!ownedOnly || card.id in gachaState.ownedIds) &&
                (!chaseOnly || card.isChase)
        }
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
                        text = "Sovereign Maidens",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Season 1 • ${gachaState.uniqueOwnedCount} / ${WaifuCardCatalog.season1Cards.size} Collected",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright,
                    )
                }
                CoinPill(coins = coins)
            }

            // Equipped card boost banner (visible across both tabs)
            EquippedCardBanner(
                card = gachaState.equippedCard,
                onTap = {
                    gachaState.equippedCard?.let { inspectedCard = it } ?: run { selectedTab = 1 }
                },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )

            TabRow(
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
                    text = { Text("Binder (${gachaState.uniqueOwnedCount}/100)", fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("gacha_tab_binder"),
                )
            }

            if (selectedTab == 0) {
                SummonAltarTab(
                    coins = coins,
                    gachaState = gachaState,
                    onPull = onPull,
                    onOpenRates = { showRatesDialog = true },
                    onInspectFeatured = { inspectedCard = it },
                )
            } else {
                BinderGridTab(
                    cards = filteredCards,
                    gachaState = gachaState,
                    rarityFilter = rarityFilter,
                    ownedOnly = ownedOnly,
                    chaseOnly = chaseOnly,
                    onSelectRarity = { rarityFilter = if (rarityFilter == it) null else it },
                    onToggleOwnedOnly = { ownedOnly = !ownedOnly },
                    onToggleChaseOnly = { chaseOnly = !chaseOnly },
                    onCardClick = { inspectedCard = it },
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
                        text = "Summon & equip a Season 1 card to boost every floor run.",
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
    coins: Long,
    gachaState: WaifuGachaState,
    onPull: (Int) -> Unit,
    onOpenRates: () -> Unit,
    onInspectFeatured: (WaifuCard) -> Unit,
) {
    val featuredMythics = remember {
        WaifuCardCatalog.season1Cards.filter { it.rarity == WaifuRarity.MYTHIC }
    }
    val pityProgress = (gachaState.pityCounter.toFloat() / WaifuCardCatalog.PITY_LIMIT.toFloat()).coerceIn(0f, 1f)
    val pullsUntilMythic = (WaifuCardCatalog.PITY_LIMIT - gachaState.pityCounter).coerceAtLeast(1)
    val canAffordSingle = coins >= WaifuCardCatalog.SINGLE_PULL_COST
    val canAffordTen = coins >= WaifuCardCatalog.TEN_PULL_COST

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
            border = BorderStroke(1.5.dp, WaifuRarity.MYTHIC.accentColor.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2B1328), Color(0xFF120C18)),
                        ),
                    )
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
                            text = "SEASON 1 FEATURED CHASE",
                            style = MaterialTheme.typography.labelSmall,
                            color = WaifuRarity.MYTHIC.accentColor,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = "Celestial Sovereign Maidens",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "4 Mythic Chase • 0.6% rate • Heavy Armor → Celestial Vestments",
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
                        text = "Mythic Pity Counter",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${gachaState.pityCounter} / ${WaifuCardCatalog.PITY_LIMIT} ($pullsUntilMythic left)",
                        style = MaterialTheme.typography.labelLarge,
                        color = WaifuRarity.MYTHIC.accentColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LinearProgressIndicator(
                    progress = { pityProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = WaifuRarity.MYTHIC.accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Total Summons: ${gachaState.totalPulls}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Dupes Converted: ${formatCoinCount(gachaState.duplicateCoinsConverted)}¢",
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
                    .height(78.dp)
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
                        text = "10 separate = 100k",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    .height(78.dp)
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
                        text = "Guaranteed Epic+ slot",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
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
                text = "Duplicate pulls auto-convert into Sovereigns: Common +1,500¢ • Rare +3,500¢ • Epic +7,500¢ • Legendary +15,000¢ • Mythic +30,000¢ • Secret Relic +60,000¢",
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
    cards: List<WaifuCard>,
    gachaState: WaifuGachaState,
    rarityFilter: WaifuRarity?,
    ownedOnly: Boolean,
    chaseOnly: Boolean,
    onSelectRarity: (WaifuRarity) -> Unit,
    onToggleOwnedOnly: () -> Unit,
    onToggleChaseOnly: () -> Unit,
    onCardClick: (WaifuCard) -> Unit,
) {
    val progress = gachaState.uniqueOwnedCount.toFloat() / WaifuCardCatalog.season1Cards.size.toFloat()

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
                        append("Binder Completion: ${gachaState.uniqueOwnedCount} / 100")
                        if (gachaState.secretRelicsOwnedCount > 0) {
                            append(" • +${gachaState.secretRelicsOwnedCount} Secret Relic")
                        }
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (gachaState.secretRelicsOwnedCount > 0) WaifuRarity.RELIC.accentColor else BrassGoldBright,
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldRelic,
                    fontWeight = FontWeight.Bold,
                )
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
                    selected = chaseOnly,
                    onClick = onToggleChaseOnly,
                    label = { Text("Chase ★") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = WaifuRarity.MYTHIC.accentColor.copy(alpha = 0.25f),
                        selectedLabelColor = WaifuRarity.MYTHIC.accentColor,
                    ),
                )
                WaifuRarity.entries
                    .filter { !it.isSecret || gachaState.secretRelicsOwnedCount > 0 }
                    .forEach { rarity ->
                    FilterChip(
                        selected = rarityFilter == rarity,
                        onClick = { onSelectRarity(rarity) },
                        label = { Text(if (rarity.isSecret) "Relic ★" else rarity.displayName) },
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
                Text(
                    text = "No Season 1 cards match those filters yet. Pull at the Summon Altar!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                        onClick = { onCardClick(card) },
                    )
                }
            }
        }
    }
}
