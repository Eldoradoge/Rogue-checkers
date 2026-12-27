package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountFrameState
import com.example.data.ComboSkinState
import com.example.data.MusicTrackState
import com.example.data.RivalSkinState
import com.example.data.UserProfile
import com.example.game.AccountFrame
import com.example.game.AccountFrameCatalog
import com.example.game.BoardSkin
import com.example.game.ComboSkin
import com.example.game.ComboSkinCatalog
import com.example.game.CutInDisplayMode
import com.example.game.MusicTrack
import com.example.game.MusicTrackCatalog
import com.example.game.PieceSkin
import com.example.game.RivalSkin
import com.example.game.RivalSkinCatalog
import com.example.game.SkinCatalog
import com.example.game.SkinTier
import com.example.ui.components.AccountAvatarFrame
import com.example.ui.components.BoardOnlyShowcaseCard
import com.example.ui.components.CdCarouselPager
import com.example.ui.components.CdJewelCaseCard
import com.example.ui.components.CoinPill
import com.example.ui.components.ComboEffectShowcaseCard
import com.example.ui.components.GothicDivider
import com.example.ui.components.MusicAlbumCoverArtwork
import com.example.audio.InstalledVoiceOption
import com.example.ui.components.PiecePairShowcaseCard
import com.example.ui.components.RivalSkinsTabContent
import com.example.ui.components.RivalVoiceSettingsDialog
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import kotlinx.coroutines.launch

private enum class StoreGenre(val label: String, val icon: ImageVector) {
    BOARDS("Boards", Icons.Filled.GridView),
    PIECES("Pieces", Icons.Filled.Adjust),
    COMBOS("Combos", Icons.Filled.Whatshot),
    MUSIC("Music", Icons.Filled.Album),
    FRAMES("Frames", Icons.Filled.AccountCircle),
    RIVALS("Rivals", Icons.Filled.Favorite),
}

@Composable
fun SkinsScreen(
    profile: UserProfile,
    comboSkinState: ComboSkinState,
    musicTrackState: MusicTrackState = MusicTrackState(),
    accountFrameState: AccountFrameState = AccountFrameState(),
    avatarBitmap: ImageBitmap? = null,
    rivalSkinState: RivalSkinState = RivalSkinState(),
    yandereModeActive: Boolean = false,
    unlockedAchievementIds: Set<String>,
    previewingMusicId: String? = null,
    onSelectBoardSkin: (BoardSkin) -> Unit,
    onSelectPieceSkin: (PieceSkin) -> Unit,
    onSelectComboSkin: (ComboSkin) -> Unit,
    onSelectMusicTrack: (MusicTrack) -> Unit = {},
    onSelectAccountFrame: (AccountFrame) -> Unit = {},
    onToggleYandereMode: (Boolean) -> Unit = {},
    onSelectCutInMode: (CutInDisplayMode) -> Unit = {},
    onToggleUiFlirt: (Boolean) -> Unit = {},
    onSelectRivalSkin: (RivalSkin) -> Unit = {},
    onPickCustomRivalPortrait: (RivalSkin) -> Unit = {},
    onResetCustomRivalPortrait: (RivalSkin) -> Unit = {},
    onPreviewRivalCutIn: (RivalSkin) -> Unit = {},
    onPreviewSound: (boardSkinId: String, pieceSkinId: String) -> Unit,
    onPreviewMusic: (trackId: String?) -> Unit = {},
    onPreviewRivalVoices: () -> Unit = {},
    availableRivalVoices: () -> List<InstalledVoiceOption> = { emptyList() },
    selectedPlayerVoiceName: () -> String? = { null },
    selectedOpponentVoiceName: () -> String? = { null },
    onSelectPlayerVoice: (String) -> Unit = {},
    onSelectOpponentVoice: (String) -> Unit = {},
    onOpenTtsSettings: () -> Unit = {},
    onOpenAchievements: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedGenre by remember { mutableStateOf(StoreGenre.BOARDS) }
    var selectedTier by remember { mutableStateOf<SkinTier?>(null) }
    var comboPulseKey by remember { mutableIntStateOf(1) }
    var showVoiceSettingsDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (showVoiceSettingsDialog) {
        RivalVoiceSettingsDialog(
            voices = availableRivalVoices(),
            initialPlayerVoice = selectedPlayerVoiceName(),
            initialOpponentVoice = selectedOpponentVoiceName(),
            onSelectPlayerVoice = onSelectPlayerVoice,
            onSelectOpponentVoice = onSelectOpponentVoice,
            onPreview = onPreviewRivalVoices,
            onOpenSystemTtsSettings = onOpenTtsSettings,
            onDismiss = { showVoiceSettingsDialog = false },
        )
    }

    // Stop live music preview when leaving the store screen
    DisposableEffect(Unit) {
        onDispose { onPreviewMusic(null) }
    }

    val availableBoards = remember(yandereModeActive) {
        SkinCatalog.boardSkins.filter { !it.isYandereExclusive || yandereModeActive }
    }
    val availablePieces = remember(yandereModeActive) {
        SkinCatalog.pieceSkins.filter { !it.isYandereExclusive || yandereModeActive }
    }
    val availableFrames = remember(yandereModeActive) {
        AccountFrameCatalog.frames.filter { !it.isYandereExclusive || yandereModeActive }
    }

    val filteredBoards = remember(selectedTier, availableBoards) {
        availableBoards.filter { selectedTier == null || it.tier == selectedTier }
    }
    val filteredPieces = remember(selectedTier, availablePieces) {
        availablePieces.filter { selectedTier == null || it.tier == selectedTier }
    }
    val filteredCombos = remember(selectedTier) {
        ComboSkinCatalog.comboSkins.filter { selectedTier == null || it.tier == selectedTier }
    }
    val filteredTracks = remember(selectedTier) {
        MusicTrackCatalog.tracks.filter { selectedTier == null || it.tier == selectedTier }
    }
    val filteredFrames = remember(selectedTier, availableFrames) {
        availableFrames.filter { selectedTier == null || it.tier == selectedTier }
    }

    val activeCount = when (selectedGenre) {
        StoreGenre.BOARDS -> filteredBoards.size
        StoreGenre.PIECES -> filteredPieces.size
        StoreGenre.COMBOS -> filteredCombos.size
        StoreGenre.MUSIC -> filteredTracks.size
        StoreGenre.FRAMES -> filteredFrames.size
        StoreGenre.RIVALS -> RivalSkinCatalog.rivalSkins.count { !it.isYandereExclusive || yandereModeActive }
    }

    val initialPage = remember(selectedGenre, selectedTier, yandereModeActive) {
        when (selectedGenre) {
            StoreGenre.BOARDS -> filteredBoards.indexOfFirst { it.id == profile.equippedBoardSkin }
            StoreGenre.PIECES -> filteredPieces.indexOfFirst { it.id == profile.equippedPieceSkin }
            StoreGenre.COMBOS -> filteredCombos.indexOfFirst { it.id == comboSkinState.equippedId }
            StoreGenre.MUSIC -> filteredTracks.indexOfFirst { it.id == musicTrackState.equippedId }
            StoreGenre.FRAMES -> filteredFrames.indexOfFirst { it.id == accountFrameState.equippedId }
            StoreGenre.RIVALS -> 0
        }.coerceAtLeast(0)
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { activeCount.coerceAtLeast(1) },
    )

    // Jump to equipped item when switching store genre tab or tier filter
    LaunchedEffect(selectedGenre, selectedTier) {
        if (selectedGenre != StoreGenre.MUSIC) {
            onPreviewMusic(null)
        }
        val target = initialPage.coerceIn(0, (activeCount - 1).coerceAtLeast(0))
        pagerState.scrollToPage(target)
    }

    val currentIndex = pagerState.currentPage.coerceIn(0, (activeCount - 1).coerceAtLeast(0))

    Box(
        modifier = modifier
            .fillMaxSize()
            .gothicCryptBackdrop(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "UNLOCKS",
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
                    text = if (yandereModeActive) {
                        "Yandere Mode active — exclusive boudoir frames, boards & pieces revealed!"
                    } else {
                        "Flick through boards, pieces, combo effects & 16-bit CDs."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (yandereModeActive) Color(0xFFFFB8DE) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            GothicDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // Unified Store Genre Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StoreGenre.entries.forEach { genre ->
                    val selected = selectedGenre == genre
                    val unlockedCount = when (genre) {
                        StoreGenre.BOARDS -> availableBoards.count {
                            it.id in profile.unlockedBoardSkins ||
                                (it.unlockAchievementId != null && it.unlockAchievementId in unlockedAchievementIds) ||
                                (it.unlockFloor > 0 && profile.bestRogueFloor >= it.unlockFloor)
                        }
                        StoreGenre.PIECES -> availablePieces.count {
                            it.id in profile.unlockedPieceSkins ||
                                (it.unlockAchievementId != null && it.unlockAchievementId in unlockedAchievementIds) ||
                                (it.unlockFloor > 0 && profile.bestRogueFloor >= it.unlockFloor)
                        }
                        StoreGenre.COMBOS -> ComboSkinCatalog.comboSkins.count {
                            it.id in comboSkinState.unlockedIds ||
                                (it.unlockAchievementId != null && it.unlockAchievementId in unlockedAchievementIds) ||
                                (it.unlockFloor > 0 && profile.bestRogueFloor >= it.unlockFloor)
                        }
                        StoreGenre.MUSIC -> MusicTrackCatalog.tracks.count {
                            it.id in musicTrackState.unlockedIds ||
                                (it.unlockAchievementId != null && it.unlockAchievementId in unlockedAchievementIds) ||
                                (it.unlockFloor > 0 && profile.bestRogueFloor >= it.unlockFloor)
                        }
                        StoreGenre.FRAMES -> availableFrames.count {
                            it.id in accountFrameState.unlockedIds ||
                                (it.unlockAchievementId != null && it.unlockAchievementId in unlockedAchievementIds) ||
                                (it.unlockFloor > 0 && profile.bestRogueFloor >= it.unlockFloor && it.costCoins == 0)
                        }
                        StoreGenre.RIVALS -> RivalSkinCatalog.rivalSkins.count {
                            (!it.isYandereExclusive || yandereModeActive) &&
                                (it.id in rivalSkinState.unlockedRivalIds || it.price == 0L)
                        }
                    }
                    val totalCount = when (genre) {
                        StoreGenre.BOARDS -> availableBoards.size
                        StoreGenre.PIECES -> availablePieces.size
                        StoreGenre.COMBOS -> ComboSkinCatalog.comboSkins.size
                        StoreGenre.MUSIC -> MusicTrackCatalog.tracks.size
                        StoreGenre.FRAMES -> availableFrames.size
                        StoreGenre.RIVALS -> RivalSkinCatalog.rivalSkins.count { !it.isYandereExclusive || yandereModeActive }
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { selectedGenre = genre },
                        leadingIcon = {
                            Icon(
                                imageVector = genre.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = "${genre.label} ($unlockedCount/$totalCount)",
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassGold,
                            selectedLabelColor = ObsidianNight,
                            selectedLeadingIconColor = ObsidianNight,
                        ),
                        modifier = Modifier.testTag("store_tab_${genre.name.lowercase()}"),
                    )
                }
            }

            // Tier filter chips (hidden on Rivals tab)
            if (selectedGenre != StoreGenre.RIVALS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedTier == null,
                        onClick = { selectedTier = null },
                        label = { Text("All Tiers") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassGold.copy(alpha = 0.24f),
                            selectedLabelColor = BrassGoldBright,
                        ),
                    )
                    SkinTier.entries.forEach { tier ->
                        FilterChip(
                            selected = selectedTier == tier,
                            onClick = { selectedTier = if (selectedTier == tier) null else tier },
                            label = { Text(tier.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tier.accentColor.copy(alpha = 0.26f),
                                selectedLabelColor = tier.accentColor,
                            ),
                        )
                    }
                }
            }

            // Rivals Tab or Old-CD Cover-Flow Carousel
            if (selectedGenre == StoreGenre.RIVALS) {
                RivalSkinsTabContent(
                    rivalState = rivalSkinState,
                    coins = profile.coins,
                    yandereModeActive = yandereModeActive,
                    onToggleYandereMode = onToggleYandereMode,
                    onSelectCutInMode = onSelectCutInMode,
                    onToggleUiFlirt = onToggleUiFlirt,
                    onEquipOrBuyRival = onSelectRivalSkin,
                    onPickCustomPortrait = onPickCustomRivalPortrait,
                    onResetCustomPortrait = onResetCustomRivalPortrait,
                    onPreviewCutIn = onPreviewRivalCutIn,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            } else if (activeCount == 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = "No unlocks in this tier yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                val itemLabel = when (selectedGenre) {
                    StoreGenre.BOARDS -> "board"
                    StoreGenre.PIECES -> "piece set"
                    StoreGenre.COMBOS -> "combo effect"
                    StoreGenre.MUSIC -> "disc"
                    StoreGenre.FRAMES -> "frame"
                    StoreGenre.RIVALS -> "knight"
                }
                CdCarouselPager(
                    pagerState = pagerState,
                    itemCount = activeCount,
                    counterIcon = selectedGenre.icon,
                    itemLabel = itemLabel,
                    onStepPrev = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    onStepNext = {
                        if (pagerState.currentPage < activeCount - 1) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                ) { page, isCentered ->
                    when (selectedGenre) {
                        StoreGenre.RIVALS -> Unit
                        StoreGenre.BOARDS -> {
                            val skin = filteredBoards.getOrNull(page) ?: return@CdCarouselPager
                            val unlocked = skin.id in profile.unlockedBoardSkins ||
                                (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                                (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                            val equipped = skin.id == profile.equippedBoardSkin
                            val masked = skin.isHidden && !unlocked
                            BoardOnlyShowcaseCard(
                                boardSkin = skin,
                                unlocked = unlocked,
                                equipped = equipped,
                                isCentered = isCentered,
                                isSecretLocked = masked,
                                onClick = {
                                    if (!isCentered) {
                                        scope.launch { pagerState.animateScrollToPage(page) }
                                    } else if (!masked) {
                                        onPreviewSound(skin.id, profile.equippedPieceSkin)
                                    }
                                },
                                modifier = Modifier.testTag("cd_board_${skin.id}"),
                            )
                        }

                        StoreGenre.PIECES -> {
                            val skin = filteredPieces.getOrNull(page) ?: return@CdCarouselPager
                            val unlocked = skin.id in profile.unlockedPieceSkins ||
                                (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                                (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                            val equipped = skin.id == profile.equippedPieceSkin
                            val masked = skin.isHidden && !unlocked
                            PiecePairShowcaseCard(
                                pieceSkin = skin,
                                unlocked = unlocked,
                                equipped = equipped,
                                isCentered = isCentered,
                                isSecretLocked = masked,
                                onClick = {
                                    if (!isCentered) {
                                        scope.launch { pagerState.animateScrollToPage(page) }
                                    } else if (!masked) {
                                        onPreviewSound(profile.equippedBoardSkin, skin.id)
                                    }
                                },
                                modifier = Modifier.testTag("cd_piece_${skin.id}"),
                            )
                        }

                        StoreGenre.COMBOS -> {
                            val skin = filteredCombos.getOrNull(page) ?: return@CdCarouselPager
                            val unlocked = skin.id in comboSkinState.unlockedIds ||
                                (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                                (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                            val equipped = skin.id == comboSkinState.equippedId
                            val masked = skin.isHidden && !unlocked
                            ComboEffectShowcaseCard(
                                comboSkin = skin,
                                pulseKey = comboPulseKey,
                                unlocked = unlocked,
                                equipped = equipped,
                                isCentered = isCentered,
                                isSecretLocked = masked,
                                onClick = {
                                    if (!isCentered) {
                                        scope.launch { pagerState.animateScrollToPage(page) }
                                    } else if (!masked) {
                                        comboPulseKey++
                                    }
                                },
                                modifier = Modifier.testTag("cd_combo_${skin.id}"),
                            )
                        }

                        StoreGenre.MUSIC -> {
                            val track = filteredTracks.getOrNull(page) ?: return@CdCarouselPager
                            val unlocked = track.id in musicTrackState.unlockedIds ||
                                (track.unlockAchievementId != null && track.unlockAchievementId in unlockedAchievementIds) ||
                                (track.unlockFloor > 0 && profile.bestRogueFloor >= track.unlockFloor)
                            val equipped = track.id == musicTrackState.equippedId
                            val isPreviewing = track.id == previewingMusicId
                            val masked = track.isHidden && !unlocked
                            CdJewelCaseCard(
                                indexLabel = "CD-${"%02d".format(page + 1)}",
                                title = track.title,
                                subtitle = "${track.themeName} • ${track.moodLabel}",
                                tier = track.tier,
                                primaryColor = track.primaryColor,
                                secondaryColor = track.secondaryColor,
                                accentColor = track.accentColor,
                                surfaceColor = track.surfaceColor,
                                unlocked = unlocked,
                                equipped = equipped,
                                isSpinning = isCentered && (isPreviewing || (equipped && previewingMusicId == null)),
                                isSecretLocked = masked,
                                costCoins = track.costCoins,
                                onClick = {
                                    if (!isCentered) {
                                        scope.launch { pagerState.animateScrollToPage(page) }
                                    } else if (!masked) {
                                        onPreviewMusic(if (isPreviewing) null else track.id)
                                    }
                                },
                                modifier = Modifier.testTag("cd_music_${track.id}"),
                            ) {
                                MusicAlbumCoverArtwork(
                                    track = track,
                                    isSpinning = isPreviewing || (equipped && previewingMusicId == null),
                                )
                            }
                        }

                        StoreGenre.FRAMES -> {
                            val frame = filteredFrames.getOrNull(page) ?: return@CdCarouselPager
                            val unlocked = frame.id in accountFrameState.unlockedIds ||
                                (frame.unlockAchievementId != null && frame.unlockAchievementId in unlockedAchievementIds) ||
                                (frame.unlockFloor > 0 && profile.bestRogueFloor >= frame.unlockFloor && frame.costCoins == 0)
                            val equipped = frame.id == accountFrameState.equippedId
                            val masked = frame.isHidden && !unlocked
                            Surface(
                                onClick = {
                                    if (!isCentered) {
                                        scope.launch { pagerState.animateScrollToPage(page) }
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (masked) Color(0xFF151020) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = if (equipped) 2.dp else 1.5.dp,
                                    color = when {
                                        equipped -> EmeraldRelic
                                        masked -> Color(0xFFA97AE8).copy(alpha = 0.78f)
                                        else -> frame.tier.accentColor.copy(alpha = 0.86f)
                                    },
                                ),
                                modifier = Modifier
                                    .width(236.dp)
                                    .height(250.dp)
                                    .testTag("cd_frame_${frame.id}"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    TierBadge(tier = frame.tier)
                                    AccountAvatarFrame(
                                        frame = if (masked) AccountFrameCatalog.frames.first() else frame,
                                        avatarSize = 86.dp,
                                        framePadding = 13.dp,
                                    ) {
                                        if (avatarBitmap != null) {
                                            Image(
                                                bitmap = avatarBitmap,
                                                contentDescription = frame.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(86.dp)
                                                    .clip(CircleShape),
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_gothic_crest_1797982857159),
                                                contentDescription = frame.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(86.dp)
                                                    .clip(CircleShape),
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (masked) "??? Mystery Frame" else frame.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (masked) Color(0xFFD8B8FF) else BrassGoldBright,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Centered Disc Detail & Purchase Card
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    when (selectedGenre) {
                        StoreGenre.RIVALS -> Unit
                        StoreGenre.BOARDS -> {
                            val skin = filteredBoards[currentIndex]
                            val unlocked = skin.id in profile.unlockedBoardSkins ||
                                (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                                (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                            val equipped = skin.id == profile.equippedBoardSkin
                            val masked = skin.isHidden && !unlocked
                            CarouselDetailCard(
                                title = if (masked) "??? Secret Board" else skin.name,
                                description = when {
                                    masked && skin.unlockAchievementId == null -> "A hidden Easter egg awaits somewhere in your match controls."
                                    masked -> "Earn its hidden achievement to unveil this animated heirloom board."
                                    else -> skin.description
                                },
                                metaTag = when {
                                    masked -> "Hidden Secret"
                                    skin.isYandereExclusive -> "♥ Yandere Exclusive • SFX: ${skin.soundLabel}"
                                    else -> "SFX: ${skin.soundLabel}"
                                },
                                tier = skin.tier,
                                isAnimated = skin.isAnimated && !masked,
                                unlockFloor = skin.unlockFloor,
                                costCoins = skin.costCoins,
                                unlocked = unlocked,
                                equipped = equipped,
                                isSecretLocked = masked,
                                canAfford = profile.coins >= skin.costCoins,
                                previewLabel = if (skin.id == "yandere_heart") "Hear Voices" else "Hear SFX",
                                previewIcon = Icons.AutoMirrored.Filled.VolumeUp,
                                onPreview = {
                                    if (skin.id == "yandere_heart") onPreviewRivalVoices()
                                    else onPreviewSound(skin.id, profile.equippedPieceSkin)
                                },
                                onAction = {
                                    if (masked) onOpenAchievements() else onSelectBoardSkin(skin)
                                },
                                onTuneVoices = if (!masked && skin.id == "yandere_heart") ({ showVoiceSettingsDialog = true }) else null,
                            )
                        }

                        StoreGenre.PIECES -> {
                            val skin = filteredPieces[currentIndex]
                            val unlocked = skin.id in profile.unlockedPieceSkins ||
                                (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                                (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                            val equipped = skin.id == profile.equippedPieceSkin
                            val masked = skin.isHidden && !unlocked
                            CarouselDetailCard(
                                title = if (masked) "??? Secret Pieces" else skin.name,
                                description = when {
                                    masked && skin.unlockAchievementId == null -> "A hidden Easter egg awaits somewhere in your match controls."
                                    masked -> "Earn its hidden achievement to unveil this animated piece set."
                                    else -> skin.description
                                },
                                metaTag = when {
                                    masked -> "Hidden Secret"
                                    skin.isYandereExclusive -> "♥ Yandere Exclusive • SFX: ${skin.soundLabel}"
                                    else -> "SFX: ${skin.soundLabel}"
                                },
                                tier = skin.tier,
                                isAnimated = skin.isAnimated && !masked,
                                unlockFloor = skin.unlockFloor,
                                costCoins = skin.costCoins,
                                unlocked = unlocked,
                                equipped = equipped,
                                isSecretLocked = masked,
                                canAfford = profile.coins >= skin.costCoins,
                                previewLabel = if (skin.id == "yandere_heart_pieces") "Hear Voices" else "Hear SFX",
                                previewIcon = Icons.AutoMirrored.Filled.VolumeUp,
                                onPreview = {
                                    if (skin.id == "yandere_heart_pieces") onPreviewRivalVoices()
                                    else onPreviewSound(profile.equippedBoardSkin, skin.id)
                                },
                                onAction = {
                                    if (masked) onOpenAchievements() else onSelectPieceSkin(skin)
                                },
                                onTuneVoices = if (!masked && skin.id == "yandere_heart_pieces") ({ showVoiceSettingsDialog = true }) else null,
                            )
                        }

                        StoreGenre.COMBOS -> {
                            val skin = filteredCombos[currentIndex]
                            val unlocked = skin.id in comboSkinState.unlockedIds ||
                                (skin.unlockAchievementId != null && skin.unlockAchievementId in unlockedAchievementIds) ||
                                (skin.unlockFloor > 0 && profile.bestRogueFloor >= skin.unlockFloor)
                            val equipped = skin.id == comboSkinState.equippedId
                            val masked = skin.isHidden && !unlocked
                            CarouselDetailCard(
                                title = if (masked) "??? Secret Combo Effect" else skin.name,
                                description = when {
                                    masked && skin.unlockAchievementId == null -> "A hidden Easter egg awaits somewhere in your match controls."
                                    masked -> "Chain consecutive captures to unlock this reactive combo effect."
                                    else -> skin.description
                                },
                                metaTag = if (masked) "Hidden Secret" else "Combo Effect Theme",
                                tier = skin.tier,
                                isAnimated = skin.isAnimated && !masked,
                                unlockFloor = skin.unlockFloor,
                                costCoins = skin.costCoins,
                                unlocked = unlocked,
                                equipped = equipped,
                                isSecretLocked = masked,
                                canAfford = profile.coins >= skin.costCoins,
                                previewLabel = "Test Burst",
                                previewIcon = Icons.Filled.Whatshot,
                                onPreview = {
                                    comboPulseKey++
                                    if (skin.id == "combo_yandere_heart") onPreviewRivalVoices()
                                },
                                onAction = {
                                    if (masked) onOpenAchievements() else onSelectComboSkin(skin)
                                },
                                onTuneVoices = if (!masked && skin.id == "combo_yandere_heart") ({ showVoiceSettingsDialog = true }) else null,
                            )
                        }

                        StoreGenre.MUSIC -> {
                            val track = filteredTracks[currentIndex]
                            val unlocked = track.id in musicTrackState.unlockedIds ||
                                (track.unlockAchievementId != null && track.unlockAchievementId in unlockedAchievementIds) ||
                                (track.unlockFloor > 0 && profile.bestRogueFloor >= track.unlockFloor)
                            val equipped = track.id == musicTrackState.equippedId
                            val isPreviewing = track.id == previewingMusicId
                            val masked = track.isHidden && !unlocked
                            CarouselDetailCard(
                                title = if (masked) "??? Mystery CD" else track.title,
                                description = when {
                                    masked && track.unlockAchievementId == null -> "A hidden Easter egg awaits somewhere in your match controls."
                                    masked -> "Earn its hidden achievement to unlock this secret 16-bit soundtrack."
                                    else -> track.description
                                },
                                metaTag = if (masked) "Hidden Soundtrack" else "${track.themeName} • ${track.bpm} BPM • ${track.musicalKey}",
                                tier = track.tier,
                                isAnimated = track.isAnimated && !masked,
                                unlockFloor = track.unlockFloor,
                                costCoins = track.costCoins,
                                unlocked = unlocked,
                                equipped = equipped,
                                isSecretLocked = masked,
                                canAfford = profile.coins >= track.costCoins,
                                previewLabel = if (isPreviewing) "Stop Preview" else "Preview CD",
                                previewIcon = if (isPreviewing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                onPreview = {
                                    onPreviewMusic(if (isPreviewing) null else track.id)
                                },
                                onAction = {
                                    if (masked) {
                                        onOpenAchievements()
                                    } else {
                                        onPreviewMusic(null)
                                        onSelectMusicTrack(track)
                                    }
                                },
                            )
                        }

                        StoreGenre.FRAMES -> {
                            val frame = filteredFrames[currentIndex]
                            val unlocked = frame.id in accountFrameState.unlockedIds ||
                                (frame.unlockAchievementId != null && frame.unlockAchievementId in unlockedAchievementIds) ||
                                (frame.unlockFloor > 0 && profile.bestRogueFloor >= frame.unlockFloor && frame.costCoins == 0)
                            val equipped = frame.id == accountFrameState.equippedId
                            val masked = frame.isHidden && !unlocked
                            val achievementOnly = !unlocked && frame.costCoins == 0
                            CarouselDetailCard(
                                title = if (masked) "??? Mystery Frame" else frame.name,
                                description = when {
                                    masked -> "Achieve its major Crypt Run milestone to unveil this animated account frame."
                                    else -> frame.description
                                },
                                metaTag = when {
                                    masked -> "Hidden Account Frame"
                                    frame.isYandereExclusive -> "♥ Yandere Exclusive • Account Frame"
                                    else -> "Account Frame • Shown in Header & Profile"
                                },
                                tier = frame.tier,
                                isAnimated = frame.isAnimated && !masked,
                                unlockFloor = frame.unlockFloor,
                                costCoins = frame.costCoins,
                                unlocked = unlocked,
                                equipped = equipped,
                                isSecretLocked = achievementOnly,
                                canAfford = profile.coins >= frame.costCoins,
                                previewLabel = "Trophies",
                                previewIcon = Icons.Filled.EmojiEvents,
                                onPreview = onOpenAchievements,
                                onAction = {
                                    if (achievementOnly) onOpenAchievements() else onSelectAccountFrame(frame)
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CarouselDetailCard(
    title: String,
    description: String,
    metaTag: String,
    tier: SkinTier,
    isAnimated: Boolean,
    unlockFloor: Int,
    costCoins: Int,
    unlocked: Boolean,
    equipped: Boolean,
    isSecretLocked: Boolean,
    canAfford: Boolean,
    previewLabel: String,
    previewIcon: ImageVector,
    onPreview: () -> Unit,
    onAction: () -> Unit,
    onTuneVoices: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (equipped || tier == SkinTier.MYTHIC || tier == SkinTier.ASCENDANT || tier == SkinTier.ETERNAL) 1.5.dp else 1.dp,
            color = when {
                equipped -> EmeraldRelic.copy(alpha = 0.85f)
                isSecretLocked -> Color(0xFFA97AE8).copy(alpha = 0.65f)
                tier == SkinTier.ETERNAL || tier == SkinTier.ASCENDANT || tier == SkinTier.MYTHIC -> tier.accentColor.copy(alpha = 0.82f)
                else -> BrassGold.copy(alpha = 0.45f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("carousel_detail_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TierBadge(tier = tier)
                    if (isAnimated) {
                        LivingBadge()
                    }
                }
                if (equipped) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldRelic.copy(alpha = 0.16f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldRelic, modifier = Modifier.size(13.dp))
                            Text("EQUIPPED", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldRelic)
                        }
                    }
                } else if (unlocked) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldRelic.copy(alpha = 0.14f),
                    ) {
                        Text(
                            "OWNED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldRelic,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSecretLocked) Color(0xFFD8B8FF) else BrassGoldBright,
                )
                Text(
                    text = metaTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSecretLocked) Color(0xFFA98ED4) else tier.accentColor,
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (unlockFloor > 0 && !unlocked && !isSecretLocked) {
                Text(
                    text = "Or unlock free by reaching Crypt Floor $unlockFloor.",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrassGoldBright.copy(alpha = 0.85f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isSecretLocked) {
                    OutlinedButton(
                        onClick = onPreview,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("carousel_preview_button"),
                    ) {
                        Icon(previewIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(previewLabel, maxLines = 1)
                    }
                }

                Button(
                    onClick = onAction,
                    enabled = isSecretLocked || equipped || unlocked || canAfford,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isSecretLocked -> Color(0xFF7D4CCB)
                            equipped -> EmeraldRelic.copy(alpha = 0.25f)
                            else -> BrassGold
                        },
                        contentColor = when {
                            isSecretLocked -> Color.White
                            equipped -> EmeraldRelic
                            else -> ObsidianNight
                        },
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("carousel_action_button"),
                ) {
                    when {
                        isSecretLocked -> {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Achievements", fontWeight = FontWeight.Bold)
                        }
                        equipped -> {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Equipped", fontWeight = FontWeight.Bold)
                        }
                        unlocked -> {
                            Text("Equip", fontWeight = FontWeight.Bold)
                        }
                        else -> {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Unlock • $costCoins", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (onTuneVoices != null) {
                OutlinedButton(
                    onClick = onTuneVoices,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFFF4DA6).copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("carousel_tune_voices_button"),
                ) {
                    Text(
                        text = "Tune Rival Voices & HD Packs",
                        color = Color(0xFFFFB5DE),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TierBadge(tier: SkinTier) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = tier.accentColor.copy(alpha = 0.18f),
        border = BorderStroke(0.75.dp, tier.accentColor.copy(alpha = 0.65f)),
    ) {
        Text(
            text = tier.label,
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
        shape = RoundedCornerShape(4.dp),
        color = EmeraldRelic.copy(alpha = 0.18f),
        border = BorderStroke(0.75.dp, EmeraldRelic.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldRelic, modifier = Modifier.size(11.dp))
            Text(
                text = "LIVING",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = EmeraldRelic,
            )
        }
    }
}
