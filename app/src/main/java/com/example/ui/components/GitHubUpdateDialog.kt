package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.GitHubReleaseInfo
import com.example.data.GitHubUpdateChecker
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline

@Composable
fun GitHubUpdateAvailableDialog(
    release: GitHubReleaseInfo,
    isSavingBeforeUpdate: Boolean,
    onSaveAndOpenUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val currentLabel = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})"
    val remoteLabel = buildString {
        append("v${release.versionName}")
        if (release.versionCode != null && release.versionCode > 0) {
            append(" (build ${release.versionCode})")
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSavingBeforeUpdate) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        icon = {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = "Update available",
                tint = EmeraldRelic,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "New Version Available",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = BrassGoldBright,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianNight.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, ObsidianOutline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Installed: $currentLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Latest: $remoteLabel",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldRelic,
                        )
                    }
                }
                if (release.releaseNotes.isNotBlank()) {
                    Text(
                        text = release.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "Tapping below saves your active game and local backup first, then opens the GitHub release page in your browser.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSaveAndOpenUpdate,
                enabled = !isSavingBeforeUpdate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldRelic,
                    contentColor = ObsidianNight,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_save_and_open_button"),
            ) {
                Text(
                    text = if (isSavingBeforeUpdate) "Saving…" else "Save & Open GitHub",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSavingBeforeUpdate,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_later_button"),
            ) {
                Text("Later")
            }
        },
    )
}

@Composable
fun ConfigureGitHubRepoDialog(
    currentRepo: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(currentRepo) { mutableStateOf(currentRepo) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = "GitHub Update Repository",
                style = MaterialTheme.typography.headlineSmall,
                color = BrassGoldBright,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your GitHub repository (owner/repo) to check for newer releases on launch. Leave blank to disable update checks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        errorMessage = null
                    },
                    label = { Text("owner/repo") },
                    placeholder = { Text("username/rogue-checkers") },
                    singleLine = true,
                    isError = errorMessage != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_repo_input"),
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = BloodRose,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isEmpty()) {
                        onSave("")
                    } else {
                        val normalized = GitHubUpdateChecker.normalizeRepoSlug(trimmed)
                        if (normalized == null) {
                            errorMessage = "Please enter a valid owner/repo (e.g., alice/rogue-checkers)."
                        } else {
                            onSave(normalized)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = ObsidianNight,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_github_repo_button"),
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp),
            ) {
                Text("Cancel")
            }
        },
    )
}
