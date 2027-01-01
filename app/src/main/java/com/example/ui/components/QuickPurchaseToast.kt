package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldRelic
import kotlinx.coroutines.delay

data class QuickToastEvent(
    val id: Long,
    val message: String,
)

/**
 * Identifies purchase, unlock, equip, summon, and encounter confirmation messages
 * that should display as a brief non-blocking pop-up instead of a long bottom Snackbar.
 */
fun isQuickConfirmationMessage(message: String): Boolean {
    val m = message.trim()
    return m.startsWith("Purchased ", ignoreCase = true) ||
        m.startsWith("Claimed & equipped ", ignoreCase = true) ||
        m.startsWith("Claimed ", ignoreCase = true) ||
        m.startsWith("Unlocked ", ignoreCase = true) ||
        m.startsWith("Equipped ", ignoreCase = true) ||
        m.startsWith("Card unequipped", ignoreCase = true) ||
        m.startsWith("Summoned ", ignoreCase = true) ||
        m.startsWith("Altar refreshed", ignoreCase = true) ||
        m.startsWith("Shrine pact sealed", ignoreCase = true) ||
        m.startsWith("Forge complete", ignoreCase = true) ||
        m.startsWith("SECRET UNLOCKED", ignoreCase = true)
}

/**
 * Non-interactive top-center confirmation pill that fades in, confirms the purchase,
 * and dissipates within 940ms (<= 1 second total) without blocking any taps or controls.
 */
@Composable
fun QuickPurchaseToastOverlay(
    event: QuickToastEvent?,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    var shownMessage by remember { mutableStateOf("") }

    LaunchedEffect(event?.id) {
        if (event == null) {
            visible = false
            return@LaunchedEffect
        }
        shownMessage = event.message
        visible = true
        // 120ms enter + 660ms hold + 160ms exit = 940ms total (< 1 second)
        delay(780L)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 120)) +
            slideInVertically(animationSpec = tween(durationMillis = 120)) { -it / 2 },
        exit = fadeOut(tween(durationMillis = 160)) +
            slideOutVertically(animationSpec = tween(durationMillis = 160)) { -it / 2 },
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = 10.dp, start = 20.dp, end = 20.dp),
    ) {
        Surface(
            color = Color(0xEE101C18),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, EmeraldRelic.copy(alpha = 0.78f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 360.dp)
                .testTag("quick_purchase_toast"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldRelic,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = shownMessage,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFEAFEF4),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
