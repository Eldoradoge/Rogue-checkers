package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.ModifierCategory
import com.example.game.RogueModifier
import com.example.game.RogueModifierCatalog
import com.example.game.UpgradeRarity
import com.example.ui.components.GothicDivider
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.RelicCrimsonGold

@Composable
fun GrimoireScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var selectedCategory by remember { mutableStateOf<ModifierCategory?>(null) }
    var selectedRarity by remember { mutableStateOf<UpgradeRarity?>(null) }

    val filtered = remember(selectedCategory, selectedRarity) {
        RogueModifierCatalog.all.filter { mod ->
            (selectedCategory == null || mod.category == selectedCategory) &&
                (selectedRarity == null || mod.rarity == selectedRarity)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .gothicCryptBackdrop(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("grimoire_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to sanctum",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Column {
                        Text(
                            text = "GRIMOIRE",
                            style = MaterialTheme.typography.headlineLarge,
                            color = BrassGoldBright,
                        )
                        Text(
                            text = "Showing ${filtered.size} of ${RogueModifierCatalog.count()} modifiers",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = BrassGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = "${RogueModifierCatalog.count()} TOTAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Category filter strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") },
                    shape = RoundedCornerShape(6.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrassGold.copy(alpha = 0.22f),
                        selectedLabelColor = BrassGoldBright,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedCategory == null,
                        selectedBorderColor = BrassGold,
                    ),
                    modifier = Modifier.testTag("grimoire_cat_all"),
                )
                ModifierCategory.entries.forEach { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = if (selected) null else cat },
                        label = { Text(cat.label) },
                        shape = RoundedCornerShape(6.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cat.accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = cat.accentColor,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = cat.accentColor,
                        ),
                        modifier = Modifier.testTag("grimoire_cat_${cat.name.lowercase()}"),
                    )
                }
            }

            // Rarity filter strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedRarity == null,
                    onClick = { selectedRarity = null },
                    label = { Text("Any Rarity") },
                    shape = RoundedCornerShape(6.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrassGold.copy(alpha = 0.18f),
                        selectedLabelColor = BrassGoldBright,
                    ),
                )
                UpgradeRarity.entries.forEach { rarity ->
                    val selected = selectedRarity == rarity
                    val accent = if (rarity == UpgradeRarity.RELIC) RelicCrimsonGold else rarity.accentColor
                    FilterChip(
                        selected = selected,
                        onClick = { selectedRarity = if (selected) null else rarity },
                        label = { Text(rarity.label) },
                        shape = RoundedCornerShape(6.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = accent,
                        ),
                    )
                }
            }

            GothicDivider()

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { mod ->
                    GrimoireModifierCard(mod)
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun GrimoireModifierCard(mod: RogueModifier) {
    val isRelic = mod.rarity == UpgradeRarity.RELIC
    val rarityColor = if (isRelic) RelicCrimsonGold else mod.rarity.accentColor

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(if (isRelic) 1.5.dp else 1.dp, rarityColor.copy(alpha = if (isRelic) 0.78f else 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("grimoire_item_${mod.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = mod.category.accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, mod.category.accentColor.copy(alpha = 0.5f)),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = categoryIcon(mod.category),
                        contentDescription = mod.category.label,
                        tint = mod.category.accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${mod.rarity.label} • ${mod.category.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = rarityColor,
                    )
                    Text(
                        text = "MAX ×${mod.maxStacks}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = mod.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = mod.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
