package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.CheckersEngine
import com.example.game.ConflictSeverity
import com.example.game.DraftChoiceAnalysis
import com.example.game.ModifierCategory
import com.example.game.ModifierSynergies
import com.example.game.RogueModifier
import com.example.game.RogueModifierCatalog
import com.example.game.SynergyResonance
import com.example.game.UpgradeRarity
import com.example.ui.GameUiState
import com.example.ui.components.CoinPill
import com.example.ui.components.GothicDivider
import com.example.ui.components.ModifierChip
import com.example.ui.components.ModifierDetailDialog
import com.example.ui.components.RankDiamond
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.components.modifierCategoryIcon
import com.example.ui.components.modifierStatTags
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.RelicCrimsonGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UpgradeDraftScreen(
    state: GameUiState,
    playerCoins: Long = 0L,
    onSelectUpgrade: (RogueModifier) -> Unit,
    onReroll: () -> Unit,
    onPaidReroll: () -> Unit = {},
    onBackHome: () -> Unit,
) {
    BackHandler { onBackHome() }

    val nextFloor = state.floor + 1
    val haptics = LocalHapticFeedback.current
    var inspectedDraftMod by remember { mutableStateOf<RogueModifier?>(null) }
    var inspectedOwnedMod by remember { mutableStateOf<RogueModifier?>(null) }
    var pendingConflictPick by remember { mutableStateOf<Pair<RogueModifier, DraftChoiceAnalysis>?>(null) }

    val attemptBind: (RogueModifier) -> Unit = { mod ->
        val analysis = ModifierSynergies.analyzeDraftChoice(state.activeModifiers, mod)
        if (analysis.hasConflicts) {
            pendingConflictPick = mod to analysis
        } else {
            onSelectUpgrade(mod)
        }
    }

    val ambientTransition = rememberInfiniteTransition(label = "altarAmbient")
    val ambientPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "altarPhase",
    )
    val glowPulse by ambientTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "altarPulse",
    )

    // In-depth popup when holding down (or tapping info) on a draft modifier
    inspectedDraftMod?.let { mod ->
        ModifierDetailDialog(
            modifierItem = mod,
            currentStacks = state.activeModifiers[mod.id] ?: 0,
            onDismiss = { inspectedDraftMod = null },
            onBind = {
                inspectedDraftMod = null
                attemptBind(mod)
            },
        )
    }

    // Read-only popup when inspecting an already-bound modifier chip
    inspectedOwnedMod?.let { mod ->
        ModifierDetailDialog(
            modifierItem = mod,
            currentStacks = state.activeModifiers[mod.id] ?: 0,
            onDismiss = { inspectedOwnedMod = null },
            onBind = null,
        )
    }

    // Confirmation popup when a draft choice counters, weakens, or duplicates an existing modifier
    pendingConflictPick?.let { (mod, analysis) ->
        ModifierConflictDialog(
            modifierItem = mod,
            analysis = analysis,
            onCancel = { pendingConflictPick = null },
            onConfirm = {
                pendingConflictPick = null
                onSelectUpgrade(mod)
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .gothicCryptBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Floating candlelit embers & subtle rotating altar sigil in the background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.14f
            val ringR = size.width * 0.36f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BrassGold.copy(alpha = 0.14f * glowPulse), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = ringR * 1.4f,
                ),
                radius = ringR * 1.4f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = BrassGold.copy(alpha = 0.10f),
                radius = ringR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
            // Subtle orbiting rune points
            for (i in 0 until 8) {
                val a = (ambientPhase * 2.0 * PI + i * PI / 4.0).toFloat()
                val pt = Offset(cx + cos(a) * ringR, cy + sin(a) * ringR)
                drawCircle(BrassGoldBright.copy(alpha = 0.25f), 2.2.dp.toPx(), pt)
            }
            // Rising golden/crimson candle embers
            for (i in 0 until 14) {
                val seedX = ((i * 73 + 19) % 100) / 100f
                val speed = 0.6f + (i % 4) * 0.18f
                val yFrac = 1f - ((ambientPhase * speed + i * 0.13f) % 1f)
                val drift = sin((ambientPhase * 2f * PI + i).toDouble()).toFloat() * 14f
                val px = size.width * seedX + drift
                val py = size.height * yFrac
                val emberAlpha = (sin(yFrac * PI).toFloat().coerceAtLeast(0f)) * 0.42f
                val emberColor = if (i % 3 == 0) BloodRose else BrassGoldBright
                drawCircle(emberColor.copy(alpha = emberAlpha), (1.4f + (i % 3) * 0.7f).dp.toPx(), Offset(px, py))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Ceremonial Floor Header
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BrassGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.70f)),
            ) {
                Text(
                    text = "CRYPT ${state.floor} CLEARED  •  FLOOR $nextFloor AWAITS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrassGoldBright,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            if (CheckersEngine.isBossFloor(state.floor)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RelicCrimsonGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.85f)),
                    modifier = Modifier.testTag("boss_altar_boosted_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "BOSS ALTAR  •  BOOSTED RARE / EPIC / RELIC ODDS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrassGoldBright,
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Altar of Relics",
                    style = MaterialTheme.typography.displayLarge,
                    color = BrassGoldBright,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Ahead: ${CheckersEngine.getFloorTitle(nextFloor)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = CheckersEngine.getFloorAffixSummary(nextFloor),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Coin balance, win streak, and Curse multiplier status pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoinPill(
                    coins = playerCoins,
                    modifier = Modifier.testTag("draft_coin_balance"),
                )
                if (state.winStreak > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrassGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("draft_win_streak_badge"),
                    ) {
                        Text(
                            text = "STREAK ${state.winStreak}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrassGoldBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
                val boardBonusPct = state.activeBoardBonusPct()
                if (boardBonusPct > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("draft_board_bonus_badge"),
                    ) {
                        Text(
                            text = "${state.boardSize}×${state.boardSize} +${boardBonusPct}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
                val curseStacks = state.activeCurseStacks()
                if (curseStacks > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BloodRose.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BloodRose.copy(alpha = 0.60f)),
                        modifier = Modifier.testTag("draft_curse_multiplier_badge"),
                    ) {
                        Text(
                            text = "CURSE ×${"%.2f".format(state.activeCurseMultiplier())}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BloodRose,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
                val nextDiff = com.example.game.RoguelikeScaling.forFloor(nextFloor)
                if (nextDiff.isAscended) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("draft_ascension_badge"),
                    ) {
                        Text(
                            text = "${nextDiff.shortBadge} +${nextDiff.rewardBonusPct}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Clear gesture hint pill
            Surface(
                shape = CircleShape,
                color = BrassGold.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.40f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Tap to bind  •  Hold a relic for full breakdown",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGoldBright.copy(alpha = 0.92f),
                    )
                }
            }

            GothicDivider()

            // Staggered Relic Tarot Draft Cards
            state.upgradeDraftOptions.forEachIndexed { index, mod ->
                val entrance = remember(state.upgradeDraftOptions) { Animatable(0f) }
                LaunchedEffect(state.upgradeDraftOptions) {
                    delay(index * 75L)
                    entrance.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
                    )
                }

                val analysis = remember(state.activeModifiers, mod.id) {
                    ModifierSynergies.analyzeDraftChoice(state.activeModifiers, mod)
                }

                RelicDraftCard(
                    mod = mod,
                    currentStacks = state.activeModifiers[mod.id] ?: 0,
                    analysis = analysis,
                    glowPulse = glowPulse,
                    onBind = { attemptBind(mod) },
                    onInspect = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        inspectedDraftMod = mod
                    },
                    modifier = Modifier.graphicsLayer {
                        alpha = entrance.value.coerceIn(0f, 1f)
                        translationY = (1f - entrance.value) * 34f
                        scaleX = 0.94f + 0.06f * entrance.value
                        scaleY = 0.94f + 0.06f * entrance.value
                    },
                )
            }

            // Free Reroll Altar button when charges remain; paid Sovereign refresh once spent
            val paidCost = state.paidRerollCost()
            val canAffordPaidRefresh = playerCoins >= paidCost
            if (state.draftRerollsRemaining > 0) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedButton(
                        onClick = onReroll,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.25.dp, BrassGold.copy(alpha = 0.80f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BrassGold.copy(alpha = 0.12f),
                            contentColor = BrassGoldBright,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("reroll_draft_button"),
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = "Reroll modifiers", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Reroll Altar (${state.draftRerollsRemaining} free left)",
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(state.draftRerollsRemaining.coerceAtMost(5)) {
                                RankDiamond(color = BrassGoldBright, filled = true, modifier = Modifier.size(8.dp))
                            }
                        }
                    }
                    Text(
                        text = "Additional refreshes cost $paidCost Sovereigns",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OutlinedButton(
                        onClick = onPaidReroll,
                        enabled = canAffordPaidRefresh,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = 1.25.dp,
                            color = if (canAffordPaidRefresh) BrassGold.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (canAffordPaidRefresh) BrassGold.copy(alpha = 0.16f) else Color.Transparent,
                            contentColor = BrassGoldBright,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("paid_reroll_draft_button"),
                    ) {
                        Icon(Icons.Filled.MonetizationOn, contentDescription = "Spend Sovereigns to refresh", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Refresh Altar — $paidCost Sovereigns",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (!canAffordPaidRefresh) {
                        Text(
                            text = "Need ${paidCost - playerCoins} more Sovereigns",
                            style = MaterialTheme.typography.labelSmall,
                            color = BloodRose,
                        )
                    } else if (state.paidRerollsThisFloor > 0) {
                        Text(
                            text = "Refreshed ${state.paidRerollsThisFloor}× this floor",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Active Build Tray — tap or hold any bound modifier to inspect it too!
            if (state.activeModifiers.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.50f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "YOUR BOUND BUILD (${state.activeModifiers.values.sum()})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrassGoldBright,
                            )
                            Text(
                                text = "Tap chip to inspect",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val activeSynergies = remember(state.activeModifiers) { state.activeSynergies() }
                        if (activeSynergies.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("draft_active_synergies_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                activeSynergies.forEach { syn ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = BrassGold.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.72f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = BrassGoldBright,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = syn.title.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = BrassGoldBright,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.activeModifiers.entries.forEach { (id, count) ->
                                val mod = RogueModifierCatalog.getById(id)
                                if (mod != null) {
                                    ModifierChip(
                                        modifierItem = mod,
                                        stacks = count,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .combinedClickable(
                                                onClick = { inspectedOwnedMod = mod },
                                                onLongClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    inspectedOwnedMod = mod
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun RelicDraftCard(
    mod: RogueModifier,
    currentStacks: Int,
    analysis: DraftChoiceAnalysis,
    glowPulse: Float,
    onBind: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRelic = mod.rarity == UpgradeRarity.RELIC
    val isEpicOrRelic = isRelic || mod.rarity == UpgradeRarity.EPIC
    val borderAccent = if (isRelic) RelicCrimsonGold else mod.rarity.accentColor
    val categoryAccent = mod.category.accentColor
    val statTags = remember(mod.id) { modifierStatTags(mod.effect, mod.category) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isRelic) 2.dp else if (isEpicOrRelic) 1.5.dp else 1.25.dp,
            color = borderAccent.copy(alpha = if (isEpicOrRelic) 0.72f + 0.25f * glowPulse else 0.65f),
        ),
        shadowElevation = if (isRelic) 16.dp else if (isEpicOrRelic) 10.dp else 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onBind,
                onLongClick = onInspect,
                onLongClickLabel = "Inspect ${mod.title} details",
            )
            .testTag("upgrade_card_${mod.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            borderAccent.copy(alpha = if (isRelic) 0.20f else 0.12f),
                            Color.Transparent,
                            categoryAccent.copy(alpha = 0.08f),
                        ),
                    ),
                ),
        ) {
            // Corner diamond filigree & inner gilt border
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 5.dp.toPx()
                val stud = 3.5.dp.toPx()
                val corners = listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset),
                )
                for (pt in corners) {
                    val d = Path().apply {
                        moveTo(pt.x, pt.y - stud)
                        lineTo(pt.x + stud, pt.y)
                        lineTo(pt.x, pt.y + stud)
                        lineTo(pt.x - stud, pt.y)
                        close()
                    }
                    drawPath(d, color = borderAccent.copy(alpha = 0.60f))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    // Sculpted luminous crest medallion
                    Box(
                        modifier = Modifier.size(62.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(62.dp)) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        categoryAccent.copy(alpha = if (isEpicOrRelic) 0.45f * glowPulse else 0.28f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.minDimension / 2f,
                                ),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = categoryAccent.copy(alpha = 0.20f),
                            border = BorderStroke(1.25.dp, borderAccent.copy(alpha = 0.75f)),
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = categoryIcon(mod.category),
                                    contentDescription = mod.category.label,
                                    tint = categoryAccent,
                                    modifier = Modifier.size(27.dp),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = borderAccent.copy(alpha = 0.20f),
                                border = BorderStroke(0.75.dp, borderAccent.copy(alpha = 0.68f)),
                            ) {
                                Text(
                                    text = mod.rarity.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = borderAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = mod.category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = categoryAccent,
                            )
                        }

                        Text(
                            text = mod.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )

                        // Rank diamond pips
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            for (i in 1..mod.maxStacks) {
                                val filled = i <= currentStacks
                                val isNext = i == currentStacks + 1
                                RankDiamond(
                                    color = when {
                                        filled -> BrassGoldBright
                                        isNext -> borderAccent
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    },
                                    filled = filled || isNext,
                                    modifier = Modifier.size(8.dp),
                                )
                            }
                            Text(
                                text = if (currentStacks > 0) "Rank $currentStacks → ${currentStacks + 1}" else "Max Rank ${mod.maxStacks}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (currentStacks > 0) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Discoverable info inspect icon button (min 48.dp touch target)
                    IconButton(
                        onClick = onInspect,
                        modifier = Modifier.testTag("inspect_card_${mod.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Hold or tap to inspect ${mod.title}",
                            tint = BrassGoldBright.copy(alpha = 0.80f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = mod.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (statTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        statTags.forEach { (label, isPenalty) ->
                            val chipColor = if (isPenalty) BloodRose else categoryAccent
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = chipColor.copy(alpha = 0.14f),
                                border = BorderStroke(0.75.dp, chipColor.copy(alpha = 0.50f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (isPenalty) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = BloodRose,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isPenalty) BloodRose else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                if (analysis.hasNewSynergy || analysis.hasConflicts) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        analysis.newlyUnlockedSynergies.forEach { syn ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BrassGold.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.85f)),
                                modifier = Modifier.testTag("synergy_badge_${mod.id}_${syn.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Synergy unlocked",
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "SYNERGY: ${syn.shortLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrassGoldBright,
                                    )
                                }
                            }
                        }
                        if (analysis.hasConflicts) {
                            val hasCounter = analysis.conflicts.any { it.severity == ConflictSeverity.COUNTER }
                            val warnColor = if (hasCounter) BloodRose else BrassGoldBright
                            val warnLabel = if (hasCounter) "CONFLICT" else "CAUTION"
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = warnColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, warnColor.copy(alpha = 0.78f)),
                                modifier = Modifier.testTag("conflict_badge_${mod.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = warnLabel,
                                        tint = warnColor,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = warnLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = warnColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModifierConflictDialog(
    modifierItem: RogueModifier,
    analysis: DraftChoiceAnalysis,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val hasCounter = analysis.conflicts.any { it.severity == ConflictSeverity.COUNTER }
    val headerAccent = if (hasCounter) BloodRose else BrassGoldBright

    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.testTag("modifier_conflict_dialog"),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Modifier conflict warning",
                tint = headerAccent,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Confirm Relic Pact",
                style = MaterialTheme.typography.headlineSmall,
                color = BrassGoldBright,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Binding ${modifierItem.title} interacts with your current build:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                analysis.conflicts.forEach { warning ->
                    val cardAccent = if (warning.severity == ConflictSeverity.COUNTER) BloodRose else BrassGoldBright
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cardAccent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = warning.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = cardAccent,
                            )
                            Text(
                                text = warning.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                analysis.newlyUnlockedSynergies.forEach { syn ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BrassGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.78f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = BrassGoldBright,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "SYNERGY: ${syn.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = BrassGoldBright,
                                )
                            }
                            Text(
                                text = syn.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Text(
                    text = "Are you sure you want to bind ${modifierItem.title}?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.testTag("conflict_cancel_button"),
            ) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasCounter) BloodRose else BrassGold,
                    contentColor = Color.Black,
                ),
                modifier = Modifier.testTag("conflict_confirm_button"),
            ) {
                Text("Bind Anyway", fontWeight = FontWeight.Bold)
            }
        },
    )
}

fun categoryIcon(category: ModifierCategory): ImageVector = modifierCategoryIcon(category)
