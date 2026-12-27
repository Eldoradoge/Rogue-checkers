package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.CheckersEngine
import com.example.game.TowerClimbEvent
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ObsidianNight
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-screen animated "Climb the Tower" interlude played when ascending between Roguelike floors.
 * Renders a scrolling gothic stone spire, glowing floor chambers (highlighting Boss & Ascension
 * milestones), a rising player crest with comet trail, and drifting atmospheric sparks.
 * Tap anywhere to skip immediately.
 */
@Composable
fun TowerClimbOverlay(
    event: TowerClimbEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val quality = LocalGraphicsQuality.current
    val progress = remember(event?.id) { Animatable(0f) }

    LaunchedEffect(event?.id) {
        if (event == null) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = (event.durationMs * 0.72f).toInt().coerceAtLeast(650),
                easing = FastOutSlowInEasing,
            ),
        )
        delay((event.durationMs * 0.28f).toLong().coerceAtLeast(250L))
        onDismiss()
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(280)),
        modifier = modifier,
    ) {
        if (event == null) return@AnimatedVisibility
        val p = progress.value
        val accent = when {
            event.toFloor >= 100 -> Color(0xFFFF7AD9)
            event.toFloor >= 81 -> Color(0xFFFF3366)
            event.toFloor >= 66 -> Color(0xFFC084FC)
            event.toFloor >= 51 -> Color(0xFF38BDF8)
            event.isBossFloor -> BloodRose
            else -> BrassGoldBright
        }

        val visibleFloors = remember(event.fromFloor, event.toFloor) {
            val start = (event.fromFloor - 1).coerceAtLeast(1)
            val end = (event.toFloor + 2).coerceAtLeast(start + 3)
            (start..end).toList()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0614),
                            Color(0xFF150E26),
                            Color(0xFF09060E),
                        ),
                    ),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .testTag("tower_climb_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            // Animated scrolling tower spire Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val towerWidth = (w * 0.46f).coerceIn(180f, 340f)
                val towerLeft = (w - towerWidth) / 2f
                val floorStepPx = h * 0.145f
                val cameraShift = p * floorStepPx

                // Ambient parallax stars / dust
                if (quality.enableAmbientAnimations) {
                    val sparkCount = (28 * quality.particleScale).toInt().coerceAtLeast(10)
                    for (i in 0 until sparkCount) {
                        val sx = ((i * 97 % 100) / 100f) * w
                        val baseSy = ((i * 53 % 100) / 100f) * h
                        val sy = (baseSy + cameraShift * (0.35f + (i % 3) * 0.22f)) % h
                        val alpha = 0.22f + 0.45f * (0.5f + 0.5f * sin(p * PI.toFloat() * 3f + i))
                        drawCircle(
                            color = (if (i % 3 == 0) accent else Color.White).copy(alpha = alpha),
                            radius = (1.8f + (i % 3) * 1.4f),
                            center = Offset(sx, sy),
                        )
                    }
                }

                // Distant tower halo glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(w / 2f, h * 0.50f),
                        radius = w * 0.65f,
                    ),
                    radius = w * 0.65f,
                    center = Offset(w / 2f, h * 0.50f),
                )

                // Stone spire silhouette body
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF14101F),
                            Color(0xFF231C35),
                            Color(0xFF14101F),
                        ),
                        startX = towerLeft,
                        endX = towerLeft + towerWidth,
                    ),
                    topLeft = Offset(towerLeft, -40f),
                    size = Size(towerWidth, h + 80f),
                )

                // Tower stone wall borders
                drawLine(
                    color = accent.copy(alpha = 0.55f),
                    start = Offset(towerLeft, 0f),
                    end = Offset(towerLeft, h),
                    strokeWidth = 3f,
                )
                drawLine(
                    color = accent.copy(alpha = 0.55f),
                    start = Offset(towerLeft + towerWidth, 0f),
                    end = Offset(towerLeft + towerWidth, h),
                    strokeWidth = 3f,
                )

                // Central ascending shaft guide line
                drawLine(
                    color = accent.copy(alpha = 0.22f),
                    start = Offset(w / 2f, 0f),
                    end = Offset(w / 2f, h),
                    strokeWidth = 4f,
                )

                // Anchor the "fromFloor" near lower-mid screen and scroll upward to "toFloor"
                val fromAnchorY = h * 0.60f
                visibleFloors.forEach { fl ->
                    val offsetFloors = fl - event.fromFloor
                    val y = fromAnchorY - offsetFloors * floorStepPx + cameraShift
                    if (y < -floorStepPx || y > h + floorStepPx) return@forEach

                    val isBoss = CheckersEngine.isBossFloor(fl)
                    val isTarget = fl == event.toFloor
                    val isCleared = fl < event.toFloor || (fl == event.toFloor && p > 0.85f)
                    val roomAccent = when {
                        fl >= 100 -> Color(0xFFFF7AD9)
                        fl >= 81 -> Color(0xFFFF3366)
                        fl >= 66 -> Color(0xFFC084FC)
                        fl >= 51 -> Color(0xFF38BDF8)
                        isBoss -> BloodRose
                        isTarget -> accent
                        isCleared -> BrassGold
                        else -> Color(0xFF6B6280)
                    }

                    // Floor lintel ledge
                    drawRect(
                        color = roomAccent.copy(alpha = if (isTarget) 0.85f else 0.35f),
                        topLeft = Offset(towerLeft - 10f, y + 26f),
                        size = Size(towerWidth + 20f, 5f),
                    )

                    // Chamber arched window
                    val winW = towerWidth * 0.34f
                    val winH = floorStepPx * 0.44f
                    val winX = w / 2f - winW / 2f
                    val winY = y - winH * 0.56f
                    drawRoundRect(
                        color = roomAccent.copy(alpha = if (isTarget) 0.30f + 0.25f * p else if (isCleared) 0.18f else 0.08f),
                        topLeft = Offset(winX, winY),
                        size = Size(winW, winH),
                        cornerRadius = CornerRadius(winW / 2f, winW / 2f),
                    )
                    drawRoundRect(
                        color = roomAccent.copy(alpha = if (isTarget) 0.95f else 0.45f),
                        topLeft = Offset(winX, winY),
                        size = Size(winW, winH),
                        cornerRadius = CornerRadius(winW / 2f, winW / 2f),
                        style = Stroke(width = if (isTarget) 3f else 1.6f),
                    )

                    // Boss/Target floor landing glow
                    if (isTarget) {
                        val pulse = 0.55f + 0.45f * sin(p * PI.toFloat() * 4f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(roomAccent.copy(alpha = 0.48f * pulse), Color.Transparent),
                                center = Offset(w / 2f, y),
                                radius = towerWidth * 0.58f,
                            ),
                            radius = towerWidth * 0.58f,
                            center = Offset(w / 2f, y),
                        )
                    }
                }

                // Moving Player Crest rising along the shaft with golden comet tail
                val crestY = fromAnchorY
                val tailLen = (floorStepPx * 0.95f * (0.25f + p * 0.75f))
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.95f), Color.Transparent),
                        startY = crestY,
                        endY = crestY + tailLen,
                    ),
                    start = Offset(w / 2f, crestY),
                    end = Offset(w / 2f, crestY + tailLen),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round,
                )

                // Diamond crest emblem
                val cr = 22f + 6f * sin(p * PI.toFloat())
                val diamond = Path().apply {
                    moveTo(w / 2f, crestY - cr)
                    lineTo(w / 2f + cr * 0.72f, crestY)
                    lineTo(w / 2f, crestY + cr)
                    lineTo(w / 2f - cr * 0.72f, crestY)
                    close()
                }
                drawCircle(color = accent.copy(alpha = 0.35f), radius = cr * 1.9f, center = Offset(w / 2f, crestY))
                drawPath(diamond, color = ObsidianNight)
                drawPath(diamond, color = accent, style = Stroke(width = 4f))
                drawCircle(color = Color.White, radius = cr * 0.28f, center = Offset(w / 2f, crestY))
            }

            // Top Tower Climb Title Header
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.72f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "CLIMBING THE TOWER • ${event.difficultyLabel.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
                Text(
                    text = "FLOOR ${event.fromFloor}  →  FLOOR ${event.toFloor}",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrassGoldBright,
                    textAlign = TextAlign.Center,
                )
            }

            // Bottom Floor Arrival Banner
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 64.dp, start = 24.dp, end = 24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianNight.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.78f)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (event.isBossFloor) {
                                Icon(
                                    imageVector = Icons.Filled.Whatshot,
                                    contentDescription = "Boss floor",
                                    tint = BloodRose,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else if (event.ascensionLabel.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Ascension floor",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = event.floorTitle.uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                textAlign = TextAlign.Center,
                            )
                        }
                        val subTag = buildString {
                            if (event.ascensionLabel.isNotEmpty()) append(event.ascensionLabel)
                            if (event.isBossFloor) {
                                if (isNotEmpty()) append(" • ")
                                append("BOSS FLOOR")
                            }
                        }
                        if (subTag.isNotEmpty()) {
                            Text(
                                text = subTag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        event.synergyUnlocked?.let { syn ->
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "SYNERGY AWAKENED: $syn",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrassGoldBright,
                            )
                        }
                    }
                }
                Text(
                    text = "Tap anywhere to skip",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.52f),
                )
            }
        }
    }
}
