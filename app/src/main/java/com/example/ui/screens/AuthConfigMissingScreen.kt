package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.GothicDivider
import com.example.ui.components.GothicFrameCard
import com.example.ui.components.gothicCryptBackdrop
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BloodRose

/**
 * Shown after EULA acceptance only when an APK was compiled without google-services.json
 * (e.g., a GitHub Actions build before the GOOGLE_SERVICES_JSON secret is added),
 * preventing an IllegalStateException crash on Firebase.auth access.
 */
@Composable
fun AuthConfigMissingScreen(
    onOpenEula: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .gothicCryptBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BloodRose.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BloodRose.copy(alpha = 0.55f)),
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = "Firebase configuration missing",
                        tint = BloodRose,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Text(
                text = "Cloud Configuration Missing",
                style = MaterialTheme.typography.headlineMedium,
                color = BrassGoldBright,
                textAlign = TextAlign.Center,
            )

            GothicDivider()

            GothicFrameCard(
                borderColor = BrassGold.copy(alpha = 0.45f),
                innerLineColor = BrassGold.copy(alpha = 0.18f),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This test APK was built without Firebase configuration (app/google-services.json), so Google Sign-In and cloud sync cannot start yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "To fix this on GitHub:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = BrassGoldBright,
                    )
                    Text(
                        text = "1. Open your repo Settings → Secrets and variables → Actions.\n" +
                            "2. Add a New repository secret named GOOGLE_SERVICES_JSON.\n" +
                            "3. Paste the full contents of app/google-services.json and re-run the Build & Publish Test APK workflow.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenEula,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("config_missing_eula_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Gavel,
                    contentDescription = "View EULA",
                    tint = BrassGoldBright,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "  View EULA & Data Policy",
                    color = BrassGoldBright,
                )
            }
        }
    }
}
