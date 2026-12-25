package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.legal.EulaPreferences
import com.example.ui.components.GothicDivider
import com.example.ui.components.GothicFrameCard
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BloodRose
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SapphireShield
import java.text.DateFormat
import java.util.Date

@Composable
fun EulaScreen(
    isGateMode: Boolean,
    modifier: Modifier = Modifier,
    acceptedAtMillis: Long = 0L,
    onAccept: () -> Unit = {},
    onDecline: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    if (!isGateMode) {
        BackHandler { onBack() }
    }

    var agreedChecked by remember { mutableStateOf(!isGateMode) }
    val scrollState = rememberScrollState()
    val acceptedDateLabel = remember(acceptedAtMillis) {
        if (acceptedAtMillis > 0L) {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(acceptedAtMillis))
        } else null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .gothicCryptBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (!isGateMode) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("eula_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BrassGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f)),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Gavel,
                                    contentDescription = "End User License Agreement",
                                    tint = BrassGoldBright,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                    }
                    Column {
                        Text(
                            text = if (isGateMode) "Terms & Data Policy" else "EULA & Data Policy",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BrassGoldBright,
                        )
                        Text(
                            text = "Version ${EulaPreferences.CURRENT_EULA_VERSION} • Effective ${EulaPreferences.EFFECTIVE_DATE}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (!isGateMode && acceptedDateLabel != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = EmeraldRelic.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "Accepted",
                            tint = EmeraldRelic,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Accepted on $acceptedDateLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldRelic,
                        )
                    }
                }
            }

            GothicDivider()

            // Scrollable Legal & Data Inventory Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .testTag("eula_scroll_content"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isGateMode) {
                    Text(
                        text = "Before entering Rogue Checkers, please review and accept this End User License Agreement (EULA) and Data Disclosure. This edition runs 100% offline on your device with no accounts, servers, or internet access.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Quick Summary Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PolicyBadge("100% OFFLINE", EmeraldRelic, Modifier.weight(1f))
                    PolicyBadge("NO ADS", EmeraldRelic, Modifier.weight(1f))
                    PolicyBadge("NO TRACKING", SapphireShield, Modifier.weight(1f))
                }

                EulaSectionCard(
                    icon = Icons.Filled.PhoneAndroid,
                    accent = EmeraldRelic,
                    title = "1. Data Stored Only on Your Device",
                    items = listOf(
                        "Zero Cloud Storage: Rogue Checkers does not use Google Sign-In, Firebase, Google Play Games Services, or any external servers. All progress stays strictly inside this app's private local storage.",
                        "Player Profile & Records (rogue_checkers_offline_v1): Stores your editable local display title, Sovereign coins, best Crypt Run score and floor, win/trial totals, unlocked and equipped board and piece skins, recent match history (up to 20 matches), and per-mode personal best scores.",
                        "Saved Games in Progress (rogue_checkers_saves_v1): Stores one local save slot per game mode (board layout, piece abilities, turn, forced jump piece, last move highlight, scores, floor, captures, coins earned in the run, active modifiers, Altar of Relics draft options, rerolls, win streak, revives, undo stack, and save timestamp) so you can resume after closing the app.",
                        "Achievements & Computer Progress (rogue_checkers_achievements_v1): Stores your earned trophy IDs and defeated computer difficulty tiers locally so secret animated skins, combo meters, and discs unlock offline.",
                        "Cosmetic & Music Stores (rogue_checkers_combo_skins_v1 & rogue_checkers_music_tracks_v1): Stores unlocked and equipped combo meter skins and 16-bit gothic lo-fi music discs.",
                        "Audio & Agreement Prefs (rogue_checkers_audio_prefs & rogue_checkers_prefs): Stores your background music on/off toggle, accepted EULA version, and acceptance timestamp.",
                        "Audio Cache (cacheDir/sfx_v2): Stores procedurally generated WAV sound effects for your equipped board and piece themes, automatically pruned to the 4 most recent theme folders.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.Computer,
                    accent = BrassGoldBright,
                    title = "2. Built-In Computer Opponent",
                    items = listOf(
                        "All single-player matches (Crypt Run and Trial vs Computer across Novice, Knight, and Inquisitor tiers) are played against a deterministic, on-device minimax game engine.",
                        "No cloud AI, generative models, or internet connection are used to choose moves or power gameplay.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.Lock,
                    accent = SapphireShield,
                    title = "3. Permissions & Privacy",
                    items = listOf(
                        "No Special Permissions: Rogue Checkers does not request INTERNET, location, camera, microphone, contacts, SMS, call logs, phone state, photos/media, external storage, or advertising ID.",
                        "No Advertising or Analytics: This app contains zero ads, zero ad SDKs, zero analytics trackers, and never transmits or sells personal data.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.Gavel,
                    accent = BrassGold,
                    title = "4. License & Virtual Items",
                    items = listOf(
                        "License Grant: You are granted a limited, non-exclusive, non-transferable, revocable license to use Rogue Checkers for personal, non-commercial entertainment.",
                        "Virtual Items: Sovereigns (in-game coins), board skins, piece skins, combo meter skins, music discs, trophies, and roguelike modifiers have zero real-world monetary value and cannot be redeemed for cash.",
                        "Display Title: Keep your local title appropriate if sharing screenshots.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.DeleteOutline,
                    accent = BloodRose,
                    title = "5. Data Retention & Reset",
                    items = listOf(
                        "In-App Reset: Use Account → Reset Local Progress to permanently clear your local profile, Sovereign coins, unlocked skins, music discs, match history, personal records, saved games, and trophy progress on this device.",
                        "Device Storage: You may also clear all app data or uninstall the app at any time via Android Settings to erase every local file, including the EULA acceptance record and audio cache.",
                        "Eligibility: Intended for general audiences (PG-13 / 13+ or with parental/guardian consent where required by local law).",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.Shield,
                    accent = SapphireShield,
                    title = "6. Warranty Disclaimer & Updates",
                    items = listOf(
                        "Rogue Checkers is provided \"as is\" without warranties of any kind to the maximum extent permitted by applicable law.",
                        "To the extent permitted by law, the developer is not liable for indirect or incidental damages, including loss of local scores, coins, or saved games.",
                        "Material updates to this agreement will increment the EULA version and prompt you to review and accept again before continuing to play.",
                    ),
                )

                Spacer(Modifier.height(6.dp))
            }

            // Consent & Actions Footer (Gate Mode)
            if (isGateMode) {
                GothicDivider()

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (agreedChecked) BrassGold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { agreedChecked = !agreedChecked }
                        .testTag("eula_checkbox_row"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = agreedChecked,
                            onCheckedChange = { agreedChecked = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = BrassGold,
                                checkmarkColor = ObsidianNight,
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag("eula_checkbox"),
                        )
                        Text(
                            text = "I have read and agree to the EULA and Data Disclosure above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDecline,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(0.38f)
                            .height(50.dp)
                            .testTag("eula_decline_button"),
                    ) {
                        Text("Decline", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = onAccept,
                        enabled = agreedChecked,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrassGold,
                            contentColor = ObsidianNight,
                            disabledContainerColor = BrassGold.copy(alpha = 0.28f),
                            disabledContentColor = ObsidianNight.copy(alpha = 0.65f),
                        ),
                        modifier = Modifier
                            .weight(0.62f)
                            .height(50.dp)
                            .testTag("eula_accept_button"),
                    ) {
                        Text(
                            text = "Accept & Continue",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
        )
    }
}

@Composable
private fun EulaSectionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    items: List<String>,
) {
    GothicFrameCard(
        borderColor = accent.copy(alpha = 0.42f),
        innerLineColor = accent.copy(alpha = 0.16f),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                )
            }
            items.forEach { bullet ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrassGoldBright,
                    )
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
