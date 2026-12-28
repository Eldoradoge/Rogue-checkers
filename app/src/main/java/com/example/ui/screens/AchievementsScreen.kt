package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.achievements.AchievementCatalog
import com.example.achievements.AchievementCategory
import com.example.achievements.AchievementDef
import com.example.achievements.AchievementProgress
import com.example.game.AccountFrameCatalog
import com.example.game.ComboSkinCatalog
import com.example.game.GameMode
import com.example.game.MusicTrackCatalog
import com.example.game.SkinCatalog
import com.example.ui.components.GothicDivider
import com.example.ui.components.GothicFrameCard
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight

private enum class AchievementFilter(val label: String) {
    ALL("All"),
    ROGUELIKE("Crypt Run"),
    SINGLE_PLAYER("Single Player"),
    LOCAL_PVP("Duel (2P)"),
    MASTERY("Mastery"),
    COLLECTION("Collection"),
    SYNERGIES("Synergies"),
    RELICS("Relics"),
    SECRET_SKINS("Rewards"),
}

@Composable
fun AchievementsScreen(
    progress: AchievementProgress,
    onBack: () -> Unit,
    onOpenReliquary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var filter by remember { mutableStateOf(AchievementFilter.ALL) }
    val allAchievements = AchievementCatalog.all
    val totalCount = allAchievements.size
    val unlockedCount = allAchievements.count { it.id in progress.unlockedIds }
    val secretTotal = allAchievements.count { it.isSecretReward }
    val secretUnlocked = allAchievements.count { it.isSecretReward && it.id in progress.unlockedIds }

    val filtered = remember(filter, progress) {
        allAchievements.filter { ach ->
            when (filter) {
                AchievementFilter.ALL -> true
                AchievementFilter.ROGUELIKE -> ach.category == AchievementCategory.ROGUELIKE
                AchievementFilter.SINGLE_PLAYER -> ach.category == AchievementCategory.SINGLE_PLAYER
                AchievementFilter.LOCAL_PVP -> ach.category == AchievementCategory.LOCAL_PVP
                AchievementFilter.MASTERY -> ach.category == AchievementCategory.MASTERY
                AchievementFilter.COLLECTION -> ach.category == AchievementCategory.GACHA
                AchievementFilter.SYNERGIES -> ach.isSynergyCombo
                AchievementFilter.RELICS -> ach.isRelicModifier
                AchievementFilter.SECRET_SKINS -> ach.isSecretReward
            }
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
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("achievements_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = BrassGoldBright,
                        )
                    }
                    Column {
                        Text(
                            text = "ACHIEVEMENTS",
                            style = MaterialTheme.typography.headlineLarge,
                            color = BrassGoldBright,
                        )
                        Text(
                            text = "Earn trophies to unveil hidden animated relics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BrassGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = "$unlockedCount/$totalCount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrassGoldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            GothicFrameCard(
                borderColor = EmeraldRelic.copy(alpha = 0.55f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldRelic.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.55f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MilitaryTech,
                                contentDescription = "Offline edition trophy status",
                                tint = EmeraldRelic,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Edition",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Trophies & secret animated skins are saved on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Overall Progress + Secret Animated Skins Summary
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Hall Progress: $unlockedCount / $totalCount",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Rewards: $secretUnlocked / $secretTotal",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrassGoldBright,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (totalCount == 0) 0f else unlockedCount.toFloat() / totalCount.toFloat() },
                        color = BrassGoldBright,
                        trackColor = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AchievementFilter.entries.forEach { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassGold.copy(alpha = 0.24f),
                            selectedLabelColor = BrassGoldBright,
                        ),
                        modifier = Modifier.testTag("ach_filter_${item.name.lowercase()}"),
                    )
                }
            }

            GothicDivider()

            filtered.forEach { ach ->
                val isUnlocked = ach.id in progress.unlockedIds
                AchievementCard(
                    achievement = ach,
                    isUnlocked = isUnlocked,
                    beatenAiModes = progress.beatenAiModes,
                    onOpenReliquary = onOpenReliquary,
                )
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AchievementCard(
    achievement: AchievementDef,
    isUnlocked: Boolean,
    beatenAiModes: Set<GameMode>,
    onOpenReliquary: () -> Unit,
) {
    val categoryColor = when (achievement.category) {
        AchievementCategory.ROGUELIKE -> Color(0xFFD84359)
        AchievementCategory.SINGLE_PLAYER -> Color(0xFF63A8E8)
        AchievementCategory.LOCAL_PVP -> Color(0xFF2EA878)
        AchievementCategory.MASTERY -> BrassGoldBright
        AchievementCategory.GACHA -> Color(0xFF4CF0FF)
    }
    val isMaskedSecret = achievement.isHiddenUntilUnlocked && !isUnlocked

    val rewardLabels = buildList {
        achievement.rewardBoardSkinId?.let { add(SkinCatalog.getBoardSkin(it).name to "Animated Board") }
        achievement.rewardPieceSkinId?.let { add(SkinCatalog.getPieceSkin(it).name to "Animated Pieces") }
        achievement.rewardComboSkinId?.let { add(ComboSkinCatalog.getComboSkin(it).name to "Combo Meter") }
        achievement.rewardFrameId?.let { add(AccountFrameCatalog.getFrame(it).name to "Account Frame") }
        achievement.rewardMusicTrackId?.let { add(MusicTrackCatalog.getTrack(it).title to "Music Disc") }
    }
    val rewardName = rewardLabels.takeIf { it.isNotEmpty() }?.joinToString(" + ") { "${it.first} (${it.second})" }
    val rewardKind = rewardLabels.firstOrNull()?.second ?: ""

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isUnlocked) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isUnlocked && achievement.isSecretReward) 1.5.dp else 1.dp,
            color = when {
                isUnlocked && achievement.isSecretReward -> BrassGoldBright.copy(alpha = 0.85f)
                isUnlocked -> EmeraldRelic.copy(alpha = 0.65f)
                achievement.isSecretReward -> Color(0xFFA97AE8).copy(alpha = 0.50f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_card_${achievement.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isUnlocked -> EmeraldRelic.copy(alpha = 0.22f)
                                achievement.isSecretReward -> Color(0xFFA97AE8).copy(alpha = 0.16f)
                                else -> Color.White.copy(alpha = 0.08f)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            isUnlocked -> Icons.Filled.MilitaryTech
                            achievement.isSecretReward -> Icons.Filled.AutoAwesome
                            else -> Icons.Filled.Lock
                        },
                        contentDescription = if (isUnlocked) "Unlocked" else "Locked",
                        tint = when {
                            isUnlocked -> EmeraldRelic
                            achievement.isSecretReward -> Color(0xFFD0A8FF)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isMaskedSecret) "Secret Achievement" else achievement.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = CircleShape,
                            color = categoryColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = if (isMaskedSecret) "SECRET" else achievement.category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = categoryColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = if (isMaskedSecret) "Unveil an unlisted mystery from the Summon Altar to reveal this trophy." else achievement.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (isUnlocked) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Earned",
                        tint = EmeraldRelic,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Progress pills specifically for the 3-AI Trifecta achievement
            if (achievement.id == "ai_trifecta") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        GameMode.AI_EASY to "Novice",
                        GameMode.AI_MEDIUM to "Knight",
                        GameMode.AI_HARD to "Inquisitor",
                    ).forEach { (mode, label) ->
                        val done = mode in beatenAiModes
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (done) EmeraldRelic.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, if (done) EmeraldRelic.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.16f)),
                        ) {
                            Text(
                                text = if (done) "✓ $label" else label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) EmeraldRelic else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            // Secret Animated Skin Reward Footer
            if (rewardName != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isUnlocked) BrassGold.copy(alpha = 0.16f) else Color(0xFF281A38),
                    border = BorderStroke(
                        1.dp,
                        if (isUnlocked) BrassGoldBright.copy(alpha = 0.72f) else Color(0xFFA97AE8).copy(alpha = 0.45f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (isUnlocked) BrassGoldBright else Color(0xFFD0A8FF),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isUnlocked) "Unlocked: $rewardName" else "Reward: $rewardKind",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isUnlocked) BrassGoldBright else Color(0xFFD0A8FF),
                            )
                        }
                        if (isUnlocked) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BrassGold,
                                onClick = onOpenReliquary,
                            ) {
                                Text(
                                    text = "View",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ObsidianNight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
