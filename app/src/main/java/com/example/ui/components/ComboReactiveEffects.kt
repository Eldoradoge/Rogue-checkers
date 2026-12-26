package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ComboSkin
import com.example.game.ComboSkinStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Elemental reaction families driving how the outer board border, pieces, and
 * center-board combo burst escalate as the player chains consecutive captures.
 */
enum class ComboElementFamily {
    FIRE,
    STORM,
    NATURE,
    NEON,
    ARCANE,
    HEARTS,
}

fun ComboSkinStyle.elementFamily(): ComboElementFamily = when (this) {
    ComboSkinStyle.EMBER_SANCTUARY,
    ComboSkinStyle.HELLFORGE,
    ComboSkinStyle.BRASS,
    ComboSkinStyle.GRACE -> ComboElementFamily.FIRE

    ComboSkinStyle.ABYSSAL_TEMPEST,
    ComboSkinStyle.ORBITAL,
    ComboSkinStyle.FROST -> ComboElementFamily.STORM

    ComboSkinStyle.VERDANT_FOREST,
    ComboSkinStyle.EMERALD -> ComboElementFamily.NATURE

    ComboSkinStyle.NEON,
    ComboSkinStyle.CIRCUIT -> ComboElementFamily.NEON

    ComboSkinStyle.YANDERE_HEART -> ComboElementFamily.HEARTS

    ComboSkinStyle.OBSIDIAN,
    ComboSkinStyle.WALNUT,
    ComboSkinStyle.CRIMSON,
    ComboSkinStyle.SUNBURST,
    ComboSkinStyle.ECLIPSE,
    ComboSkinStyle.PALEBLOOD,
    ComboSkinStyle.SOVEREIGN -> ComboElementFamily.ARCANE
}

/**
 * Returns a smooth 0f..1f intensity factor that ramps dramatically with combo count.
 */
fun comboIntensity(combo: Int): Float = when {
    combo <= 0 -> 0f
    combo == 1 -> 0.24f
    combo == 2 -> 0.44f
    combo == 3 -> 0.62f
    combo == 4 -> 0.74f
    combo == 5 -> 0.85f
    combo == 6 -> 0.92f
    combo == 7 -> 0.96f
    else -> 1.0f
}

private fun comboCalloutTitle(combo: Int, family: ComboElementFamily): String = when {
    combo >= 10 -> if (family == ComboElementFamily.HEARTS) "ETERNAL MINE" else "CATACLYSM"
    combo >= 8 -> when (family) {
        ComboElementFamily.FIRE -> "INFERNO"
        ComboElementFamily.STORM -> "MAELSTROM"
        ComboElementFamily.NATURE -> "OVERGROWTH"
        ComboElementFamily.NEON -> "OVERDRIVE"
        ComboElementFamily.ARCANE -> "MYTHIC"
        ComboElementFamily.HEARTS -> "OBSESSED"
    }
    combo >= 5 -> when (family) {
        ComboElementFamily.FIRE -> "BLAZING"
        ComboElementFamily.STORM -> "TEMPEST"
        ComboElementFamily.NATURE -> "WILDFIRE"
        ComboElementFamily.NEON -> "HYPER"
        ComboElementFamily.ARCANE -> "RAMPAGE"
        ComboElementFamily.HEARTS -> "YANDERE"
    }
    combo >= 3 -> when (family) {
        ComboElementFamily.FIRE -> "IGNITED"
        ComboElementFamily.STORM -> "SURGING"
        ComboElementFamily.NATURE -> "BLOOMING"
        ComboElementFamily.NEON -> "CHARGED"
        ComboElementFamily.ARCANE -> "FIERCE"
        ComboElementFamily.HEARTS -> "DEVOTED"
    }
    combo == 2 -> if (family == ComboElementFamily.HEARTS) "MINE!" else "COMBO"
    else -> if (family == ComboElementFamily.HEARTS) "XOXO" else "STRIKE"
}

/**
 * Outer-frame elemental reaction layer rendered on the UNCLIPPED board container so flames,
 * lightning arcs, bioluminescent vines, and starlight bursts visibly erupt beyond the frame.
 */
@Composable
fun ComboOuterFrameOverlay(
    combo: Int,
    skin: ComboSkin,
    ambientPhase: Float,
    frameInsetPx: Float,
    modifier: Modifier = Modifier,
) {
    val quality = com.example.ui.LocalGraphicsQuality.current
    val intensity = comboIntensity(combo)
    if (intensity <= 0f) return

    val family = skin.style.elementFamily()

    Canvas(modifier = modifier) {
        val left = frameInsetPx
        val top = frameInsetPx
        val right = size.width - frameInsetPx
        val bottom = size.height - frameInsetPx
        val boxW = (right - left).coerceAtLeast(1f)
        val boxH = (bottom - top).coerceAtLeast(1f)
        val t = ambientPhase * 2f * PI.toFloat()

        // LOW tier: crisp lightweight combo border without heavy layered elemental geometry
        if (quality == com.example.ui.GraphicsQuality.LOW) {
            drawRoundRect(
                color = skin.primaryColor.copy(alpha = 0.55f + 0.35f * intensity),
                topLeft = Offset(left - 2.dp.toPx(), top - 2.dp.toPx()),
                size = Size(boxW + 4.dp.toPx(), boxH + 4.dp.toPx()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 2.5.dp.toPx() + 2.dp.toPx() * intensity),
            )
            return@Canvas
        }

        // Layered outer heat/energy halo radiating outward past the board edges
        val pulseWave = 0.85f + 0.15f * sin(t * (2.5f + intensity * 2.5f))
        val haloStroke = (10.dp.toPx() + 26.dp.toPx() * intensity) * pulseWave
        val primaryGlow = lerp(skin.primaryColor, skin.accentColor, (intensity * 0.4f).coerceIn(0f, 0.4f))

        drawRoundRect(
            color = skin.secondaryColor.copy(alpha = (0.20f + 0.30f * intensity) * pulseWave),
            topLeft = Offset(left - haloStroke * 0.25f, top - haloStroke * 0.25f),
            size = Size(boxW + haloStroke * 0.5f, boxH + haloStroke * 0.5f),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(width = haloStroke),
        )
        drawRoundRect(
            color = primaryGlow.copy(alpha = (0.34f + 0.48f * intensity) * pulseWave),
            topLeft = Offset(left - 2.dp.toPx(), top - 2.dp.toPx()),
            size = Size(boxW + 4.dp.toPx(), boxH + 4.dp.toPx()),
            cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
            style = Stroke(width = (3.dp.toPx() + 5.dp.toPx() * intensity)),
        )
        if (combo >= 5) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.38f * (intensity - 0.5f).coerceAtLeast(0f) * pulseWave),
                topLeft = Offset(left - 1.dp.toPx(), top - 1.dp.toPx()),
                size = Size(boxW + 2.dp.toPx(), boxH + 2.dp.toPx()),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 2.dp.toPx() + 2.dp.toPx() * intensity),
            )
        }

        if (quality.enableSpecularBloom) {
            // Extra outer bloom aura on ULTRA 2.5D
            drawRoundRect(
                color = skin.accentColor.copy(alpha = 0.16f + 0.22f * intensity),
                topLeft = Offset(left - 8.dp.toPx(), top - 8.dp.toPx()),
                size = Size(boxW + 16.dp.toPx(), boxH + 16.dp.toPx()),
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                style = Stroke(width = 14.dp.toPx() + 10.dp.toPx() * intensity),
            )
        }
        when (family) {
            ComboElementFamily.FIRE -> drawFrameFire(left, top, right, bottom, boxW, boxH, t, intensity, combo, skin)
            ComboElementFamily.STORM -> drawFrameStorm(left, top, right, bottom, boxW, boxH, t, intensity, combo, skin)
            ComboElementFamily.NATURE -> drawFrameNature(left, top, right, bottom, boxW, boxH, t, intensity, combo, skin)
            ComboElementFamily.NEON -> drawFrameNeon(left, top, right, bottom, boxW, boxH, t, intensity, combo, skin)
            ComboElementFamily.ARCANE -> drawFrameArcane(left, top, right, bottom, boxW, boxH, t, intensity, combo, skin)
            ComboElementFamily.HEARTS -> drawFrameHearts(left, top, right, bottom, boxW, boxH, t, intensity, combo, skin)
        }
    }
}

private fun DrawScope.drawFrameFire(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    boxW: Float,
    boxH: Float,
    t: Float,
    intensity: Float,
    combo: Int,
    skin: ComboSkin,
) {
    val edgeCount = (10 + (combo * 3).coerceAtMost(24)).coerceAtMost(32)
    val maxFlameH = (8.dp.toPx() + 24.dp.toPx() * intensity)

    // Top edge flames licking straight upward off the board
    for (i in 0 until edgeCount) {
        val frac = (i + 0.5f) / edgeCount
        val x = left + frac * boxW
        val wave = 0.55f + 0.45f * sin(t * 4f + i * 1.9f)
        val sway = sin(t * 3.2f + i * 2.3f) * (3.dp.toPx() + 4.dp.toPx() * intensity)
        val h = maxFlameH * wave * (0.72f + 0.35f * sin(i * 3.7f))
        val w = (boxW / edgeCount) * (0.85f + 0.5f * intensity)
        drawFlameTongue(Offset(x, top + 2.dp.toPx()), w, h, sway, intensity, skin, upward = true)
    }

    // Bottom edge flames roaring upward across the bottom rail
    for (i in 0 until (edgeCount * 0.85f).roundToInt()) {
        val frac = (i + 0.5f) / (edgeCount * 0.85f)
        val x = left + frac * boxW
        val wave = 0.5f + 0.5f * sin(t * 4.5f + i * 2.1f + 1.2f)
        val sway = sin(t * 3.6f + i * 1.7f) * 3.dp.toPx()
        val h = maxFlameH * 0.85f * wave
        val w = (boxW / edgeCount) * (0.9f + 0.4f * intensity)
        drawFlameTongue(Offset(x, bottom + 3.dp.toPx()), w, h, sway, intensity, skin, upward = true)
    }

    // Side edge flames licking outward & upward
    val sideCount = (8 + (combo * 2).coerceAtMost(16)).coerceAtMost(24)
    for (i in 0 until sideCount) {
        val frac = (i + 0.5f) / sideCount
        val y = top + frac * boxH
        val waveL = 0.55f + 0.45f * sin(t * 4.2f + i * 2.5f)
        val waveR = 0.55f + 0.45f * sin(t * 3.9f + i * 2.9f + 1.4f)
        val hL = maxFlameH * 0.72f * waveL
        val hR = maxFlameH * 0.72f * waveR
        val w = (boxH / sideCount) * (0.9f + 0.4f * intensity)
        drawFlameTongue(Offset(left + 2.dp.toPx(), y), w, hL, -hL * 0.35f, intensity, skin, upward = true, outwardSign = -1f)
        drawFlameTongue(Offset(right - 2.dp.toPx(), y), w, hR, hR * 0.35f, intensity, skin, upward = true, outwardSign = 1f)
    }

    // Rising embers drifting skyward around the entire frame
    val emberCount = (8 + combo * 4).coerceAtMost(40)
    for (i in 0 until emberCount) {
        val speed = 1f + (i % 3) * 0.45f
        val p = ((t / (2f * PI.toFloat())) * speed + i * 0.317f) % 1f
        val side = i % 4
        val ex: Float
        val ey: Float
        when (side) {
            0 -> {
                ex = left + ((i * 0.618f) % 1f) * boxW + sin(t * 2.5f + i) * 6.dp.toPx()
                ey = top - p * (14.dp.toPx() + 26.dp.toPx() * intensity)
            }
            1 -> {
                ex = left - (2.dp.toPx() + p * 12.dp.toPx() * intensity) + sin(t * 3f + i) * 3.dp.toPx()
                ey = top + ((i * 0.382f) % 1f) * boxH - p * 18.dp.toPx()
            }
            2 -> {
                ex = right + (2.dp.toPx() + p * 12.dp.toPx() * intensity) + sin(t * 3f + i + 1f) * 3.dp.toPx()
                ey = top + ((i * 0.713f) % 1f) * boxH - p * 18.dp.toPx()
            }
            else -> {
                ex = left + ((i * 0.471f) % 1f) * boxW + sin(t * 2.2f + i) * 5.dp.toPx()
                ey = bottom - p * (12.dp.toPx() + 20.dp.toPx() * intensity)
            }
        }
        val alpha = (1f - p) * (0.55f + 0.45f * intensity)
        val r = (1.6.dp.toPx() + 2.2.dp.toPx() * intensity * (1f - p * 0.5f))
        val color = if (i % 3 == 0 && combo >= 4) Color(0xFFFFF6B8) else lerp(skin.primaryColor, skin.accentColor, p * 0.7f)
        drawCircle(color = color.copy(alpha = alpha), radius = r, center = Offset(ex, ey))
    }
}

private fun DrawScope.drawFlameTongue(
    base: Offset,
    width: Float,
    height: Float,
    sway: Float,
    intensity: Float,
    skin: ComboSkin,
    upward: Boolean,
    outwardSign: Float = 0f,
) {
    val tipX = base.x + sway + outwardSign * height * 0.48f
    val tipY = if (upward) base.y - height else base.y + height
    val halfW = width * 0.5f

    val outerPath = Path().apply {
        moveTo(base.x - halfW, base.y)
        quadraticTo(base.x - halfW * 0.55f + outwardSign * height * 0.25f, base.y - height * 0.55f, tipX, tipY)
        quadraticTo(base.x + halfW * 0.55f + outwardSign * height * 0.25f, base.y - height * 0.55f, base.x + halfW, base.y)
        close()
    }
    drawPath(
        path = outerPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                skin.accentColor.copy(alpha = 0.0f),
                skin.primaryColor.copy(alpha = (0.48f + 0.42f * intensity).coerceAtMost(0.92f)),
                skin.secondaryColor.copy(alpha = (0.62f + 0.30f * intensity).coerceAtMost(0.94f)),
            ),
            startY = tipY,
            endY = base.y,
        ),
    )

    val innerH = height * 0.62f
    val innerTipY = if (upward) base.y - innerH else base.y + innerH
    val innerTipX = base.x + sway * 0.6f + outwardSign * innerH * 0.38f
    val innerPath = Path().apply {
        moveTo(base.x - halfW * 0.48f, base.y)
        quadraticTo(base.x - halfW * 0.18f + outwardSign * innerH * 0.18f, base.y - innerH * 0.55f, innerTipX, innerTipY)
        quadraticTo(base.x + halfW * 0.18f + outwardSign * innerH * 0.18f, base.y - innerH * 0.55f, base.x + halfW * 0.48f, base.y)
        close()
    }
    val coreColor = if (intensity >= 0.72f) Color(0xFFFFF8C4) else skin.accentColor
    drawPath(
        path = innerPath,
        color = coreColor.copy(alpha = (0.40f + 0.52f * intensity).coerceAtMost(0.92f)),
    )
}

private fun DrawScope.drawFrameStorm(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    boxW: Float,
    boxH: Float,
    t: Float,
    intensity: Float,
    combo: Int,
    skin: ComboSkin,
) {
    val arcCount = (3 + combo.coerceAtMost(8)).coerceAtMost(11)
    val jitterScale = 4.dp.toPx() + 9.dp.toPx() * intensity
    for (a in 0 until arcCount) {
        val edge = a % 4
        val phase = t * (3.2f + (a % 3) * 1.1f) + a * 1.7f
        val flicker = (sin(phase * 2.3f) * 0.5f + 0.5f)
        if (flicker < 0.25f && combo < 5) continue

        val segStart: Offset
        val segEnd: Offset
        val normal: Offset
        val startFrac = (0.05f + ((a * 0.29f + sin(phase * 0.4f) * 0.12f) % 0.62f)).coerceIn(0.02f, 0.75f)
        val span = (0.18f + 0.22f * intensity).coerceAtMost(0.45f)
        when (edge) {
            0 -> {
                segStart = Offset(left + startFrac * boxW, top)
                segEnd = Offset((left + (startFrac + span) * boxW).coerceAtMost(right), top)
                normal = Offset(0f, -1f)
            }
            1 -> {
                segStart = Offset(right, top + startFrac * boxH)
                segEnd = Offset(right, (top + (startFrac + span) * boxH).coerceAtMost(bottom))
                normal = Offset(1f, 0f)
            }
            2 -> {
                segStart = Offset(left + startFrac * boxW, bottom)
                segEnd = Offset((left + (startFrac + span) * boxW).coerceAtMost(right), bottom)
                normal = Offset(0f, 1f)
            }
            else -> {
                segStart = Offset(left, top + startFrac * boxH)
                segEnd = Offset(left, (top + (startFrac + span) * boxH).coerceAtMost(bottom))
                normal = Offset(-1f, 0f)
            }
        }
        drawJaggedBolt(segStart, segEnd, normal, jitterScale, phase, skin.primaryColor, skin.accentColor, (0.55f + 0.45f * intensity) * flicker.coerceIn(0.45f, 1f), 2.dp.toPx() + 2.dp.toPx() * intensity)
    }

    // Corner lightning bursts
    val corners = listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
    for ((idx, c) in corners.withIndex()) {
        val pulse = 0.5f + 0.5f * sin(t * 5f + idx * 1.6f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(skin.accentColor.copy(alpha = (0.4f + 0.5f * intensity) * pulse), Color.Transparent),
                center = c,
                radius = 12.dp.toPx() + 18.dp.toPx() * intensity,
            ),
            radius = 12.dp.toPx() + 18.dp.toPx() * intensity,
            center = c,
        )
    }
}

private fun DrawScope.drawJaggedBolt(
    start: Offset,
    end: Offset,
    normal: Offset,
    amplitude: Float,
    seed: Float,
    outerColor: Color,
    coreColor: Color,
    alpha: Float,
    strokeW: Float,
) {
    val steps = 6
    val path = Path().apply {
        moveTo(start.x, start.y)
        for (s in 1 until steps) {
            val f = s.toFloat() / steps
            val baseX = start.x + (end.x - start.x) * f
            val baseY = start.y + (end.y - start.y) * f
            val zig = sin(seed * 3.1f + s * 4.7f) * amplitude
            val out = (0.35f + 0.65f * sin(seed * 2.1f + s * 2.3f)) * amplitude * 0.55f
            lineTo(baseX + normal.x * (zig + out), baseY + normal.y * (zig + out))
        }
        lineTo(end.x, end.y)
    }
    drawPath(path, color = outerColor.copy(alpha = alpha * 0.55f), style = Stroke(width = strokeW * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color = coreColor.copy(alpha = alpha), style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    if (alpha > 0.65f) {
        drawPath(path, color = Color.White.copy(alpha = alpha * 0.75f), style = Stroke(width = strokeW * 0.35f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawFrameNature(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    boxW: Float,
    boxH: Float,
    t: Float,
    intensity: Float,
    combo: Int,
    skin: ComboSkin,
) {
    val sproutCount = (10 + combo * 2).coerceAtMost(28)
    for (i in 0 until sproutCount) {
        val edge = i % 4
        val frac = ((i * 0.37f) % 0.9f) + 0.05f
        val sway = sin(t * 2.2f + i * 1.4f) * (3.dp.toPx() + 4.dp.toPx() * intensity)
        val len = (7.dp.toPx() + 18.dp.toPx() * intensity) * (0.65f + 0.35f * sin(t * 1.8f + i))
        val base: Offset
        val tip: Offset
        when (edge) {
            0 -> {
                base = Offset(left + frac * boxW, top + 2.dp.toPx())
                tip = Offset(base.x + sway, top - len)
            }
            1 -> {
                base = Offset(right - 2.dp.toPx(), top + frac * boxH)
                tip = Offset(right + len, base.y + sway)
            }
            2 -> {
                base = Offset(left + frac * boxW, bottom - 2.dp.toPx())
                tip = Offset(base.x + sway, bottom + len)
            }
            else -> {
                base = Offset(left + 2.dp.toPx(), top + frac * boxH)
                tip = Offset(left - len, base.y + sway)
            }
        }
        val leafPath = Path().apply {
            moveTo(base.x, base.y)
            quadraticTo((base.x + tip.x) * 0.5f - sway * 0.4f, (base.y + tip.y) * 0.5f, tip.x, tip.y)
        }
        drawPath(
            path = leafPath,
            color = lerp(skin.secondaryColor, skin.primaryColor, 0.55f + 0.35f * intensity).copy(alpha = 0.5f + 0.42f * intensity),
            style = Stroke(width = 2.dp.toPx() + 2.dp.toPx() * intensity, cap = StrokeCap.Round),
        )
        drawCircle(
            color = skin.accentColor.copy(alpha = 0.55f + 0.45f * intensity),
            radius = 2.dp.toPx() + 2.5.dp.toPx() * intensity,
            center = tip,
        )
    }

    // Glowing fireflies circling outside the rim
    val flyCount = (6 + combo * 3).coerceAtMost(32)
    for (i in 0 until flyCount) {
        val p = ((t / (2f * PI.toFloat())) * (0.65f + (i % 3) * 0.25f) + i * 0.27f) % 1f
        val perim = p * 4f
        val drift = (4.dp.toPx() + 14.dp.toPx() * intensity) * (0.5f + 0.5f * sin(t * 3f + i * 2.1f))
        val fx: Float
        val fy: Float
        when {
            perim < 1f -> { fx = left + perim * boxW; fy = top - drift }
            perim < 2f -> { fx = right + drift; fy = top + (perim - 1f) * boxH }
            perim < 3f -> { fx = right - (perim - 2f) * boxW; fy = bottom + drift }
            else -> { fx = left - drift; fy = bottom - (perim - 3f) * boxH }
        }
        val glow = 0.45f + 0.55f * sin(t * 4.5f + i * 1.9f)
        drawCircle(
            brush = Brush.radialGradient(listOf(skin.accentColor.copy(alpha = glow), Color.Transparent), Offset(fx, fy), 9.dp.toPx()),
            radius = 9.dp.toPx(),
            center = Offset(fx, fy),
        )
        drawCircle(Color.White.copy(alpha = glow * 0.85f), 1.8.dp.toPx(), Offset(fx, fy))
    }
}

private fun DrawScope.drawFrameNeon(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    boxW: Float,
    boxH: Float,
    t: Float,
    intensity: Float,
    combo: Int,
    skin: ComboSkin,
) {
    val perimeter = 2f * (boxW + boxH)
    val bandCount = (2 + (combo / 2).coerceAtMost(4)).coerceAtMost(6)
    val bandLen = (boxW * (0.28f + 0.25f * intensity))
    for (b in 0 until bandCount) {
        val color = if (b % 2 == 0) skin.primaryColor else skin.secondaryColor
        val headDist = ((t / (2f * PI.toFloat())) * (1.2f + intensity * 1.5f) * perimeter + b * (perimeter / bandCount)) % perimeter
        val steps = 10
        val pts = (0..steps).map { s ->
            val d = (headDist - (s.toFloat() / steps) * bandLen + perimeter) % perimeter
            perimeterPoint(d, left, top, right, bottom, boxW, boxH)
        }
        for (s in 0 until steps) {
            val fade = 1f - s.toFloat() / steps
            drawLine(
                color = color.copy(alpha = fade * (0.55f + 0.45f * intensity)),
                start = pts[s],
                end = pts[s + 1],
                strokeWidth = (3.5.dp.toPx() + 4.5.dp.toPx() * intensity) * fade,
                cap = StrokeCap.Round,
            )
        }
        drawCircle(Color.White.copy(alpha = 0.85f * intensity), 3.dp.toPx() + 2.dp.toPx() * intensity, pts.first())
    }

    // Radiating neon equalizer ticks along top & bottom edges
    val tickCount = (12 + combo * 2).coerceAtMost(28)
    for (i in 0 until tickCount) {
        val frac = (i + 0.5f) / tickCount
        val x = left + frac * boxW
        val amp = (3.dp.toPx() + 14.dp.toPx() * intensity) * (0.3f + 0.7f * sin(t * 5f + i * 1.3f) * sin(t * 5f + i * 1.3f))
        val col = if (i % 2 == 0) skin.primaryColor else skin.secondaryColor
        drawLine(col.copy(alpha = 0.65f + 0.35f * intensity), Offset(x, top), Offset(x, top - amp), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(col.copy(alpha = 0.65f + 0.35f * intensity), Offset(x, bottom), Offset(x, bottom + amp * 0.85f), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawFrameArcane(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    boxW: Float,
    boxH: Float,
    t: Float,
    intensity: Float,
    combo: Int,
    skin: ComboSkin,
) {
    val corners = listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
    val starR = (10.dp.toPx() + 18.dp.toPx() * intensity)
    for ((idx, c) in corners.withIndex()) {
        val pulse = 0.75f + 0.25f * sin(t * 3.5f + idx * 1.5f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(skin.accentColor.copy(alpha = (0.45f + 0.45f * intensity) * pulse), skin.primaryColor.copy(alpha = 0.2f), Color.Transparent),
                center = c,
                radius = starR * 1.5f,
            ),
            radius = starR * 1.5f,
            center = c,
        )
        drawSparkleStar(c, starR * 0.78f * pulse, skin.accentColor.copy(alpha = 0.85f))
    }

    // Orbiting gilded / arcane motes around the board perimeter
    val moteCount = (8 + combo * 3).coerceAtMost(36)
    val perimeter = 2f * (boxW + boxH)
    for (i in 0 until moteCount) {
        val d = ((t / (2f * PI.toFloat())) * (0.45f + intensity * 0.45f) * perimeter + i * (perimeter / moteCount)) % perimeter
        val pt = perimeterPoint(d, left, top, right, bottom, boxW, boxH)
        val bob = sin(t * 3.5f + i * 1.7f) * (3.dp.toPx() + 6.dp.toPx() * intensity)
        val out = Offset(
            x = pt.x + if (pt.x <= left + 1f) -bob else if (pt.x >= right - 1f) bob else 0f,
            y = pt.y + if (pt.y <= top + 1f) -bob else if (pt.y >= bottom - 1f) bob else 0f,
        )
        val sizePx = 2.5.dp.toPx() + 3.dp.toPx() * intensity
        drawSparkleStar(out, sizePx, lerp(skin.primaryColor, skin.accentColor, (i % 3) * 0.4f).copy(alpha = 0.7f + 0.3f * intensity))
    }
}

private fun DrawScope.drawLoveHeartBubble(
    center: Offset,
    heartSize: Float,
    fillColor: Color,
    alpha: Float,
) {
    val bubbleR = heartSize * 1.28f
    drawCircle(
        color = Color(0xFFFFC9E8).copy(alpha = alpha * 0.24f),
        radius = bubbleR,
        center = center,
    )
    drawCircle(
        color = Color.White.copy(alpha = alpha * 0.56f),
        radius = bubbleR,
        center = center,
        style = Stroke(width = 1.4.dp.toPx()),
    )
    val path = Path().apply {
        moveTo(center.x, center.y + heartSize * 0.74f)
        cubicTo(
            center.x - heartSize * 1.12f,
            center.y + heartSize * 0.10f,
            center.x - heartSize * 0.98f,
            center.y - heartSize * 0.86f,
            center.x,
            center.y - heartSize * 0.24f,
        )
        cubicTo(
            center.x + heartSize * 0.98f,
            center.y - heartSize * 0.86f,
            center.x + heartSize * 1.12f,
            center.y + heartSize * 0.10f,
            center.x,
            center.y + heartSize * 0.74f,
        )
        close()
    }
    drawPath(path, color = fillColor.copy(alpha = alpha))
    drawCircle(
        color = Color.White.copy(alpha = alpha * 0.88f),
        radius = (heartSize * 0.19f).coerceAtLeast(1.2f),
        center = Offset(center.x - bubbleR * 0.42f, center.y - bubbleR * 0.38f),
    )
}

private fun DrawScope.drawFrameHearts(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    boxW: Float,
    boxH: Float,
    t: Float,
    intensity: Float,
    combo: Int,
    skin: ComboSkin,
) {
    // Rising glossy love-heart bubbles erupting around all 4 edges of the frame
    val bubbleCount = (10 + combo * 4).coerceAtMost(38)
    for (i in 0 until bubbleCount) {
        val speed = 0.75f + (i % 3) * 0.35f
        val p = ((t / (2f * PI.toFloat())) * speed + i * 0.293f) % 1f
        val side = i % 4
        val sway = sin(t * 2.8f + i * 1.7f) * (5.dp.toPx() + 5.dp.toPx() * intensity)
        val pos = when (side) {
            0 -> Offset(left + ((i * 0.618f) % 1f) * boxW + sway, top - p * (14.dp.toPx() + 26.dp.toPx() * intensity))
            1 -> Offset(left - (3.dp.toPx() + p * 16.dp.toPx() * intensity), top + ((i * 0.382f) % 1f) * boxH - p * 18.dp.toPx() + sway * 0.4f)
            2 -> Offset(right + (3.dp.toPx() + p * 16.dp.toPx() * intensity), top + ((i * 0.713f) % 1f) * boxH - p * 18.dp.toPx() + sway * 0.4f)
            else -> Offset(left + ((i * 0.471f) % 1f) * boxW + sway, bottom + 2.dp.toPx() - p * (10.dp.toPx() + 18.dp.toPx() * intensity))
        }
        val hs = (4.5.dp.toPx() + 6.dp.toPx() * intensity) * (0.70f + (i % 3) * 0.24f)
        val alpha = (1f - p * 0.85f) * (0.58f + 0.42f * intensity)
        val color = when (i % 3) {
            0 -> skin.primaryColor
            1 -> Color(0xFFFF75B8)
            else -> skin.accentColor
        }
        drawLoveHeartBubble(pos, hs, color, alpha.coerceIn(0f, 0.96f))
    }

    // Corner pulsing oversized heart crests
    val corners = listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
    val cornerSize = 8.dp.toPx() + 8.dp.toPx() * intensity
    for ((idx, c) in corners.withIndex()) {
        val pulse = 0.82f + 0.18f * sin(t * 4f + idx * 1.4f)
        drawLoveHeartBubble(c, cornerSize * pulse, skin.primaryColor, 0.65f + 0.30f * intensity)
    }
}

private fun perimeterPoint(d: Float, left: Float, top: Float, right: Float, bottom: Float, boxW: Float, boxH: Float): Offset = when {
    d < boxW -> Offset(left + d, top)
    d < boxW + boxH -> Offset(right, top + (d - boxW))
    d < 2f * boxW + boxH -> Offset(right - (d - boxW - boxH), bottom)
    else -> Offset(left, bottom - (d - 2f * boxW - boxH))
}

/**
 * Draws reactive combo aura / flames / lightning / spores / neon rings directly on a piece.
 * Escalates sharply with combo count so pieces visibly catch fire or surge with power.
 */
fun DrawScope.drawComboPieceReaction(
    center: Offset,
    radius: Float,
    combo: Int,
    skin: ComboSkin,
    animPhase: Float,
    isPlayerPiece: Boolean,
    quality: com.example.ui.GraphicsQuality = com.example.ui.GraphicsQuality.DEFAULT,
) {
    val rawIntensity = comboIntensity(combo)
    if (rawIntensity <= 0f) return
    val intensity = if (isPlayerPiece) rawIntensity else {
        // Enemy pieces reflect the heat softly at high combos (3x+)
        if (combo < 3) return
        rawIntensity * 0.34f
    }

    if (quality == com.example.ui.GraphicsQuality.LOW) {
        drawCircle(
            color = skin.primaryColor.copy(alpha = 0.48f + 0.35f * intensity),
            radius = radius * 1.12f,
            center = center,
            style = Stroke(width = radius * 0.08f),
        )
        return
    }

    val family = skin.style.elementFamily()
    val t = animPhase * 2f * PI.toFloat()
    val pulse = if (quality.enableAmbientAnimations) 0.82f + 0.18f * sin(t * (3f + intensity * 2.5f) + center.x * 0.05f) else 0.92f
    val glowBoost = if (quality.enableSpecularBloom) 1.24f else 1.0f

    // Base glowing corona behind every ignited/charged piece
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                skin.accentColor.copy(alpha = ((0.28f + 0.42f * intensity) * pulse * glowBoost).coerceAtMost(0.95f)),
                skin.primaryColor.copy(alpha = ((0.20f + 0.34f * intensity) * pulse * glowBoost).coerceAtMost(0.88f)),
                Color.Transparent,
            ),
            center = center,
            radius = radius * (1.28f + 0.48f * intensity) * (if (quality.enableSpecularBloom) 1.12f else 1.0f),
        ),
        radius = radius * (1.28f + 0.48f * intensity) * (if (quality.enableSpecularBloom) 1.12f else 1.0f),
        center = center,
    )

    when (family) {
        ComboElementFamily.FIRE -> {
            val tongues = if (isPlayerPiece) (3 + (combo / 2).coerceAtMost(4)).coerceAtMost(7) else 2
            for (i in 0 until tongues) {
                val spread = if (tongues == 1) 0f else (i.toFloat() / (tongues - 1) - 0.5f) * 1.45f
                val bx = center.x + spread * radius * 0.92f
                val by = center.y - radius * 0.35f + (spread * spread) * radius * 0.25f
                val wave = 0.55f + 0.45f * sin(t * 5.2f + i * 2.1f + center.y * 0.03f)
                val fh = radius * (0.42f + 0.88f * intensity) * wave
                val fw = radius * (0.38f + 0.22f * intensity)
                val sway = sin(t * 4.4f + i * 1.7f) * radius * 0.16f
                drawFlameTongue(Offset(bx, by), fw, fh, sway, intensity, skin, upward = true)
            }
            if (isPlayerPiece && combo >= 2) {
                val sparkCount = (combo).coerceAtMost(5)
                for (i in 0 until sparkCount) {
                    val p = ((animPhase * 2.2f) + i * 0.23f + center.x * 0.004f) % 1f
                    val sx = center.x + sin(t * 3f + i * 2.5f) * radius * 0.85f
                    val sy = center.y - p * radius * (1.15f + 0.65f * intensity)
                    drawCircle(
                        color = lerp(skin.primaryColor, Color(0xFFFFF8C4), p).copy(alpha = (1f - p) * intensity),
                        radius = radius * 0.09f * (1f - p * 0.4f),
                        center = Offset(sx, sy),
                    )
                }
            }
        }
        ComboElementFamily.STORM -> {
            val arcs = (2 + (combo / 2).coerceAtMost(3)).coerceAtMost(5)
            for (i in 0 until arcs) {
                val startAng = (t * 2.2f + i * (2f * PI.toFloat() / arcs))
                val endAng = startAng + 0.9f + 0.4f * intensity
                val r = radius * (1.06f + 0.16f * intensity)
                val s = Offset(center.x + cos(startAng) * r, center.y + sin(startAng) * r)
                val e = Offset(center.x + cos(endAng) * r, center.y + sin(endAng) * r)
                val normal = Offset(cos((startAng + endAng) * 0.5f), sin((startAng + endAng) * 0.5f))
                drawJaggedBolt(s, e, normal, radius * (0.14f + 0.16f * intensity), t * 2f + i * 3.1f, skin.primaryColor, skin.accentColor, 0.72f + 0.28f * intensity, 2.dp.toPx())
            }
        }
        ComboElementFamily.NATURE -> {
            val motes = (2 + (combo / 2).coerceAtMost(4)).coerceAtMost(6)
            for (i in 0 until motes) {
                val ang = t * 1.4f + i * (2f * PI.toFloat() / motes)
                val r = radius * (1.08f + 0.22f * intensity * (0.6f + 0.4f * sin(t * 2f + i)))
                val pt = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
                drawCircle(skin.primaryColor.copy(alpha = 0.75f * intensity), radius * 0.14f, pt)
                drawCircle(skin.accentColor.copy(alpha = 0.9f * intensity), radius * 0.065f, pt)
            }
            drawCircle(
                color = skin.primaryColor.copy(alpha = 0.48f * intensity),
                radius = radius * 1.09f,
                center = center,
                style = Stroke(width = radius * 0.08f),
            )
        }
        ComboElementFamily.NEON -> {
            val deg = animPhase * 360f
            rotate(deg, pivot = center) {
                drawArc(
                    color = skin.primaryColor.copy(alpha = 0.85f * intensity),
                    startAngle = 0f,
                    sweepAngle = 110f + 50f * intensity,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 1.16f, center.y - radius * 1.16f),
                    size = Size(radius * 2.32f, radius * 2.32f),
                    style = Stroke(width = radius * 0.09f, cap = StrokeCap.Round),
                )
            }
            rotate(-deg * 1.3f, pivot = center) {
                drawArc(
                    color = skin.secondaryColor.copy(alpha = 0.85f * intensity),
                    startAngle = 180f,
                    sweepAngle = 110f + 50f * intensity,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 1.08f, center.y - radius * 1.08f),
                    size = Size(radius * 2.16f, radius * 2.16f),
                    style = Stroke(width = radius * 0.07f, cap = StrokeCap.Round),
                )
            }
        }
        ComboElementFamily.ARCANE -> {
            val stars = (2 + (combo / 2).coerceAtMost(4)).coerceAtMost(6)
            for (i in 0 until stars) {
                val ang = t * 1.6f + i * (2f * PI.toFloat() / stars)
                val r = radius * (1.12f + 0.14f * intensity)
                val pt = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
                drawSparkleStar(pt, radius * (0.12f + 0.09f * intensity), skin.accentColor.copy(alpha = 0.85f * intensity))
            }
            drawCircle(
                color = skin.primaryColor.copy(alpha = 0.5f * intensity),
                radius = radius * 1.10f,
                center = center,
                style = Stroke(width = radius * 0.06f),
            )
        }
        ComboElementFamily.HEARTS -> {
            val hearts = (2 + (combo / 2).coerceAtMost(4)).coerceAtMost(6)
            for (i in 0 until hearts) {
                val ang = t * 1.55f + i * (2f * PI.toFloat() / hearts)
                val r = radius * (1.10f + 0.18f * intensity * (0.65f + 0.35f * sin(t * 2.5f + i)))
                val pt = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
                val hs = radius * (0.16f + 0.11f * intensity)
                drawLoveHeartBubble(pt, hs, if (i % 2 == 0) skin.primaryColor else Color(0xFFFF88C6), 0.78f + 0.22f * intensity)
            }
            drawCircle(
                color = skin.primaryColor.copy(alpha = 0.52f * intensity),
                radius = radius * 1.12f,
                center = center,
                style = Stroke(width = radius * 0.08f),
            )
        }
    }
}

/**
 * Eye-candy center-board combo burst replacing the old horizontal bar meter.
 * Slams in with shockwave rings, rotating starburst rays, radial elemental particles,
 * oversized glowing combo multiplier, and a bonus score/coin pill directly in the middle
 * of the checkers board. Completely non-blocking to touch input.
 */
@Composable
fun ComboCenterBurstOverlay(
    combo: Int,
    bonusScore: Int,
    bonusCoins: Int,
    pulseKey: Int,
    skin: ComboSkin,
    modifier: Modifier = Modifier,
    playerTag: String? = null,
) {
    if (pulseKey <= 0 || combo <= 0) return

    val progress = remember(pulseKey) { Animatable(0f) }
    val scaleAnim = remember(pulseKey) { Animatable(0.22f) }

    LaunchedEffect(pulseKey) {
        progress.snapTo(0f)
        scaleAnim.snapTo(0.22f)
        progress.animateTo(1f, tween(durationMillis = 1450, easing = LinearEasing))
    }
    LaunchedEffect(pulseKey) {
        scaleAnim.animateTo(1.32f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
        scaleAnim.animateTo(0.96f, tween(durationMillis = 110, easing = FastOutSlowInEasing))
        scaleAnim.animateTo(1.04f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
        scaleAnim.animateTo(1.00f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
    }

    val p = progress.value
    if (p >= 1f) return

    val quality = com.example.ui.LocalGraphicsQuality.current
    val intensity = comboIntensity(combo)
    val family = skin.style.elementFamily()
    val fadeAlpha = when {
        p < 0.08f -> p / 0.08f
        p > 0.72f -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }
    val floatOffsetDp = -36f * (p * p)
    val tiltDeg = when {
        p < 0.16f -> -8f * (1f - p / 0.16f)
        else -> sin((p - 0.16f) * 6f * PI.toFloat()) * 2.5f * (1f - p)
    }
    val baseTitle = comboCalloutTitle(combo, family)
    val title = if (playerTag != null) "$playerTag • $baseTitle" else baseTitle
    val baseRayCount = when {
        combo >= 8 -> 16
        combo >= 5 -> 12
        combo >= 3 -> 10
        else -> 8
    }
    val rayCount = when (quality) {
        com.example.ui.GraphicsQuality.LOW -> 0
        com.example.ui.GraphicsQuality.MEDIUM -> (baseRayCount / 2).coerceAtLeast(4)
        com.example.ui.GraphicsQuality.HIGH -> baseRayCount
        com.example.ui.GraphicsQuality.ULTRA -> (baseRayCount + 4).coerceAtMost(20)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("combo_center_burst"),
        contentAlignment = Alignment.Center,
    ) {
        // Shockwave rings + rotating starburst + elemental particle burst
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f + floatOffsetDp * density * 0.45f)
            val maxR = size.minDimension * (0.42f + 0.16f * intensity)

            // Back radial glow disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        skin.accentColor.copy(alpha = (if (quality.enableSpecularBloom) 0.46f else 0.36f) * fadeAlpha * (0.7f + 0.3f * intensity)),
                        skin.primaryColor.copy(alpha = (if (quality.enableSpecularBloom) 0.34f else 0.26f) * fadeAlpha),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = maxR * 0.78f,
                ),
                radius = maxR * 0.78f,
                center = center,
            )

            // Expanding primary shockwave ring
            val ringProgress = (p * 1.85f).coerceIn(0f, 1f)
            val ringRadius = maxR * (0.18f + 0.85f * ringProgress)
            drawCircle(
                color = skin.accentColor.copy(alpha = (1f - ringProgress) * 0.85f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = (10.dp.toPx() + 8.dp.toPx() * intensity) * (1f - ringProgress * 0.7f)),
            )

            // Secondary lagging wave ring for big combos
            if (combo >= 3) {
                val ring2 = ((p - 0.08f) * 1.85f).coerceIn(0f, 1f)
                if (ring2 > 0f) {
                    drawCircle(
                        color = skin.primaryColor.copy(alpha = (1f - ring2) * 0.75f),
                        radius = maxR * (0.12f + 0.92f * ring2),
                        center = center,
                        style = Stroke(width = 6.dp.toPx() * (1f - ring2 * 0.65f)),
                    )
                }
            }

            // Rotating starburst rays behind the combo emblem
            rotate(degrees = p * (65f + 50f * intensity), pivot = center) {
                for (i in 0 until rayCount) {
                    val ang = i * (2f * PI.toFloat() / rayCount)
                    val len = maxR * (0.48f + 0.32f * intensity) * (if (i % 2 == 0) 1f else 0.72f)
                    val halfAng = 0.075f + 0.02f * intensity
                    val ray = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(center.x + cos(ang - halfAng) * len, center.y + sin(ang - halfAng) * len)
                        lineTo(center.x + cos(ang + halfAng) * len, center.y + sin(ang + halfAng) * len)
                        close()
                    }
                    val col = if (i % 2 == 0) skin.accentColor else skin.primaryColor
                    drawPath(ray, color = col.copy(alpha = 0.24f * fadeAlpha * (0.65f + 0.35f * intensity)))
                }
            }

            // Radial elemental particle burst
            val particleCount = (14 + combo * 3).coerceAtMost(36)
            for (i in 0 until particleCount) {
                val ang = i * (2f * PI.toFloat() / particleCount) + sin(i * 4.3f) * 0.18f
                val distScale = 0.55f + (i % 3) * 0.22f
                val easeOut = 1f - (1f - p) * (1f - p)
                val dist = maxR * distScale * easeOut
                val driftY = if (family == ComboElementFamily.FIRE || family == ComboElementFamily.HEARTS) -p * p * 32.dp.toPx() else p * p * 12.dp.toPx()
                val pt = Offset(center.x + cos(ang) * dist, center.y + sin(ang) * dist + driftY)
                val pr = (3.dp.toPx() + 4.dp.toPx() * intensity) * (1f - p * 0.55f)
                val pColor = when (i % 3) {
                    0 -> Color.White
                    1 -> skin.accentColor
                    else -> skin.primaryColor
                }
                when {
                    family == ComboElementFamily.HEARTS -> drawLoveHeartBubble(pt, pr * 1.35f, if (i % 2 == 0) skin.primaryColor else skin.accentColor, fadeAlpha * 0.94f)
                    family == ComboElementFamily.ARCANE || i % 4 == 0 -> drawSparkleStar(pt, pr * 1.45f, pColor.copy(alpha = fadeAlpha * 0.92f))
                    else -> drawCircle(pColor.copy(alpha = fadeAlpha * 0.92f), pr, pt)
                }
            }
        }

        // Giant sculpted combo readout & bonus pill
        Column(
            modifier = Modifier
                .offset { IntOffset(0, (floatOffsetDp * 1.8f).roundToInt()) }
                .graphicsLayer {
                    val s = scaleAnim.value * (1f + if (p > 0.72f) ((p - 0.72f) / 0.28f) * 0.14f else 0f)
                    scaleX = s
                    scaleY = s
                    rotationZ = tiltDeg
                    alpha = fadeAlpha
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = skin.surfaceColor.copy(alpha = 0.90f),
                border = BorderStroke(1.25.dp, skin.accentColor.copy(alpha = 0.9f)),
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.4.sp,
                    color = skin.accentColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                )
            }

            // Layered high-contrast combo number (thick dark stroke + radiant inner fill)
            Box(contentAlignment = Alignment.Center) {
                val baseSize = (54 + (combo * 2).coerceAtMost(14)).sp
                Text(
                    text = "${combo}×",
                    style = TextStyle(
                        fontSize = baseSize,
                        fontWeight = FontWeight.Black,
                        color = Color.Black.copy(alpha = 0.85f),
                        drawStyle = Stroke(width = 16f, join = StrokeJoin.Round),
                    ),
                )
                Text(
                    text = "${combo}×",
                    style = TextStyle(
                        fontSize = baseSize,
                        fontWeight = FontWeight.Black,
                        color = skin.primaryColor,
                        drawStyle = Stroke(width = 6f, join = StrokeJoin.Round),
                    ),
                )
                Text(
                    text = "${combo}×",
                    style = TextStyle(
                        fontSize = baseSize,
                        fontWeight = FontWeight.Black,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White, skin.accentColor, skin.primaryColor),
                        ),
                    ),
                )
            }

            if (bonusScore > 0 || bonusCoins > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xE6100C14),
                    border = BorderStroke(1.25.dp, skin.primaryColor.copy(alpha = 0.9f)),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (bonusScore > 0) {
                            Text(
                                text = "+$bonusScore PTS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = skin.accentColor,
                            )
                        }
                        if (bonusCoins > 0) {
                            Text(
                                text = "+${bonusCoins}¢",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFE57F),
                            )
                        }
                    }
                }
            }
        }
    }
}
