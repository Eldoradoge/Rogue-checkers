package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.example.game.BoardSkinStyle
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Purely visual (non-intercepting) animated environment overlay rendered over
 * legendary animated board skins.
 *
 * @param livingPhase Smooth 0f..1f long-cycle clock (~11s) for periodic events
 *   such as forest beetles scurrying across, lightning strikes, and ember-moths.
 * @param ambientPhase Smooth 0f..1f short-cycle clock (~3.6s) for continuous
 *   breathing, swaying vines, rain, rising embers, and pulsing magma veins.
 */
@Composable
fun AnimatedBoardThemeOverlay(
    style: BoardSkinStyle,
    livingPhase: Float,
    ambientPhase: Float,
    modifier: Modifier = Modifier,
    isMiniPreview: Boolean = false,
    quality: GraphicsQuality = LocalGraphicsQuality.current,
) {
    if (!style.isAnimatedBoardStyle() || !quality.enableLivingOverlays) return
    Canvas(modifier = modifier.fillMaxSize()) {
        drawAnimatedBoardFrameOverlay(
            style = style,
            livingPhase = livingPhase,
            ambientPhase = ambientPhase,
            isMiniPreview = isMiniPreview || quality == GraphicsQuality.MEDIUM,
        )
        if (quality.enableSpecularBloom) {
            // Soft outer atmospheric bloom accent unique to ULTRA 2.5D
            val auraColor = when (style) {
                BoardSkinStyle.VERDANT_FOREST -> Color(0xFF6EF582)
                BoardSkinStyle.ABYSSAL_TEMPEST -> Color(0xFF56D2FF)
                BoardSkinStyle.EMBER_SANCTUARY -> Color(0xFFFF7A26)
                BoardSkinStyle.YANDERE_HEART -> Color(0xFFFF4DA6)
                BoardSkinStyle.VELVET_BOUDOIR -> Color(0xFFFF75B8)
                BoardSkinStyle.CRIMSON_LACE -> Color(0xFFFF1F8F)
                else -> Color.Transparent
            }
            val pulse = 0.72f + 0.28f * sin(ambientPhase * 2f * PI.toFloat())
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, auraColor.copy(alpha = 0.14f * pulse)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension * 0.72f,
                ),
                size = size,
            )
        }
    }
}

fun BoardSkinStyle.isAnimatedBoardStyle(): Boolean =
    this == BoardSkinStyle.VERDANT_FOREST ||
        this == BoardSkinStyle.ABYSSAL_TEMPEST ||
        this == BoardSkinStyle.EMBER_SANCTUARY ||
        this == BoardSkinStyle.YANDERE_HEART ||
        this == BoardSkinStyle.VELVET_BOUDOIR ||
        this == BoardSkinStyle.CRIMSON_LACE

fun DrawScope.drawAnimatedBoardFrameOverlay(
    style: BoardSkinStyle,
    livingPhase: Float,
    ambientPhase: Float,
    isMiniPreview: Boolean = false,
) {
    when (style) {
        BoardSkinStyle.VERDANT_FOREST -> drawVerdantForestOverlay(livingPhase, ambientPhase, isMiniPreview)
        BoardSkinStyle.ABYSSAL_TEMPEST -> drawAbyssalTempestOverlay(livingPhase, ambientPhase, isMiniPreview)
        BoardSkinStyle.EMBER_SANCTUARY -> drawEmberSanctuaryOverlay(livingPhase, ambientPhase, isMiniPreview)
        BoardSkinStyle.YANDERE_HEART -> drawYandereHeartOverlay(livingPhase, ambientPhase, isMiniPreview)
        BoardSkinStyle.VELVET_BOUDOIR -> drawVelvetBoudoirOverlay(livingPhase, ambientPhase, isMiniPreview)
        BoardSkinStyle.CRIMSON_LACE -> drawCrimsonLaceOverlay(livingPhase, ambientPhase, isMiniPreview)
        else -> Unit
    }
}

// ---------------------------------------------------------------------------
// 1. VERDANT OVERGROWTH — Living vines, sprouting leaves, fireflies & beetles
// ---------------------------------------------------------------------------

private fun DrawScope.drawVerdantForestOverlay(
    livingPhase: Float,
    ambientPhase: Float,
    isMiniPreview: Boolean,
) {
    val w = size.width
    val h = size.height
    val unit = minOf(w, h)
    val sway = sin(ambientPhase * 2f * PI).toFloat()
    val swayAlt = cos(ambientPhase * 2f * PI).toFloat()
    // Slow breathing growth wave (0.68..1.0) so tendrils appear to creep forward and curl back
    val growth = 0.72f + 0.28f * (0.5f + 0.5f * sin(livingPhase * 2f * PI - 0.6f).toFloat())
    val vineStroke = (unit * if (isMiniPreview) 0.032f else 0.015f).coerceAtLeast(1.8f)

    // Soft mossy vignette hugging the border
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color(0xFF285E24).copy(alpha = 0.22f)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = unit * 0.74f,
        ),
        size = size,
    )

    // 8 living vines creeping inward along edges from all 4 corners
    drawCreepingVine(
        start = Offset(0f, unit * 0.02f),
        end = Offset(w * 0.44f * growth, unit * (0.04f + 0.018f * sway)),
        ctrl = Offset(w * 0.20f, unit * (0.085f + 0.024f * swayAlt)),
        strokeW = vineStroke,
        leaves = if (isMiniPreview) 3 else 5,
        leafScale = unit * if (isMiniPreview) 0.042f else 0.023f,
        sway = sway,
    )
    drawCreepingVine(
        start = Offset(unit * 0.02f, 0f),
        end = Offset(unit * (0.045f + 0.016f * swayAlt), h * 0.40f * growth),
        ctrl = Offset(unit * (0.088f + 0.02f * sway), h * 0.19f),
        strokeW = vineStroke,
        leaves = if (isMiniPreview) 3 else 5,
        leafScale = unit * if (isMiniPreview) 0.04f else 0.022f,
        sway = swayAlt,
    )

    // Top-right corner vines
    drawCreepingVine(
        start = Offset(w, unit * 0.02f),
        end = Offset(w * (1f - 0.38f * growth), unit * (0.042f - 0.016f * swayAlt)),
        ctrl = Offset(w * 0.80f, unit * (0.078f + 0.02f * sway)),
        strokeW = vineStroke * 0.92f,
        leaves = if (isMiniPreview) 3 else 5,
        leafScale = unit * if (isMiniPreview) 0.04f else 0.022f,
        sway = -sway,
    )
    drawCreepingVine(
        start = Offset(w - unit * 0.02f, 0f),
        end = Offset(w - unit * (0.042f + 0.015f * sway), h * 0.34f * growth),
        ctrl = Offset(w - unit * (0.085f + 0.02f * swayAlt), h * 0.17f),
        strokeW = vineStroke * 0.9f,
        leaves = if (isMiniPreview) 2 else 4,
        leafScale = unit * if (isMiniPreview) 0.038f else 0.021f,
        sway = sway,
    )

    // Bottom-left corner vines
    drawCreepingVine(
        start = Offset(0f, h - unit * 0.02f),
        end = Offset(w * 0.36f * growth, h - unit * (0.04f + 0.014f * sway)),
        ctrl = Offset(w * 0.18f, h - unit * (0.085f + 0.02f * swayAlt)),
        strokeW = vineStroke * 0.9f,
        leaves = if (isMiniPreview) 2 else 4,
        leafScale = unit * if (isMiniPreview) 0.038f else 0.021f,
        sway = swayAlt,
    )
    drawCreepingVine(
        start = Offset(unit * 0.02f, h),
        end = Offset(unit * (0.045f + 0.015f * sway), h * (1f - 0.36f * growth)),
        ctrl = Offset(unit * (0.086f + 0.018f * swayAlt), h * 0.82f),
        strokeW = vineStroke * 0.92f,
        leaves = if (isMiniPreview) 3 else 5,
        leafScale = unit * if (isMiniPreview) 0.04f else 0.022f,
        sway = -swayAlt,
    )

    // Bottom-right corner vines
    drawCreepingVine(
        start = Offset(w, h - unit * 0.02f),
        end = Offset(w * (1f - 0.44f * growth), h - unit * (0.042f + 0.016f * swayAlt)),
        ctrl = Offset(w * 0.78f, h - unit * (0.09f + 0.02f * sway)),
        strokeW = vineStroke,
        leaves = if (isMiniPreview) 3 else 5,
        leafScale = unit * if (isMiniPreview) 0.042f else 0.023f,
        sway = sway,
    )
    drawCreepingVine(
        start = Offset(w - unit * 0.02f, h),
        end = Offset(w - unit * (0.045f + 0.014f * swayAlt), h * (1f - 0.38f * growth)),
        ctrl = Offset(w - unit * (0.085f + 0.018f * sway), h * 0.80f),
        strokeW = vineStroke * 0.94f,
        leaves = if (isMiniPreview) 3 else 5,
        leafScale = unit * if (isMiniPreview) 0.04f else 0.022f,
        sway = -sway,
    )

    // Floating warm golden-lime fireflies
    val fireflyCount = if (isMiniPreview) 4 else 8
    for (i in 0 until fireflyCount) {
        val phaseOffset = i * 0.137f
        val angle = (ambientPhase + phaseOffset) * 2f * PI
        val baseX = ((i * 0.29f + 0.11f) % 0.84f) + 0.08f
        val baseY = ((i * 0.41f + 0.14f) % 0.80f) + 0.10f
        val fx = w * baseX + cos(angle).toFloat() * unit * 0.032f
        val fy = h * baseY + sin(angle * 1.4).toFloat() * unit * 0.028f
        val glow = (0.35f + 0.65f * (0.5f + 0.5f * sin(angle * 2.0 + i).toFloat()))
        val r = unit * if (isMiniPreview) 0.028f else 0.015f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFD8FF7A).copy(alpha = 0.72f * glow),
                    Color(0xFF7BE36D).copy(alpha = 0.24f * glow),
                    Color.Transparent,
                ),
                center = Offset(fx, fy),
                radius = r * 2.4f,
            ),
            radius = r * 2.4f,
            center = Offset(fx, fy),
        )
        drawCircle(
            color = Color(0xFFF6FFD1).copy(alpha = 0.92f * glow),
            radius = r * 0.55f,
            center = Offset(fx, fy),
        )
    }

    // Periodic forest insects/beetles scurrying across the board
    val bugSize = unit * if (isMiniPreview) 0.048f else 0.028f
    // Beetle 1: emerald jewel scarab crossing left-to-right near top half during 0.08..0.34
    if (livingPhase in 0.08f..0.34f) {
        val t = (livingPhase - 0.08f) / 0.26f
        val p0 = Offset(-bugSize * 1.4f, h * 0.28f)
        val p1 = Offset(w * 0.36f, h * 0.16f)
        val p2 = Offset(w * 0.70f, h * 0.44f)
        val p3 = Offset(w + bugSize * 1.4f, h * 0.32f)
        drawForestInsect(p0, p1, p2, p3, t, bugSize, Color(0xFF2FA86E), Color(0xFF8CFFAE), ambientPhase)
    }
    // Beetle 2: amber stag-beetle crossing bottom-right to top-left during 0.45..0.71
    if (livingPhase in 0.45f..0.71f) {
        val t = (livingPhase - 0.45f) / 0.26f
        val p0 = Offset(w * 0.86f, h + bugSize * 1.4f)
        val p1 = Offset(w * 0.64f, h * 0.62f)
        val p2 = Offset(w * 0.30f, h * 0.54f)
        val p3 = Offset(-bugSize * 1.4f, h * 0.22f)
        drawForestInsect(p0, p1, p2, p3, t, bugSize * 0.92f, Color(0xFFC47A2A), Color(0xFFFFD878), ambientPhase)
    }
    // Beetle 3: tiny golden ladybug darting across bottom border during 0.76..0.94
    if (!isMiniPreview && livingPhase in 0.76f..0.94f) {
        val t = (livingPhase - 0.76f) / 0.18f
        val p0 = Offset(w * 0.14f, h + bugSize)
        val p1 = Offset(w * 0.42f, h * 0.74f)
        val p2 = Offset(w * 0.78f, h * 0.86f)
        val p3 = Offset(w + bugSize * 1.2f, h * 0.68f)
        drawForestInsect(p0, p1, p2, p3, t, bugSize * 0.78f, Color(0xFFD9B23B), Color(0xFF2D1E0A), ambientPhase)
    }
}

private fun DrawScope.drawCreepingVine(
    start: Offset,
    end: Offset,
    ctrl: Offset,
    strokeW: Float,
    leaves: Int,
    leafScale: Float,
    sway: Float,
) {
    val vinePath = Path().apply {
        moveTo(start.x, start.y)
        quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
    }
    // Shadow behind vine for grounded depth
    drawPath(
        path = vinePath,
        color = Color.Black.copy(alpha = 0.42f),
        style = Stroke(width = strokeW * 1.65f, cap = StrokeCap.Round),
    )
    // Dark woody stem
    drawPath(
        path = vinePath,
        color = Color(0xFF1F471E),
        style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round),
    )
    // Bright sunlit moss-green vine ridge
    drawPath(
        path = vinePath,
        color = Color(0xFF63BA52).copy(alpha = 0.90f),
        style = Stroke(width = strokeW * 0.48f, cap = StrokeCap.Round),
    )

    // Sprouting leaves alternating along the curve
    for (i in 1..leaves) {
        val t = i.toFloat() / (leaves + 0.55f)
        val pt = quadPoint(start, ctrl, end, t)
        val tan = quadTangent(start, ctrl, end, t)
        val baseDeg = atan2(tan.y, tan.x) * (180f / PI.toFloat())
        val side = if (i % 2 == 0) 1f else -1f
        val leafAngle = baseDeg + side * (52f + sway * 9f)
        val sizeFactor = 1f - t * 0.30f
        drawSproutLeaf(pt, leafScale * sizeFactor, leafAngle, if (i % 3 == 0) Color(0xFF9EE864) else Color(0xFF4CA844))
    }

    // Small curling tendril bud at the vine tip
    val tipTan = quadTangent(start, ctrl, end, 1f)
    val tipAngle = atan2(tipTan.y, tipTan.x) * (180f / PI.toFloat())
    drawSproutLeaf(end, leafScale * 0.72f, tipAngle + sway * 14f, Color(0xFFA8F274))
}

private fun DrawScope.drawSproutLeaf(
    origin: Offset,
    length: Float,
    angleDeg: Float,
    color: Color,
) {
    val width = length * 0.56f
    rotate(degrees = angleDeg, pivot = origin) {
        val leaf = Path().apply {
            moveTo(origin.x, origin.y)
            quadraticTo(origin.x + length * 0.45f, origin.y - width, origin.x + length, origin.y)
            quadraticTo(origin.x + length * 0.45f, origin.y + width, origin.x, origin.y)
            close()
        }
        drawPath(leaf, color = Color.Black.copy(alpha = 0.30f))
        drawPath(
            path = leaf,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF285E24), color, Color(0xFFCBFF8C).copy(alpha = 0.85f)),
                start = origin,
                end = Offset(origin.x + length, origin.y),
            ),
        )
        drawLine(
            color = Color(0xFFDCFFB0).copy(alpha = 0.55f),
            start = origin,
            end = Offset(origin.x + length * 0.78f, origin.y),
            strokeWidth = (length * 0.08f).coerceAtLeast(0.8f),
        )
    }
}

private fun DrawScope.drawForestInsect(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    t: Float,
    bugRadius: Float,
    shellColor: Color,
    highlightColor: Color,
    ambientPhase: Float,
) {
    val pos = cubicPoint(p0, p1, p2, p3, t)
    val tan = cubicTangent(p0, p1, p2, p3, t)
    val headingDeg = atan2(tan.y, tan.x) * (180f / PI.toFloat())
    val legWiggle = sin(ambientPhase * 40f * PI).toFloat() * bugRadius * 0.24f

    rotate(degrees = headingDeg, pivot = pos) {
        // Soft ground contact shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.44f),
            topLeft = Offset(pos.x - bugRadius * 0.95f, pos.y - bugRadius * 0.56f + bugRadius * 0.26f),
            size = Size(bugRadius * 1.9f, bugRadius * 1.25f),
        )

        // 6 animated scurrying legs
        val legStroke = (bugRadius * 0.16f).coerceAtLeast(1.0f)
        for (i in -1..1) {
            val lx = pos.x + i * bugRadius * 0.45f
            val wig = if (i == 0) -legWiggle else legWiggle
            drawLine(Color(0xFF152414), Offset(lx, pos.y - bugRadius * 0.42f), Offset(lx + wig, pos.y - bugRadius * 1.15f), legStroke, StrokeCap.Round)
            drawLine(Color(0xFF152414), Offset(lx, pos.y + bugRadius * 0.42f), Offset(lx - wig, pos.y + bugRadius * 1.15f), legStroke, StrokeCap.Round)
        }

        // Delicate antennae
        val headX = pos.x + bugRadius * 0.92f
        drawLine(Color(0xFF1A2916), Offset(headX, pos.y - bugRadius * 0.16f), Offset(headX + bugRadius * 0.55f, pos.y - bugRadius * 0.50f + legWiggle * 0.4f), legStroke * 0.85f, StrokeCap.Round)
        drawLine(Color(0xFF1A2916), Offset(headX, pos.y + bugRadius * 0.16f), Offset(headX + bugRadius * 0.55f, pos.y + bugRadius * 0.50f - legWiggle * 0.4f), legStroke * 0.85f, StrokeCap.Round)

        // Oval iridescent beetle carapace
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(highlightColor, shellColor, Color(0xFF101C12)),
                center = Offset(pos.x - bugRadius * 0.18f, pos.y - bugRadius * 0.24f),
                radius = bugRadius * 1.25f,
            ),
            topLeft = Offset(pos.x - bugRadius * 0.95f, pos.y - bugRadius * 0.65f),
            size = Size(bugRadius * 1.9f, bugRadius * 1.3f),
        )
        // Wing-case center seam + glossy highlight dot
        drawLine(
            color = Color.Black.copy(alpha = 0.55f),
            start = Offset(pos.x - bugRadius * 0.90f, pos.y),
            end = Offset(pos.x + bugRadius * 0.58f, pos.y),
            strokeWidth = (bugRadius * 0.10f).coerceAtLeast(0.8f),
        )
        drawCircle(highlightColor.copy(alpha = 0.85f), bugRadius * 0.20f, Offset(pos.x + bugRadius * 0.16f, pos.y - bugRadius * 0.22f))
        // Head capsule
        drawCircle(Color(0xFF162418), bugRadius * 0.34f, Offset(pos.x + bugRadius * 0.86f, pos.y))
    }
}

// ---------------------------------------------------------------------------
// 2. ABYSSAL TEMPEST — Tide crests, rain streaks, lightning arcs & wisps
// ---------------------------------------------------------------------------

private fun DrawScope.drawAbyssalTempestOverlay(
    livingPhase: Float,
    ambientPhase: Float,
    isMiniPreview: Boolean,
) {
    val w = size.width
    val h = size.height
    val unit = minOf(w, h)
    val waveShift = ambientPhase * 2f * PI.toFloat()

    // Rolling bioluminescent foam wave along top and bottom borders
    val topWave = Path().apply {
        moveTo(0f, 0f)
        val steps = 10
        for (i in 0..steps) {
            val x = w * i / steps
            val y = unit * (0.025f + 0.015f * sin(waveShift + i * 0.9f))
            lineTo(x, y)
        }
        lineTo(w, 0f)
        close()
    }
    drawPath(topWave, color = Color(0xFF56D2FF).copy(alpha = 0.24f))

    val bottomWave = Path().apply {
        moveTo(0f, h)
        val steps = 10
        for (i in 0..steps) {
            val x = w * i / steps
            val y = h - unit * (0.025f + 0.015f * cos(waveShift + i * 0.9f))
            lineTo(x, y)
        }
        lineTo(w, h)
        close()
    }
    drawPath(bottomWave, color = Color(0xFF56D2FF).copy(alpha = 0.24f))

    // Slanted falling rain streaks
    val rainCount = if (isMiniPreview) 8 else 18
    val rainLen = unit * if (isMiniPreview) 0.14f else 0.08f
    val rainStroke = if (isMiniPreview) 1.2f else 1.5f
    for (i in 0 until rainCount) {
        val progress = (ambientPhase * 2.2f + i * 0.173f) % 1f
        val startX = ((i * 0.37f) % 1.15f) * w - progress * w * 0.22f
        val startY = progress * (h + rainLen) - rainLen
        drawLine(
            color = Color(0xFFB3F2FF).copy(alpha = 0.24f),
            start = Offset(startX, startY),
            end = Offset(startX - rainLen * 0.32f, startY + rainLen),
            strokeWidth = rainStroke,
            cap = StrokeCap.Round,
        )
    }

    // Drifting bioluminescent deep-sea wisps
    val wispCount = if (isMiniPreview) 3 else 5
    for (i in 0 until wispCount) {
        val p = (livingPhase + i * 0.21f) % 1f
        val wx = w * p
        val wy = h * (0.18f + 0.64f * ((i * 0.33f) % 1f)) + sin(waveShift + i * 2f) * unit * 0.025f
        val r = unit * if (isMiniPreview) 0.045f else 0.026f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF8EF4FF).copy(alpha = 0.42f), Color.Transparent),
                center = Offset(wx, wy),
                radius = r * 2f,
            ),
            radius = r * 2f,
            center = Offset(wx, wy),
        )
    }

    // Periodic forked sapphire lightning flash across board corners
    val flashWindowA = if (livingPhase in 0.22f..0.28f) 1f - ((livingPhase - 0.22f) / 0.06f) else 0f
    val flashWindowB = if (livingPhase in 0.68f..0.73f) 1f - ((livingPhase - 0.68f) / 0.05f) else 0f
    val flashAlpha = maxOf(flashWindowA, flashWindowB)
    if (flashAlpha > 0.02f) {
        val bolt = Path().apply {
            if (flashWindowA >= flashWindowB) {
                moveTo(w * 0.14f, 0f)
                lineTo(w * 0.28f, h * 0.22f)
                lineTo(w * 0.22f, h * 0.34f)
                lineTo(w * 0.42f, h * 0.62f)
                lineTo(w * 0.34f, h * 0.72f)
            } else {
                moveTo(w * 0.84f, 0f)
                lineTo(w * 0.70f, h * 0.24f)
                lineTo(w * 0.76f, h * 0.38f)
                lineTo(w * 0.56f, h * 0.66f)
            }
        }
        drawRect(color = Color(0xFF7BE3FF).copy(alpha = 0.16f * flashAlpha), size = size)
        drawPath(bolt, color = Color(0xFF4FC3F7).copy(alpha = 0.65f * flashAlpha), style = Stroke(width = unit * 0.026f, join = StrokeJoin.Round, cap = StrokeCap.Round))
        drawPath(bolt, color = Color(0xFFE6FAFF).copy(alpha = 0.95f * flashAlpha), style = Stroke(width = unit * 0.008f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }
}

// ---------------------------------------------------------------------------
// 3. EMBER SANCTUARY — Flowing magma veins, rising cinders & ember-moths
// ---------------------------------------------------------------------------

private fun DrawScope.drawEmberSanctuaryOverlay(
    livingPhase: Float,
    ambientPhase: Float,
    isMiniPreview: Boolean,
) {
    val w = size.width
    val h = size.height
    val unit = minOf(w, h)
    val pulse = 0.55f + 0.45f * sin(ambientPhase * 2f * PI).toFloat()

    // Pulsing molten magma glow rim around the frame edges
    val rimW = (unit * if (isMiniPreview) 0.036f else 0.016f).coerceAtLeast(1.8f)
    drawRect(
        color = Color(0xFFFF4F1A).copy(alpha = 0.38f * pulse),
        topLeft = Offset(rimW * 0.5f, rimW * 0.5f),
        size = Size(w - rimW, h - rimW),
        style = Stroke(width = rimW * 1.4f),
    )
    drawRect(
        color = Color(0xFFFFD063).copy(alpha = 0.52f * pulse),
        topLeft = Offset(rimW * 0.5f, rimW * 0.5f),
        size = Size(w - rimW, h - rimW),
        style = Stroke(width = rimW * 0.45f),
    )

    // Rising glowing ember sparks drifting upward across the sanctuary
    val sparkCount = if (isMiniPreview) 6 else 14
    for (i in 0 until sparkCount) {
        val life = (ambientPhase + i * 0.097f) % 1f
        val xBase = ((i * 0.31f + 0.07f) % 0.88f) + 0.06f
        val sx = w * xBase + sin(life * 4f * PI + i).toFloat() * unit * 0.024f
        val sy = h * (1.05f - life * 1.12f)
        val alpha = sin(life * PI).toFloat().coerceIn(0f, 1f)
        val r = unit * if (isMiniPreview) 0.022f else 0.010f
        drawCircle(
            color = Color(0xFFFF6E24).copy(alpha = 0.72f * alpha),
            radius = r * 1.8f,
            center = Offset(sx, sy),
        )
        drawCircle(
            color = Color(0xFFFFF099).copy(alpha = 0.92f * alpha),
            radius = r * 0.65f,
            center = Offset(sx, sy),
        )
    }

    // Periodic fiery ember-moth streaking diagonally across the board
    if (livingPhase in 0.14f..0.40f) {
        val t = (livingPhase - 0.14f) / 0.26f
        val p0 = Offset(-unit * 0.06f, h * 0.82f)
        val p1 = Offset(w * 0.30f, h * 0.56f)
        val p2 = Offset(w * 0.66f, h * 0.36f)
        val p3 = Offset(w + unit * 0.06f, h * 0.14f)
        val mothPos = cubicPoint(p0, p1, p2, p3, t)
        val mothTan = cubicTangent(p0, p1, p2, p3, t)
        val angle = atan2(mothTan.y, mothTan.x) * (180f / PI.toFloat())
        val flap = 0.45f + 0.55f * sin(ambientPhase * 32f * PI).toFloat().let { if (it < 0f) -it else it }
        val ms = unit * if (isMiniPreview) 0.062f else 0.036f

        // Warm ember wake trail
        for (k in 1..4) {
            val tt = (t - k * 0.045f).coerceAtLeast(0f)
            val tp = cubicPoint(p0, p1, p2, p3, tt)
            drawCircle(
                color = Color(0xFFFF8830).copy(alpha = (0.48f - k * 0.10f).coerceAtLeast(0f)),
                radius = ms * (0.48f - k * 0.08f).coerceAtLeast(0.1f),
                center = tp,
            )
        }

        rotate(degrees = angle, pivot = mothPos) {
            val wingSpread = ms * 1.15f * flap
            val leftWing = Path().apply {
                moveTo(mothPos.x, mothPos.y)
                quadraticTo(mothPos.x - ms * 0.4f, mothPos.y - wingSpread, mothPos.x - ms * 1.05f, mothPos.y - wingSpread * 0.5f)
                lineTo(mothPos.x - ms * 0.32f, mothPos.y)
                close()
            }
            val rightWing = Path().apply {
                moveTo(mothPos.x, mothPos.y)
                quadraticTo(mothPos.x - ms * 0.4f, mothPos.y + wingSpread, mothPos.x - ms * 1.05f, mothPos.y + wingSpread * 0.5f)
                lineTo(mothPos.x - ms * 0.32f, mothPos.y)
                close()
            }
            drawPath(leftWing, color = Color(0xFFFF8C2B).copy(alpha = 0.90f))
            drawPath(rightWing, color = Color(0xFFFF8C2B).copy(alpha = 0.90f))
            drawCircle(Color(0xFFFFF4AD), ms * 0.30f, mothPos)
        }
    }
}

// ---------------------------------------------------------------------------
// 4. YANDERE HEART — Floating glossy pink love-heart bubbles & blush sparkles
// ---------------------------------------------------------------------------

private fun DrawScope.drawYandereHeartOverlay(
    livingPhase: Float,
    ambientPhase: Float,
    isMiniPreview: Boolean,
) {
    val w = size.width
    val h = size.height
    val t = ambientPhase * 2f * PI.toFloat()

    // Soft pulsing neon-magenta vignette framing the board edges
    val pulse = 0.55f + 0.45f * sin(t * 2f)
    drawRect(
        color = Color(0xFFFF2E93).copy(alpha = 0.22f * pulse),
        style = Stroke(width = if (isMiniPreview) 5f else 12f),
    )

    val count = if (isMiniPreview) 10 else 20
    for (i in 0 until count) {
        val speed = 0.7f + (i % 3) * 0.32f
        val p = (livingPhase * speed * 2f + i * 0.193f) % 1f
        val baseX = ((i * 0.618f) % 0.88f + 0.06f) * w
        val sway = sin(t * 1.8f + i * 2.1f) * (if (isMiniPreview) 6f else 18f)
        val x = baseX + sway
        val y = h * (1.06f - p * 1.16f)
        val hs = (if (isMiniPreview) 6f else 13f) * (0.75f + (i % 3) * 0.28f)
        val alpha = (sin(p * PI.toFloat())).coerceIn(0f, 1f) * 0.72f

        // Glossy bubble halo
        drawCircle(
            color = Color(0xFFFFB8E0).copy(alpha = alpha * 0.22f),
            radius = hs * 1.25f,
            center = Offset(x, y),
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.48f),
            radius = hs * 1.25f,
            center = Offset(x, y),
            style = Stroke(width = if (isMiniPreview) 1f else 1.8f),
        )

        val heart = Path().apply {
            moveTo(x, y + hs * 0.74f)
            cubicTo(x - hs * 1.1f, y + hs * 0.08f, x - hs * 0.98f, y - hs * 0.84f, x, y - hs * 0.24f)
            cubicTo(x + hs * 0.98f, y - hs * 0.84f, x + hs * 1.1f, y + hs * 0.08f, x, y + hs * 0.74f)
            close()
        }
        val fill = when (i % 3) {
            0 -> Color(0xFFFF2E93)
            1 -> Color(0xFFFF75B8)
            else -> Color(0xFFFFC2E5)
        }
        drawPath(heart, color = fill.copy(alpha = alpha))
        // Tiny specular highlight dot inside bubble
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.85f),
            radius = hs * 0.18f,
            center = Offset(x - hs * 0.42f, y - hs * 0.42f),
        )
    }
}

// ---------------------------------------------------------------------------
// 5. VELVET BOUDOIR & CRIMSON LACE — Drifting rose petals, silk sheen & pulse
// ---------------------------------------------------------------------------

private fun DrawScope.drawVelvetBoudoirOverlay(
    livingPhase: Float,
    ambientPhase: Float,
    isMiniPreview: Boolean,
) {
    val w = size.width
    val h = size.height
    // Sweeping satin silk light ribbon
    val sheenX = (ambientPhase * 1.6f - 0.3f) * w
    drawLine(
        color = Color(0xFFFFE4F2).copy(alpha = 0.14f),
        start = Offset(sheenX - h * 0.25f, 0f),
        end = Offset(sheenX + h * 0.25f, h),
        strokeWidth = if (isMiniPreview) 16f else 38f,
    )
    // Gently drifting crimson & sakura rose petals
    val petalCount = if (isMiniPreview) 5 else 11
    for (i in 0 until petalCount) {
        val p = (livingPhase + i * 0.17f) % 1f
        val x = w * (((i * 0.23f + 0.08f) % 0.88f) + 0.06f) + sin((p * 2f * PI + i).toDouble()).toFloat() * (if (isMiniPreview) 6f else 18f)
        val y = h * (-0.08f + p * 1.16f)
        val ps = (if (isMiniPreview) 4.5f else 9.5f) * (0.8f + (i % 3) * 0.22f)
        val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.65f
        val color = if (i % 2 == 0) Color(0xFFFF4D8D) else Color(0xFFFFB8D6)
        val petal = Path().apply {
            moveTo(x, y - ps)
            cubicTo(x + ps * 1.0f, y - ps * 0.3f, x + ps * 0.7f, y + ps * 0.9f, x, y + ps)
            cubicTo(x - ps * 0.7f, y + ps * 0.9f, x - ps * 1.0f, y - ps * 0.3f, x, y - ps)
            close()
        }
        drawPath(petal, color = color.copy(alpha = alpha))
    }
}

private fun DrawScope.drawCrimsonLaceOverlay(
    livingPhase: Float,
    ambientPhase: Float,
    isMiniPreview: Boolean,
) {
    val w = size.width
    val h = size.height
    val pulse = 0.5f + 0.5f * sin(ambientPhase * 4f * PI.toFloat())
    // Soft ruby heartbeat border vignette
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color(0xFFFF1F8F).copy(alpha = 0.08f + 0.14f * pulse)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxOf(w, h) * 0.70f,
        ),
        size = size,
    )
    // Floating translucent heart-sparks drifting lazily upward
    drawYandereHeartOverlay(livingPhase = livingPhase, ambientPhase = ambientPhase, isMiniPreview = isMiniPreview)
}

// ---------------------------------------------------------------------------
// Curve helpers
// ---------------------------------------------------------------------------

private fun quadPoint(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y,
    )
}

private fun quadTangent(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = 2f * u * (p1.x - p0.x) + 2f * t * (p2.x - p1.x),
        y = 2f * u * (p1.y - p0.y) + 2f * t * (p2.y - p1.y),
    )
}

private fun cubicPoint(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * u * p0.x + 3f * u * u * t * p1.x + 3f * u * t * t * p2.x + t * t * t * p3.x,
        y = u * u * u * p0.y + 3f * u * u * t * p1.y + 3f * u * t * t * p2.y + t * t * t * p3.y,
    )
}

private fun cubicTangent(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = 3f * u * u * (p1.x - p0.x) + 6f * u * t * (p2.x - p1.x) + 3f * t * t * (p3.x - p2.x),
        y = 3f * u * u * (p1.y - p0.y) + 6f * u * t * (p2.y - p1.y) + 3f * t * t * (p3.y - p2.y),
    )
}
