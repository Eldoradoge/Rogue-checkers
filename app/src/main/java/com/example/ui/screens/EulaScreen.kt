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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Public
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
                        text = "Before entering Rogue Checkers, please review and accept this End User License Agreement (EULA) and prominent Data Disclosure. No account sign-in or cloud data transmission occurs until you accept.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Quick Summary Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PolicyBadge("NO ADS", EmeraldRelic, Modifier.weight(1f))
                    PolicyBadge("NO DATA SOLD", EmeraldRelic, Modifier.weight(1f))
                    PolicyBadge("NO TRACKING", SapphireShield, Modifier.weight(1f))
                }

                EulaSectionCard(
                    icon = Icons.Filled.Cloud,
                    accent = SapphireShield,
                    title = "1. Data Stored in the Cloud (Firebase)",
                    items = listOf(
                        "Google Sign-In & Firebase Authentication: Used exclusively to identify your account via a unique User ID (uid). Your Google email address, password, and profile photo are NOT saved into the game database.",
                        "Initial Public Title: Generated from your Google display name (or the text before '@' in your email if no display name is provided), truncated to 40 characters. You may edit this title anytime inside the app.",
                        "Private Player Profile (users/{uid}): Stores userId, displayName, virtual Sovereign coins, bestRogueScore, bestRogueFloor, totalWins, totalGames, unlockedBoardSkins (including secret animated skins unlocked via achievements, up to 20), unlockedPieceSkins (up to 20), equippedBoardSkin, equippedPieceSkin, createdAt, and updatedAt.",
                        "Private Match History (users/{uid}/matches): Stores mode, outcome (WIN/DRAW/LOSS), score, floor, coinsEarned, captures, userId, and createdAt for your recent matches.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.Public,
                    accent = BrassGoldBright,
                    title = "2. Public Leaderboard Visibility",
                    items = listOf(
                        "When you finish a ranked match (Crypt Run or Trial vs Automaton), an entry is written to the global leaderboard (leaderboard/{uid}_{mode}).",
                        "Other signed-in players can view your userId, displayName (public title), mode, best score, best floor, total wins, and timestamps.",
                        "Local Duel (2P) matches are NOT posted to the global leaderboard.",
                        "Do not place personal or sensitive information (such as your real full name, address, phone number, or email) in your public display name.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.PhoneAndroid,
                    accent = EmeraldRelic,
                    title = "3. Data Kept Only on Your Device",
                    items = listOf(
                        "Agreement Record (rogue_checkers_prefs): Stores only the accepted EULA version number and acceptance timestamp, so you are not prompted on every launch until the agreement changes.",
                        "Saved Games in Progress (rogue_checkers_saves_v1): Stores one local save slot per game mode per account (board layout, piece abilities, turn, forced jump piece, last move highlight, scores, floor, captures, coins earned in the run, active modifiers, Altar of Relics draft options, rerolls, revives, undo stack, and save timestamp) so you can resume after closing the app. Overwritten when starting a new match or removed when finished or discarded.",
                        "Achievements & AI Progress (rogue_checkers_achievements_v1): Stores your earned achievement IDs and defeated AI difficulty tiers locally per account so progress and secret animated skin unlocks work reliably even offline or before linking Play Games.",
                        "Combo Meter Skins (rogue_checkers_combo_skins_v1): Stores your unlocked and equipped capture combo meter skins locally per account (including secret animated combo meters unlocked by achievements). Included in Android Auto Backup and wiped on account deletion.",
                        "Audio Cache (cacheDir/sfx_v2): Stores procedurally generated WAV sound effects for your equipped board and piece themes. Automatically pruned to keep at most 4 recent theme folders (and deletes legacy sfx_v1 caches). Android may also clear this cache anytime.",
                        "Temporary Session State: Active sound and haptics toggles, drag/animation effects, and current screen state are held in memory while playing and reset when the app closes.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.Lock,
                    accent = EmeraldRelic,
                    title = "4. Permissions & Third-Party Services",
                    items = listOf(
                        "Permissions Declared: Rogue Checkers directly declares only INTERNET (install-time). Bundled Google Sign-In, Firebase, and Play Services libraries automatically add standard connectivity and sign-in support permissions (such as ACCESS_NETWORK_STATE, Credential Manager biometric prompt support, and internal Play Services flags). This app does NOT request location, camera, microphone, contacts, SMS, call logs, phone state, photos/media, external storage, or advertising ID.",
                        "Core Cloud SDKs: Google Credential Manager (Sign-In), Firebase Authentication, and Google Cloud Firestore are used strictly to sign you in and sync gameplay progress over encrypted HTTPS/TLS connections.",
                        "Google Play Games Services v2 (Optional): When the Play Console Games App ID is configured and you link your Play Games account, Rogue Checkers checks your Play Games sign-in status, reads your Play Games display name, submits unlocked achievement IDs, and submits ranked high scores to Google Play Games Services. Automatic startup initialization is disabled until configured, and no Play Games requests run before you accept this EULA.",
                        "No Advertising or Tracking: This app contains zero ads, zero ad-mediation SDKs, zero analytics trackers, and does NOT sell or share personal data with data brokers.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.Gavel,
                    accent = BrassGold,
                    title = "5. License, Conduct & Virtual Items",
                    items = listOf(
                        "License Grant: You are granted a limited, non-exclusive, non-transferable, revocable license to use Rogue Checkers for personal, non-commercial entertainment.",
                        "Restrictions: You may not reverse engineer, tamper with leaderboard scores or achievements, exploit cloud APIs, or bypass security rules.",
                        "Acceptable Public Titles: Display names must not contain hate speech, harassment, sexually explicit text, impersonation, or unlawful content. Violations may result in entry removal or account suspension.",
                        "Virtual Items: Sovereigns (in-game coins), board skins, piece skins, combo meter skins, earned achievements, secret animated skins, and roguelike modifiers have zero real-world monetary value, cannot be redeemed for cash, and may be adjusted as the game evolves.",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.DeleteOutline,
                    accent = BloodRose,
                    title = "6. Data Retention, Deletion & Eligibility",
                    items = listOf(
                        "Signing Out & Local Data: Signing out clears your active credential session on this device while keeping your cloud profile tied to your Google account. You may discard any saved match from the Sanctum screen, and clearing app storage or uninstalling removes your local EULA acceptance record, saved games, local achievement cache, combo meter skin store, and audio cache.",
                        "In-App Account & Cloud Deletion: Use Sanctum → Delete Account to permanently delete your Firestore profile, match history, Chronicle leaderboard entries, local saved games, local achievement cache, combo meter skin store, and Firebase Auth account link. You may also request deletion through the support contact listed on the Google Play store page, and manage Play Games achievements/scores inside your Google Play Games account settings.",
                        "Eligibility: Intended for general audiences (PG-13 / 13+ or with parental/guardian consent where required by local law).",
                    ),
                )

                EulaSectionCard(
                    icon = Icons.Filled.Shield,
                    accent = SapphireShield,
                    title = "7. Warranty Disclaimer & Updates",
                    items = listOf(
                        "Rogue Checkers is provided \"as is\" without warranties of any kind to the maximum extent permitted by applicable law.",
                        "To the extent permitted by law, the developer is not liable for indirect or incidental damages, including loss of virtual scores, coins, or uninterrupted cloud availability.",
                        "Material updates to this agreement or our data practices will increment the EULA version and prompt you to review and accept again before continuing to play.",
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
