package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.WaifuCard
import com.example.game.WaifuCardCatalog
import com.example.game.WaifuPullResult
import com.example.game.WaifuRarity
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Angle
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.Spread
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

internal fun formatCoinCount(value: Long): String =
    NumberFormat.getIntegerInstance().format(value)

internal fun formatRatePct(pct: Double): String =
    when {
        pct < 0.1 -> String.format(Locale.US, "%.3f%%", pct)
        pct < 1.0 -> String.format(Locale.US, "%.2f%%", pct)
        else -> String.format(Locale.US, "%.1f%%", pct)
    }

@Composable
fun WaifuCardArtwork(
    card: WaifuCard,
    modifier: Modifier = Modifier,
    showShimmer: Boolean = card.isFoil || card.rarity.sortOrder >= WaifuRarity.LEGENDARY.sortOrder,
) {
    val portraitRes = remember(card.portraitKey) { WaifuCardCatalog.portraitResFor(card) }
    val shimmerOffset = if (showShimmer) {
        val transition = rememberInfiniteTransition(label = "foil_shimmer")
        val phase by transition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (card.isBeachVariant) 2200 else 2800,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "foil_phase",
        )
        phase
    } else -1f

    Box(modifier = modifier) {
        Image(
            painter = painterResource(portraitRes),
            contentDescription = "${card.name} — ${card.rarity.displayName} ${card.title}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Subtle element-themed aura vignette (lighter on bright Beach Episode variants)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to card.element.tintColor.copy(alpha = if (card.isBeachVariant) 0.08f else 0.14f),
                        0.58f to Color.Transparent,
                        1f to Color.Black.copy(alpha = if (card.isBeachVariant) 0.62f else 0.72f),
                    ),
                ),
        )
        if (card.isFoil || showShimmer) {
            val isYandereRelic = card.isSecret && !card.isBeachVariant
            val isRainbowFoil = card.isBeachVariant ||
                card.rarity.sortOrder >= WaifuRarity.LEGENDARY.sortOrder ||
                card.rarity.isSecret
            val foilIntensity = when {
                isYandereRelic -> 0.92f
                card.rarity.isSecret -> 0.85f
                card.isBeachVariant && card.isFoil -> 0.80f
                card.rarity == WaifuRarity.MYTHIC || card.rarity == WaifuRarity.RELIC -> 0.72f
                card.isFoil -> 0.62f
                else -> 0.42f
            }
            val safePhase = if (shimmerOffset >= -0.5f) (shimmerOffset + 0.5f) / 2f else 0f
            val foilTint = if (isYandereRelic) Color(0xFFFF4D8E) else card.rarity.accentColor
            if (isYandereRelic) {
                // Subtle rose-cyan holographic rim for Yandere Relic Foil cards
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFF4D8E).copy(alpha = 0.85f),
                                    Color(0xFF4CF0FF).copy(alpha = 0.85f),
                                    BrassGoldBright.copy(alpha = 0.7f),
                                ),
                            ),
                            shape = androidx.compose.ui.graphics.RectangleShape,
                        ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .holographicFoilOverlay(
                        phase = safePhase,
                        tintColor = foilTint,
                        intensity = foilIntensity,
                        isRainbow = isRainbowFoil,
                    ),
            )
        }
    }
}

@Composable
fun WaifuBinderCardTile(
    card: WaifuCard,
    isOwned: Boolean,
    isEquipped: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ownedCount: Int = if (isOwned) 1 else 0,
) {
    val borderColor = when {
        isEquipped -> BrassGoldBright
        isOwned && card.isChase -> card.rarity.accentColor
        isOwned -> card.rarity.accentColor.copy(alpha = 0.65f)
        else -> ObsidianOutline.copy(alpha = 0.4f)
    }
    val borderWidth = if (isEquipped || (isOwned && (card.rarity == WaifuRarity.MYTHIC || card.rarity == WaifuRarity.RELIC))) 2.dp else 1.dp

    Surface(
        modifier = modifier
            .aspectRatio(0.72f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("waifu_card_${card.id}"),
        shape = RoundedCornerShape(10.dp),
        color = if (isOwned) ObsidianNight else Color(0xFF141118),
        border = BorderStroke(borderWidth, borderColor),
    ) {
        if (isOwned) {
            Box(modifier = Modifier.fillMaxSize()) {
                WaifuCardArtwork(
                    card = card,
                    showShimmer = card.isChase || card.rarity == WaifuRarity.MYTHIC || card.rarity == WaifuRarity.RELIC,
                    modifier = Modifier.fillMaxSize(),
                )
                // Top badges: card number + copy count + chase/equipped
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(5.dp),
                        ) {
                            Text(
                                text = card.formattedNumber,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                        if (ownedCount > 1) {
                            Surface(
                                color = EmeraldRelic.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(5.dp),
                            ) {
                                Text(
                                    text = "×$ownedCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    when {
                        isEquipped -> Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Equipped",
                            tint = BrassGoldBright,
                            modifier = Modifier
                                .size(18.dp)
                                .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                .padding(1.dp),
                        )
                        card.isChase -> Surface(
                            color = card.rarity.accentColor.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(5.dp),
                        ) {
                            Text(
                                text = "★",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                // Bottom info overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = card.rarity.displayName.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = card.rarity.accentColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (card.isBeachVariant) {
                            Surface(
                                color = Color(0xFF2EDBFF).copy(alpha = 0.88f),
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = "BEACH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.dp),
                                )
                            }
                        } else if (card.isSecret) {
                            Surface(
                                color = Color(0xFFFF4D8E).copy(alpha = 0.9f),
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = "YANDERE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.dp),
                                )
                            }
                        } else if (card.isFoil) {
                            Surface(
                                color = card.rarity.accentColor.copy(alpha = 0.28f),
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = "FOIL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = card.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            // Locked card back in the binder
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                card.rarity.glowColor.copy(alpha = 0.14f),
                                Color(0xFF100D14),
                            ),
                        ),
                    )
                    .padding(6.dp),
            ) {
                Text(
                    text = card.formattedNumber,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.TopStart),
                )
                if (card.isChase) {
                    Text(
                        text = "CHASE",
                        style = MaterialTheme.typography.labelSmall,
                        color = card.rarity.accentColor.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopEnd),
                    )
                }
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Locked card ${card.formattedNumber}",
                        tint = card.rarity.accentColor.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = card.rarity.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = card.rarity.accentColor.copy(alpha = 0.65f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaifuCardDetailDialog(
    card: WaifuCard,
    isOwned: Boolean,
    isEquipped: Boolean,
    onEquipToggle: () -> Unit,
    onDismiss: () -> Unit,
    ownedCount: Int = if (isOwned) 1 else 0,
    hasPrev: Boolean = false,
    hasNext: Boolean = false,
    onPrev: () -> Unit = {},
    onNext: () -> Unit = {},
) {
    val boostLines = remember(card) { card.boost.detailLines() }
    val exactRate = remember(card) { WaifuCardCatalog.exactCardRatePct(card) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.5.dp, card.rarity.accentColor.copy(alpha = 0.85f)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (hasPrev || hasNext) {
                            IconButton(
                                onClick = onPrev,
                                enabled = hasPrev,
                                modifier = Modifier.testTag("waifu_detail_prev"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous card",
                                )
                            }
                        }
                        Text(
                            text = "Season ${card.season} • ${card.formattedNumber}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (hasPrev || hasNext) {
                            IconButton(
                                onClick = onNext,
                                enabled = hasNext,
                                modifier = Modifier.testTag("waifu_detail_next"),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next card",
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_waifu_detail"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close card details")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.95f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, card.rarity.accentColor, RoundedCornerShape(14.dp)),
                ) {
                    if (isOwned) {
                        WaifuCardArtwork(card = card, showShimmer = true, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(card.rarity.glowColor.copy(alpha = 0.35f), ObsidianNight),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Locked",
                                    tint = card.rarity.accentColor,
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(
                                    text = "Not Yet Summoned",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (isOwned) card.name else "Locked ${card.rarity.displayName} Card",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isOwned) card.title else card.rarity.attireTierLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = card.rarity.accentColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SmallTag(card.rarity.displayName, card.rarity.accentColor)
                    SmallTag(card.element.displayName, card.element.tintColor)
                    SmallTag(card.rarity.attireTierLabel, BrassGoldBright)
                    if (card.isFoil) SmallTag(card.foilLabel ?: "FOIL", Color(0xFFE6FAFF))
                    if (card.isSecret && !card.isBeachVariant) SmallTag("YANDERE RELIC", Color(0xFFFF4D8E))
                    if (card.isBeachVariant) SmallTag("BEACH EPISODE", Color(0xFF4CF0FF))
                    if (card.isChase) SmallTag("CHASE CARD", Color(0xFFFF5A9E))
                    if (isOwned && ownedCount > 0) SmallTag("Copies: ×$ownedCount", EmeraldRelic)
                    SmallTag("Rate: ${formatRatePct(exactRate)}", EmeraldRelic)
                }

                if (isOwned) {
                    Text(
                        text = card.attireDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Roguelike Equip Boost",
                                style = MaterialTheme.typography.titleSmall,
                                color = BrassGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        boostLines.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "Duplicate Pull Conversion: +${formatCoinCount(card.rarity.duplicateRefundCoins)} Sovereigns",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldRelic,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                if (isOwned) {
                    Button(
                        onClick = onEquipToggle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("equip_waifu_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isEquipped) MaterialTheme.colorScheme.surfaceContainerHighest else BrassGold,
                            contentColor = if (isEquipped) MaterialTheme.colorScheme.onSurface else Color.Black,
                        ),
                    ) {
                        Icon(
                            imageVector = if (isEquipped) Icons.Filled.Close else Icons.Filled.Star,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isEquipped) "Unequip Card" else "Equip for Roguelike",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallTag(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun WaifuPullRevealDialog(
    results: List<WaifuPullResult>,
    onEquipCard: (WaifuCard) -> Unit,
    onDismiss: () -> Unit,
    canPullAgain: Boolean = false,
    onPullAgain: ((Int) -> Unit)? = null,
) {
    val totalRefund = remember(results) { results.sumOf { it.coinsRefunded } }
    val newCount = remember(results) { results.count { it.isNew } }
    val best = remember(results) { results.maxByOrNull { it.card.rarity.sortOrder } }
    val pullCount = results.size

    val celebrationParties = remember(results) {
        val topRarity = best?.card?.rarity
        if (topRarity != null && topRarity.sortOrder >= WaifuRarity.EPIC.sortOrder) {
            val isRelicPull = topRarity == WaifuRarity.RELIC
            val hasYandereRelic = results.any { it.card.isSecret && !it.card.isBeachVariant }
            val colors = buildList {
                add(topRarity.accentColor.toArgb())
                add(topRarity.glowColor.toArgb())
                if (hasYandereRelic) add(Color(0xFFFF4D8E).toArgb())
                add(BrassGoldBright.toArgb())
                add(Color.White.toArgb())
            }
            val sideBurst = if (isRelicPull) 84 else 52
            val maxSpd = if (isRelicPull) 36f else 28f
            buildList {
                add(
                    Party(
                        speed = 6f,
                        maxSpeed = maxSpd,
                        damping = 0.9f,
                        angle = Angle.TOP,
                        spread = Spread.WIDE,
                        colors = colors,
                        emitter = Emitter(duration = if (isRelicPull) 240 else 160, TimeUnit.MILLISECONDS).max(sideBurst),
                        position = Position.Relative(0.25, 0.08),
                    ),
                )
                add(
                    Party(
                        speed = 6f,
                        maxSpeed = maxSpd,
                        damping = 0.9f,
                        angle = Angle.TOP,
                        spread = Spread.WIDE,
                        colors = colors,
                        emitter = Emitter(duration = if (isRelicPull) 240 else 160, TimeUnit.MILLISECONDS).max(sideBurst),
                        position = Position.Relative(0.75, 0.08),
                    ),
                )
                if (isRelicPull) {
                    add(
                        Party(
                            speed = 10f,
                            maxSpeed = 42f,
                            damping = 0.88f,
                            angle = 270,
                            spread = 360,
                            colors = colors,
                            emitter = Emitter(duration = 260, TimeUnit.MILLISECONDS).max(90),
                            position = Position.Relative(0.5, 0.35),
                        ),
                    )
                }
            }
        } else emptyList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .heightIn(max = 700.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, (best?.card?.rarity?.accentColor ?: BrassGold)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = BrassGoldBright)
                            Text(
                                text = if (results.size == 1) "Summon Result" else "${results.size}× Summon Results",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "$newCount New • ${results.size - newCount} Converted to Coins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close summon results")
                    }
                }

                if (totalRefund > 0L) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldRelic.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Duplicate cards converted into +${formatCoinCount(totalRefund)} Sovereigns!",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrassGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                if (results.size == 1) {
                    val res = results.first()
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.dp, res.card.rarity.accentColor, RoundedCornerShape(14.dp)),
                        ) {
                            WaifuCardArtwork(card = res.card, showShimmer = true, modifier = Modifier.fillMaxSize())
                            Surface(
                                color = if (res.isNew) BrassGold else EmeraldRelic,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = if (res.isNew) "NEW" else "+${formatCoinCount(res.coinsRefunded)}¢",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = res.card.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${res.card.rarity.displayName} • ${res.card.foilLabel ?: res.card.rarity.attireTierLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = res.card.rarity.accentColor,
                        )
                        Text(
                            text = res.card.boost.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 420.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(results) { res ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.5.dp, res.card.rarity.accentColor.copy(alpha = 0.85f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEquipCard(res.card) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(48.dp)
                                            .aspectRatio(0.75f)
                                            .clip(RoundedCornerShape(6.dp)),
                                    ) {
                                        WaifuCardArtwork(card = res.card, modifier = Modifier.fillMaxSize())
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = res.card.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = res.card.rarity.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = res.card.rarity.accentColor,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = if (res.isNew) "NEW" else "+${formatCoinCount(res.coinsRefunded)}¢",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (res.isNew) BrassGoldBright else EmeraldRelic,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (best != null) {
                        OutlinedButton(
                            onClick = {
                                onEquipCard(best.card)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Equip Best", maxLines = 1)
                        }
                    }
                    if (onPullAgain != null && canPullAgain) {
                        OutlinedButton(
                            onClick = {
                                onPullAgain(if (pullCount == 10) 10 else 1)
                            },
                            border = BorderStroke(1.dp, BrassGold),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pull_again_button"),
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (pullCount == 10) "10×" else "1×",
                                color = BrassGoldBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_pull_results"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = Color.Black,
                        ),
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
            }
            if (celebrationParties.isNotEmpty()) {
                KonfettiView(
                    modifier = Modifier.fillMaxSize(),
                    parties = celebrationParties,
                )
            }
        }
    }
}

@Composable
fun DropRatesDialog(
    onDismiss: () -> Unit,
    season: Int = WaifuCardCatalog.SEASON_NUMBER,
) {
    val listedPool = remember(season) { WaifuCardCatalog.listedCardsFor(season) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${WaifuCardCatalog.seasonTitleFor(season)} • Drop Rates",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = BrassGoldBright,
                )
                Text(
                    text = "${listedPool.size} unique cards • Single Pull: 10,000¢ • 10× Pull: 90,000¢ (Save 10,000¢, guaranteed Epic+ on slot 10) • Hard Mythic Pity at 50 pulls (per season).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                WaifuRarity.entries.filterNot { it.isSecret }.forEach { rarity ->
                    val count = listedPool.count { it.rarity == rarity }
                    val chaseCount = listedPool.count { it.rarity == rarity && it.isChase }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, rarity.accentColor.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${rarity.displayName} ($count)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = rarity.accentColor,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = formatRatePct(rarity.dropRatePct),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "${rarity.attireTierLabel} • Dupes → +${formatCoinCount(rarity.duplicateRefundCoins)}¢",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (chaseCount > 0) {
                                val minRate = listedPool
                                    .filter { it.rarity == rarity && it.isChase }
                                    .minOf { WaifuCardCatalog.exactCardRatePct(it) }
                                Text(
                                    text = "Includes $chaseCount harder chase card${if (chaseCount > 1) "s" else ""} (as low as ${formatRatePct(minRate)} each)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFF88B8),
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "All summons use only earned in-game Sovereign coins. Duplicates automatically convert into Sovereign coins.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = Color.Black),
                ) {
                    Text("Got It", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
