package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RivalSkinState
import com.example.game.CutInDisplayMode
import com.example.game.RivalSide
import com.example.game.RivalSkin
import com.example.game.RivalSkinCatalog
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoyalArmorGold
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.SakuraRose
import com.example.ui.theme.VelvetPlumVoid
import com.example.ui.theme.WarmIvory

@Composable
fun RivalSkinsTabContent(
    rivalState: RivalSkinState,
    coins: Long,
    yandereModeActive: Boolean,
    onToggleYandereMode: (Boolean) -> Unit,
    onSelectCutInMode: (CutInDisplayMode) -> Unit,
    onToggleUiFlirt: (Boolean) -> Unit,
    onEquipOrBuyRival: (RivalSkin) -> Unit,
    onPickCustomPortrait: (RivalSkin) -> Unit,
    onResetCustomPortrait: (RivalSkin) -> Unit,
    onPreviewCutIn: (RivalSkin) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Yandere Mode Master Control Card
        GothicFrameCard(
            borderColor = if (yandereModeActive) SakuraRose else RoyalArmorGold.copy(alpha = 0.55f),
            innerLineColor = if (yandereModeActive) SakuraBlush.copy(alpha = 0.35f) else SakuraRose.copy(alpha = 0.18f),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = yandereModeActive,
                            role = Role.Switch,
                            onValueChange = onToggleYandereMode,
                        )
                        .testTag("yandere_mode_switch"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SakuraRose.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, SakuraRose.copy(alpha = 0.7f)),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Yandere Mode",
                                    tint = SakuraRose,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Yandere Fantasy Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (yandereModeActive) SakuraBlush else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (yandereModeActive) {
                                    "Active • Velvet anime theme & flirting rivals"
                                } else {
                                    "Transforms the whole app with flirting anime knights"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = yandereModeActive,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VelvetPlumVoid,
                            checkedTrackColor = SakuraRose,
                        ),
                    )
                }

                GothicDivider(color = SakuraRose.copy(alpha = 0.35f))

                // Battle Cut-In Display Selector
                Text(
                    text = "BATTLE CUT-INS",
                    style = MaterialTheme.typography.labelSmall,
                    color = SakuraBlush,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CutInDisplayMode.entries.forEach { mode ->
                        val selected = rivalState.cutInDisplayMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCutInMode(mode) },
                            label = {
                                Text(
                                    text = mode.label,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SakuraRose.copy(alpha = 0.28f),
                                selectedLabelColor = WarmIvory,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cutin_mode_${mode.name.lowercase()}"),
                        )
                    }
                }

                // UI Flirt Reactions Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = rivalState.uiFlirtEnabled,
                            role = Role.Switch,
                            onValueChange = onToggleUiFlirt,
                        )
                        .testTag("ui_flirt_switch"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "UI Flirt Reactions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Rivals pop up & tease you as you browse menus",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = rivalState.uiFlirtEnabled,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VelvetPlumVoid,
                            checkedTrackColor = SakuraRose,
                        ),
                    )
                }
            }
        }

        // Player Rival Section
        RivalSideSectionHeader(
            title = "YOUR KNIGHT (PLAYER PIECES)",
            accent = RoyalArmorGold,
        )
        RivalSkinCatalog.playerRivals
            .filter { !it.isYandereExclusive || yandereModeActive }
            .forEach { skin ->
            RivalSkinCard(
                skin = skin,
                unlocked = skin.id in rivalState.unlockedRivalIds || skin.price == 0L,
                equipped = rivalState.equippedPlayerRivalId == skin.id,
                customPath = rivalState.customPortraitPaths[skin.id],
                canAfford = coins >= skin.price,
                onAction = { onEquipOrBuyRival(skin) },
                onPickCustom = { onPickCustomPortrait(skin) },
                onResetCustom = { onResetCustomPortrait(skin) },
                onPreview = { onPreviewCutIn(skin) },
            )
        }

        // Opponent Rival Section
        RivalSideSectionHeader(
            title = "RIVAL KNIGHT (OPPONENT PIECES)",
            accent = SakuraRose,
        )
        RivalSkinCatalog.opponentRivals
            .filter { !it.isYandereExclusive || yandereModeActive }
            .forEach { skin ->
            RivalSkinCard(
                skin = skin,
                unlocked = skin.id in rivalState.unlockedRivalIds || skin.price == 0L,
                equipped = rivalState.equippedOpponentRivalId == skin.id,
                customPath = rivalState.customPortraitPaths[skin.id],
                canAfford = coins >= skin.price,
                onAction = { onEquipOrBuyRival(skin) },
                onPickCustom = { onPickCustomPortrait(skin) },
                onResetCustom = { onResetCustomPortrait(skin) },
                onPreview = { onPreviewCutIn(skin) },
            )
        }
    }
}

@Composable
private fun RivalSideSectionHeader(
    title: String,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun RivalSkinCard(
    skin: RivalSkin,
    unlocked: Boolean,
    equipped: Boolean,
    customPath: String?,
    canAfford: Boolean,
    onAction: () -> Unit,
    onPickCustom: () -> Unit,
    onResetCustom: () -> Unit,
    onPreview: () -> Unit,
) {
    val accent = skin.primaryAccent
    GothicFrameCard(
        borderColor = if (equipped) accent else accent.copy(alpha = 0.42f),
        innerLineColor = accent.copy(alpha = if (equipped) 0.45f else 0.16f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianNight)
                    .border(1.4.dp, accent.copy(alpha = if (equipped) 1f else 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onPreview)
                    .testTag("rival_portrait_${skin.id}"),
            ) {
                if (skin.isLewdVariant) {
                    MangaCharacterPortrait(
                        skin = skin,
                        customPath = customPath,
                        contentDescription = "${skin.name} lewd anime preview",
                        armorBreakStage = 0,
                        armorBroken = false,
                        accent = accent,
                        eventKey = skin.id,
                        showEmotionTicks = true,
                        lewdAnimeFrame = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    RivalPortraitImage(
                        skin = skin,
                        customPath = customPath,
                        contentDescription = "${skin.name} portrait",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))),
                        )
                        .padding(vertical = 4.dp, horizontal = 6.dp),
                ) {
                    Text(
                        text = when {
                            customPath != null -> "CUSTOM"
                            skin.isLewdVariant -> "♥ ANIME"
                            else -> skin.tier.label.uppercase()
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (customPath != null || skin.isLewdVariant) SakuraBlush else skin.tier.accentColor,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = skin.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (equipped) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = accent.copy(alpha = 0.22f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Equipped",
                                    tint = accent,
                                    modifier = Modifier.size(11.dp),
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                if (skin.isLewdVariant) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = SakuraRose.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, SakuraRose.copy(alpha = 0.78f)),
                    ) {
                        Text(
                            text = "♥ YANDERE • LEWD ANIME CUT-IN",
                            style = MaterialTheme.typography.labelSmall,
                            color = SakuraBlush,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = "${skin.title} • ${skin.personality}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "\"${skin.sampleLine}\"",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onAction,
                        enabled = equipped || unlocked || canAfford,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (equipped) accent.copy(alpha = 0.22f) else accent,
                            contentColor = if (equipped) accent else ObsidianNight,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rival_action_${skin.id}"),
                    ) {
                        Text(
                            text = when {
                                equipped -> "Equipped"
                                unlocked -> "Equip"
                                else -> "Unlock • ${skin.price}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier.testTag("rival_preview_${skin.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Preview cut-in for ${skin.name}",
                            tint = SakuraBlush,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Zero-permission Photo Picker custom portrait import
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onPickCustom,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rival_custom_art_${skin.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (customPath != null) "Change Art" else "Custom Art",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (customPath != null) {
                        IconButton(
                            onClick = onResetCustom,
                            modifier = Modifier.testTag("rival_reset_art_${skin.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = "Reset ${skin.name} portrait to bundled art",
                                tint = SakuraRose,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
