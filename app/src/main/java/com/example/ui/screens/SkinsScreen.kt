package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.data.ComboSkinState
import com.example.data.UserProfile
import com.example.game.BoardSkin
import com.example.game.ComboSkin
import com.example.game.ComboSkinCatalog
import com.example.game.PieceSkin
import com.example.game.SkinCatalog
import com.example.game.SkinTier
import com.example.ui.components.CoinPill
import com.example.ui.components.ComboMeterView
import com.example.ui.components.GothicDivider
import com.example.ui.components.MiniBoardPreview
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight

@Composable
fun SkinsScreen(
    profile: UserProfile,
    comboSkinState: ComboSkinState,
    unlockedAchievementIds: Set<String>,
    onSelectBoardSkin: (BoardSkin) -> Unit,
    onSelectPieceSkin: (PieceSkin) -> Unit,
    onSelectComboSkin: (ComboSkin) -> Unit,
    onPreviewSound: (boardSkinId: String, pieceSkinId: String) -> Unit,
    onOpenAchievements: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Boards, 1 = Pieces, 2 = Combo Meters
    var selectedTier by remember { mutableStateOf<SkinTier?>(null) } // null = All tiers
    var previewBoardId by remember(profile.equippedBoardSkin) { mutableStateOf(profile.equippedBoardSkin) }
    var previewPieceId by remember(profile.equippedPieceSkin) { mutableStateOf(profile.equippedPieceSkin) }
    var previewComboId by remember(comboSkinState.equippedId) { mutableStateOf(comboSkinState.equippedId) }
    var previewComboCount by remember { mutableIntStateOf(3) }
    var previewComboPulse by remember { mutableIntStateOf(1) }

    val previewBoard = SkinCatalog.getBoardSkin(previewBoardId)
    val previewPiece = SkinCatalog.getPieceSkin(previewPieceId)
    val previewCombo = ComboSkinCatalog.getComboSkin(previewComboId)
    val activePreviewTier = when (selectedTab) {
        0 -> previewBoard.tier
        1 -> previewPiece.tier
        else -> previewCombo.tier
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "RELIQUARY",
                        style = MaterialTheme.typography.headlineLarge,
                        color = BrassGoldBright,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    CoinPill(
                        coins = profile.coins,
                        modifier = Modifier.testTag("reliquary_coin_pill"),
                    )
                }
                Text(
                    text = "Preview acoustics, heirloom boards, pieces & combo meters.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            GothicDivider()

            // Live Preview Stage
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (activePreviewTier == SkinTier.MYTHIC || (selectedTab == 2 && previewCombo.isAnimated)) 1.5.dp else 1.dp,
                    color = when (activePreviewTier) {
                        SkinTier.MYTHIC -> activePreviewTier.accentColor.copy(alpha = 0.85f)
                        SkinTier.LEGENDARY -> BrassGold.copy(alpha = 0.85f)
                        else -> BrassGold.copy(alpha = 0.55f)
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (selectedTab == 2) {
                    val comboUnlocked = previewCombo.id in comboSkinState.unlockedIds ||
                        (previewCombo.unlockAchievementId != null && previewCombo.unlockAchievementId in unlockedAchievementIds) ||
                        (previewCombo.unlockFloor > 0 && profile.bestRogueFloor >= previewCombo.unlockFloor)
                    val comboMasked = previewCombo.isHidden && !comboUnlocked
                    val comboEquipped = previewCombo.id == comboSkinState.equippedId

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = BrassGoldBright)
                            TierBadge(tier = previewCombo.tier)
                            if (previewCombo.isAnimated && !comboMasked) {
                                LivingBadge()
                            }
                        }

                        if (comboMasked) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF1F1829),
                                border = BorderStroke(1.dp, Color(0xFFA97AE8).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Secret combo meter",
                                        tint = Color(0xFFD0A8FF),
                                        modifier = Modifier.size(26.dp),
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "??? Secret Combo Meter",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color(0xFFD8B8FF),
                                        )
                                        Text(
                                            text = "Chain consecutive captures to earn its hidden Achievement and unveil this living animated meter.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            ComboMeterView(
                                combo = previewComboCount,
                                skin = previewCombo,
                                pulseKey = previewComboPulse,
                                bestCombo = maxOf(previewComboCount, 8),
                                previewMode = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = previewCombo.name,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = previewCombo.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        previewComboCount = if (previewComboCount >= 10) 1 else previewComboCount + 1
                                        previewComboPulse += 1
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, previewCombo.accentColor.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("preview_combo_bump_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Increase preview combo",
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Test ${if (previewComboCount >= 10) 1 else previewComboCount + 1}×",
                                        color = BrassGoldBright,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        previewComboCount = 0
                                        previewComboPulse += 1
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("preview_combo_reset_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Reset preview combo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset", color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }

                        if (comboMasked) {
                            Button(
                                onClick = onOpenAchievements,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFA97AE8),
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("secret_combo_achievements_button"),
                            ) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View Achievements", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            SkinActionButton(
                                unlocked = comboUnlocked,
                                equipped = comboEquipped,
                                cost = previewCombo.costCoins,
                                canAfford = profile.coins >= previewCombo.costCoins,
                                onClick = { onSelectComboSkin(previewCombo) },
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        MiniBoardPreview(
                            boardSkin = previewBoard,
                            pieceSkin = previewPiece,
                            modifier = Modifier.size(126.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val previewBoardUnlocked = previewBoard.id in profile.unlockedBoardSkins ||
                                (previewBoard.unlockAchievementId != null && previewBoard.unlockAchievementId in unlockedAchievementIds) ||
                                (previewBoard.unlockFloor > 0 && profile.bestRogueFloor >= previewBoard.unlockFloor)
                            val previewPieceUnlocked = previewPiece.id in profile.unlockedPieceSkins ||
                                (previewPiece.unlockAchievementId != null && previewPiece.unlockAchievementId in unlockedAchievementIds) ||
                                (previewPiece.unlockFloor > 0 && profile.bestRogueFloor >= previewPiece.unlockFloor)
                            val activeIsMasked = if (selectedTab == 0) {
                                previewBoard.isHidden && !previewBoardUnlocked
                            } else {
                                previewPiece.isHidden && !previewPieceUnlocked
                            }
                            val activeIsAnimated = if (selectedTab == 0) previewBoard.isAnimated else previewPiece.isAnimated

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, color = BrassGoldBright)
                                TierBadge(tier = activePreviewTier)
                                if (activeIsAnimated && !activeIsMasked) {
                                    LivingBadge()
                                }
                            }
                            Text(
                                text = if (activeIsMasked) "??? Secret Relic" else if (selectedTab == 0) previewBoard.name else previewPiece.name,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (activeIsMasked) {
                                    "Earn its hidden Achievement to unveil this living animated skin."
                                } else {
                                    "${previewPiece.name} • ${previewPiece.soundLabel}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!activeIsMasked) {
                                Text(
                                    "Board acoustics: ${previewBoard.soundLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGoldBright.copy(alpha = 0.85f),
                                )
                                OutlinedButton(
                                    onClick = { onPreviewSound(previewBoard.id, previewPiece.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("preview_sfx_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Preview sound effects",
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Hear SFX", color = BrassGoldBright)
                                }
                            }
                            if (activeIsMasked) {
                                Button(
                                    onClick = onOpenAchievements,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFA97AE8),
                                        contentColor = ObsidianNight,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("secret_skin_achievements_button"),
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("View Achievements", fontWeight = FontWeight.Bold)
                                }
                            } else if (selectedTab == 0) {
                                val equipped = previewBoard.id == profile.equippedBoardSkin
                                SkinActionButton(
                                    unlocked = previewBoardUnlocked,
                                    equipped = equipped,
                                    cost = previewBoard.costCoins,
                                    canAfford = profile.coins >= previewBoard.costCoins,
                                    onClick = { onSelectBoardSkin(previewBoard) },
                                )
                            } else {
                                val equipped = previewPiece.id == profile.equippedPieceSkin
                                SkinActionButton(
                                    unlocked = previewPieceUnlocked,
                                    equipped = equipped,
                                    cost = previewPiece.costCoins,
                                    canAfford = profile.coins >= previewPiece.costCoins,
                                    onClick = { onSelectPieceSkin(previewPiece) },
                                )
                            }
                        }
                    }
                }
            }

            // Tab chips (scrollable for 3 tabs on narrow phones)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Board Skins (${SkinCatalog.boardSkins.size})", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrassGold.copy(alpha = 0.2f),
                        selectedLabelColor = BrassGoldBright,
                    ),
                    modifier = Modifier.testTag("tab_boards"),
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Piece Skins (${SkinCatalog.pieceSkins.size})", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrassGold.copy(alpha = 0.2f),
                        selectedLabelColor = BrassGoldBright,
                    ),
                    modifier = Modifier.testTag("tab_pieces"),
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Combo Meters (${ComboSkinCatalog.comboSkins.size})", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrassGold.copy(alpha = 0.2f),
                        selectedLabelColor = BrassGoldBright,
                    ),
                    modifier = Modifier.testTag("tab_combos"),
                )
            }

            // Tier filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedTier == null,
                    onClick = { selectedTier = null },
                    label = { Text("All Tiers") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrassGold.copy(alpha = 0.22f),
                        selectedLabelColor = BrassGoldBright,
                    ),
                    modifier = Modifier.testTag("tier_filter_all"),
                )
                SkinTier.entries.forEach { tier ->
                    FilterChip(
                        selected = selectedTier == tier,
                        onClick = { selectedTier = if (selectedTier == tier) null else tier },
                        label = { Text(tier.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tier.accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = tier.accentColor,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedTier == tier,
                            borderColor = tier.accentColor.copy(alpha = 0.35f),
                            selectedBorderColor = tier.accentColor.copy(alpha = 0.85f),
                        ),
                        modifier = Modifier.testTag("tier_filter_${tier.name.lowercase()}"),
                    )
                }
            }

            if (selectedTab == 0) {
                val filteredBoards = SkinCatalog.boardSkins.filter { selectedTier == null || it.tier == selectedTier }
                filteredBoards.forEach { skin ->
                    val unlocked = skin.id in profile.unlockedBoardSkins ||
                        (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                        (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                    val equipped = skin.id == profile.equippedBoardSkin
                    val selectedForPreview = skin.id == previewBoardId
                    val isMasked = skin.isHidden && !unlocked
                    SkinRowCard(
                        name = if (isMasked) "???" else skin.name,
                        description = if (isMasked) "Secret animated board unlocked by a hidden Achievement." else skin.description,
                        soundLabel = if (isMasked) "Locked" else skin.soundLabel,
                        tier = skin.tier,
                        isAnimated = skin.isAnimated && !isMasked,
                        isSecretLocked = isMasked,
                        swatchA = if (isMasked) androidx.compose.ui.graphics.Color(0xFF1F1829) else skin.darkSquare,
                        swatchB = if (isMasked) androidx.compose.ui.graphics.Color(0xFF332642) else skin.lightSquare,
                        accent = if (isMasked) androidx.compose.ui.graphics.Color(0xFFD0A8FF) else skin.frameAccent,
                        cost = skin.costCoins,
                        unlockFloor = skin.unlockFloor,
                        unlocked = unlocked,
                        equipped = equipped,
                        selected = selectedForPreview,
                        onClick = {
                            previewBoardId = skin.id
                            if (!isMasked) onPreviewSound(skin.id, previewPieceId)
                        },
                    )
                }
            } else if (selectedTab == 1) {
                val filteredPieces = SkinCatalog.pieceSkins.filter { selectedTier == null || it.tier == selectedTier }
                filteredPieces.forEach { skin ->
                    val unlocked = skin.id in profile.unlockedPieceSkins ||
                        (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                        (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                    val equipped = skin.id == profile.equippedPieceSkin
                    val selectedForPreview = skin.id == previewPieceId
                    val isMasked = skin.isHidden && !unlocked
                    SkinRowCard(
                        name = if (isMasked) "???" else skin.name,
                        description = if (isMasked) "Secret animated piece set unlocked by a hidden Achievement." else skin.description,
                        soundLabel = if (isMasked) "Locked" else skin.soundLabel,
                        tier = skin.tier,
                        isAnimated = skin.isAnimated && !isMasked,
                        isSecretLocked = isMasked,
                        swatchA = if (isMasked) Color(0xFF1F1829) else skin.redPrimary,
                        swatchB = if (isMasked) Color(0xFF332642) else skin.darkPrimary,
                        accent = if (isMasked) Color(0xFFD0A8FF) else skin.crownColor,
                        cost = skin.costCoins,
                        unlockFloor = skin.unlockFloor,
                        unlocked = unlocked,
                        equipped = equipped,
                        selected = selectedForPreview,
                        onClick = {
                            previewPieceId = skin.id
                            if (!isMasked) onPreviewSound(previewBoardId, skin.id)
                        },
                    )
                }
            } else {
                val filteredCombos = ComboSkinCatalog.comboSkins.filter { selectedTier == null || it.tier == selectedTier }
                filteredCombos.forEach { skin ->
                    val unlocked = skin.id in comboSkinState.unlockedIds ||
                        (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                        (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                    val equipped = skin.id == comboSkinState.equippedId
                    val selectedForPreview = skin.id == previewComboId
                    val isMasked = skin.isHidden && !unlocked
                    SkinRowCard(
                        name = if (isMasked) "???" else skin.name,
                        description = if (isMasked) "Secret animated combo meter unlocked by a hidden streak Achievement." else skin.description,
                        soundLabel = if (isMasked) "Locked" else if (skin.isAnimated) "Escalating living VFX" else "Escalating streak bar",
                        tier = skin.tier,
                        isAnimated = skin.isAnimated && !isMasked,
                        isSecretLocked = isMasked,
                        swatchA = if (isMasked) Color(0xFF1F1829) else skin.primaryColor,
                        swatchB = if (isMasked) Color(0xFF332642) else skin.secondaryColor,
                        accent = if (isMasked) Color(0xFFD0A8FF) else skin.accentColor,
                        cost = skin.costCoins,
                        unlockFloor = skin.unlockFloor,
                        unlocked = unlocked,
                        equipped = equipped,
                        selected = selectedForPreview,
                        isComboMeter = true,
                        onClick = {
                            previewComboId = skin.id
                            previewComboPulse += 1
                        },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SkinActionButton(
    unlocked: Boolean,
    equipped: Boolean,
    cost: Int,
    canAfford: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = !equipped && (unlocked || canAfford),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (unlocked) EmeraldRelic else BrassGold,
            contentColor = ObsidianNight,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("skin_action_button"),
    ) {
        when {
            equipped -> Text("Equipped", fontWeight = FontWeight.Bold)
            unlocked -> Text("Equip Skin", fontWeight = FontWeight.Bold)
            else -> {
                Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Unlock ($cost)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TierBadge(tier: SkinTier) {
    Surface(
        shape = CircleShape,
        color = tier.accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tier.accentColor.copy(alpha = 0.60f)),
    ) {
        Text(
            text = tier.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tier.accentColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun LivingBadge() {
    Surface(
        shape = CircleShape,
        color = EmeraldRelic.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.72f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = EmeraldRelic,
                modifier = Modifier.size(10.dp),
            )
            Text(
                text = "LIVING",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = EmeraldRelic,
            )
        }
    }
}

@Composable
private fun SkinRowCard(
    name: String,
    description: String,
    soundLabel: String,
    tier: SkinTier,
    isAnimated: Boolean,
    isSecretLocked: Boolean,
    swatchA: androidx.compose.ui.graphics.Color,
    swatchB: androidx.compose.ui.graphics.Color,
    accent: androidx.compose.ui.graphics.Color,
    cost: Int,
    unlockFloor: Int,
    unlocked: Boolean,
    equipped: Boolean,
    selected: Boolean,
    isComboMeter: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected || equipped || tier == SkinTier.MYTHIC || isAnimated) 1.5.dp else 1.dp,
            color = when {
                equipped -> EmeraldRelic.copy(alpha = 0.8f)
                selected -> tier.accentColor
                isSecretLocked -> Color(0xFFA97AE8).copy(alpha = 0.55f)
                isAnimated -> EmeraldRelic.copy(alpha = 0.65f)
                tier == SkinTier.MYTHIC -> tier.accentColor.copy(alpha = 0.65f)
                tier == SkinTier.LEGENDARY -> tier.accentColor.copy(alpha = 0.50f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .size(46.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isComboMeter) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(swatchA, swatchB),
                                ),
                            ),
                    )
                } else {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxSize().background(swatchA))
                        Box(Modifier.weight(1f).fillMaxSize().background(swatchB))
                    }
                }
                if (isSecretLocked) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Secret skin",
                        tint = Color(0xFFD0A8FF),
                        modifier = Modifier.size(20.dp),
                    )
                } else if (isComboMeter) {
                    Icon(
                        imageVector = Icons.Filled.Whatshot,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.92f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSecretLocked) Color(0xFFD8B8FF) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    TierBadge(tier = tier)
                    if (isAnimated) {
                        LivingBadge()
                    }
                }
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!isSecretLocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isComboMeter) Icons.Filled.Whatshot else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (isComboMeter) soundLabel else "SFX: $soundLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                    }
                }
                if (unlockFloor > 0 && !unlocked && !isSecretLocked) {
                    Text(
                        "Free at Floor $unlockFloor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when {
                equipped -> Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = EmeraldRelic)
                unlocked -> Surface(shape = CircleShape, color = EmeraldRelic.copy(alpha = 0.16f)) {
                    Text(
                        "OWNED",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldRelic,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                isSecretLocked -> Surface(shape = CircleShape, color = androidx.compose.ui.graphics.Color(0xFFA97AE8).copy(alpha = 0.2f)) {
                    Text(
                        "SECRET",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color(0xFFD8B8FF),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = BrassGoldBright, modifier = Modifier.size(16.dp))
                    Text(cost.toString(), style = MaterialTheme.typography.labelMedium, color = BrassGoldBright)
                }
            }
        }
    }
}
