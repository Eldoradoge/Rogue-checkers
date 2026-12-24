package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ComboSkin
import com.example.game.ComboSkinStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun comboRankTitle(combo: Int): String = when {
    combo <= 0 -> "CAPTURE STREAK"
    combo == 1 -> "STRIKE"
    combo == 2 -> "DOUBLE!"
    combo == 3 -> "TRIPLE!"
    combo == 4 -> "SAVAGE!"
    combo == 5 -> "RAMPAGE!"
    combo in 6..7 -> "UNSTOPPABLE!"
    else -> "MYTHIC!"
}

/**
 * Showpiece animated Combo Meter / Capture Counter supporting all 18 themed skins.
 * Visually escalates in glow, particles, typography, energy sweep, and bounce intensity
 * as consecutive captures climb from 1x up through 8x+ MYTHIC.
 */
@Composable
fun ComboMeterView(
    combo: Int,
    skin: ComboSkin,
    modifier: Modifier = Modifier,
    pulseKey: Int = combo,
    bestCombo: Int = 0,
    previewMode: Boolean = false,
) {
    val intensity = (combo.coerceIn(0, 8) / 8f)
    val shouldAnimate = skin.isAnimated || combo >= 2 || previewMode

    val fastPhase: Float
    val slowPhase: Float
    if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "comboMeterAnim")
        val f by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (2600 - (intensity * 1300).toInt()).coerceAtLeast(1100),
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "comboFast",
        )
        val s by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "comboSlow",
        )
        fastPhase = f
        slowPhase = s
    } else {
        fastPhase = 0f
        slowPhase = 0.25f
    }

    val bounceScale = remember { Animatable(1f) }
    val shockwave = remember { Animatable(1f) }

    LaunchedEffect(pulseKey, combo) {
        if (combo > 0) {
            val peak = 1f + (0.045f + intensity * 0.095f)
            bounceScale.snapTo(peak)
            bounceScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else {
            bounceScale.snapTo(1f)
        }
    }

    LaunchedEffect(pulseKey, combo) {
        if (combo > 0) {
            shockwave.snapTo(0f)
            shockwave.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            )
        } else {
            shockwave.snapTo(1f)
        }
    }

    val animatedFill by animateFloatAsState(
        targetValue = if (combo <= 0) 0f else (combo / 8f).coerceIn(0.14f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "comboFill",
    )

    val borderWidth = if (combo >= 5 || skin.isAnimated) 2.dp else if (combo >= 2) 1.5.dp else 1.dp
    val borderColor = when {
        combo >= 8 -> lerp(skin.primaryColor, skin.accentColor, 0.5f + 0.5f * sin(fastPhase * 2f * PI.toFloat()))
        combo >= 3 || skin.isAnimated -> skin.primaryColor.copy(alpha = 0.85f)
        combo >= 1 -> skin.primaryColor.copy(alpha = 0.65f)
        else -> skin.primaryColor.copy(alpha = 0.35f)
    }
    val glowAlpha = (if (skin.isAnimated) 0.25f else 0.08f) + intensity * 0.55f
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .graphicsLayer {
                scaleX = bounceScale.value
                scaleY = bounceScale.value
            }
            .shadow(
                elevation = (4 + intensity * 14).dp,
                shape = shape,
                ambientColor = skin.primaryColor.copy(alpha = glowAlpha),
                spotColor = skin.primaryColor.copy(alpha = glowAlpha),
            )
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        skin.surfaceColor,
                        lerp(skin.surfaceColor, skin.secondaryColor, 0.22f + intensity * 0.34f),
                        skin.surfaceColor,
                    ),
                ),
            )
            .border(borderWidth, borderColor, shape)
            .testTag("combo_meter_view"),
    ) {
        // Full-bleed themed Canvas layer (fill sheen, particles, vines/beetle, rain/lightning, magma/embers)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawComboSurfaceEffects(
                skin = skin,
                combo = combo,
                intensity = intensity,
                fillFraction = animatedFill,
                fastPhase = fastPhase,
                slowPhase = slowPhase,
                shockwave = shockwave.value,
            )
        }

        // Foreground typography & segmented momentum bar
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left: Multiplier Crest Badge
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (combo > 0) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    skin.primaryColor.copy(alpha = 0.28f + intensity * 0.28f),
                                    skin.secondaryColor.copy(alpha = 0.22f + intensity * 0.24f),
                                ),
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.05f),
                                    Color.White.copy(alpha = 0.02f),
                                ),
                            )
                        },
                    )
                    .border(
                        width = 1.dp,
                        color = if (combo > 0) skin.accentColor.copy(alpha = 0.55f + intensity * 0.35f) else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (combo > 0) "${combo}×" else "0×",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = (20 + (intensity * 5f).toInt()).sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = if (combo > 0) skin.accentColor else Color.White.copy(alpha = 0.38f),
                    maxLines = 1,
                )
            }

            // Right: Rank Label + Segmented Energy Bar
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = comboRankTitle(combo),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (combo >= 3) FontWeight.ExtraBold else FontWeight.Bold,
                            letterSpacing = (0.8f + intensity * 1.1f).sp,
                        ),
                        color = if (combo > 0) {
                            if (combo >= 5) skin.accentColor else skin.primaryColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        },
                        maxLines = 1,
                    )
                    Text(
                        text = when {
                            combo >= 8 -> "APEX OVERDRIVE"
                            combo >= 5 -> "+${combo * 15} BONUS"
                            combo >= 2 -> "+${combo * 10} BONUS"
                            bestCombo >= 2 -> "BEST ${bestCombo}×"
                            else -> "CHAIN CAPTURES"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (combo >= 2) skin.accentColor.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                        maxLines = 1,
                    )
                }

                // Segmented 8-notch meter track
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                ) {
                    val segments = 8
                    val gap = 4.dp.toPx()
                    val segW = (size.width - gap * (segments - 1)) / segments
                    val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                    for (i in 0 until segments) {
                        val x = i * (segW + gap)
                        val filled = i < combo
                        drawRoundRect(
                            color = if (filled) {
                                val t = i.toFloat() / (segments - 1).coerceAtLeast(1)
                                val base = lerp(skin.secondaryColor, skin.primaryColor, t)
                                if (combo >= 6) {
                                    lerp(base, skin.accentColor, 0.35f + 0.35f * sin(fastPhase * 2f * PI.toFloat() - i * 0.5f))
                                } else {
                                    base
                                }
                            } else {
                                Color.White.copy(alpha = 0.10f)
                            },
                            topLeft = Offset(x, 0f),
                            size = Size(segW, size.height),
                            cornerRadius = radius,
                        )
                        if (filled && combo >= 3) {
                            drawRoundRect(
                                color = skin.accentColor.copy(alpha = 0.45f),
                                topLeft = Offset(x, 0f),
                                size = Size(segW, size.height * 0.38f),
                                cornerRadius = radius,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawComboSurfaceEffects(
    skin: ComboSkin,
    combo: Int,
    intensity: Float,
    fillFraction: Float,
    fastPhase: Float,
    slowPhase: Float,
    shockwave: Float,
) {
    val w = size.width
    val h = size.height

    // 1. Background energy sweep matching fill fraction
    if (fillFraction > 0f) {
        val barW = w * fillFraction
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    skin.secondaryColor.copy(alpha = 0.16f + intensity * 0.16f),
                    skin.primaryColor.copy(alpha = 0.24f + intensity * 0.20f),
                    Color.Transparent,
                ),
                startX = 0f,
                endX = barW + 40f,
            ),
            size = Size(w, h),
        )
    }

    // 2. Diagonal shimmer sweep when combo >= 2 or animated
    if (combo >= 2 || skin.isAnimated) {
        val sweepX = (fastPhase * (w + 180f)) - 90f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    skin.accentColor.copy(alpha = 0.08f + intensity * 0.16f),
                    Color.Transparent,
                ),
                start = Offset(sweepX - 50f, 0f),
                end = Offset(sweepX + 50f, h),
            ),
        )
    }

    // 3. Capture shockwave burst ring
    if (shockwave < 1f && combo > 0) {
        val alpha = (1f - shockwave) * (0.45f + intensity * 0.4f)
        drawCircle(
            color = skin.accentColor.copy(alpha = alpha),
            radius = shockwave * w * 0.42f,
            center = Offset(42.dp.toPx(), h / 2f),
            style = Stroke(width = (3.5f - shockwave * 2.5f).coerceAtLeast(1f).dp.toPx()),
        )
    }

    // 4. Escalating themed ambient particles for combo >= 3
    if (combo >= 3) {
        val particleCount = (4 + (combo * 2)).coerceAtMost(18)
        for (i in 0 until particleCount) {
            val seed = i * 0.37f
            val px = ((seed * 1.9f + fastPhase * (0.25f + (i % 3) * 0.18f)) % 1f) * w
            val py = h - (((seed * 2.7f + fastPhase * (0.9f + (i % 2) * 0.5f)) % 1f) * h)
            val r = (1.5f + (i % 3) * 0.9f + intensity * 1.2f)
            drawCircle(
                color = if (i % 2 == 0) skin.accentColor.copy(alpha = 0.65f) else skin.primaryColor.copy(alpha = 0.5f),
                radius = r,
                center = Offset(px, py),
            )
        }
    }

    // 5. Distinct signature accents per skin style
    when (skin.style) {
        ComboSkinStyle.VERDANT_FOREST -> drawVerdantMeterOverlay(w, h, fastPhase, slowPhase, skin, intensity)
        ComboSkinStyle.ABYSSAL_TEMPEST -> drawTempestMeterOverlay(w, h, fastPhase, skin, intensity)
        ComboSkinStyle.EMBER_SANCTUARY -> drawEmberMeterOverlay(w, h, fastPhase, skin, intensity)
        ComboSkinStyle.CIRCUIT, ComboSkinStyle.NEON -> drawNeonTraceOverlay(w, h, fastPhase, skin, intensity)
        ComboSkinStyle.GRACE, ComboSkinStyle.ECLIPSE -> drawGildedArcOverlay(w, h, fastPhase, skin, intensity)
        ComboSkinStyle.FROST -> drawFrostGlintOverlay(w, h, fastPhase, skin)
        ComboSkinStyle.ORBITAL, ComboSkinStyle.SOVEREIGN -> drawSciFiGlyphOverlay(w, h, fastPhase, skin)
        ComboSkinStyle.HELLFORGE -> drawMagmaCrackOverlay(w, h, fastPhase, skin, intensity)
        ComboSkinStyle.WALNUT, ComboSkinStyle.BRASS -> drawRivetsOverlay(w, h, skin)
        ComboSkinStyle.YANDERE_HEART -> drawFrostGlintOverlay(w, h, fastPhase, skin)
        else -> Unit
    }

    // 6. Apex mythic frame rays at 7x+
    if (combo >= 7) {
        val pulse = 0.45f + 0.55f * sin(fastPhase * 4f * PI.toFloat())
        drawLine(
            color = skin.accentColor.copy(alpha = 0.35f * pulse),
            start = Offset(0f, 1.5f),
            end = Offset(w, 1.5f),
            strokeWidth = 3f,
        )
        drawLine(
            color = skin.accentColor.copy(alpha = 0.35f * pulse),
            start = Offset(0f, h - 1.5f),
            end = Offset(w, h - 1.5f),
            strokeWidth = 3f,
        )
    }
}

/** Secret Animated Forest Combo Meter: growing curling vines, leaves, fireflies, and scampering beetle! */
private fun DrawScope.drawVerdantMeterOverlay(
    w: Float,
    h: Float,
    fastPhase: Float,
    slowPhase: Float,
    skin: ComboSkin,
    intensity: Float,
) {
    val sway = sin(slowPhase * 2f * PI.toFloat()) * 4f
    val vinePath = Path().apply {
        moveTo(0f, h * 0.25f)
        cubicTo(w * 0.14f, 2f + sway, w * 0.26f, h * 0.42f, w * 0.38f, 6f)
    }
    drawPath(vinePath, color = Color(0xFF3E8E46).copy(alpha = 0.85f), style = Stroke(width = 3.2f, cap = StrokeCap.Round))

    val vineRight = Path().apply {
        moveTo(w, h * 0.72f)
        cubicTo(w * 0.86f, h - 3f - sway, w * 0.72f, h * 0.55f, w * 0.60f, h - 5f)
    }
    drawPath(vineRight, color = Color(0xFF56BA57).copy(alpha = 0.8f), style = Stroke(width = 3f, cap = StrokeCap.Round))

    // Sprouting leaves along vines
    val leaves = listOf(Offset(w * 0.12f, 8f + sway * 0.4f), Offset(w * 0.28f, 12f), Offset(w * 0.84f, h - 8f - sway * 0.4f))
    leaves.forEachIndexed { idx, pos ->
        drawOval(
            color = if (idx % 2 == 0) Color(0xFF7BE36D) else Color(0xFF4CA851),
            topLeft = Offset(pos.x - 5f, pos.y - 3f),
            size = Size(10f, 5.5f),
        )
    }

    // Floating glowing fireflies
    val flyCount = 4 + (intensity * 4).toInt()
    for (i in 0 until flyCount) {
        val fx = ((i * 0.27f + slowPhase * 0.6f) % 1f) * w
        val fy = h * (0.22f + 0.56f * ((sin(fastPhase * 2f * PI.toFloat() + i * 1.4f) + 1f) * 0.5f))
        val glow = 0.35f + 0.65f * ((sin(fastPhase * 2f * PI.toFloat() * 1.3f + i) + 1f) * 0.5f)
        drawCircle(skin.accentColor.copy(alpha = glow * 0.32f), radius = 8f, center = Offset(fx, fy))
        drawCircle(skin.accentColor.copy(alpha = glow * 0.9f), radius = 2.4f, center = Offset(fx, fy))
    }

    // Tiny scurrying forest beetle crawling along bottom edge
    val bx = (slowPhase * 1.3f % 1.15f) * w - 20f
    val by = h - 7f + sin(fastPhase * 18f * PI.toFloat()) * 1.1f
    if (bx in -12f..(w + 12f)) {
        drawOval(color = Color(0xFF1D3A21), topLeft = Offset(bx - 6f, by - 3.5f), size = Size(12f, 7f))
        drawOval(color = Color(0xFF9DF57A), topLeft = Offset(bx - 4f, by - 2.3f), size = Size(8f, 3.2f))
        drawCircle(color = Color(0xFFD9FF82), radius = 2f, center = Offset(bx + 6f, by))
    }
}

/** Secret Animated Tempest Combo Meter: rolling waves, rain streaks, and arcing sapphire lightning! */
private fun DrawScope.drawTempestMeterOverlay(
    w: Float,
    h: Float,
    fastPhase: Float,
    skin: ComboSkin,
    intensity: Float,
) {
    // Rolling wave crest at bottom
    val wave = Path().apply {
        moveTo(0f, h)
        var x = 0f
        while (x <= w + 16f) {
            val y = h - 7f - sin((x / 38f) + fastPhase * 2f * PI.toFloat()) * (3.2f + intensity * 3f)
            lineTo(x, y)
            x += 12f
        }
        lineTo(w, h)
        close()
    }
    drawPath(wave, color = skin.primaryColor.copy(alpha = 0.28f))

    // Slanted rain streaks
    val drops = 9 + (intensity * 8).toInt()
    for (i in 0 until drops) {
        val rx = ((i * 0.13f + fastPhase * 0.55f) % 1f) * w
        val ry = ((i * 0.29f + fastPhase * 1.8f) % 1f) * h
        drawLine(
            color = skin.accentColor.copy(alpha = 0.28f),
            start = Offset(rx, ry),
            end = Offset(rx - 5f, ry + 11f),
            strokeWidth = 1.4f,
        )
    }

    // Arcing sapphire lightning bolt across top/edge
    if (sin(fastPhase * 6f * PI.toFloat()) > 0.35f || intensity > 0.6f) {
        val startX = w * ((fastPhase * 0.7f + 0.15f) % 0.7f)
        val bolt = Path().apply {
            moveTo(startX, 2f)
            lineTo(startX + 18f, h * 0.22f)
            lineTo(startX + 9f, h * 0.32f)
            lineTo(startX + 34f, h * 0.52f)
            lineTo(startX + 26f, h * 0.60f)
            lineTo(startX + 54f, h * 0.85f)
        }
        drawPath(bolt, color = skin.primaryColor.copy(alpha = 0.45f), style = Stroke(width = 5f, cap = StrokeCap.Round))
        drawPath(bolt, color = skin.accentColor.copy(alpha = 0.92f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
    }
}

/** Secret Animated Volcanic Combo Meter: pulsing magma veins, rising cinders, and ember-flare wings! */
private fun DrawScope.drawEmberMeterOverlay(
    w: Float,
    h: Float,
    fastPhase: Float,
    skin: ComboSkin,
    intensity: Float,
) {
    val pulse = 0.55f + 0.45f * sin(fastPhase * 2f * PI.toFloat())
    // Glowing lava floor
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xFFFF4D1A).copy(alpha = 0.28f * pulse + intensity * 0.18f)),
            startY = h * 0.35f,
            endY = h,
        ),
    )

    // Rising embers & phoenix sparks
    val sparks = 8 + (intensity * 10).toInt()
    for (i in 0 until sparks) {
        val ex = ((i * 0.17f + sin(fastPhase * 2f * PI.toFloat() + i) * 0.04f + 1f) % 1f) * w
        val ey = h - (((i * 0.31f + fastPhase * (1.2f + (i % 3) * 0.25f)) % 1f) * h)
        drawCircle(
            color = if (i % 3 == 0) skin.accentColor.copy(alpha = 0.9f) else skin.primaryColor.copy(alpha = 0.7f),
            radius = 2f + (i % 3) * 1.1f + intensity * 1.2f,
            center = Offset(ex, ey),
        )
    }

    // Phoenix flame arcs at high combo or ambient preview
    val wingAlpha = (0.35f + intensity * 0.45f) * pulse
    val leftArc = Path().apply {
        moveTo(0f, h * 0.75f)
        quadraticTo(w * 0.12f, h * 0.15f, w * 0.28f, h * 0.08f)
    }
    val rightArc = Path().apply {
        moveTo(w, h * 0.75f)
        quadraticTo(w * 0.88f, h * 0.15f, w * 0.72f, h * 0.08f)
    }
    drawPath(leftArc, color = skin.accentColor.copy(alpha = wingAlpha), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
    drawPath(rightArc, color = skin.accentColor.copy(alpha = wingAlpha), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
}

private fun DrawScope.drawNeonTraceOverlay(
    w: Float,
    h: Float,
    fastPhase: Float,
    skin: ComboSkin,
    intensity: Float,
) {
    val runner = fastPhase * w
    drawLine(
        color = skin.primaryColor.copy(alpha = 0.55f + intensity * 0.3f),
        start = Offset((runner - 60f).coerceAtLeast(0f), 2f),
        end = Offset(runner.coerceAtMost(w), 2f),
        strokeWidth = 2.5f,
    )
    drawLine(
        color = skin.secondaryColor.copy(alpha = 0.55f + intensity * 0.3f),
        start = Offset((w - runner).coerceAtLeast(0f), h - 2f),
        end = Offset((w - runner + 60f).coerceAtMost(w), h - 2f),
        strokeWidth = 2.5f,
    )
}

private fun DrawScope.drawGildedArcOverlay(
    w: Float,
    h: Float,
    fastPhase: Float,
    skin: ComboSkin,
    intensity: Float,
) {
    val cx = w - 22f
    val cy = h / 2f
    val r = 24f + intensity * 6f
    drawCircle(
        color = skin.primaryColor.copy(alpha = 0.22f + intensity * 0.2f),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = 1.6f),
    )
    val a = fastPhase * 2f * PI.toFloat()
    drawCircle(
        color = skin.accentColor.copy(alpha = 0.72f),
        radius = 2.5f,
        center = Offset(cx + cos(a) * r, cy + sin(a) * r),
    )
}

private fun DrawScope.drawFrostGlintOverlay(w: Float, h: Float, fastPhase: Float, skin: ComboSkin) {
    val p1 = Offset(w * 0.22f, 10f)
    val p2 = Offset(w * 0.76f, h - 10f)
    val twinkle = 0.35f + 0.65f * ((sin(fastPhase * 2f * PI.toFloat()) + 1f) * 0.5f)
    listOf(p1, p2).forEach { pt ->
        drawLine(skin.accentColor.copy(alpha = twinkle), Offset(pt.x - 5f, pt.y), Offset(pt.x + 5f, pt.y), 1.5f)
        drawLine(skin.accentColor.copy(alpha = twinkle), Offset(pt.x, pt.y - 5f), Offset(pt.x, pt.y + 5f), 1.5f)
    }
}

private fun DrawScope.drawSciFiGlyphOverlay(w: Float, h: Float, fastPhase: Float, skin: ComboSkin) {
    val alpha = 0.22f + 0.22f * ((sin(fastPhase * 2f * PI.toFloat()) + 1f) * 0.5f)
    drawLine(skin.primaryColor.copy(alpha = alpha), Offset(w - 50f, 0f), Offset(w - 28f, h), 1.5f)
    drawLine(skin.secondaryColor.copy(alpha = alpha), Offset(w - 38f, 0f), Offset(w - 16f, h), 1.5f)
}

private fun DrawScope.drawMagmaCrackOverlay(
    w: Float,
    h: Float,
    fastPhase: Float,
    skin: ComboSkin,
    intensity: Float,
) {
    val glow = 0.35f + 0.45f * ((sin(fastPhase * 2f * PI.toFloat()) + 1f) * 0.5f)
    val crack = Path().apply {
        moveTo(w * 0.64f, h)
        lineTo(w * 0.68f, h * 0.55f)
        lineTo(w * 0.65f, h * 0.35f)
        lineTo(w * 0.72f, 0f)
    }
    drawPath(crack, color = skin.primaryColor.copy(alpha = glow + intensity * 0.2f), style = Stroke(width = 2.2f))
}

private fun DrawScope.drawRivetsOverlay(w: Float, h: Float, skin: ComboSkin) {
    val rivets = listOf(Offset(8f, 8f), Offset(w - 8f, 8f), Offset(8f, h - 8f), Offset(w - 8f, h - 8f))
    rivets.forEach { pt ->
        drawCircle(color = skin.primaryColor.copy(alpha = 0.55f), radius = 2.4f, center = pt)
    }
}
