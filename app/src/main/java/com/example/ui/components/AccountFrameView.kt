package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.AccountFrame
import com.example.game.AccountFrameStyle
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.ObsidianNight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders an ornamental (and optionally animated) metallic Account Frame around any circular avatar content.
 * Respects LocalGraphicsQuality so low-spec devices remain silky smooth.
 */
@Composable
fun AccountAvatarFrame(
    frame: AccountFrame,
    avatarSize: Dp,
    modifier: Modifier = Modifier,
    framePadding: Dp = (avatarSize * 0.14f).coerceAtLeast(4.dp),
    content: @Composable () -> Unit,
) {
    val quality = LocalGraphicsQuality.current
    val shouldAnimate = frame.isAnimated && quality.enableAmbientAnimations
    val phase = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "accountFramePhase")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "accountFrameRotation",
        )
        p
    } else {
        0.15f
    }

    val outerSize = avatarSize + framePadding * 2

    Box(
        modifier = modifier.size(outerSize),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle ambient halo behind the frame
        Canvas(modifier = Modifier.size(outerSize)) {
            drawFrameUnderlay(frame, phase)
        }

        // Clipped circular avatar content
        Box(
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(ObsidianNight),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }

        // Foreground metallic bezel + ornaments
        Canvas(modifier = Modifier.size(outerSize)) {
            drawFrameOverlay(frame, phase, innerRadiusFraction = avatarSize / outerSize)
        }
    }
}

private fun DrawScope.drawFrameUnderlay(frame: AccountFrame, phase: Float) {
    val radius = size.minDimension / 2f
    val pulse = 0.72f + 0.28f * sin(phase * 2f * PI.toFloat())
    val glowAlpha = when (frame.style) {
        AccountFrameStyle.IRON_DEFAULT -> 0.16f
        AccountFrameStyle.LAUREL_GOLD -> 0.24f
        else -> 0.34f * pulse
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(frame.primaryColor.copy(alpha = glowAlpha), Color.Transparent),
            center = center,
            radius = radius * 1.04f,
        ),
        radius = radius * 1.04f,
        center = center,
    )
}

private fun DrawScope.drawFrameOverlay(
    frame: AccountFrame,
    phase: Float,
    innerRadiusFraction: Float,
) {
    val outerRadius = size.minDimension / 2f
    val innerRadius = outerRadius * innerRadiusFraction
    val ringRadius = (outerRadius + innerRadius) / 2f
    val ringWidth = (outerRadius - innerRadius).coerceAtLeast(2f) * 0.56f
    val deg = phase * 360f

    val ringColors = when (frame.style) {
        AccountFrameStyle.ETERNAL_PRISM -> listOf(
            frame.primaryColor,
            frame.accentColor,
            frame.secondaryColor,
            frame.primaryColor,
        )
        AccountFrameStyle.YANDERE_HEART_FRAME,
        AccountFrameStyle.VELVET_LACE_FRAME,
        AccountFrameStyle.KISS_MARK_FRAME,
        -> listOf(
            frame.accentColor,
            frame.primaryColor,
            frame.secondaryColor,
            frame.primaryColor,
            frame.accentColor,
        )
        else -> listOf(
            frame.accentColor,
            frame.primaryColor,
            frame.secondaryColor,
            frame.primaryColor,
            frame.accentColor,
        )
    }

    // Main rotating metallic sweep ring
    rotate(degrees = if (frame.isAnimated) deg else 0f, pivot = center) {
        drawCircle(
            brush = Brush.sweepGradient(colors = ringColors, center = center),
            radius = ringRadius,
            center = center,
            style = Stroke(width = ringWidth),
        )
    }

    // Crisp inner rim highlight
    drawCircle(
        color = frame.accentColor.copy(alpha = 0.85f),
        radius = innerRadius + 0.8f,
        center = center,
        style = Stroke(width = (ringWidth * 0.22f).coerceAtLeast(1f)),
    )

    // Style-specific ornamental accents
    when (frame.style) {
        AccountFrameStyle.IRON_DEFAULT -> {
            drawCardinalDots(ringRadius, ringWidth * 0.45f, frame.accentColor, 4, 0f)
        }
        AccountFrameStyle.LAUREL_GOLD -> {
            drawCardinalDots(ringRadius, ringWidth * 0.52f, frame.accentColor, 8, 22.5f)
            drawDiamondCrest(Offset(center.x, center.y - ringRadius), ringWidth * 0.95f, frame.accentColor)
        }
        AccountFrameStyle.CRIMSON_CROWN -> {
            drawCrownCrest(Offset(center.x, center.y - ringRadius), ringWidth * 1.6f, frame.secondaryColor, frame.accentColor)
            drawCardinalDots(ringRadius, ringWidth * 0.55f, frame.accentColor, 6, 30f)
        }
        AccountFrameStyle.TEMPEST_ARC -> {
            drawOrbitingMotes(ringRadius, 3, deg, frame.accentColor, ringWidth * 0.65f)
            drawArcPair(ringRadius + ringWidth * 0.4f, deg * 1.5f, frame.accentColor, ringWidth * 0.28f)
        }
        AccountFrameStyle.SOLAR_PHOENIX -> {
            drawFlameSpikes(ringRadius, 8, deg * 0.6f, frame.primaryColor, frame.accentColor, ringWidth * 0.95f)
            drawOrbitingMotes(ringRadius + ringWidth * 0.1f, 4, -deg, frame.accentColor, ringWidth * 0.55f)
        }
        AccountFrameStyle.ECLIPSE_HALO -> {
            drawArcPair(ringRadius + ringWidth * 0.35f, deg, frame.secondaryColor, ringWidth * 0.34f)
            drawArcPair(ringRadius + ringWidth * 0.35f, -deg + 90f, frame.accentColor, ringWidth * 0.20f)
            drawDiamondCrest(Offset(center.x, center.y - ringRadius), ringWidth * 1.0f, frame.secondaryColor)
            drawDiamondCrest(Offset(center.x, center.y + ringRadius), ringWidth * 0.72f, frame.accentColor)
        }
        AccountFrameStyle.ABYSSAL_THORNS -> {
            drawFlameSpikes(ringRadius, 12, 0f, frame.primaryColor, frame.accentColor, ringWidth * 1.1f)
            drawOrbitingMotes(ringRadius, 3, -deg, frame.accentColor, ringWidth * 0.5f)
        }
        AccountFrameStyle.ETERNAL_PRISM -> {
            drawArcPair(ringRadius + ringWidth * 0.45f, deg * 1.2f, frame.secondaryColor, ringWidth * 0.32f)
            drawArcPair(ringRadius + ringWidth * 0.45f, -deg * 1.4f + 60f, frame.primaryColor, ringWidth * 0.28f)
            drawDiamondCrest(Offset(center.x, center.y - ringRadius), ringWidth * 1.2f, frame.accentColor)
            drawDiamondCrest(Offset(center.x, center.y + ringRadius), ringWidth * 0.85f, frame.secondaryColor)
            drawOrbitingMotes(ringRadius + ringWidth * 0.18f, 4, deg, frame.accentColor, ringWidth * 0.6f)
        }
        AccountFrameStyle.YANDERE_HEART_FRAME -> {
            drawHeartBadge(Offset(center.x, center.y - ringRadius), ringWidth * 1.15f, frame.primaryColor, frame.accentColor)
            drawOrbitingMotes(ringRadius + ringWidth * 0.18f, 4, deg, frame.accentColor, ringWidth * 0.62f)
        }
        AccountFrameStyle.VELVET_LACE_FRAME -> {
            // Scalloped boudoir lace pearl ring + top satin bow + dangling heart locket
            drawCardinalDots(ringRadius + ringWidth * 0.42f, ringWidth * 0.34f, frame.accentColor, 16, deg * 0.25f)
            drawCardinalDots(ringRadius, ringWidth * 0.28f, frame.primaryColor, 8, 22.5f)
            drawSatinBowCrest(Offset(center.x, center.y - ringRadius), ringWidth * 1.45f, frame.primaryColor, frame.accentColor)
            drawHeartBadge(Offset(center.x, center.y + ringRadius + ringWidth * 0.18f), ringWidth * 0.92f, frame.primaryColor, frame.accentColor)
            drawOrbitingMotes(ringRadius + ringWidth * 0.22f, 2, deg, frame.accentColor, ringWidth * 0.50f)
        }
        AccountFrameStyle.KISS_MARK_FRAME -> {
            // Glossy lipstick-kiss crests flanking bezel + orbiting hearts & rose arcs
            drawArcPair(ringRadius + ringWidth * 0.34f, deg, frame.primaryColor, ringWidth * 0.26f)
            drawKissMarkCrest(Offset(center.x, center.y - ringRadius), ringWidth * 1.35f, frame.primaryColor, frame.accentColor)
            drawKissMarkCrest(Offset(center.x, center.y + ringRadius), ringWidth * 0.98f, frame.secondaryColor, frame.accentColor)
            drawHeartBadge(Offset(center.x - ringRadius, center.y), ringWidth * 0.72f, frame.primaryColor, frame.accentColor)
            drawHeartBadge(Offset(center.x + ringRadius, center.y), ringWidth * 0.72f, frame.primaryColor, frame.accentColor)
            drawOrbitingMotes(ringRadius + ringWidth * 0.20f, 4, -deg, frame.accentColor, ringWidth * 0.55f)
        }
    }
}

private fun DrawScope.drawCardinalDots(radius: Float, dotR: Float, color: Color, count: Int, offsetDeg: Float) {
    for (i in 0 until count) {
        val rad = ((offsetDeg + i * (360f / count)) * PI / 180.0)
        val pos = Offset(center.x + radius * cos(rad).toFloat(), center.y + radius * sin(rad).toFloat())
        drawCircle(color = color, radius = dotR.coerceAtLeast(1.2f), center = pos)
    }
}

private fun DrawScope.drawOrbitingMotes(radius: Float, count: Int, angleDeg: Float, color: Color, moteR: Float) {
    for (i in 0 until count) {
        val rad = ((angleDeg + i * (360f / count)) * PI / 180.0)
        val pos = Offset(center.x + radius * cos(rad).toFloat(), center.y + radius * sin(rad).toFloat())
        drawCircle(color = color.copy(alpha = 0.35f), radius = moteR * 1.9f, center = pos)
        drawCircle(color = color, radius = moteR.coerceAtLeast(1.4f), center = pos)
    }
}

private fun DrawScope.drawArcPair(radius: Float, startDeg: Float, color: Color, strokeWidth: Float) {
    val tl = Offset(center.x - radius, center.y - radius)
    val arcSize = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
    drawArc(
        color = color.copy(alpha = 0.9f),
        startAngle = startDeg,
        sweepAngle = 68f,
        useCenter = false,
        topLeft = tl,
        size = arcSize,
        style = Stroke(width = strokeWidth.coerceAtLeast(1.2f), cap = StrokeCap.Round),
    )
    drawArc(
        color = color.copy(alpha = 0.9f),
        startAngle = startDeg + 180f,
        sweepAngle = 68f,
        useCenter = false,
        topLeft = tl,
        size = arcSize,
        style = Stroke(width = strokeWidth.coerceAtLeast(1.2f), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawDiamondCrest(pos: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        moveTo(pos.x, pos.y - radius)
        lineTo(pos.x + radius * 0.65f, pos.y)
        lineTo(pos.x, pos.y + radius)
        lineTo(pos.x - radius * 0.65f, pos.y)
        close()
    }
    drawPath(p, color = color)
}

private fun DrawScope.drawCrownCrest(pos: Offset, width: Float, fillColor: Color, highlight: Color) {
    val hw = width / 2f
    val h = width * 0.56f
    val p = Path().apply {
        moveTo(pos.x - hw, pos.y + h * 0.25f)
        lineTo(pos.x - hw * 0.72f, pos.y - h * 0.65f)
        lineTo(pos.x - hw * 0.28f, pos.y - h * 0.1f)
        lineTo(pos.x, pos.y - h * 0.85f)
        lineTo(pos.x + hw * 0.28f, pos.y - h * 0.1f)
        lineTo(pos.x + hw * 0.72f, pos.y - h * 0.65f)
        lineTo(pos.x + hw, pos.y + h * 0.25f)
        close()
    }
    drawPath(p, color = fillColor)
    drawPath(p, color = highlight, style = Stroke(width = (width * 0.08f).coerceAtLeast(1f)))
}

private fun DrawScope.drawFlameSpikes(
    radius: Float,
    count: Int,
    offsetDeg: Float,
    color: Color,
    tipColor: Color,
    spikeLen: Float,
) {
    for (i in 0 until count) {
        val rad = ((offsetDeg + i * (360f / count)) * PI / 180.0)
        val perp = rad + PI / 2.0
        val base = Offset(center.x + radius * cos(rad).toFloat(), center.y + radius * sin(rad).toFloat())
        val tip = Offset(
            center.x + (radius + spikeLen) * cos(rad).toFloat(),
            center.y + (radius + spikeLen) * sin(rad).toFloat(),
        )
        val halfBase = spikeLen * 0.36f
        val p = Path().apply {
            moveTo(base.x + halfBase * cos(perp).toFloat(), base.y + halfBase * sin(perp).toFloat())
            lineTo(tip.x, tip.y)
            lineTo(base.x - halfBase * cos(perp).toFloat(), base.y - halfBase * sin(perp).toFloat())
            close()
        }
        drawPath(p, color = if (i % 2 == 0) tipColor else color)
    }
}

private fun DrawScope.drawHeartBadge(pos: Offset, radius: Float, fillColor: Color, borderColor: Color) {
    val s = radius
    val p = Path().apply {
        moveTo(pos.x, pos.y + s * 0.75f)
        cubicTo(pos.x - s * 1.1f, pos.y + s * 0.05f, pos.x - s * 1.0f, pos.y - s * 0.9f, pos.x, pos.y - s * 0.25f)
        cubicTo(pos.x + s * 1.0f, pos.y - s * 0.9f, pos.x + s * 1.1f, pos.y + s * 0.05f, pos.x, pos.y + s * 0.75f)
        close()
    }
    drawPath(p, color = fillColor)
    drawPath(p, color = borderColor, style = Stroke(width = (s * 0.14f).coerceAtLeast(1f)))
}

private fun DrawScope.drawSatinBowCrest(pos: Offset, width: Float, fillColor: Color, highlight: Color) {
    val hw = width * 0.78f
    val hh = width * 0.42f
    val leftLoop = Path().apply {
        moveTo(pos.x, pos.y)
        cubicTo(pos.x - hw * 0.55f, pos.y - hh * 1.25f, pos.x - hw * 1.15f, pos.y - hh * 0.25f, pos.x - hw * 0.85f, pos.y + hh * 0.55f)
        cubicTo(pos.x - hw * 0.45f, pos.y + hh * 0.85f, pos.x - hw * 0.15f, pos.y + hh * 0.25f, pos.x, pos.y)
        close()
    }
    val rightLoop = Path().apply {
        moveTo(pos.x, pos.y)
        cubicTo(pos.x + hw * 0.55f, pos.y - hh * 1.25f, pos.x + hw * 1.15f, pos.y - hh * 0.25f, pos.x + hw * 0.85f, pos.y + hh * 0.55f)
        cubicTo(pos.x + hw * 0.45f, pos.y + hh * 0.85f, pos.x + hw * 0.15f, pos.y + hh * 0.25f, pos.x, pos.y)
        close()
    }
    drawPath(leftLoop, color = fillColor)
    drawPath(rightLoop, color = fillColor)
    drawPath(leftLoop, color = highlight, style = Stroke(width = (width * 0.08f).coerceAtLeast(1f)))
    drawPath(rightLoop, color = highlight, style = Stroke(width = (width * 0.08f).coerceAtLeast(1f)))
    drawCircle(color = highlight, radius = (width * 0.18f).coerceAtLeast(1.8f), center = pos)
}

private fun DrawScope.drawKissMarkCrest(pos: Offset, width: Float, fillColor: Color, highlight: Color) {
    val hw = width * 0.62f
    val hh = width * 0.34f
    val upperLip = Path().apply {
        moveTo(pos.x - hw, pos.y)
        quadraticTo(pos.x - hw * 0.45f, pos.y - hh * 1.35f, pos.x, pos.y - hh * 0.45f)
        quadraticTo(pos.x + hw * 0.45f, pos.y - hh * 1.35f, pos.x + hw, pos.y)
        quadraticTo(pos.x, pos.y - hh * 0.08f, pos.x - hw, pos.y)
        close()
    }
    val lowerLip = Path().apply {
        moveTo(pos.x - hw * 0.88f, pos.y + hh * 0.10f)
        quadraticTo(pos.x, pos.y + hh * 1.45f, pos.x + hw * 0.88f, pos.y + hh * 0.10f)
        quadraticTo(pos.x, pos.y + hh * 0.28f, pos.x - hw * 0.88f, pos.y + hh * 0.10f)
        close()
    }
    drawPath(upperLip, color = fillColor)
    drawPath(lowerLip, color = fillColor)
    drawLine(
        color = highlight.copy(alpha = 0.85f),
        start = Offset(pos.x - hw * 0.36f, pos.y + hh * 0.56f),
        end = Offset(pos.x + hw * 0.18f, pos.y + hh * 0.56f),
        strokeWidth = (width * 0.08f).coerceAtLeast(1f),
        cap = StrokeCap.Round,
    )
}
