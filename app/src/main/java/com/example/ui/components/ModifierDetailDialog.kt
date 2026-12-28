package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.ModifierCategory
import com.example.game.ModifierEffect
import com.example.game.RogueModifier
import com.example.game.UpgradeRarity
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RelicCrimsonGold

/**
 * Illuminated Gothic popup explaining a roguelike modifier's exact mechanics,
 * drawbacks, stack scaling, and tactical synergy when held down (or inspected).
 */
@Composable
fun ModifierDetailDialog(
    modifierItem: RogueModifier,
    currentStacks: Int,
    onDismiss: () -> Unit,
    onBind: (() -> Unit)? = null,
) {
    val isRelic = modifierItem.rarity == UpgradeRarity.RELIC
    val accent = if (isRelic) RelicCrimsonGold else modifierItem.rarity.accentColor
    val categoryAccent = modifierItem.category.accentColor
    val breakdown = buildDetailedMechanics(modifierItem)
    val nextRank = (currentStacks + 1).coerceAtMost(modifierItem.maxStacks)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(if (isRelic) 2.dp else 1.5.dp, accent.copy(alpha = 0.88f)),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("modifier_detail_dialog"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    categoryAccent.copy(alpha = 0.08f),
                                ),
                            ),
                        )
                        .padding(4.dp)
                        .border(0.75.dp, BrassGold.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Top bar with rarity pill & close icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = accent.copy(alpha = 0.20f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.72f)),
                                ) {
                                    Text(
                                        text = modifierItem.rarity.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = categoryAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, categoryAccent.copy(alpha = 0.55f)),
                                ) {
                                    Text(
                                        text = modifierItem.category.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = categoryAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("modifier_detail_close"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close modifier details",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Glowing sculpted crest emblem
                        Box(
                            modifier = Modifier.size(76.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.size(76.dp)) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(accent.copy(alpha = 0.42f), categoryAccent.copy(alpha = 0.16f), Color.Transparent),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = size.minDimension / 2f,
                                    ),
                                )
                                drawCircle(
                                    color = accent.copy(alpha = 0.65f),
                                    radius = size.minDimension * 0.41f,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx()),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = categoryAccent.copy(alpha = 0.22f),
                                border = BorderStroke(1.5.dp, categoryAccent.copy(alpha = 0.85f)),
                                modifier = Modifier.size(56.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = modifierCategoryIcon(modifierItem.category),
                                        contentDescription = modifierItem.category.label,
                                        tint = categoryAccent,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = modifierItem.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrassGoldBright,
                            textAlign = TextAlign.Center,
                        )

                        // Rank indicator diamonds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (onBind != null && currentStacks > 0) {
                                    "RANK $currentStacks → $nextRank / ${modifierItem.maxStacks}"
                                } else {
                                    "RANK $currentStacks / ${modifierItem.maxStacks}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                for (i in 1..modifierItem.maxStacks) {
                                    val filled = i <= currentStacks
                                    val previewNext = onBind != null && i == currentStacks + 1 && currentStacks < modifierItem.maxStacks
                                    RankDiamond(
                                        color = when {
                                            filled -> BrassGoldBright
                                            previewNext -> accent
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        },
                                        filled = filled || previewNext,
                                    )
                                }
                            }
                        }

                        Text(
                            text = modifierItem.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )

                        GothicDivider(color = accent.copy(alpha = 0.45f))

                        // Exact Mechanical Effects section
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Text(
                                text = "HOW IT WORKS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrassGoldBright,
                            )
                            breakdown.effects.forEach { detail ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = (if (detail.isPenalty) BloodRose else detail.accent).copy(alpha = 0.11f),
                                    border = BorderStroke(
                                        1.dp,
                                        (if (detail.isPenalty) BloodRose else detail.accent).copy(alpha = 0.36f),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (detail.isPenalty) Icons.Filled.Warning else Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (detail.isPenalty) BloodRose else detail.accent,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(15.dp),
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = detail.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (detail.isPenalty) BloodRose else MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = detail.explanation,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Stacking & Synergy Callout
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.32f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = "STACKING & TACTICS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrassGoldBright,
                                )
                                Text(
                                    text = breakdown.stackingNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = breakdown.synergyTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldRelic.copy(alpha = 0.92f),
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        // Action Buttons
                        if (onBind != null && currentStacks < modifierItem.maxStacks) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Text("Back")
                                }
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onBind()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = ObsidianNight,
                                    ),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(48.dp)
                                        .testTag("modifier_detail_bind_button"),
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Bind Relic", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrassGold,
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Text("Close Grimoire", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RankDiamond(
    color: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(10.dp)) {
        val path = Path().apply {
            moveTo(size.width / 2f, 0f)
            lineTo(size.width, size.height / 2f)
            lineTo(size.width / 2f, size.height)
            lineTo(0f, size.height / 2f)
            close()
        }
        if (filled) {
            drawPath(path, color = color)
        } else {
            drawPath(path, color = color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx()))
        }
    }
}

fun modifierCategoryIcon(category: ModifierCategory): ImageVector = when (category) {
    ModifierCategory.BLADE -> Icons.Filled.Bolt
    ModifierCategory.AEGIS -> Icons.Filled.Shield
    ModifierCategory.ROYALTY -> Icons.Filled.WorkspacePremium
    ModifierCategory.SHADOW -> Icons.Filled.VisibilityOff
    ModifierCategory.ARCANA -> Icons.Filled.AutoAwesome
    ModifierCategory.CURSE -> Icons.Filled.AutoFixHigh
}

/**
 * Generates compact stat pill tags for a modifier card so players can scan synergies at a glance.
 */
fun modifierStatTags(
    effect: ModifierEffect,
    category: ModifierCategory? = null,
): List<Pair<String, Boolean>> {
    val tags = mutableListOf<Pair<String, Boolean>>()
    if (category == ModifierCategory.CURSE) {
        tags.add("+25% Winnings Mult" to false)
    }
    if (effect.extraShields > 0) tags.add("+${effect.extraShields} Shield${if (effect.extraShields > 1) "s" else ""}" to false)
    if (effect.shieldFrontRow) tags.add("Frontline Ward" to false)
    if (effect.backrankShields > 0) tags.add("+${effect.backrankShields} Back Ward" to false)
    if (effect.kingShields > 0) tags.add("King +${effect.kingShields} Ward" to false)
    if (effect.startKings > 0) tags.add("+${effect.startKings} Start King" to false)
    if (effect.startBackRankKings > 0) tags.add("+${effect.startBackRankKings} Back King" to false)
    if (effect.extraPawns > 0) tags.add("+${effect.extraPawns} Pawn${if (effect.extraPawns > 1) "s" else ""}" to false)
    if (effect.extraKnights > 0) tags.add("+${effect.extraKnights} Knight${if (effect.extraKnights > 1) "s" else ""}" to false)
    if (effect.extraRooks > 0) tags.add("+${effect.extraRooks} Rook${if (effect.extraRooks > 1) "s" else ""}" to false)
    if (effect.thornTargets > 0) tags.add("+${effect.thornTargets} Thorns" to false)
    if (effect.backRankThorns > 0) tags.add("+${effect.backRankThorns} Back Thorns" to false)
    if (effect.grantBackstep) tags.add("Backstep" to false)
    if (effect.grantFlyingKing) tags.add("Flying King" to false)
    if (effect.grantLeapFriendly) tags.add("Ally Vault" to false)
    if (effect.emberForAllPieces) tags.add("All-Piece Pyre" to false)
    else if (effect.grantEmberCapture) tags.add("Ember Blast" to false)
    if (effect.emberRange > 0) tags.add("+${effect.emberRange} Pyre Target" to false)
    if (effect.emberOnShieldBreak) tags.add("Shatter Pyre" to false)
    if (effect.shieldOnCrown > 0) tags.add("Crown +${effect.shieldOnCrown} Ward" to false)
    if (effect.thornOnCrown) tags.add("Crown Thorns" to false)
    if (effect.burnEnemyOnCrown > 0) tags.add("Crown Smite" to false)
    if (effect.spawnPawnOnCrown > 0) tags.add("Crown +${effect.spawnPawnOnCrown} Pawn" to false)
    if (effect.pawnPromotionRowShift > 0) tags.add("Promote -${effect.pawnPromotionRowShift} Row" to false)
    if (effect.shieldOnCaptureEvery > 0) tags.add("Ward/${effect.shieldOnCaptureEvery} Capt." to false)
    if (effect.spawnPawnOnCaptureEvery > 0) tags.add("Pawn/${effect.spawnPawnOnCaptureEvery} Capt." to false)
    if (effect.fortifyOnMultiJump > 0) tags.add("Chain +${effect.fortifyOnMultiJump} Ward" to false)
    if (effect.thornOnMultiJump) tags.add("Chain Thorns" to false)
    if (effect.chainSmiteCount > 0) tags.add("Chain Smite ${effect.chainSmiteCount}" to false)
    if (effect.pierceShield) tags.add("Pierce Ward" to false)
    if (effect.vampireStealShield) tags.add("Steal Ward" to false)
    if (effect.demoteOnShieldBreak) tags.add("Break Demotes" to false)
    if (effect.kingCaptureRevive) tags.add("Regicide Revive" to false)
    if (effect.martyrExplode) tags.add("Martyr Blast" to false)
    if (effect.freezeOnCapture > 0) tags.add("Freeze ${effect.freezeOnCapture} Foe" to false)
    if (effect.freezeOnShieldBreak) tags.add("Crack Freezes" to false)
    if (effect.freezeOnStart > 0) tags.add("Open Freeze ${effect.freezeOnStart}" to false)
    if (effect.smiteOnStart > 0) tags.add("Open Smite ${effect.smiteOnStart}" to false)
    if (effect.reviveCount > 0) tags.add("+${effect.reviveCount} Revive" to false)
    if (effect.enemyShieldStrip > 0) tags.add("-${effect.enemyShieldStrip} Foe Ward" to false)
    if (effect.enemyKingDemote > 0) tags.add("Demote ${effect.enemyKingDemote} King" to false)
    if (effect.enemyThornStrip > 0) tags.add("-${effect.enemyThornStrip} Foe Thorns" to false)
    if (effect.enemyPawnRemove > 0) tags.add("-${effect.enemyPawnRemove} Foe Pawn" to false)
    if (effect.drawCountsAsWin) tags.add("Draw = Win" to false)
    if (effect.draftRerolls > 0) tags.add("+${effect.draftRerolls} Free Reroll" to false)
    if (effect.altarExtraChoices > 0) tags.add("+${effect.altarExtraChoices} Altar Slot" to false)
    if (effect.rerollCostDiscount > 0) tags.add("-${effect.rerollCostDiscount}¢ Refresh" to false)
    if (effect.extraBoardColumns > 0) tags.add("+${effect.extraBoardColumns} Col/Row" to false)
    if (effect.rewardBonusPct > 0) tags.add("+${effect.rewardBonusPct}% Score & Coins" to false)
    if (effect.kingCaptureSmite > 0) tags.add("King Smite ${effect.kingCaptureSmite}" to false)
    if (effect.emberOnMultiJump) tags.add("Chain Blast" to false)
    if (effect.slayEliteBlast) tags.add("Elite Blast+Ward" to false)
    if (effect.wardAllKingsOnCrown) tags.add("Crown All Kings" to false)
    if (effect.emberOnDefendBlock) tags.add("Defend Blast" to false)
    if (effect.chessPieceShields > 0) tags.add("Chess +${effect.chessPieceShields} Ward" to false)
    if (effect.chessPieceThorns) tags.add("Chess Thorns" to false)
    if (effect.crownOnKingSlay) tags.add("Regicide Crown" to false)
    if (effect.freezeKingFirst) tags.add("Chill King 2T" to false)
    if (effect.smiteOnFrozenCapture) tags.add("Rime Smite" to false)
    if (effect.freezeOnMultiJump > 0) tags.add("Chain Freeze ${effect.freezeOnMultiJump}" to false)
    if (effect.backlineAssassins > 0) tags.add("+${effect.backlineAssassins} Assassin" to false)
    if (effect.eliteCaptureSmite > 0) tags.add("Elite Smite ${effect.eliteCaptureSmite}" to false)
    // Curse / tradeoff tags shown in crimson
    if (effect.playerPawnSacrifice > 0) tags.add("-${effect.playerPawnSacrifice} Own Pawn" to true)
    if (effect.enemyExtraShield > 0) tags.add("+${effect.enemyExtraShield} Foe Ward" to true)
    if (effect.enemyExtraKing > 0) tags.add("+${effect.enemyExtraKing} Foe King" to true)
    if (effect.enemyExtraPawn > 0) tags.add("+${effect.enemyExtraPawn} Foe Pawn" to true)
    if (effect.enemyExtraThorn > 0) tags.add("+${effect.enemyExtraThorn} Foe Thorns" to true)
    if (effect.enemyExtraKnight > 0) tags.add("+${effect.enemyExtraKnight} Foe Knight" to true)
    if (effect.enemyExtraRook > 0) tags.add("+${effect.enemyExtraRook} Foe Rook" to true)
    if (effect.playerStartFrozen > 0) tags.add("Start Frozen ${effect.playerStartFrozen}" to true)
    if (effect.enemyBackstepCurse) tags.add("Foe Backstep" to true)
    if (effect.enemyFlyingCurse) tags.add("Foe Flying King" to true)
    if (effect.enemyEmberCurse) tags.add("Foe Ember" to true)
    return tags.take(3)
}

private data class MechanicEntry(
    val label: String,
    val explanation: String,
    val accent: Color,
    val isPenalty: Boolean = false,
)

private data class DetailedBreakdown(
    val effects: List<MechanicEntry>,
    val stackingNote: String,
    val synergyTip: String,
)

private fun buildDetailedMechanics(mod: RogueModifier): DetailedBreakdown {
    val e = mod.effect
    val items = mutableListOf<MechanicEntry>()
    val aegisBlue = Color(0xFF63A8E8)
    val bladeRed = Color(0xFFD84359)
    val royalGold = Color(0xFFF0C66B)
    val shadowGreen = Color(0xFF2EA878)
    val arcanaCyan = Color(0xFF56C2D6)
    val curseViolet = Color(0xFFA97AE8)

    if (mod.category == ModifierCategory.CURSE) {
        items += MechanicEntry(
            label = "+25% Total Winnings Multiplier",
            explanation = "Every stack of a Curse relic permanently boosts both your Score and Sovereign payouts by +25% (stacking additively across all bound Curses) in exchange for a harsher battlefield.",
            accent = royalGold,
        )
    }

    if (e.extraShields > 0) {
        items += MechanicEntry(
            label = "+${e.extraShields} Frontline Shield Charge${if (e.extraShields > 1) "s" else ""}",
            explanation = "Distributes protective ward charges to your forward-most pieces at match start. Each shield absorbs 1 capture attempt — the attacker's jump cracks the ward instead of removing your piece.",
            accent = aegisBlue,
        )
    }
    if (e.shieldFrontRow) {
        items += MechanicEntry(
            label = "Full Frontline Ward",
            explanation = "Every piece on your starting front row begins each match encased in a shield charge, blunting the enemy's opening attack.",
            accent = aegisBlue,
        )
    }
    if (e.backrankShields > 0) {
        items += MechanicEntry(
            label = "+${e.backrankShields} Back-Rank Guardian Ward${if (e.backrankShields > 1) "s" else ""}",
            explanation = "Shields pieces on your home back rank, protecting against sudden enemy crowning runs and defensive collapses.",
            accent = aegisBlue,
        )
    }
    if (e.kingShields > 0) {
        items += MechanicEntry(
            label = "Kings Start With +${e.kingShields} Shield",
            explanation = "Every piece that starts a battle already crowned as a King receives +${e.kingShields} extra shield charge${if (e.kingShields > 1) "s" else ""} on top of any other wards.",
            accent = royalGold,
        )
    }
    if (e.startKings > 0) {
        items += MechanicEntry(
            label = "+${e.startKings} Starting King${if (e.startKings > 1) "s" else ""}",
            explanation = "Promotes ${e.startKings} of your frontline pawns into crowned Kings immediately when each match begins (capped at 8 total starting Kings).",
            accent = royalGold,
        )
    }
    if (e.startBackRankKings > 0) {
        items += MechanicEntry(
            label = "+${e.startBackRankKings} Back-Rank King${if (e.startBackRankKings > 1) "s" else ""}",
            explanation = "Promotes ${e.startBackRankKings} piece${if (e.startBackRankKings > 1) "s" else ""} on your home back rank into a King at match start, creating a fortified rear guard.",
            accent = royalGold,
        )
    }
    if (e.extraPawns > 0) {
        items += MechanicEntry(
            label = "+${e.extraPawns} Bonus Pawn${if (e.extraPawns > 1) "s" else ""}",
            explanation = "Deploys ${e.extraPawns} extra friendly pawn${if (e.extraPawns > 1) "s" else ""} onto open forward dark squares at the start of every battle (capped at 4 bonus pawns).",
            accent = royalGold,
        )
    }
    if (e.extraKnights > 0) {
        items += MechanicEntry(
            label = "+${e.extraKnights} Chess Knight${if (e.extraKnights > 1) "s" else ""}",
            explanation = "Deploys ${e.extraKnights} sculpted Knight${if (e.extraKnights > 1) "s" else ""} on open frontline light squares (up to 3 total). Knights jump in an L-shape onto any empty light or dark square and can capture an enemy standing inside the path of the jump as long as the landing square is blank. Multi-jumps stay enabled after each capture!",
            accent = royalGold,
        )
    }
    if (e.extraRooks > 0) {
        items += MechanicEntry(
            label = "+${e.extraRooks} Chess Rook${if (e.extraRooks > 1) "s" else ""}",
            explanation = "Deploys ${e.extraRooks} sculpted Rook${if (e.extraRooks > 1) "s" else ""} on open back-rank light squares (up to 3 total). Rooks slide horizontally or vertically across light and dark squares and can jump-capture the first enemy along a rank or file onto any empty square beyond it. Multi-jumps stay enabled after each capture!",
            accent = royalGold,
        )
    }
    if (e.thornTargets > 0) {
        items += MechanicEntry(
            label = "Thorn Mail (${e.thornTargets} Piece${if (e.thornTargets > 1) "s" else ""})",
            explanation = "Outfits ${e.thornTargets} frontline pieces with iron spikes. When an enemy captures a thorned piece, the thorns strike back — breaking the attacker's shield or destroying it.",
            accent = bladeRed,
        )
    }
    if (e.backRankThorns > 0) {
        items += MechanicEntry(
            label = "Back-Rank Thorn Mail (${e.backRankThorns} Piece${if (e.backRankThorns > 1) "s" else ""})",
            explanation = "Spikes ${e.backRankThorns} piece${if (e.backRankThorns > 1) "s" else ""} on your home back rank so enemies trying to force a crown take lethal retaliation.",
            accent = bladeRed,
        )
    }
    if (e.grantBackstep) {
        items += MechanicEntry(
            label = "Backward Pawn Movement & Capture",
            explanation = "Your regular pawns can step and jump diagonally backward as well as forward before reaching the back rank to crown.",
            accent = shadowGreen,
        )
    }
    if (e.grantFlyingKing) {
        items += MechanicEntry(
            label = "Flying King Diagonals",
            explanation = "Your Kings glide any number of empty dark squares along a diagonal and can leap distant enemies onto any open square past them.",
            accent = shadowGreen,
        )
    }
    if (e.grantLeapFriendly) {
        items += MechanicEntry(
            label = "Ally Vault",
            explanation = "Allows your pieces to make a non-capturing 2-step diagonal leap directly over adjacent friendly pieces into an open dark square, freeing clogged formations.",
            accent = shadowGreen,
        )
    }
    if (e.grantEmberCapture || e.emberRange > 0 || e.emberForAllPieces) {
        val who = if (e.emberForAllPieces) "ALL of your pieces (pawns and Kings)" else "your crowned Kings"
        val extraTargets = if (e.emberRange > 0) " Adds +${e.emberRange} additional adjacent enemy target per blast (up to 4 total)." else ""
        items += MechanicEntry(
            label = if (e.emberForAllPieces) "All-Piece Ember Blast" else "Ember Blast on Capture",
            explanation = "Whenever $who capture an enemy, pyre flames erupt from the landing spot and strike an adjacent enemy piece (breaking its shield or slaying it).$extraTargets",
            accent = bladeRed,
        )
    }
    if (e.emberOnShieldBreak) {
        items += MechanicEntry(
            label = "Shatter Pyre",
            explanation = "Cracking an enemy's shield triggers an explosive ember splash that hits an adjacent enemy piece immediately.",
            accent = bladeRed,
        )
    }
    if (e.shieldOnCrown > 0) {
        items += MechanicEntry(
            label = "Shield on Crowning (+${e.shieldOnCrown})",
            explanation = "The moment one of your pawns reaches the promotion row and becomes a King, it immediately gains +${e.shieldOnCrown} shield charge${if (e.shieldOnCrown > 1) "s" else ""}.",
            accent = aegisBlue,
        )
    }
    if (e.thornOnCrown) {
        items += MechanicEntry(
            label = "Thorn Mail on Crowning",
            explanation = "Newly crowned Kings automatically sprout Thorn Mail spikes, punishing enemies that attempt to trade them down.",
            accent = bladeRed,
        )
    }
    if (e.burnEnemyOnCrown > 0) {
        items += MechanicEntry(
            label = "Crown Smite (${e.burnEnemyOnCrown} Target${if (e.burnEnemyOnCrown > 1) "s" else ""})",
            explanation = "Crowning a King summons a dark bolt that immediately smites ${e.burnEnemyOnCrown} enemy piece anywhere on the board (cracking a shield or destroying it).",
            accent = royalGold,
        )
    }
    if (e.spawnPawnOnCrown > 0) {
        items += MechanicEntry(
            label = "Royal Levy (+${e.spawnPawnOnCrown} Pawn on Crown)",
            explanation = "Each time a pawn promotes into a King, ${e.spawnPawnOnCrown} fresh friendly pawn${if (e.spawnPawnOnCrown > 1) "s" else ""} rallies onto an open back-rank square.",
            accent = royalGold,
        )
    }
    if (e.pawnPromotionRowShift > 0) {
        items += MechanicEntry(
            label = "Early Promotion (-${e.pawnPromotionRowShift} Row)",
            explanation = "Lowers the crowning line by ${e.pawnPromotionRowShift} row${if (e.pawnPromotionRowShift > 1) "s" else ""} toward the center of the board (capped at 2 rows early), letting pawns become Kings much sooner.",
            accent = royalGold,
        )
    }
    if (e.shieldOnCaptureEvery > 0) {
        items += MechanicEntry(
            label = "Ward Every ${e.shieldOnCaptureEvery} Captures",
            explanation = "Every ${e.shieldOnCaptureEvery} cumulative capture${if (e.shieldOnCaptureEvery > 1) "s" else ""} you land restores +1 shield charge directly onto the capturing piece.",
            accent = aegisBlue,
        )
    }
    if (e.spawnPawnOnCaptureEvery > 0) {
        items += MechanicEntry(
            label = "Summon Pawn Every ${e.spawnPawnOnCaptureEvery} Captures",
            explanation = "Every ${e.spawnPawnOnCaptureEvery} cumulative enemy elimination${if (e.spawnPawnOnCaptureEvery > 1) "s" else ""} raises a new friendly pawn on an open back-rank dark square.",
            accent = arcanaCyan,
        )
    }
    if (e.fortifyOnMultiJump > 0) {
        items += MechanicEntry(
            label = "Multi-Jump Ward (+${e.fortifyOnMultiJump})",
            explanation = "Every follow-up jump in a single capture chain grants +${e.fortifyOnMultiJump} shield charge to the jumping piece, letting it dive deep safely.",
            accent = aegisBlue,
        )
    }
    if (e.thornOnMultiJump) {
        items += MechanicEntry(
            label = "Multi-Jump Thorns",
            explanation = "Executing a multi-jump chain equips the jumping piece with Thorn Mail spikes.",
            accent = bladeRed,
        )
    }
    if (e.chainSmiteCount > 0) {
        items += MechanicEntry(
            label = "Chain Smite (${e.chainSmiteCount} Target${if (e.chainSmiteCount > 1) "s" else ""})",
            explanation = "Landing a multi-jump chain unleashes lightning that smites ${e.chainSmiteCount} random enemy piece${if (e.chainSmiteCount > 1) "s" else ""} on the board.",
            accent = arcanaCyan,
        )
    }
    if (e.pierceShield) {
        items += MechanicEntry(
            label = "Armor-Piercing Strikes",
            explanation = "Your captures bypass enemy shields entirely, slaying shielded pieces in a single leap instead of merely cracking their ward.",
            accent = bladeRed,
        )
    }
    if (e.vampireStealShield) {
        items += MechanicEntry(
            label = "Vampiric Siphon",
            explanation = "Whenever your capture cracks or bypasses an enemy shield, your attacking piece steals +1 shield charge for itself.",
            accent = curseViolet,
        )
    }
    if (e.demoteOnShieldBreak) {
        items += MechanicEntry(
            label = "Crown-Shatter",
            explanation = "Cracking the shield on an enemy King strips its crown, demoting it back into a regular pawn.",
            accent = royalGold,
        )
    }
    if (e.kingCaptureRevive) {
        items += MechanicEntry(
            label = "Regicide Resurrection",
            explanation = "Slaying an enemy King immediately summons a fallen friendly pawn back onto an open back-rank square.",
            accent = royalGold,
        )
    }
    if (e.martyrExplode) {
        items += MechanicEntry(
            label = "Martyr's Blast",
            explanation = "When any of your pieces is slain, it detonates and hits an adjacent enemy piece (breaking its shield or destroying it).",
            accent = bladeRed,
        )
    }
    if (e.freezeOnCapture > 0) {
        items += MechanicEntry(
            label = "Frostbite on Capture (${e.freezeOnCapture} Foe${if (e.freezeOnCapture > 1) "s" else ""})",
            explanation = "Every capture chills ${e.freezeOnCapture} random enemy piece${if (e.freezeOnCapture > 1) "s" else ""} in frost for 1 turn, locking them in place.",
            accent = arcanaCyan,
        )
    }
    if (e.freezeOnShieldBreak) {
        items += MechanicEntry(
            label = "Glacial Crack",
            explanation = "Breaking an enemy's shield freezes that target for 1 turn so it cannot counterattack or flee.",
            accent = arcanaCyan,
        )
    }
    if (e.freezeOnStart > 0) {
        items += MechanicEntry(
            label = "Opening Blizzard (${e.freezeOnStart} Foe${if (e.freezeOnStart > 1) "s" else ""})",
            explanation = "Before Turn 1 begins, ${e.freezeOnStart} opposing piece${if (e.freezeOnStart > 1) "s" else ""} is encased in frost for the enemy's opening turn.",
            accent = arcanaCyan,
        )
    }
    if (e.smiteOnStart > 0) {
        items += MechanicEntry(
            label = "Opening Smite (${e.smiteOnStart} Foe${if (e.smiteOnStart > 1) "s" else ""})",
            explanation = "Calls down lightning before Turn 1 to crack shields or destroy ${e.smiteOnStart} enemy piece${if (e.smiteOnStart > 1) "s" else ""} (always leaving at least 1 enemy alive).",
            accent = arcanaCyan,
        )
    }
    if (e.reviveCount > 0) {
        items += MechanicEntry(
            label = "Soul Revive (${e.reviveCount} per Battle)",
            explanation = "When one of your pieces is slain, up to ${e.reviveCount} fallen piece${if (e.reviveCount > 1) "s" else ""} per match automatically resurrects on an open back-rank square.",
            accent = shadowGreen,
        )
    }
    if (e.enemyShieldStrip > 0) {
        items += MechanicEntry(
            label = "Strip ${e.enemyShieldStrip} Enemy Shield${if (e.enemyShieldStrip > 1) "s" else ""}",
            explanation = "Removes ${e.enemyShieldStrip} shield charge${if (e.enemyShieldStrip > 1) "s" else ""} from the computer's pieces before Turn 1 begins.",
            accent = bladeRed,
        )
    }
    if (e.enemyKingDemote > 0) {
        items += MechanicEntry(
            label = "Demote ${e.enemyKingDemote} Enemy King${if (e.enemyKingDemote > 1) "s" else ""}",
            explanation = "Strips the crown from ${e.enemyKingDemote} starting enemy King, turning it back into a regular pawn.",
            accent = royalGold,
        )
    }
    if (e.enemyThornStrip > 0) {
        items += MechanicEntry(
            label = "Strip ${e.enemyThornStrip} Enemy Thorn Mail",
            explanation = "Disarms ${e.enemyThornStrip} enemy thorned piece at the start of battle so you can capture safely.",
            accent = shadowGreen,
        )
    }
    if (e.enemyPawnRemove > 0) {
        items += MechanicEntry(
            label = "Banish ${e.enemyPawnRemove} Enemy Pawn${if (e.enemyPawnRemove > 1) "s" else ""}",
            explanation = "Removes ${e.enemyPawnRemove} enemy frontline pawn from the board before the match begins, giving you immediate material advantage.",
            accent = bladeRed,
        )
    }
    if (e.drawCountsAsWin) {
        items += MechanicEntry(
            label = "Stalemate Counts as Victory",
            explanation = "If a Crypt floor ends in a draw (stalemate or no-progress limit), it counts as clearing the floor so your run stays alive.",
            accent = shadowGreen,
        )
    }
    if (e.draftRerolls > 0) {
        items += MechanicEntry(
            label = "+${e.draftRerolls} Free Altar Reroll${if (e.draftRerolls > 1) "s" else ""}",
            explanation = "Permanently grants +${e.draftRerolls} free refresh${if (e.draftRerolls > 1) "es" else ""} of the Altar of Relics after every cleared floor.",
            accent = arcanaCyan,
        )
    }
    if (e.altarExtraChoices > 0) {
        items += MechanicEntry(
            label = "+${e.altarExtraChoices} Altar Choice Slot${if (e.altarExtraChoices > 1) "s" else ""}",
            explanation = "Expands the Altar of Relics between floors to offer +${e.altarExtraChoices} extra modifier choice${if (e.altarExtraChoices > 1) "s" else ""} per draft (up to 5 total).",
            accent = arcanaCyan,
        )
    }
    if (e.rerollCostDiscount > 0) {
        items += MechanicEntry(
            label = "-${e.rerollCostDiscount} Sovereigns Refresh Cost",
            explanation = "Lowers the Sovereign coin cost to refresh the Altar of Relics after free rerolls are spent (minimum 5 Sovereigns).",
            accent = arcanaCyan,
        )
    }
    if (e.extraBoardColumns > 0) {
        items += MechanicEntry(
            label = "+${e.extraBoardColumns} Board Column & Row",
            explanation = "Expands the battlefield by +${e.extraBoardColumns} column and row per stack, growing from 8×8 up to 13×13 at Rank 5 with more starting pieces for both sides.",
            accent = arcanaCyan,
        )
    }
    if (e.rewardBonusPct > 0) {
        items += MechanicEntry(
            label = "+${e.rewardBonusPct}% Score & Coins Bonus",
            explanation = "Each stack permanently adds +${e.rewardBonusPct}% to your Score and Sovereign payouts at the end of every battle (combining additively with Curse and Ascension multipliers).",
            accent = royalGold,
        )
    }
    if (e.kingCaptureSmite > 0) {
        items += MechanicEntry(
            label = "King Capture Smite (${e.kingCaptureSmite})",
            explanation = "Whenever one of your Kings captures an enemy piece, ${e.kingCaptureSmite} smite bolt${if (e.kingCaptureSmite > 1) "s strike" else " strikes"} a foe anywhere on the board.",
            accent = bladeRed,
        )
    }
    if (e.emberOnMultiJump) {
        items += MechanicEntry(
            label = "Shockwave Leap",
            explanation = "Every multi-jump continuation detonates an Ember blast hitting 1 adjacent enemy around your landing square.",
            accent = bladeRed,
        )
    }
    if (e.slayEliteBlast) {
        items += MechanicEntry(
            label = "Giant Slayer Burst",
            explanation = "Capturing an enemy King or Chess piece blasts 1 adjacent foe and grants your attacker +1 shield charge.",
            accent = bladeRed,
        )
    }
    if (e.wardAllKingsOnCrown) {
        items += MechanicEntry(
            label = "Paladin's Oath",
            explanation = "Whenever any pawn is crowned, ALL of your Kings gain +1 shield charge (up to 4 max per King).",
            accent = aegisBlue,
        )
    }
    if (e.emberOnDefendBlock) {
        items += MechanicEntry(
            label = "Tempest Shield",
            explanation = "When your ward absorbs an enemy capture, it blasts 1 adjacent enemy piece.",
            accent = aegisBlue,
        )
    }
    if (e.backlineAssassins > 0) {
        items += MechanicEntry(
            label = "+${e.backlineAssassins} Backline Assassin${if (e.backlineAssassins > 1) "s" else ""}",
            explanation = "Spawns behind enemy lines on an open light square (row 0–1) with +1 starting ward. Steps 1 square in any direction and ambush-jumps adjacent foes across both colors.",
            accent = arcanaCyan,
        )
    }
    if (e.eliteCaptureSmite > 0) {
        items += MechanicEntry(
            label = "Elite Capture Smite (${e.eliteCaptureSmite})",
            explanation = "Whenever a Knight, Rook, or Backline Assassin captures an enemy, ${e.eliteCaptureSmite} smite bolt${if (e.eliteCaptureSmite > 1) "s strike" else " strikes"} a foe anywhere on the board.",
            accent = bladeRed,
        )
    }
    if (e.chessPieceShields > 0) {
        items += MechanicEntry(
            label = "Chess Armor (+${e.chessPieceShields} Ward)",
            explanation = "Every starting Chess Knight and Rook begins each battle with +${e.chessPieceShields} shield charge${if (e.chessPieceShields > 1) "s" else ""}.",
            accent = aegisBlue,
        )
    }
    if (e.chessPieceThorns) {
        items += MechanicEntry(
            label = "Chess Thorn Mail",
            explanation = "Every starting Chess Knight and Rook equips Thorn Mail spikes that retaliate against attackers.",
            accent = royalGold,
        )
    }
    if (e.crownOnKingSlay) {
        items += MechanicEntry(
            label = "Royal Levy",
            explanation = "Whenever you slay an enemy King, your furthest-forward pawn is immediately promoted into a King!",
            accent = royalGold,
        )
    }
    if (e.freezeKingFirst) {
        items += MechanicEntry(
            label = "Priority King Chill (2 Turns)",
            explanation = "Opening freezes target enemy Kings first and lock them solid for 2 full turns.",
            accent = shadowGreen,
        )
    }
    if (e.smiteOnFrozenCapture) {
        items += MechanicEntry(
            label = "Rime Shatter",
            explanation = "Capturing a frozen enemy triggers a smite bolt against another enemy piece on the board.",
            accent = shadowGreen,
        )
    }
    if (e.freezeOnMultiJump > 0) {
        items += MechanicEntry(
            label = "Chain Freeze (${e.freezeOnMultiJump})",
            explanation = "Multi-jump continuations freeze up to ${e.freezeOnMultiJump} nearby enemy piece${if (e.freezeOnMultiJump > 1) "s" else ""} for 1 turn.",
            accent = arcanaCyan,
        )
    }
    // Tradeoffs / Curses
    if (e.playerPawnSacrifice > 0) {
        items += MechanicEntry(
            label = "Curse: Sacrifice ${e.playerPawnSacrifice} Own Pawn${if (e.playerPawnSacrifice > 1) "s" else ""}",
            explanation = "At match start, ${e.playerPawnSacrifice} of your own pawns is removed before Turn 1 in exchange for this relic's multiplier and power.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyExtraShield > 0) {
        items += MechanicEntry(
            label = "Curse: Enemy Gains +${e.enemyExtraShield} Shield${if (e.enemyExtraShield > 1) "s" else ""}",
            explanation = "The opposing computer starts every match with +${e.enemyExtraShield} additional shield charge${if (e.enemyExtraShield > 1) "s" else ""} on its pieces.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyExtraKing > 0) {
        items += MechanicEntry(
            label = "Curse: Enemy Gains +${e.enemyExtraKing} King${if (e.enemyExtraKing > 1) "s" else ""}",
            explanation = "One or more opposing pawns begin each battle already promoted into dangerous crowned Kings.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyExtraPawn > 0) {
        items += MechanicEntry(
            label = "Curse: Enemy Gains +${e.enemyExtraPawn} Pawn${if (e.enemyExtraPawn > 1) "s" else ""}",
            explanation = "The enemy deploys +${e.enemyExtraPawn} extra starting pawn${if (e.enemyExtraPawn > 1) "s" else ""} onto open forward dark squares.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyExtraThorn > 0) {
        items += MechanicEntry(
            label = "Curse: Enemy Gains +${e.enemyExtraThorn} Thorn Mail",
            explanation = "Outfits ${e.enemyExtraThorn} enemy piece${if (e.enemyExtraThorn > 1) "s" else ""} with iron spikes that retaliate when captured.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyExtraKnight > 0) {
        items += MechanicEntry(
            label = "Curse: Enemy Gains +${e.enemyExtraKnight} Knight${if (e.enemyExtraKnight > 1) "s" else ""}",
            explanation = "Deploys ${e.enemyExtraKnight} opposing Chess Knight${if (e.enemyExtraKnight > 1) "s" else ""} onto the enemy frontline.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyExtraRook > 0) {
        items += MechanicEntry(
            label = "Curse: Enemy Gains +${e.enemyExtraRook} Rook${if (e.enemyExtraRook > 1) "s" else ""}",
            explanation = "Deploys ${e.enemyExtraRook} opposing Chess Rook${if (e.enemyExtraRook > 1) "s" else ""} onto the enemy back rank.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.playerStartFrozen > 0) {
        items += MechanicEntry(
            label = "Curse: ${e.playerStartFrozen} Own Pawn Starts Frozen",
            explanation = "Freezes ${e.playerStartFrozen} of your frontline pawn${if (e.playerStartFrozen > 1) "s" else ""} for Turn 1 in exchange for powerful counter-effects.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyBackstepCurse) {
        items += MechanicEntry(
            label = "Curse: Enemy Pawns Gain Backstep",
            explanation = "Opposing regular pawns can step and jump diagonally backward as well as forward.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyFlyingCurse) {
        items += MechanicEntry(
            label = "Curse: Enemy Kings Fly",
            explanation = "Opposing Kings glide any distance along open diagonals and can capture from afar.",
            accent = BloodRose,
            isPenalty = true,
        )
    }
    if (e.enemyEmberCurse) {
        items += MechanicEntry(
            label = "Curse: Enemy Kings Trigger Ember Blast",
            explanation = "When an opposing King captures one of your pieces, flames erupt and strike an adjacent friendly piece.",
            accent = BloodRose,
            isPenalty = true,
        )
    }

    val isUniquePassive = mod.maxStacks == 1
    val stackingNote = if (isUniquePassive) {
        "Unique passive relic (Rank 1 max). Once bound, it remains active for the entire rest of your Crypt Run."
    } else {
        "Stacks up to Rank ${mod.maxStacks}. Each additional copy adds its bonuses directly on top of previous ranks for the rest of this Crypt Run."
    }

    val synergyTip = when {
        mod.category == ModifierCategory.CURSE ->
            "Synergy tip: Curses multiply ALL score and Sovereign payouts (including combo and win-streak bonuses) by +25% each. Pair with Pierce, Frostbite, or Revives to survive the risk."
        e.grantEmberCapture || e.emberRange > 0 || e.emberForAllPieces || e.emberOnShieldBreak ->
            "Synergy tip: Pairs brilliantly with Starting Kings, Flying King, and Chain Smite to clear entire clusters and push huge capture combos."
        e.freezeOnCapture > 0 || e.freezeOnShieldBreak || e.freezeOnStart > 0 ->
            "Synergy tip: Locking down key foes lets you set up safe multi-jumps and keep your consecutive floor win streak alive."
        e.grantFlyingKing || e.grantBackstep || e.grantLeapFriendly ->
            "Synergy tip: Mobility unlocks longer multi-jump chains — combine with Multi-Jump Ward, Chain Smite, and combo bonuses."
        e.extraKnights > 0 || e.extraRooks > 0 ->
            "Synergy tip: Chess pieces move across BOTH light and dark squares! Pair with Sanguine Surge (all-piece Ember Blast), Armor Piercer, or Grand Board to open huge lanes and chain multi-jumps."
        e.startKings > 0 || e.startBackRankKings > 0 || e.pawnPromotionRowShift > 0 ->
            "Synergy tip: Early Kings unlock Crown Smite, Royal Levy, and Flying King tactics much faster."
        e.pierceShield || e.vampireStealShield || e.demoteOnShieldBreak ->
            "Synergy tip: Ideal counterplay when stacking high-multiplier Curses that give enemies extra shields and Kings."
        e.altarExtraChoices > 0 || e.draftRerolls > 0 || e.rerollCostDiscount > 0 ->
            "Synergy tip: Pick Arcana altar relics early to shape your ideal build with cheaper Sovereign refreshes every floor."
        else ->
            "Synergy tip: Combine ${mod.category.label} relics with complementary mobility, control, and survival picks to push your win streak deeper."
    }

    return DetailedBreakdown(items, stackingNote, synergyTip)
}
