package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BoardEffect
import com.example.game.EffectType
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Distinct, high-impact visual effects for roguelike triggers:
 * slashes, shattering wards, pyre explosions, thorn strikes, coronation beams,
 * lightning smites, soul revives, ward gains, and multi-jump chain bursts.
 */
@Composable
fun AbilityEffectOverlay(
    effect: BoardEffect,
    cellPx: Float,
    cellDp: Dp,
) {
    val quality = LocalGraphicsQuality.current
    val duration = when {
        quality == GraphicsQuality.LOW -> 460
        effect.type == EffectType.CROWNED || effect.type == EffectType.CROWN_SMITE ||
            effect.type == EffectType.REVIVE || effect.type == EffectType.EMBER_BLAST -> 860
        else -> 680
    }
    val progress = remember(effect.id) { Animatable(0f) }
    LaunchedEffect(effect.id) {
        progress.animateTo(1f, tween(durationMillis = duration, easing = FastOutSlowInEasing))
    }

    val t = progress.value
    val fade = (1f - t).coerceIn(0f, 1f)
    val popScale = if (t < 0.25f) 0.7f + (t / 0.25f) * 0.45f else 1.15f - ((t - 0.25f) / 0.75f) * 0.15f

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (effect.col * cellPx).roundToInt(),
                    (effect.row * cellPx).roundToInt(),
                )
            }
            .size(cellDp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 1.18f

            if (quality == GraphicsQuality.LOW) {
                drawCircle(
                    color = effect.color.copy(alpha = fade * 0.8f),
                    radius = maxR * (0.28f + t * 0.50f),
                    center = center,
                    style = Stroke(width = (1f - t) * maxR * 0.10f),
                )
            } else {
                if (quality.enableSpecularBloom) {
                    // Extra volumetric impact bloom unique to ULTRA 2.5D
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                effect.color.copy(alpha = fade * 0.44f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = maxR * (0.65f + t * 0.68f),
                        ),
                        radius = maxR * (0.65f + t * 0.68f),
                        center = center,
                    )
                }
                when (effect.type) {
                    EffectType.CAPTURE -> drawCaptureSlash(center, maxR, t, fade, effect.color)
                    EffectType.SHIELD_BREAK -> drawShieldShatter(center, maxR, t, fade, effect.color)
                    EffectType.SHIELD_GAIN -> drawShieldGain(center, maxR, t, fade, effect.color)
                    EffectType.EMBER_BLAST -> drawEmberExplosion(center, maxR, t, fade)
                    EffectType.THORN_STRIKE -> drawThornStrike(center, maxR, t, fade)
                    EffectType.CROWNED -> drawCoronationBeam(center, maxR, t, fade)
                    EffectType.CROWN_SMITE -> drawCrownSmite(center, maxR, t, fade)
                    EffectType.REVIVE -> drawSoulRevive(center, maxR, t, fade)
                    EffectType.MULTI_JUMP -> drawMultiJumpBurst(center, maxR, t, fade, effect.color)
                }
            }
        }

        // Floating combat callout badge (no layout shift!)
        effect.label?.let { text ->
            val risePx = -cellPx * (0.28f + t * 0.62f)
            val textAlpha = if (t < 0.65f) 1f else ((1f - t) / 0.35f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier.graphicsLayer {
                    translationY = risePx
                    scaleX = popScale
                    scaleY = popScale
                    alpha = textAlpha
                },
            ) {
                // Dark halo shadow copy for crisp legibility over any board skin
                Text(
                    text = text,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black.copy(alpha = 0.88f),
                        letterSpacing = 0.6.sp,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.offset(x = 1.dp, y = 1.dp),
                )
                Text(
                    text = text,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = effect.color,
                        letterSpacing = 0.6.sp,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

private fun DrawScope.drawCaptureSlash(center: Offset, maxR: Float, t: Float, fade: Float, color: Color) {
    // Crimson impact flash
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = fade * 0.55f), color.copy(alpha = fade * 0.45f), Color.Transparent),
            center = center,
            radius = maxR * (0.4f + t * 0.5f),
        ),
        radius = maxR * (0.4f + t * 0.5f),
        center = center,
    )
    // Shockwave ring
    drawCircle(
        color = color.copy(alpha = fade * 0.9f),
        radius = maxR * (0.22f + t * 0.68f),
        center = center,
        style = Stroke(width = (1f - t) * maxR * 0.14f),
    )
    // Diagonal X slash arcs
    val reach = maxR * (0.28f + t * 0.48f)
    val slashW = (1f - t) * maxR * 0.11f
    drawLine(Color.White.copy(alpha = fade), Offset(center.x - reach, center.y - reach), Offset(center.x + reach, center.y + reach), slashW, StrokeCap.Round)
    drawLine(color.copy(alpha = fade), Offset(center.x + reach, center.y - reach), Offset(center.x - reach, center.y + reach), slashW * 0.85f, StrokeCap.Round)
    // Burst sparks
    for (i in 0 until 8) {
        val a = (2.0 * PI * i / 8.0).toFloat() + 0.3f
        val d = maxR * (0.18f + t * 0.72f)
        drawCircle(color.copy(alpha = fade), maxR * 0.06f * (1f - t * 0.6f), Offset(center.x + cos(a) * d, center.y + sin(a) * d))
    }
}

private fun DrawScope.drawShieldShatter(center: Offset, maxR: Float, t: Float, fade: Float, color: Color) {
    // Expanding hex barrier crack
    val hexR = maxR * (0.34f + t * 0.52f)
    val hex = Path().apply {
        for (i in 0 until 6) {
            val a = (2.0 * PI * i / 6.0).toFloat()
            val p = Offset(center.x + cos(a) * hexR, center.y + sin(a) * hexR)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawPath(hex, color = Color(0xFFB3E5FC).copy(alpha = fade * 0.9f), style = Stroke(width = (1f - t) * maxR * 0.10f))
    // Flying crystalline glass shards
    for (i in 0 until 6) {
        val a = (2.0 * PI * i / 6.0).toFloat() + t * 0.55f
        val d = maxR * (0.20f + t * 0.72f)
        val sc = Offset(center.x + cos(a) * d, center.y + sin(a) * d)
        val shardSize = maxR * 0.14f * (1f - t * 0.45f)
        val shard = Path().apply {
            moveTo(sc.x + cos(a) * shardSize, sc.y + sin(a) * shardSize)
            lineTo(sc.x + cos(a + 2.2f) * shardSize * 0.6f, sc.y + sin(a + 2.2f) * shardSize * 0.6f)
            lineTo(sc.x + cos(a - 2.2f) * shardSize * 0.6f, sc.y + sin(a - 2.2f) * shardSize * 0.6f)
            close()
        }
        drawPath(shard, color = Color(0xFFDDF5FF).copy(alpha = fade))
        drawPath(shard, color = color.copy(alpha = fade), style = Stroke(width = 1.6f))
    }
}

private fun DrawScope.drawShieldGain(center: Offset, maxR: Float, t: Float, fade: Float, color: Color) {
    // Coalescing inward ward rings
    val r1 = maxR * (0.85f - t * 0.42f)
    drawCircle(color.copy(alpha = fade * 0.85f), r1, center, style = Stroke(width = maxR * 0.08f * fade))
    drawCircle(Color(0xFFB3E5FC).copy(alpha = fade * 0.5f), r1 * 0.78f, center)
    for (i in 0 until 4) {
        val a = (2.0 * PI * i / 4.0 + t * 2.4).toFloat()
        val d = maxR * (0.55f - t * 0.25f)
        drawSparkleStar(Offset(center.x + cos(a) * d, center.y + sin(a) * d), maxR * 0.12f * fade, Color(0xFFE0F7FF).copy(alpha = fade))
    }
}

private fun DrawScope.drawEmberExplosion(center: Offset, maxR: Float, t: Float, fade: Float) {
    // Layered incandescent fireball core
    val fireR = maxR * (0.28f + t * 0.78f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF8DC).copy(alpha = fade * 0.95f),
                Color(0xFFFFA03A).copy(alpha = fade * 0.82f),
                Color(0xFFE8481C).copy(alpha = fade * 0.45f),
                Color.Transparent,
            ),
            center = center,
            radius = fireR,
        ),
        radius = fireR,
        center = center,
    )
    // Scorching outer ring
    drawCircle(
        color = Color(0xFFFF7A24).copy(alpha = fade * 0.9f),
        radius = fireR * 0.88f,
        center = center,
        style = Stroke(width = (1f - t) * maxR * 0.15f),
    )
    // 14 radial flame tongues + rising embers
    for (i in 0 until 14) {
        val a = (2.0 * PI * i / 14.0).toFloat() + sin(t * 6f + i) * 0.08f
        val d = maxR * (0.22f + t * 0.88f)
        val p = Offset(center.x + cos(a) * d, center.y + sin(a) * d - t * maxR * 0.18f)
        val r = maxR * (if (i % 2 == 0) 0.085f else 0.055f) * (1f - t * 0.65f)
        drawCircle(if (i % 2 == 0) Color(0xFFFFD166).copy(alpha = fade) else Color(0xFFFF5E2B).copy(alpha = fade), r, p)
    }
}

private fun DrawScope.drawThornStrike(center: Offset, maxR: Float, t: Float, fade: Float) {
    // Fierce jagged blood-crimson spikes shooting radially
    for (i in 0 until 8) {
        val a = (2.0 * PI * i / 8.0).toFloat() + 0.25f
        val innerR = maxR * 0.10f
        val outerR = maxR * (0.35f + t * 0.68f)
        val l = a - 0.16f
        val r = a + 0.16f
        val spike = Path().apply {
            moveTo(center.x + cos(l) * innerR, center.y + sin(l) * innerR)
            lineTo(center.x + cos(a) * outerR, center.y + sin(a) * outerR)
            lineTo(center.x + cos(r) * innerR, center.y + sin(r) * innerR)
            close()
        }
        drawPath(spike, color = Color(0xFFE63946).copy(alpha = fade))
        drawPath(spike, color = Color(0xFFFFB4B8).copy(alpha = fade * 0.8f), style = Stroke(width = 1.5f, join = StrokeJoin.Round))
    }
    drawCircle(Color(0xFF450712).copy(alpha = fade * 0.7f), maxR * 0.34f * (1f - t * 0.5f), center)
}

private fun DrawScope.drawCoronationBeam(center: Offset, maxR: Float, t: Float, fade: Float) {
    // Vertical golden cathedral pillar of light
    val beamW = maxR * 0.78f * (1f - t * 0.45f)
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0xFFFFE59A).copy(alpha = fade * 0.65f), Color.Transparent),
            startX = center.x - beamW / 2f,
            endX = center.x + beamW / 2f,
        ),
        topLeft = Offset(center.x - beamW / 2f, center.y - maxR * 1.9f),
        size = androidx.compose.ui.geometry.Size(beamW, maxR * 2.5f),
    )
    // Spinning golden sunburst halo
    for (i in 0 until 8) {
        val a = (2.0 * PI * i / 8.0).toFloat() + t * 1.4f
        val r1 = maxR * 0.25f
        val r2 = maxR * (0.55f + t * 0.48f)
        drawLine(
            color = Color(0xFFF0C66B).copy(alpha = fade),
            start = Offset(center.x + cos(a) * r1, center.y + sin(a) * r1),
            end = Offset(center.x + cos(a) * r2, center.y + sin(a) * r2),
            strokeWidth = maxR * 0.06f * fade,
            cap = StrokeCap.Round,
        )
    }
    // Twinkling crown sparkles
    for (i in 0 until 6) {
        val a = (2.0 * PI * i / 6.0).toFloat() - t * 0.8f
        val d = maxR * (0.28f + t * 0.58f)
        drawSparkleStar(Offset(center.x + cos(a) * d, center.y + sin(a) * d - t * maxR * 0.45f), maxR * 0.13f * fade, Color(0xFFFFF6CC).copy(alpha = fade))
    }
}

private fun DrawScope.drawCrownSmite(center: Offset, maxR: Float, t: Float, fade: Float) {
    // Heaven-to-earth jagged golden-pyre lightning bolt
    val bolt = Path().apply {
        moveTo(center.x + maxR * 0.16f, center.y - maxR * 2.0f)
        lineTo(center.x - maxR * 0.14f, center.y - maxR * 1.2f)
        lineTo(center.x + maxR * 0.18f, center.y - maxR * 0.65f)
        lineTo(center.x, center.y)
    }
    drawPath(bolt, color = Color(0xFFFFA03A).copy(alpha = fade * 0.9f), style = Stroke(width = maxR * 0.24f * fade, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(bolt, color = Color(0xFFFFF9E0).copy(alpha = fade), style = Stroke(width = maxR * 0.09f * fade, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawEmberExplosion(center, maxR * 1.05f, t, fade)
}

private fun DrawScope.drawSoulRevive(center: Offset, maxR: Float, t: Float, fade: Float) {
    // Vertical emerald soul pillar
    val beamW = maxR * 0.65f * (1f - t * 0.35f)
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0xFF4ADE80).copy(alpha = fade * 0.55f), Color.Transparent),
            startX = center.x - beamW / 2f,
            endX = center.x + beamW / 2f,
        ),
        topLeft = Offset(center.x - beamW / 2f, center.y - maxR * 1.7f),
        size = androidx.compose.ui.geometry.Size(beamW, maxR * 2.2f),
    )
    // Expanding emerald rune rings
    drawCircle(Color(0xFF2EA878).copy(alpha = fade * 0.9f), maxR * (0.28f + t * 0.62f), center, style = Stroke(width = maxR * 0.08f * fade))
    // Ascending soul wisps
    for (i in 0 until 6) {
        val a = (2.0 * PI * i / 6.0).toFloat() + t * 3.0f
        val d = maxR * (0.42f * (1f - t * 0.4f))
        val wy = center.y + sin(a) * d * 0.45f - t * maxR * 0.85f
        val wx = center.x + cos(a) * d
        drawSparkleStar(Offset(wx, wy), maxR * 0.11f * fade, Color(0xFF99FFD2).copy(alpha = fade))
    }
}

private fun DrawScope.drawMultiJumpBurst(center: Offset, maxR: Float, t: Float, fade: Float, color: Color) {
    drawCircle(color.copy(alpha = fade * 0.88f), maxR * (0.22f + t * 0.72f), center, style = Stroke(width = maxR * 0.10f * fade))
    drawCircle(Color.White.copy(alpha = fade * 0.7f), maxR * (0.14f + t * 0.52f), center, style = Stroke(width = maxR * 0.04f * fade))
    for (i in 0 until 6) {
        val a = (2.0 * PI * i / 6.0).toFloat() + t * 1.8f
        val d = maxR * (0.24f + t * 0.76f)
        drawSparkleStar(Offset(center.x + cos(a) * d, center.y + sin(a) * d), maxR * 0.14f * fade, color.copy(alpha = fade))
    }
}
