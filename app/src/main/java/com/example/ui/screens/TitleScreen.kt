package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppLanguage
import com.example.data.AppLanguageStore
import com.example.data.CloudSaveState
import com.example.data.SavedGameSnapshot
import com.example.data.UserProfile
import com.example.ui.components.EditNameDialog
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline
import java.text.DateFormat
import java.util.Date

@Composable
fun TitleScreen(
    profile: UserProfile,
    avatarBitmap: ImageBitmap?,
    latestSavedGame: SavedGameSnapshot?,
    currentLanguage: AppLanguage,
    yandereModeActive: Boolean,
    cloudSaveState: CloudSaveState,
    onStart: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onEditName: (String) -> Unit,
    onPickAvatar: () -> Unit,
    onLinkCloudAccount: () -> Unit,
    onLoadCloudFile: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onUnlinkCloud: () -> Unit,
    onOpenEula: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = remember(currentLanguage) { AppLanguageStore.titleStrings(currentLanguage) }
    var showMainSettings by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "title_pulse")
    val glowPulse by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_pulse",
    )
    val emberDrift by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ember_drift",
    )

    val bgRes = if (yandereModeActive) {
        R.drawable.img_tower_yandere_bg_1798493207884
    } else {
        R.drawable.img_tower_default_bg_1798493207600
    }
    val accentColor = if (yandereModeActive) Color(0xFFFF5C8A) else BrassGoldBright

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight),
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle dark atmospheric gradient so title & controls always read crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ObsidianNight.copy(alpha = 0.62f),
                        0.38f to ObsidianNight.copy(alpha = 0.34f),
                        0.72f to ObsidianNight.copy(alpha = 0.72f),
                        1.0f to ObsidianNight.copy(alpha = 0.94f),
                    ),
                ),
        )

        // Ambient drifting golden/crimson motes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val seeds = listOf(
                Triple(0.14f, 0.22f, 3.2f),
                Triple(0.84f, 0.18f, 2.6f),
                Triple(0.28f, 0.56f, 2.2f),
                Triple(0.76f, 0.48f, 3.5f),
                Triple(0.52f, 0.31f, 2.0f),
                Triple(0.18f, 0.76f, 2.8f),
                Triple(0.86f, 0.72f, 2.4f),
            )
            seeds.forEachIndexed { idx, (fx, fy, radius) ->
                val yOffset = ((emberDrift + idx * 0.13f) % 1f) * 32f
                drawCircle(
                    color = accentColor.copy(alpha = 0.18f + (idx % 3) * 0.08f),
                    radius = radius * density,
                    center = Offset(w * fx, h * fy - yOffset),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: version pill + Settings cog
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianNight.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = BrassGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = ObsidianNight.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                ) {
                    IconButton(
                        onClick = { showMainSettings = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("title_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = strings.settings,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.9f))

            // Crest emblem + title
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        scaleX = glowPulse
                        scaleY = glowPulse
                    }
                    .shadow(24.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
                    .clip(CircleShape)
                    .border(2.5.dp, accentColor.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_gothic_crest_1797982857159),
                    contentDescription = "Rogue Checkers crest",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "ROGUE CHECKERS",
                style = MaterialTheme.typography.displaySmall.copy(
                    letterSpacing = 2.5.sp,
                    fontWeight = FontWeight.Black,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = strings.tagline,
                style = MaterialTheme.typography.titleMedium,
                color = accentColor,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))

            // Account + Save status pill
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ObsidianNight.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.8f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (latestSavedGame != null) EmeraldRelic else accentColor,
                                CircleShape,
                            ),
                    )
                    Text(
                        text = if (latestSavedGame != null) {
                            "${profile.displayName} • ${strings.saveLoadedPrefix}: ${latestSavedGame.mode.label}"
                        } else {
                            "${profile.displayName} • ${strings.readyToPlay}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.weight(1.2f))

            // Primary Start button
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = ObsidianNight,
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 8.dp,
                    pressedElevation = 2.dp,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 320.dp)
                    .height(58.dp)
                    .testTag("title_start_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.start,
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Black,
                    ),
                )
            }

            Spacer(Modifier.height(14.dp))
        }
    }

    if (showMainSettings) {
        MainTitleSettingsSheet(
            profile = profile,
            avatarBitmap = avatarBitmap,
            currentLanguage = currentLanguage,
            cloudSaveState = cloudSaveState,
            onDismiss = { showMainSettings = false },
            onSelectLanguage = onSelectLanguage,
            onCreateOrEditAccount = { showEditNameDialog = true },
            onPickAvatar = onPickAvatar,
            onLinkCloudAccount = onLinkCloudAccount,
            onLoadCloudFile = onLoadCloudFile,
            onSyncCloudNow = onSyncCloudNow,
            onUnlinkCloud = onUnlinkCloud,
            onOpenEula = {
                showMainSettings = false
                onOpenEula()
            },
        )
    }

    if (showEditNameDialog) {
        EditNameDialog(
            currentName = profile.displayName,
            onDismiss = { showEditNameDialog = false },
            onSave = { nextName ->
                showEditNameDialog = false
                onEditName(nextName)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MainTitleSettingsSheet(
    profile: UserProfile,
    avatarBitmap: ImageBitmap?,
    currentLanguage: AppLanguage,
    cloudSaveState: CloudSaveState,
    onDismiss: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCreateOrEditAccount: () -> Unit,
    onPickAvatar: () -> Unit,
    onLinkCloudAccount: () -> Unit,
    onLoadCloudFile: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onUnlinkCloud: () -> Unit,
    onOpenEula: () -> Unit,
) {
    val strings = remember(currentLanguage) { AppLanguageStore.titleStrings(currentLanguage) }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrassGoldBright,
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(strings.close)
                }
            }

            // 1. Language Settings
            TitleSectionLabel(icon = Icons.Filled.Language, text = strings.languageSection)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianNight.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.languageSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == currentLanguage
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectLanguage(lang) },
                                label = {
                                    Text(
                                        text = lang.nativeLabel,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrassGold.copy(alpha = 0.24f),
                                    selectedLabelColor = BrassGoldBright,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = BrassGoldBright,
                                    borderColor = ObsidianOutline.copy(alpha = 0.7f),
                                ),
                                modifier = Modifier.testTag("lang_chip_${lang.tag}"),
                            )
                        }
                    }
                }
            }

            // 2. Account Creation / Profile
            TitleSectionLabel(icon = Icons.Filled.PersonAdd, text = strings.accountSection)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianNight.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ObsidianNight,
                            border = BorderStroke(1.5.dp, BrassGold.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onPickAvatar),
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap,
                                    contentDescription = strings.editAvatar,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_gothic_crest_1797982857159),
                                    contentDescription = strings.editAvatar,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${profile.coins} coins • Best Floor ${profile.bestRogueFloor} • ${profile.totalWins} wins",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = strings.accountNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onCreateOrEditAccount,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassGold,
                                contentColor = ObsidianNight,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("title_edit_account_button"),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.createOrEditAccount,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        OutlinedButton(
                            onClick = onPickAvatar,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("title_pick_avatar_button"),
                        ) {
                            Icon(
                                Icons.Filled.PhotoCamera,
                                contentDescription = strings.editAvatar,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // 3. Sync Settings
            TitleSectionLabel(icon = Icons.Filled.Sync, text = strings.syncSection)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianNight.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (cloudSaveState.isLinked) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = EmeraldRelic,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "${cloudSaveState.linkedProviderLabel ?: "Cloud Drive"} • ${cloudSaveState.linkedFileName ?: "save.json"}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldRelic,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (cloudSaveState.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = EmeraldRelic,
                                )
                            }
                        }
                    } else {
                        Text(
                            text = strings.localOnlyStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (cloudSaveState.lastLocalSaveMillis > 0L || cloudSaveState.lastCloudSaveMillis > 0L) {
                        val stamp = buildString {
                            if (cloudSaveState.lastLocalSaveMillis > 0L) {
                                append("Local: ${formatTitleTimestamp(cloudSaveState.lastLocalSaveMillis)}")
                            }
                            if (cloudSaveState.lastCloudSaveMillis > 0L) {
                                if (isNotEmpty()) append(" • ")
                                append("Cloud: ${formatTitleTimestamp(cloudSaveState.lastCloudSaveMillis)}")
                            }
                        }
                        Text(
                            text = stamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        )
                    }

                    if (!cloudSaveState.statusMessage.isNullOrBlank()) {
                        Text(
                            text = cloudSaveState.statusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (cloudSaveState.isError) BloodRose else EmeraldRelic,
                        )
                    }

                    if (!cloudSaveState.isLinked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onLinkCloudAccount,
                                enabled = !cloudSaveState.isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldRelic,
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("title_link_cloud_button"),
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.linkCloudDrive,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            OutlinedButton(
                                onClick = onLoadCloudFile,
                                enabled = !cloudSaveState.isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("title_load_cloud_button"),
                            ) {
                                Icon(
                                    Icons.Filled.FolderOpen,
                                    contentDescription = strings.loadSaveFile,
                                    tint = EmeraldRelic,
                                    modifier = Modifier.size(18.dp),
                                )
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
                                    containerColor = EmeraldRelic,
                                    contentColor = ObsidianNight,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("title_sync_now_button"),
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.syncNow, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onLoadCloudFile,
                                enabled = !cloudSaveState.isSyncing,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("title_load_cloud_button"),
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = EmeraldRelic, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.loadSaveFile, color = EmeraldRelic, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        TextButton(
                            onClick = onUnlinkCloud,
                            enabled = !cloudSaveState.isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("title_unlink_cloud_button"),
                        ) {
                            Icon(
                                Icons.Filled.LinkOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.unlink, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onOpenEula,
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.eulaLabel, style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun TitleSectionLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(start = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BrassGold,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = BrassGold,
        )
    }
}

private fun formatTitleTimestamp(millis: Long): String {
    if (millis <= 0L) return "Never"
    return runCatching {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(millis))
    }.getOrDefault("Saved")
}
