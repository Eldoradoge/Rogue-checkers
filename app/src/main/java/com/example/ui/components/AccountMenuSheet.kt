package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.game.AccountFrame
import com.example.game.AccountFrameCatalog
import com.example.data.CloudSaveState
import com.example.data.UserProfile
import com.example.game.SkinCatalog
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BurnishedCrimson
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline

/**
 * Noticeable yet compact circular account & settings button.
 * Displays the player's custom uploaded photo when set, or the bundled gothic crest otherwise.
 */
@Composable
fun AccountAvatarButton(
    avatarBitmap: ImageBitmap?,
    onClick: () -> Unit,
    accountFrame: AccountFrame = AccountFrameCatalog.getFrame(AccountFrameCatalog.DEFAULT_FRAME_ID),
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(50.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Open account and settings menu" }
            .testTag("account_menu_button"),
        contentAlignment = Alignment.Center,
    ) {
        AccountAvatarFrame(
            frame = accountFrame,
            avatarSize = 36.dp,
            framePadding = 5.dp,
        ) {
            AvatarArtwork(avatarBitmap = avatarBitmap, size = 36.dp)
        }

        // Small settings badge dot on the lower-right rim
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 2.dp, bottom = 2.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(BrassGold)
                .border(1.5.dp, ObsidianNight, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = null,
                tint = ObsidianNight,
                modifier = Modifier.size(10.dp),
            )
        }
    }
}

@Composable
private fun AvatarArtwork(
    avatarBitmap: ImageBitmap?,
    size: Dp,
) {
    if (avatarBitmap != null) {
        Image(
            bitmap = avatarBitmap,
            contentDescription = "Custom account picture",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.img_gothic_crest_1797982857159),
            contentDescription = "Default gothic crest avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    }
}

/**
 * Full Account & App Settings modal sheet consolidating profile customization,
 * audio/haptics settings, offline save backup/restore, EULA, and progress reset.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountMenuSheet(
    profile: UserProfile,
    avatarBitmap: ImageBitmap?,
    musicEnabled: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    isResettingProgress: Boolean,
    cloudSaveState: CloudSaveState = CloudSaveState(),
    onDismiss: () -> Unit,
    onPickAvatar: () -> Unit,
    onResetAvatar: () -> Unit,
    onEditName: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onLinkGoogleAccount: () -> Unit = {},
    onSwitchGoogleAccount: () -> Unit = {},
    onSyncCloudNow: () -> Unit = {},
    onUnlinkGoogleAccount: () -> Unit = {},
    unlockedAchievementsCount: Int = 0,
    totalAchievementsCount: Int = 0,
    onOpenAchievements: () -> Unit = {},
    onOpenGrimoire: () -> Unit = {},
    onOpenEula: () -> Unit,
    onRequestResetProgress: () -> Unit,
    isUpdatingAvatar: Boolean = false,
    avatarStatusMessage: Pair<String, Boolean>? = null,
    graphicsQuality: GraphicsQuality = LocalGraphicsQuality.current,
    onSetGraphicsQuality: (GraphicsQuality) -> Unit = {},
    yandereModeActive: Boolean = false,
    uiFlirtEnabled: Boolean = true,
    onToggleYandereMode: (Boolean) -> Unit = {},
    onToggleUiFlirt: (Boolean) -> Unit = {},
    accountFrame: AccountFrame = AccountFrameCatalog.getFrame(AccountFrameCatalog.DEFAULT_FRAME_ID),
    githubRepo: String = "",
    updateStatusText: String? = null,
    isCheckingUpdates: Boolean = false,
    onConfigureGitHubRepo: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        scrimColor = Color.Black.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Profile Hero Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clickable(onClick = onPickAvatar)
                        .semantics { contentDescription = "Change profile picture" }
                        .testTag("account_avatar_picker"),
                    contentAlignment = Alignment.Center,
                ) {
                    AccountAvatarFrame(
                        frame = accountFrame,
                        avatarSize = 78.dp,
                        framePadding = 11.dp,
                    ) {
                        AvatarArtwork(avatarBitmap = avatarBitmap, size = 78.dp)
                        if (isUpdatingAvatar) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                    color = BrassGoldBright,
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = BrassGold,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = null,
                                tint = ObsidianNight,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Spacer(Modifier.width(40.dp))
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrassGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(
                        onClick = onEditName,
                        modifier = Modifier.testTag("account_edit_name_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit display name",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Avatar action buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onPickAvatar,
                        enabled = !isUpdatingAvatar,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("account_upload_photo_button"),
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = BrassGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUpdatingAvatar) "Loading..." else "Change Picture", color = BrassGoldBright)
                    }
                    if (avatarBitmap != null) {
                        TextButton(
                            onClick = onResetAvatar,
                            enabled = !isUpdatingAvatar,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("account_reset_avatar_button"),
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Use Crest")
                        }
                    }
                }
                if (avatarStatusMessage != null) {
                    val (msg, isError) = avatarStatusMessage
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) BloodRose else EmeraldRelic,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .testTag("account_avatar_status_text"),
                    )
                }

                // Compact profile summary chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    AccountMetaPill("OFFLINE", EmeraldRelic)
                    AccountMetaPill("${profile.totalWins} WINS", MaterialTheme.colorScheme.onSurface)
                    AccountMetaPill("BEST F${profile.bestRogueFloor}", BrassGoldBright)
                }
            }

            GothicDivider()

            // App Settings Card
            SectionHeader("APP SETTINGS")
            SettingsCardContainer {
                SettingToggleRow(
                    icon = if (musicEnabled) Icons.Filled.MusicNote else Icons.AutoMirrored.Filled.VolumeOff,
                    title = "Background Music",
                    subtitle = "16-bit soundtrack across menus & matches",
                    checked = musicEnabled,
                    onToggle = onToggleMusic,
                    testTag = "account_music_toggle",
                )
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                SettingToggleRow(
                    icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    title = "Sound Effects & Voices",
                    subtitle = "Captures, crowns, and character cues",
                    checked = soundEnabled,
                    onToggle = onToggleSound,
                    testTag = "account_sound_toggle",
                )
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                SettingToggleRow(
                    icon = Icons.Filled.Vibration,
                    title = "Vibration & Haptics",
                    subtitle = "Tactile feedback on moves & captures",
                    checked = hapticsEnabled,
                    onToggle = onToggleHaptics,
                    testTag = "account_haptics_toggle",
                )
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                SettingToggleRow(
                    icon = Icons.Filled.Favorite,
                    title = "Yandere Fantasy Mode",
                    subtitle = "Velvet anime theme & armored rival knights",
                    checked = yandereModeActive,
                    onToggle = { onToggleYandereMode(!yandereModeActive) },
                    testTag = "account_yandere_toggle",
                )
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                SettingToggleRow(
                    icon = Icons.Filled.Edit,
                    title = "UI Flirt Reactions",
                    subtitle = "Rivals pop up & flirt while you browse menus",
                    checked = uiFlirtEnabled,
                    onToggle = { onToggleUiFlirt(!uiFlirtEnabled) },
                    testTag = "account_ui_flirt_toggle",
                )
            }

            // Graphics Quality Slider (Low -> Ultra 2.5D) with live 2.5D board preview
            SectionHeader("GRAPHICS & DISPLAY")
            SettingsCardContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val previewBoardSkin = SkinCatalog.boardSkins.firstOrNull { it.id == profile.equippedBoardSkin }
                        ?: SkinCatalog.boardSkins.first()
                    val previewPieceSkin = SkinCatalog.pieceSkins.firstOrNull { it.id == profile.equippedPieceSkin }
                        ?: SkinCatalog.pieceSkins.first()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MiniBoardPreview(
                            boardSkin = previewBoardSkin,
                            pieceSkin = previewPieceSkin,
                            qualityOverride = graphicsQuality,
                            modifier = Modifier
                                .size(76.dp)
                                .testTag("graphics_quality_preview"),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Graphics Quality",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (graphicsQuality == GraphicsQuality.ULTRA) BrassGold.copy(alpha = 0.24f) else EmeraldRelic.copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (graphicsQuality == GraphicsQuality.ULTRA) BrassGold else EmeraldRelic.copy(alpha = 0.55f),
                                    ),
                                ) {
                                    Text(
                                        text = graphicsQuality.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (graphicsQuality == GraphicsQuality.ULTRA) BrassGoldBright else EmeraldRelic,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = graphicsQuality.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Slider(
                        value = graphicsQuality.level.toFloat(),
                        onValueChange = { raw ->
                            val next = GraphicsQuality.fromLevel(raw.roundToInt().coerceIn(0, 3))
                            if (next != graphicsQuality) onSetGraphicsQuality(next)
                        },
                        valueRange = 0f..3f,
                        steps = 2,
                        colors = SliderDefaults.colors(
                            thumbColor = BrassGoldBright,
                            activeTrackColor = BrassGold,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            activeTickColor = ObsidianNight,
                            inactiveTickColor = ObsidianOutline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("graphics_quality_slider"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        GraphicsQuality.entries.forEach { tier ->
                            val selected = tier == graphicsQuality
                            Box(
                                modifier = Modifier
                                    .size(width = 64.dp, height = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSetGraphicsQuality(tier) }
                                    .testTag("graphics_tier_${tier.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tier.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selected) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Automatic Account Cache, Android Auto Backup & User-Chosen Cloud Drive Card
            SectionHeader("AUTO BACKUP & CLOUD DRIVE")
            SettingsCardContainer {
                val isLinked = cloudSaveState.isLinked
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianNight)
                                .border(
                                    width = 1.dp,
                                    color = BrassGold.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_save_cartridge),
                                contentDescription = stringResource(id = R.string.cd_save_cartridge_icon),
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isLinked) {
                                    "${cloudSaveState.linkedProviderLabel ?: "Cloud Drive"} Linked"
                                } else {
                                    "Android Auto Backup Active"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(id = R.string.save_cartridge_label) +
                                    " • " +
                                    (cloudSaveState.linkedFileName ?: "rogue_checkers_save.json"),
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (cloudSaveState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = BrassGoldBright,
                            )
                        }
                    }

                    // Distinctive save file badge so players recognize Rogue Checkers saves immediately
                    Surface(
                        color = ObsidianNight.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_save_cartridge_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_save_cartridge),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cloudSaveState.linkedFileName ?: "rogue_checkers_save.json",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Auto-loads newest save on launch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldRelic,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = EmeraldRelic,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append("Local cache: ")
                            append(formatSaveTimestamp(cloudSaveState.lastLocalSaveMillis))
                            if (cloudSaveState.lastCloudSaveMillis > 0L) {
                                append("  •  Cloud: ")
                                append(formatSaveTimestamp(cloudSaveState.lastCloudSaveMillis))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (!cloudSaveState.statusMessage.isNullOrBlank()) {
                        Text(
                            text = cloudSaveState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cloudSaveState.isError) BloodRose else EmeraldRelic,
                            modifier = Modifier.testTag("account_cloud_status"),
                        )
                    }

                    Text(
                        text = "Rogue Checkers automatically loads your most recent save file when opened and includes your cards, frames, and unlocks. Look for rogue_checkers_save.json when picking a file in external apps (Android's file picker controls external file icons).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (!isLinked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onLinkGoogleAccount,
                                enabled = !cloudSaveState.isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrassGold,
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("account_link_google_button"),
                            ) {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (cloudSaveState.isSyncing) "Saving…" else "Upload Save",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = onSwitchGoogleAccount,
                                enabled = !cloudSaveState.isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("account_switch_google_button"),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_save_cartridge_glyph),
                                    contentDescription = null,
                                    tint = EmeraldRelic,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Load Save", color = EmeraldRelic, maxLines = 1)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onSyncCloudNow,
                                enabled = !cloudSaveState.isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrassGold,
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("account_cloud_sync_button"),
                            ) {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sync Now", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onSwitchGoogleAccount,
                                enabled = !cloudSaveState.isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("account_switch_google_button"),
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_save_cartridge_glyph),
                                    contentDescription = null,
                                    tint = EmeraldRelic,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Load File", color = EmeraldRelic, maxLines = 1)
                            }
                        }
                        TextButton(
                            onClick = onUnlinkGoogleAccount,
                            enabled = !cloudSaveState.isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_unlink_google_button"),
                        ) {
                            Icon(
                                Icons.Filled.LinkOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Unlink Cloud Drive",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // GitHub Updates Card (Policy-compliant check + open release page after saving)
            SectionHeader("GITHUB UPDATES")
            SettingsCardContainer {
                SettingActionRow(
                    icon = Icons.Filled.SystemUpdate,
                    title = if (githubRepo.isNotBlank()) "Repo: $githubRepo" else "Set GitHub Repository",
                    subtitle = updateStatusText ?: "Checks latest GitHub release on launch, saves, and installs updates.",
                    tint = if (githubRepo.isNotBlank()) EmeraldRelic else BrassGoldBright,
                    onClick = onConfigureGitHubRepo,
                    testTag = "account_configure_github_repo_button",
                )
                if (githubRepo.isNotBlank()) {
                    HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                    SettingActionRow(
                        icon = Icons.Filled.Refresh,
                        title = if (isCheckingUpdates) "Checking GitHub…" else "Check for Updates",
                        subtitle = "Installed: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        tint = BrassGoldBright,
                        enabled = !isCheckingUpdates,
                        onClick = onCheckForUpdates,
                        testTag = "account_check_updates_button",
                    )
                }
            }

            // Guide & Achievements Card (moved off the main menu to keep Play clean)
            SectionHeader("GUIDE & ACHIEVEMENTS")
            SettingsCardContainer {
                SettingActionRow(
                    icon = Icons.Filled.MilitaryTech,
                    title = "Achievements ($unlockedAchievementsCount/$totalAchievementsCount)",
                    subtitle = "Milestones & secret unlocks",
                    tint = BrassGoldBright,
                    onClick = onOpenAchievements,
                    testTag = "account_achievements_button",
                )
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                SettingActionRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = "Relic Guide",
                    subtitle = "All roguelike perks & curses explained",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenGrimoire,
                    testTag = "account_grimoire_button",
                )
            }

            // Policy & Reset Card
            SectionHeader("POLICY & DATA")
            SettingsCardContainer {
                SettingActionRow(
                    icon = Icons.Filled.Gavel,
                    title = "EULA & Data Policy",
                    subtitle = "Local cache, Drive sync & legal notices",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenEula,
                    testTag = "account_eula_button",
                )
                HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))
                SettingActionRow(
                    icon = Icons.Filled.DeleteOutline,
                    title = if (isResettingProgress) "Resetting Progress…" else "Reset Local Progress",
                    subtitle = "Clears coins, skins, records & saves on this device",
                    tint = BloodRose,
                    enabled = !isResettingProgress,
                    onClick = onRequestResetProgress,
                    testTag = "account_reset_progress_button",
                )
            }

            Text(
                text = "Rogue Checkers v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Offline-First + Auto Backup",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun AccountMetaPill(
    label: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = BrassGold,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun SettingsCardContainer(
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ObsidianNight.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { onToggle() },
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (checked) BrassGold.copy(alpha = 0.18f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianNight,
                checkedTrackColor = BrassGold,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = tint,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun formatSaveTimestamp(millis: Long): String {
    if (millis <= 0L) return "Never"
    val formatter = java.text.SimpleDateFormat("MMM d, h:mm a", java.util.Locale.getDefault())
    return formatter.format(java.util.Date(millis))
}

