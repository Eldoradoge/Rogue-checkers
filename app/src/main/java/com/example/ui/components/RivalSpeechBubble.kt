package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.RivalSpeaker
import com.example.audio.RivalVoiceCue

/**
 * Compact comic speech bubble displayed when the secret Yandere Heart rivalry voices
 * argue over the player during gameplay.
 */
@Composable
fun RivalSpeechBubbleRow(
    cue: RivalVoiceCue?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = if (cue?.speaker == RivalSpeaker.OPPONENT) Arrangement.Start else Arrangement.End,
    ) {
        AnimatedVisibility(
            visible = cue != null,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
        ) {
            val active = cue ?: return@AnimatedVisibility
            val isPlayer = active.speaker == RivalSpeaker.PLAYER
            val bg = if (isPlayer) Color(0xE63D0A28) else Color(0xE622082E)
            val border = if (isPlayer) Color(0xFFFF4DA6) else Color(0xFFC259FF)
            val heartTint = if (isPlayer) Color(0xFFFF85C2) else Color(0xFFDDA0FF)
            val label = if (isPlayer) "YOUR PIECES" else "RIVAL PIECES"

            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isPlayer) 16.dp else 4.dp,
                    bottomEnd = if (isPlayer) 4.dp else 16.dp,
                ),
                color = bg,
                border = BorderStroke(1.3.dp, border),
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("rival_speech_bubble"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = heartTint,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "$label:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = heartTint,
                    )
                    Text(
                        text = "\"${active.text}\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        color = Color(0xFFFFEDF7),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
