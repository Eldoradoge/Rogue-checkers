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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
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
 * High-impact Bandai-style board combat visual effects powered by luminance-unpacked VFX textures
 * (impact starbursts, crescent blade slashes, gothic summoning circles), tapered diamond ember
 * streaks, and volumetric anamorphic flares.
 */
@Composable
fun AbilityEffectOverlay(
    effect: BoardEffect,
    cellPx: Float,
    cellDp: Dp,
) {
    val quality = LocalGraphicsQuality.current
    val vfx = rememberBandaiVfxPack()
    val duration = when {
        quality == GraphicsQuality.LOW -> 440
        effect.type == EffectType.CROWN_SMITE -> 780
        effect.type == EffectType.SMOKE_VANISH -> 840
        effect.type == EffectType.TILE_LAVA ||
            effect.type == EffectType.TILE_RUNE ||
            effect.type == EffectType.TILE_PORTAL ||
            effect.type == EffectType.TILE_WARNING -> 760
        effect.type == EffectType.CROWNED ||
            effect.type == EffectType.REVIVE || effect.type == EffectType.EMBER_BLAST -> 860
        else -> 680
    }
    val progress = remember(effect.id) { Animatable(0f) }
    val started = remember(effect.id) { androidx.compose.runtime.mutableStateOf(effect.delayMs <= 0L) }
    LaunchedEffect(effect.id) {
        if (effect.delayMs > 0L) {
            kotlinx.coroutines.delay(effect.delayMs)
            started.value = true
        }
        progress.animateTo(1f, tween(durationMillis = duration, easing = FastOutSlowInEasing))
    }

    if (!started.value) return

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
            val maxR = size.minDimension * 1.32f

            if (quality == GraphicsQuality.LOW) {
                drawVfxSprite(
                    image = vfx.starburst,
                    center = center,
                    widthPx = maxR * (0.9f + t * 0.55f),
                    tint = effect.color,
                    alpha = fade * 0.85f,
                    blendMode = BlendMode.Screen,
                )
            } else {
                if (quality.enableSpecularBloom) {
                    drawAnamorphicFlare(
                        center = center,
                        radius = maxR * (0.55f + t * 0.28f),
                        color = effect.color,
                        alpha = fade * 0.58f,
                    )
                }
                when (effect.type) {
                    EffectType.CAPTURE -> drawCaptureSlash(center, maxR, t, fade, effect.color, vfx)
                    EffectType.SHIELD_BREAK -> drawShieldShatter(center, maxR, t, fade, effect.color, vfx)
                    EffectType.SHIELD_GAIN -> drawShieldGain(center, maxR, t, fade, effect.color, vfx)
                    EffectType.EMBER_BLAST -> drawEmberExplosion(center, maxR, t, fade, vfx)
                    EffectType.THORN_STRIKE -> drawThornStrike(center, maxR, t, fade, vfx)
                    EffectType.CROWNED -> drawCoronationBeam(center, maxR, t, fade, vfx)
                    EffectType.CROWN_SMITE -> drawCrownSmite(center, maxR, t, fade, effect.color, vfx)
                    EffectType.REVIVE -> drawSoulRevive(center, maxR, t, fade, vfx)
                    EffectType.MULTI_JUMP -> drawMultiJumpBurst(center, maxR, t, fade, effect.color, vfx)
                    EffectType.SMOKE_VANISH -> drawSmokeVanish(center, maxR, t, fade, effect.color)
                    EffectType.TILE_LAVA -> drawLavaScorch(center, maxR, t, fade, effect.color)
                    EffectType.TILE_RUNE -> drawRuneClaim(center, maxR, t, fade, effect.color, vfx)
                    EffectType.TILE_PORTAL -> drawPortalWarp(center, maxR, t, fade, effect.color, vfx)
                    EffectType.TILE_WARNING -> drawWarningPulse(center, maxR, t, fade, effect.color)
                }
            }
        }

        // Floating combat callout badge
        effect.label?.let { text ->
            val risePx = -cellPx * (0.28f + t * 0.68f)
            val textAlpha = if (t < 0.65f) 1f else ((1f - t) / 0.35f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier.graphicsLayer {
                    translationY = risePx
                    scaleX = popScale
                    scaleY = popScale
                    alpha = textAlpha
                },
            ) {
                Text(
                    text = text,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.Black.copy(alpha = 0.90f),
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

private fun DrawScope.drawCaptureSlash(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    color: Color,
    vfx: BandaiVfxPack,
) {
    drawVfxSprite(
        image = vfx.starburst,
        center = center,
        widthPx = maxR * (0.95f + t * 0.72f),
        rotationDeg = t * 18f,
        tint = color,
        alpha = fade * 0.92f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawVfxSprite(
        image = vfx.slash,
        center = center,
        widthPx = maxR * (1.28f + t * 0.45f),
        rotationDeg = -28f + t * 14f,
        tint = color,
        alpha = fade * 0.95f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawVfxSprite(
        image = vfx.slash,
        center = center,
        widthPx = maxR * (1.10f + t * 0.35f),
        rotationDeg = 32f - t * 12f,
        tint = Color.White,
        alpha = fade * 0.68f,
        blendMode = BlendMode.Screen,
        flipX = true,
    )
    drawSparkStreaksBurst(center, maxR, t, fade, color, count = 10, seedAngle = 0.35f)
}

private fun DrawScope.drawShieldShatter(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    color: Color,
    vfx: BandaiVfxPack,
) {
    val hexR = maxR * (0.34f + t * 0.54f)
    val hex = Path().apply {
        for (i in 0 until 6) {
            val a = (2.0 * PI * i / 6.0).toFloat()
            val p = Offset(center.x + cos(a) * hexR, center.y + sin(a) * hexR)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
    drawVfxSprite(
        image = vfx.starburst,
        center = center,
        widthPx = maxR * (0.78f + t * 0.62f),
        rotationDeg = -t * 26f,
        tint = Color(0xFFB3E5FC),
        alpha = fade * 0.85f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawPath(hex, color = Color(0xFFB3E5FC).copy(alpha = fade * 0.88f), style = Stroke(width = (1f - t) * maxR * 0.08f))
    // Flying faceted crystalline shards
    for (i in 0 until 8) {
        val a = (2.0 * PI * i / 8.0).toFloat() + t * 0.55f
        val d = maxR * (0.18f + t * 0.78f)
        val sc = Offset(center.x + cos(a) * d, center.y + sin(a) * d)
        val sz = maxR * (if (i % 2 == 0) 0.14f else 0.09f) * (1f - t * 0.45f)
        val shard = Path().apply {
            moveTo(sc.x + cos(a) * sz, sc.y + sin(a) * sz)
            lineTo(sc.x + cos(a + 2.1f) * sz * 0.55f, sc.y + sin(a + 2.1f) * sz * 0.55f)
            lineTo(sc.x + cos(a - 2.1f) * sz * 0.55f, sc.y + sin(a - 2.1f) * sz * 0.55f)
            close()
        }
        drawPath(shard, color = Color(0xFFE1F5FE).copy(alpha = fade))
        drawPath(shard, color = color.copy(alpha = fade), style = Stroke(width = 1.6f))
    }
}

private fun DrawScope.drawShieldGain(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    color: Color,
    vfx: BandaiVfxPack,
) {
    drawVfxSprite(
        image = vfx.magicCircle,
        center = center,
        widthPx = maxR * (1.28f - t * 0.28f),
        rotationDeg = t * 88f,
        tint = color,
        alpha = fade * 0.92f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawCircle(
        color = Color(0xFFB3E5FC).copy(alpha = fade * 0.75f),
        radius = maxR * (0.78f - t * 0.36f),
        center = center,
        style = Stroke(width = maxR * 0.06f * fade),
    )
}

private fun DrawScope.drawEmberExplosion(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    vfx: BandaiVfxPack,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF8DC).copy(alpha = fade * 0.85f),
                Color(0xFFFF8C24).copy(alpha = fade * 0.65f),
                Color(0xFFD63218).copy(alpha = fade * 0.32f),
                Color.Transparent,
            ),
            center = center,
            radius = maxR * (0.34f + t * 0.85f),
        ),
        radius = maxR * (0.34f + t * 0.85f),
        center = center,
        blendMode = BlendMode.Screen,
    )
    drawVfxSprite(
        image = vfx.starburst,
        center = center,
        widthPx = maxR * (1.15f + t * 0.92f),
        rotationDeg = t * 32f,
        tint = Color(0xFFFF982B),
        alpha = fade * 0.95f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawVfxSprite(
        image = vfx.magicCircle,
        center = center,
        widthPx = maxR * (0.95f + t * 0.65f),
        rotationDeg = -t * 72f,
        tint = Color(0xFFFF5220),
        alpha = fade * 0.60f,
        blendMode = BlendMode.Screen,
    )
    drawSparkStreaksBurst(center, maxR * 1.15f, t, fade, Color(0xFFFFBE3B), count = 14, seedAngle = 0.1f)
}

private fun DrawScope.drawThornStrike(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    vfx: BandaiVfxPack,
) {
    drawVfxSprite(
        image = vfx.starburst,
        center = center,
        widthPx = maxR * (0.88f + t * 0.56f),
        rotationDeg = 22f,
        tint = Color(0xFFFF385C),
        alpha = fade * 0.90f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    for (i in 0 until 8) {
        val a = (2.0 * PI * i / 8.0).toFloat() + 0.25f
        val innerR = maxR * 0.10f
        val outerR = maxR * (0.34f + t * 0.72f)
        val l = a - 0.13f
        val r = a + 0.13f
        val spike = Path().apply {
            moveTo(center.x + cos(l) * innerR, center.y + sin(l) * innerR)
            lineTo(center.x + cos(a) * outerR, center.y + sin(a) * outerR)
            lineTo(center.x + cos(r) * innerR, center.y + sin(r) * innerR)
            close()
        }
        drawPath(spike, color = Color(0xFFE63946).copy(alpha = fade))
        drawPath(spike, color = Color(0xFFFFD6DA).copy(alpha = fade * 0.85f), style = Stroke(width = 1.4f, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawCoronationBeam(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    vfx: BandaiVfxPack,
) {
    val beamW = maxR * 0.86f * (1f - t * 0.40f)
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0xFFFFE59A).copy(alpha = fade * 0.78f), Color.Transparent),
            startX = center.x - beamW / 2f,
            endX = center.x + beamW / 2f,
        ),
        topLeft = Offset(center.x - beamW / 2f, center.y - maxR * 2.1f),
        size = Size(beamW, maxR * 2.7f),
        blendMode = BlendMode.Screen,
    )
    drawVfxSprite(
        image = vfx.magicCircle,
        center = center,
        widthPx = maxR * (1.24f + t * 0.25f),
        rotationDeg = t * 110f,
        tint = Color(0xFFF0C66B),
        alpha = fade * 0.95f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawVfxSprite(
        image = vfx.starburst,
        center = center,
        widthPx = maxR * (0.95f + t * 0.48f),
        rotationDeg = -t * 16f,
        tint = Color(0xFFFFDF7A),
        alpha = fade * 0.88f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawSparkStreaksBurst(center, maxR, t, fade, Color(0xFFFFF0A8), count = 10, seedAngle = 0.5f)
}

private fun DrawScope.drawCrownSmite(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    boltColor: Color,
    vfx: BandaiVfxPack,
) {
    // Fast downward strike drop (0..0.16), peak flash (0.12..0.26), crackling fade (0.26..1.0)
    val strikeExtend = (t / 0.14f).coerceIn(0f, 1f)
    val impactT = ((t - 0.10f) / 0.90f).coerceIn(0f, 1f)
    val impactFade = (1f - impactT).coerceIn(0f, 1f)
    val flashAlpha = if (t in 0.08f..0.28f) (1f - ((t - 0.08f) / 0.20f)).coerceIn(0f, 1f) else 0f
    val flicker = if (t < 0.45f) (0.78f + 0.22f * sin(t * 72f)) else 1f
    val boltAlpha = (fade * 1.15f * flicker).coerceIn(0f, 1f)

    // Tall vertical thunder pillar descending from above the board
    val topY = center.y - maxR * 3.4f
    val tipY = topY + (center.y - topY) * strikeExtend
    val mainBolt = Path().apply {
        val pts = listOf(
            Offset(center.x + maxR * 0.24f, topY),
            Offset(center.x - maxR * 0.22f, topY + (center.y - topY) * 0.22f),
            Offset(center.x + maxR * 0.18f, topY + (center.y - topY) * 0.42f),
            Offset(center.x - maxR * 0.26f, topY + (center.y - topY) * 0.62f),
            Offset(center.x + maxR * 0.14f, topY + (center.y - topY) * 0.80f),
            Offset(center.x, center.y),
        )
        moveTo(pts.first().x, pts.first().y)
        for (i in 1 until pts.size) {
            val prev = pts[i - 1]
            val next = pts[i]
            if (prev.y >= tipY) break
            if (next.y <= tipY) {
                lineTo(next.x, next.y)
            } else {
                val frac = ((tipY - prev.y) / (next.y - prev.y)).coerceIn(0f, 1f)
                lineTo(prev.x + (next.x - prev.x) * frac, tipY)
            }
        }
    }

    // Soft outer ionized beam column
    val colW = maxR * 0.72f * boltAlpha
    if (colW > 1f) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, boltColor.copy(alpha = boltAlpha * 0.36f), Color.Transparent),
                startX = center.x - colW / 2f,
                endX = center.x + colW / 2f,
            ),
            topLeft = Offset(center.x - colW / 2f, topY),
            size = Size(colW, (tipY - topY).coerceAtLeast(0f)),
            blendMode = BlendMode.Screen,
        )
    }

    // Secondary forked branches once bolt passes mid-air
    if (strikeExtend > 0.55f) {
        val branchAlpha = boltAlpha * 0.78f
        val leftFork = Path().apply {
            moveTo(center.x - maxR * 0.22f, topY + (center.y - topY) * 0.62f)
            lineTo(center.x - maxR * 0.64f, center.y - maxR * 0.58f)
            lineTo(center.x - maxR * 0.82f, center.y - maxR * 0.14f)
        }
        val rightFork = Path().apply {
            moveTo(center.x + maxR * 0.14f, topY + (center.y - topY) * 0.80f)
            lineTo(center.x + maxR * 0.56f, center.y - maxR * 0.32f)
            lineTo(center.x + maxR * 0.74f, center.y + maxR * 0.08f)
        }
        drawPath(leftFork, color = boltColor.copy(alpha = branchAlpha), style = Stroke(width = maxR * 0.09f * boltAlpha, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(leftFork, color = Color.White.copy(alpha = branchAlpha), style = Stroke(width = maxR * 0.032f * boltAlpha, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(rightFork, color = boltColor.copy(alpha = branchAlpha), style = Stroke(width = maxR * 0.085f * boltAlpha, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(rightFork, color = Color.White.copy(alpha = branchAlpha), style = Stroke(width = maxR * 0.03f * boltAlpha, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // Main jagged lightning bolt (outer glow + crisp white core)
    drawPath(mainBolt, color = boltColor.copy(alpha = boltAlpha * 0.92f), style = Stroke(width = maxR * 0.24f * boltAlpha, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(mainBolt, color = Color(0xFFF4FDFF).copy(alpha = boltAlpha), style = Stroke(width = maxR * 0.085f * boltAlpha, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Ground shockwave, white impact flash, starburst & sparks on touchdown
    if (impactT > 0f) {
        drawCircle(
            color = boltColor.copy(alpha = impactFade * 0.92f),
            radius = maxR * (0.28f + impactT * 0.95f),
            center = center,
            style = Stroke(width = maxR * 0.11f * impactFade),
            blendMode = BlendMode.Screen,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = flashAlpha * 0.92f),
                    boltColor.copy(alpha = impactFade * 0.65f),
                    Color.Transparent,
                ),
                center = center,
                radius = maxR * (0.48f + impactT * 0.85f),
            ),
            radius = maxR * (0.48f + impactT * 0.85f),
            center = center,
            blendMode = BlendMode.Screen,
        )
        drawVfxSprite(
            image = vfx.starburst,
            center = center,
            widthPx = maxR * (1.28f + impactT * 0.85f),
            rotationDeg = impactT * 38f,
            tint = boltColor,
            alpha = impactFade * 0.98f,
            blendMode = BlendMode.Screen,
            dualCore = true,
        )
        drawVfxSprite(
            image = vfx.magicCircle,
            center = center,
            widthPx = maxR * (0.98f + impactT * 0.50f),
            rotationDeg = -impactT * 85f,
            tint = boltColor,
            alpha = impactFade * 0.58f,
            blendMode = BlendMode.Screen,
        )
        drawSparkStreaksBurst(center, maxR * 1.25f, impactT, impactFade, boltColor, count = 14, seedAngle = 0.22f)
    }
}

private fun DrawScope.drawSoulRevive(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    vfx: BandaiVfxPack,
) {
    val beamW = maxR * 0.72f * (1f - t * 0.30f)
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0xFF4ADE80).copy(alpha = fade * 0.68f), Color.Transparent),
            startX = center.x - beamW / 2f,
            endX = center.x + beamW / 2f,
        ),
        topLeft = Offset(center.x - beamW / 2f, center.y - maxR * 1.8f),
        size = Size(beamW, maxR * 2.4f),
        blendMode = BlendMode.Screen,
    )
    drawVfxSprite(
        image = vfx.magicCircle,
        center = center,
        widthPx = maxR * (1.20f + t * 0.28f),
        rotationDeg = -t * 95f,
        tint = Color(0xFF34D399),
        alpha = fade * 0.95f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawVfxSprite(
        image = vfx.starburst,
        center = center,
        widthPx = maxR * (0.78f + t * 0.42f),
        tint = Color(0xFF6EE7B7),
        alpha = fade * 0.78f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
}

private fun DrawScope.drawMultiJumpBurst(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    color: Color,
    vfx: BandaiVfxPack,
) {
    drawVfxSprite(
        image = vfx.starburst,
        center = center,
        widthPx = maxR * (0.95f + t * 0.80f),
        rotationDeg = t * 44f,
        tint = color,
        alpha = fade * 0.92f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawVfxSprite(
        image = vfx.slash,
        center = center,
        widthPx = maxR * (1.20f + t * 0.40f),
        rotationDeg = t * 68f,
        tint = color,
        alpha = fade * 0.85f,
        blendMode = BlendMode.Screen,
    )
    drawSparkStreaksBurst(center, maxR * 1.05f, t, fade, color, count = 12, seedAngle = 0.7f)
}

private fun DrawScope.drawSparkStreaksBurst(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    color: Color,
    count: Int,
    seedAngle: Float,
) {
    val ease = 1f - (1f - t) * (1f - t)
    for (i in 0 until count) {
        val a = (2.0 * PI * i / count).toFloat() + seedAngle
        val speed = if (i % 2 == 0) 1.0f else 0.72f
        val headD = maxR * (0.14f + ease * 0.88f * speed)
        val tailD = (headD - maxR * (0.28f * (1f - t * 0.55f))).coerceAtLeast(0f)
        drawTaperedSparkStreak(
            head = Offset(center.x + cos(a) * headD, center.y + sin(a) * headD),
            tail = Offset(center.x + cos(a) * tailD, center.y + sin(a) * tailD),
            widthPx = maxR * (if (i % 2 == 0) 0.048f else 0.032f) * (1f - t * 0.4f),
            color = if (i % 3 == 0) Color.White else color,
            alpha = fade,
        )
    }
}

private fun DrawScope.drawSmokeVanish(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    accent: Color,
) {
    // Soft expanding vapor ring on the board square
    val ringR = maxR * (0.28f + t * 0.72f)
    drawCircle(
        color = accent.copy(alpha = fade * 0.42f),
        radius = ringR,
        center = center,
        style = Stroke(width = (1f - t * 0.65f) * maxR * 0.08f),
    )

    // Initial sharp violet-white flash right as the assassin slips into shadow
    if (t < 0.30f) {
        val flashA = (1f - t / 0.30f) * 0.65f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = flashA), accent.copy(alpha = flashA * 0.4f), Color.Transparent),
                center = center,
                radius = maxR * 0.56f,
            ),
            radius = maxR * 0.56f,
            center = center,
        )
    }

    // Billowing multi-layered smoke puffs expanding outward & drifting upward
    val puffCount = 10
    val riseOffset = -maxR * t * 0.36f
    for (i in 0 until puffCount) {
        val angle = (2.0 * PI * i / puffCount).toFloat() + (if (i % 2 == 0) 0.15f else -0.2f)
        val spread = maxR * (0.08f + (1f - (1f - t) * (1f - t)) * (if (i % 2 == 0) 0.48f else 0.30f))
        val puffCenter = Offset(
            x = center.x + cos(angle) * spread,
            y = center.y + sin(angle) * spread * 0.85f + riseOffset * (0.65f + (i % 3) * 0.25f),
        )
        val puffR = maxR * (0.24f + t * 0.34f) * (if (i % 3 == 0) 1.15f else 0.88f)
        val puffAlpha = fade * (0.52f + (if (i % 2 == 0) 0.18f else 0.05f))
        val outerColor = if (i % 3 == 0) Color(0xFF3E3554) else Color(0xFF282336)
        val innerColor = if (i % 2 == 0) Color(0xFF9C8FB8) else Color(0xFF6B6280)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    innerColor.copy(alpha = puffAlpha * 0.85f),
                    outerColor.copy(alpha = puffAlpha * 0.65f),
                    Color.Transparent,
                ),
                center = Offset(puffCenter.x - puffR * 0.12f, puffCenter.y - puffR * 0.14f),
                radius = puffR,
            ),
            radius = puffR,
            center = puffCenter,
        )
    }

    // Lingering central dense smoke crown rising slowly
    val coreR = maxR * (0.36f + t * 0.28f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFD6CEEA).copy(alpha = fade * 0.45f),
                Color(0xFF4A4260).copy(alpha = fade * 0.50f),
                Color.Transparent,
            ),
            center = Offset(center.x, center.y + riseOffset * 0.8f),
            radius = coreR,
        ),
        radius = coreR,
        center = Offset(center.x, center.y + riseOffset * 0.8f),
    )

    // Tiny shadow-ember motes scattering through the smoke
    for (i in 0 until 8) {
        val a = (2.0 * PI * i / 8.0).toFloat() + t * 0.9f
        val d = maxR * (0.20f + t * 0.72f)
        drawCircle(
            color = accent.copy(alpha = fade * 0.78f),
            radius = maxR * 0.036f * (1f - t * 0.5f),
            center = Offset(center.x + cos(a) * d, center.y + sin(a) * d + riseOffset * 0.5f),
        )
    }
}

private fun DrawScope.drawLavaScorch(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    accent: Color,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE082).copy(alpha = fade * 0.85f), accent.copy(alpha = fade * 0.65f), Color.Transparent),
            center = center,
            radius = maxR * (0.45f + t * 0.55f),
        ),
        radius = maxR * (0.45f + t * 0.55f),
        center = center,
    )
    drawCircle(
        color = Color(0xFFFF6B35).copy(alpha = fade * 0.8f),
        radius = maxR * (0.28f + t * 0.68f),
        center = center,
        style = Stroke(width = maxR * 0.07f * (1f - t * 0.5f)),
    )
    for (i in 0 until 8) {
        val a = (2.0 * PI * i / 8.0).toFloat() + t * 0.4f
        val d = maxR * (0.18f + t * 0.62f)
        drawCircle(
            color = (if (i % 2 == 0) Color(0xFFFFD166) else Color(0xFFFF3D00)).copy(alpha = fade),
            radius = maxR * 0.045f * (1f - t * 0.4f),
            center = Offset(center.x + cos(a) * d, center.y + sin(a) * d - t * maxR * 0.25f),
        )
    }
}

private fun DrawScope.drawRuneClaim(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    accent: Color,
    vfx: BandaiVfxPack,
) {
    drawVfxSprite(
        image = vfx.magicCircle,
        center = center,
        widthPx = maxR * (1.05f + t * 0.45f),
        rotationDeg = t * 90f,
        tint = accent,
        alpha = fade * 0.92f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    drawVfxSprite(
        image = vfx.starburst,
        center = center,
        widthPx = maxR * (0.70f + t * 0.50f),
        tint = Color.White,
        alpha = fade * 0.72f,
        blendMode = BlendMode.Screen,
    )
}

private fun DrawScope.drawPortalWarp(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    accent: Color,
    vfx: BandaiVfxPack,
) {
    drawVfxSprite(
        image = vfx.magicCircle,
        center = center,
        widthPx = maxR * (1.20f - t * 0.25f),
        rotationDeg = t * 220f,
        tint = accent,
        alpha = fade * 0.95f,
        blendMode = BlendMode.Screen,
        dualCore = true,
    )
    for (rIdx in 0 until 2) {
        val phase = (t + rIdx * 0.35f).coerceAtMost(1f)
        drawCircle(
            color = accent.copy(alpha = (1f - phase) * 0.85f),
            radius = maxR * (0.18f + phase * 0.72f),
            center = center,
            style = Stroke(width = 4.5f * (1f - phase) + 1.5f),
        )
    }
}

private fun DrawScope.drawWarningPulse(
    center: Offset,
    maxR: Float,
    t: Float,
    fade: Float,
    accent: Color,
) {
    val ring = maxR * (0.85f - t * 0.45f)
    drawCircle(
        color = accent.copy(alpha = (0.35f + 0.55f * fade)),
        radius = ring,
        center = center,
        style = Stroke(width = maxR * 0.08f),
    )
    drawCircle(
        color = accent.copy(alpha = 0.22f * fade),
        radius = maxR * 0.55f,
        center = center,
    )
}


