package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.game.RivalSkin
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Builds a high-contrast manga ink & tone ColorMatrix that transforms any rival
 * portrait (including user-imported photos) into stylized inked manga art.
 * Higher armor-break stages add a subtle dramatic blush/heat tint.
 */
fun mangaInkColorMatrix(armorBreakStage: Int, duotoneAccent: Color? = null): ColorMatrix {
    val contrast = 1.48f + (armorBreakStage.coerceIn(0, 4) * 0.08f)
    val brightness = -46f
    // Weighted luminance grayscale for crisp manga ink blacks & paper whites
    val lr = 0.299f * contrast
    val lg = 0.587f * contrast
    val lb = 0.114f * contrast
    // Slight warm manga paper highlight + faint rose flush on heavy armor break
    val redBoost = if (armorBreakStage >= 2) 1.07f + (armorBreakStage - 2) * 0.04f else 1.02f
    val greenBoost = if (armorBreakStage >= 3) 0.94f else 1.0f
    val blueBoost = if (duotoneAccent != null && duotoneAccent.blue > duotoneAccent.red) 1.04f else 0.96f

    return ColorMatrix(
        floatArrayOf(
            lr * redBoost, lg * redBoost, lb * redBoost, 0f, brightness,
            lr * greenBoost, lg * greenBoost, lb * greenBoost, 0f, brightness,
            lr * blueBoost, lg * blueBoost, lb * blueBoost, 0f, brightness,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

/**
 * Builds a warm, glossy, full-color rosy-blush anime ColorMatrix used by
 * Yandere-exclusive lewd rival variations instead of monochrome manga ink.
 */
fun lewdAnimeColorMatrix(armorBreakStage: Int): ColorMatrix {
    val s = armorBreakStage.coerceIn(0, 4)
    val sat = 1.28f + s * 0.05f
    val rW = 0.299f
    val gW = 0.587f
    val bW = 0.114f
    val inv = 1f - sat
    val redScale = 1.09f + s * 0.025f
    val greenScale = 0.96f
    val blueScale = 1.04f
    val redBias = 14f + s * 3.5f
    val greenBias = -2f
    val blueBias = 9f + s * 1.5f

    return ColorMatrix(
        floatArrayOf(
            (rW * inv + sat) * redScale, (gW * inv) * redScale, (bW * inv) * redScale, 0f, redBias,
            (rW * inv) * greenScale, (gW * inv + sat) * greenScale, (bW * inv) * greenScale, 0f, greenBias,
            (rW * inv) * blueScale, (gW * inv) * blueScale, (bW * inv + sat) * blueScale, 0f, blueBias,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

/**
 * Renders a rival character portrait transformed into an animated manga panel:
 * - High-contrast inked ColorMatrix + diagonal screentone halftone overlay
 * - Alive breathing bob + camera zoom-punch on normal cut-ins
 * - Recoil shake, white impact flash, jagged ink armor-crack fissures, and
 *   manga blush/shock ticks scaled by [armorBreakStage] (0..4)
 * - Flying metallic armor plate shards when [armorBroken] is true
 */
@Composable
fun MangaCharacterPortrait(
    skin: RivalSkin,
    customPath: String?,
    contentDescription: String,
    armorBreakStage: Int = 0,
    armorBroken: Boolean = false,
    accent: Color = skin.primaryAccent,
    eventKey: Any? = null,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopCenter,
    showEmotionTicks: Boolean = true,
    lewdAnimeFrame: Boolean = false,
) {
    val quality = LocalGraphicsQuality.current
    val impactAnim = remember(eventKey) { Animatable(0f) }

    LaunchedEffect(eventKey, armorBroken) {
        impactAnim.snapTo(0f)
        impactAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (armorBroken) 920 else 650,
                easing = LinearEasing,
            ),
        )
    }

    val breathe by if (quality.enableAmbientAnimations) {
        rememberInfiniteTransition(label = "mangaBreathe").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breatheVal",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    val t = impactAnim.value
    val enterZoom = 1.24f - 0.18f * (1f - (1f - t) * (1f - t))
    val recoilShakeX = if (armorBroken && t < 0.55f) {
        val decay = (1f - t / 0.55f)
        sin(t * 58f) * 14f * decay
    } else {
        0f
    }
    val recoilTilt = if (armorBroken && t < 0.65f) {
        val decay = (1f - t / 0.65f)
        sin(t * 32f) * 4.5f * decay
    } else {
        (breathe - 0.5f) * 1.4f
    }
    val breatheY = (breathe - 0.5f) * 6f
    val flashAlpha = when {
        armorBroken && t in 0.0f..0.16f -> (1f - t / 0.16f) * 0.72f
        !armorBroken && t in 0.0f..0.12f -> (1f - t / 0.12f) * 0.36f
        else -> 0f
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(skin.portraitRes)
    } else {
        null
    }
    val model: Any = if (!customPath.isNullOrBlank() && File(customPath).exists()) {
        File(customPath)
    } else {
        skin.portraitRes
    }
    val colorFilter = remember(armorBreakStage, accent, lewdAnimeFrame) {
        if (lewdAnimeFrame) {
            ColorFilter.colorMatrix(lewdAnimeColorMatrix(armorBreakStage))
        } else {
            ColorFilter.colorMatrix(mangaInkColorMatrix(armorBreakStage, accent))
        }
    }

    Box(
        modifier = modifier
            .background(if (lewdAnimeFrame) Color(0xFF280619) else Color(0xFFF6F1E6))
            .clip(RoundedCornerShape(if (lewdAnimeFrame) 8.dp else 4.dp)),
    ) {
        // Transformed inked manga character portrait with dynamic motion
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alignment = alignment,
            colorFilter = colorFilter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = enterZoom + breathe * 0.03f
                    scaleY = enterZoom + breathe * 0.03f
                    translationX = recoilShakeX
                    translationY = breatheY
                    rotationZ = recoilTilt
                },
        )

        // Overlay: either glossy full-color lewd anime fan-service FX OR inked manga tone FX
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (lewdAnimeFrame) {
                // Warm sakura/rose aura glow around the portrait
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            accent.copy(alpha = 0.22f + breathe * 0.10f),
                            Color(0xFF3A0722).copy(alpha = 0.42f),
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.44f),
                        radius = maxOf(size.width, size.height) * 0.72f,
                    ),
                )
                // Soft rosy blush glow wash across cheeks
                drawOval(
                    color = Color(0xFFFF4D8D).copy(alpha = 0.18f + breathe * 0.10f + armorBreakStage * 0.03f),
                    topLeft = Offset(size.width * 0.16f, size.height * 0.34f),
                    size = Size(size.width * 0.28f, size.height * 0.14f),
                )
                drawOval(
                    color = Color(0xFFFF4D8D).copy(alpha = 0.18f + breathe * 0.10f + armorBreakStage * 0.03f),
                    topLeft = Offset(size.width * 0.56f, size.height * 0.34f),
                    size = Size(size.width * 0.28f, size.height * 0.14f),
                )
                if (quality != GraphicsQuality.LOW) {
                    drawLewdAnimeHeartsAndPetals(
                        accent = accent,
                        phase = breathe,
                        intensity = if (armorBroken) 1f else 0.72f,
                    )
                }
            } else {
                // Soft bottom/side accent wash for anime manga pop
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            accent.copy(alpha = 0.24f + armorBreakStage * 0.04f),
                        ),
                    ),
                )

                // Diagonal halftone screentone dots on shadow edges
                if (quality != GraphicsQuality.LOW) {
                    drawHalftoneDots(
                        dotColor = Color(0xFF141016).copy(alpha = 0.26f),
                        spacing = 9.dp.toPx(),
                        maxRadius = 2.4.dp.toPx(),
                        edgeFocus = true,
                    )
                }
            }

            // Progressive armor-break cracks scaling with damage stage (1..4)
            if (armorBreakStage > 0) {
                drawArmorCrackFissures(
                    stage = armorBreakStage,
                    accent = accent,
                    reveal = if (armorBroken) (t / 0.25f).coerceIn(0f, 1f) else 1f,
                )
            }

            // Shock/blush emotion marks on armor break (always blush ticks in lewd anime mode)
            if (showEmotionTicks && (lewdAnimeFrame || armorBroken || armorBreakStage >= 2)) {
                drawMangaEmotionMarks(
                    stage = if (lewdAnimeFrame) maxOf(armorBreakStage, 1) else armorBreakStage.coerceAtLeast(1),
                    accent = if (lewdAnimeFrame) Color(0xFFFF4D94) else accent,
                    pulse = breathe,
                )
            }

            // Flying metallic armor plates shattering off on piece capture!
            if (armorBroken && t < 0.98f) {
                drawArmorBreakShards(
                    progress = t,
                    primarySteel = if (lewdAnimeFrame) Color(0xFFFFD6E7) else Color(0xFFDDE3EC),
                    accent = accent,
                    origin = Offset(size.width * 0.50f, size.height * 0.68f),
                    shardCount = if (quality.enableSpecularBloom) 11 else 7,
                )
            }

            // Crisp 2-frame impact flash (warm rose-white in lewd anime mode)
            if (flashAlpha > 0.01f) {
                val flashColor = if (lewdAnimeFrame) Color(0xFFFFE5F2) else Color.White
                drawRect(color = flashColor.copy(alpha = flashAlpha))
            }

            if (lewdAnimeFrame) {
                // Scalloped rose-gold & velvet double lace inner frame
                drawRect(
                    color = accent.copy(alpha = 0.92f),
                    style = Stroke(width = 2.6.dp.toPx()),
                )
                drawRect(
                    color = Color(0xFFFFE6F4).copy(alpha = 0.72f),
                    topLeft = Offset(3.5.dp.toPx(), 3.5.dp.toPx()),
                    size = Size(size.width - 7.dp.toPx(), size.height - 7.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
            } else {
                // Heavy inked inner manga frame stroke
                drawRect(
                    color = Color(0xFF0E0B10),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}

/**
 * Draws floating glossy hearts, bokeh sparkles, and drifting sakura petals inside
 * a Yandere-exclusive lewd anime cut-in frame.
 */
fun DrawScope.drawLewdAnimeHeartsAndPetals(
    accent: Color,
    phase: Float,
    intensity: Float = 1f,
) {
    val w = size.width
    val h = size.height
    val alphaBase = intensity.coerceIn(0.3f, 1f)

    // Floating heart motifs in corners & drifting upward
    val heartSpecs = listOf(
        Triple(0.14f, 0.22f - phase * 0.06f, 0.065f),
        Triple(0.86f, 0.19f + phase * 0.05f, 0.058f),
        Triple(0.18f, 0.78f - phase * 0.08f, 0.052f),
        Triple(0.84f, 0.74f - phase * 0.06f, 0.062f),
    )
    heartSpecs.forEachIndexed { idx, (fx, fy, fr) ->
        val cx = w * fx
        val cy = h * fy
        val hs = minOf(w, h) * fr * (0.92f + 0.16f * sin(phase * PI.toFloat() + idx))
        val heartPath = Path().apply {
            moveTo(cx, cy + hs * 0.72f)
            cubicTo(cx - hs * 1.15f, cy + hs * 0.05f, cx - hs * 1.0f, cy - hs * 0.85f, cx, cy - hs * 0.22f)
            cubicTo(cx + hs * 1.0f, cy - hs * 0.85f, cx + hs * 1.15f, cy + hs * 0.05f, cx, cy + hs * 0.72f)
            close()
        }
        val fillColor = if (idx % 2 == 0) accent else Color(0xFFFF8AC4)
        drawPath(heartPath, color = fillColor.copy(alpha = 0.76f * alphaBase))
        drawPath(
            heartPath,
            color = Color(0xFFFFF0F7).copy(alpha = 0.80f * alphaBase),
            style = Stroke(width = 1.dp.toPx()),
        )
    }

    // Soft glowing anime bokeh orbs & star glints
    val orbs = listOf(
        Offset(w * 0.28f, h * (0.14f + phase * 0.04f)),
        Offset(w * 0.74f, h * (0.30f - phase * 0.05f)),
        Offset(w * 0.50f, h * (0.86f - phase * 0.04f)),
    )
    orbs.forEachIndexed { i, pt ->
        val r = (3.5f + i * 1.2f).dp.toPx()
        drawCircle(
            color = Color(0xFFFFE4F2).copy(alpha = (0.42f + 0.24f * phase) * alphaBase),
            radius = r,
            center = pt,
        )
    }

    // Drifting glossy kiss silhouette accent in upper corner
    val kx = w * 0.80f
    val ky = h * 0.14f
    val ks = (5.5f.dp.toPx())
    val lipPath = Path().apply {
        moveTo(kx - ks, ky)
        quadraticTo(kx - ks * 0.3f, ky - ks * 0.75f, kx, ky - ks * 0.2f)
        quadraticTo(kx + ks * 0.3f, ky - ks * 0.75f, kx + ks, ky)
        quadraticTo(kx, ky + ks * 0.85f, kx - ks, ky)
        close()
    }
    rotate(degrees = -14f, pivot = Offset(kx, ky)) {
        drawPath(lipPath, color = Color(0xFFE11D48).copy(alpha = 0.58f * alphaBase))
    }
}

/**
 * Animated radial manga concentration/speed lines (shuchu-sen) streaming inward
 * toward the panel center for authentic action-page energy.
 */
@Composable
fun MangaSpeedLinesCanvas(
    accent: Color,
    isLeftFocused: Boolean,
    isArmorBreak: Boolean,
    modifier: Modifier = Modifier,
) {
    val quality = LocalGraphicsQuality.current
    val tick by if (quality.enableAmbientAnimations) {
        rememberInfiniteTransition(label = "mangaSpeed").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(420, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "speedTick",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val focusX = if (isLeftFocused) w * 0.22f else w * 0.78f
        val focusY = h * 0.52f
        val lineCount = if (quality.enableSpecularBloom) 30 else 18
        val outerR = maxOf(w, h) * 1.15f
        val jitter = (tick * 12f).toInt() * 3.1f

        for (i in 0 until lineCount) {
            val baseAngle = (i * (360f / lineCount) + (if (i % 2 == 0) jitter else -jitter * 0.6f)) * (PI / 180.0)
            val innerR = (if (isArmorBreak) 0.14f else 0.22f) * minOf(w, h) + (i % 4) * 16f
            val sx = focusX + cos(baseAngle).toFloat() * innerR
            val sy = focusY + sin(baseAngle).toFloat() * innerR
            val ex = focusX + cos(baseAngle).toFloat() * outerR
            val ey = focusY + sin(baseAngle).toFloat() * outerR
            val inkColor = when {
                isArmorBreak && i % 4 == 0 -> accent.copy(alpha = 0.55f)
                i % 3 == 0 -> Color(0xFF0E0B10).copy(alpha = 0.48f)
                else -> Color(0xFF0E0B10).copy(alpha = 0.22f)
            }
            val strokeW = when {
                i % 5 == 0 -> 4.2f
                i % 2 == 0 -> 2.4f
                else -> 1.2f
            }
            drawLine(
                color = inkColor,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Full-width burst of inked metallic armor plates shattering outward across a
 * battle transition or manga cut-in strip.
 */
fun DrawScope.drawArmorBreakShards(
    progress: Float,
    primarySteel: Color,
    accent: Color,
    origin: Offset,
    shardCount: Int = 12,
) {
    val t = progress.coerceIn(0f, 1f)
    val eased = 1f - (1f - t) * (1f - t)
    val fade = (1f - ((t - 0.58f) / 0.42f).coerceIn(0f, 1f))
    if (fade <= 0.01f) return

    val maxSpan = maxOf(size.width, size.height) * 0.58f
    for (i in 0 until shardCount) {
        val angleDeg = (i * (360f / shardCount) - 35f + (i % 3) * 14f)
        val rad = angleDeg * (PI / 180.0)
        val speedMul = 0.55f + (i % 4) * 0.26f
        val dist = maxSpan * eased * speedMul
        val gravity = t * t * size.height * 0.32f
        val cx = origin.x + cos(rad).toFloat() * dist
        val cy = origin.y + sin(rad).toFloat() * dist * 0.85f + gravity
        val rot = (i * 47f) + t * (if (i % 2 == 0) 290f else -250f)
        val sz = (7f + (i % 4) * 3.8f).dp.toPx()

        rotate(degrees = rot, pivot = Offset(cx, cy)) {
            val platePath = Path().apply {
                when (i % 3) {
                    0 -> {
                        // Curved pauldron armor fragment
                        moveTo(cx - sz * 1.1f, cy - sz * 0.45f)
                        lineTo(cx + sz * 0.9f, cy - sz * 0.65f)
                        lineTo(cx + sz * 1.15f, cy + sz * 0.35f)
                        lineTo(cx - sz * 0.55f, cy + sz * 0.62f)
                        close()
                    }
                    1 -> {
                        // Jagged steel plate splinter
                        moveTo(cx, cy - sz * 1.1f)
                        lineTo(cx + sz * 0.82f, cy - sz * 0.1f)
                        lineTo(cx + sz * 0.3f, cy + sz * 0.95f)
                        lineTo(cx - sz * 0.72f, cy + sz * 0.25f)
                        close()
                    }
                    else -> {
                        // Cracked trim shard
                        moveTo(cx - sz * 0.85f, cy - sz * 0.35f)
                        lineTo(cx + sz * 1.05f, cy - sz * 0.1f)
                        lineTo(cx - sz * 0.2f, cy + sz * 0.85f)
                        close()
                    }
                }
            }
            val fillBrush = Brush.linearGradient(
                colors = if (i % 4 == 0) {
                    listOf(Color.White.copy(alpha = fade), accent.copy(alpha = 0.92f * fade))
                } else {
                    listOf(Color.White.copy(alpha = fade), primarySteel.copy(alpha = fade), Color(0xFF4F5566).copy(alpha = fade))
                },
                start = Offset(cx - sz, cy - sz),
                end = Offset(cx + sz, cy + sz),
            )
            drawPath(path = platePath, brush = fillBrush)
            // Heavy black manga ink outline on every armor fragment
            drawPath(
                path = platePath,
                color = Color(0xFF0E0B10).copy(alpha = fade),
                style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round),
            )
            // White speed glint trail behind flying armor shard
            val trailLen = sz * 1.4f
            drawLine(
                color = Color.White.copy(alpha = 0.65f * fade),
                start = Offset(cx - cos(rad).toFloat() * trailLen, cy - sin(rad).toFloat() * trailLen),
                end = Offset(cx, cy),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Diagonal manga screentone halftone dot pattern concentrated along panel margins.
 */
fun DrawScope.drawHalftoneDots(
    dotColor: Color,
    spacing: Float,
    maxRadius: Float,
    edgeFocus: Boolean = true,
) {
    val cols = (size.width / spacing).toInt() + 1
    val rows = (size.height / spacing).toInt() + 1
    for (r in 0..rows) {
        val y = r * spacing
        val rowOffset = if (r % 2 == 0) 0f else spacing * 0.5f
        for (c in 0..cols) {
            val x = c * spacing + rowOffset
            val fracY = (y / size.height).coerceIn(0f, 1f)
            val fracX = (x / size.width).coerceIn(0f, 1f)
            val factor = if (edgeFocus) {
                val edgeY = maxOf(0f, 1f - minOf(fracY, 1f - fracY) * 2.8f)
                val edgeX = maxOf(0f, 1f - minOf(fracX, 1f - fracX) * 3.1f)
                maxOf(edgeY, edgeX)
            } else {
                0.7f
            }
            if (factor > 0.14f) {
                drawCircle(
                    color = dotColor,
                    radius = maxRadius * factor,
                    center = Offset(x, y),
                )
            }
        }
    }
}

/**
 * Draws progressive inked armor cracks across the lower chest/shoulder area
 * of a character portrait (stage 1..4).
 */
fun DrawScope.drawArmorCrackFissures(
    stage: Int,
    accent: Color,
    reveal: Float = 1f,
) {
    val s = stage.coerceIn(0, 4)
    if (s == 0) return
    val w = size.width
    val h = size.height
    val r = reveal.coerceIn(0f, 1f)

    // Stage 1: Left shoulder pauldron crack
    val crack1 = Path().apply {
        moveTo(w * 0.12f, h * 0.62f)
        lineTo(w * (0.12f + 0.16f * r), h * (0.62f + 0.12f * r))
        lineTo(w * (0.12f + 0.24f * r), h * (0.62f + 0.26f * r))
    }
    drawCrackStroke(crack1, accent)

    // Stage 2: Right breastplate fracture + branching chip
    if (s >= 2) {
        val crack2 = Path().apply {
            moveTo(w * 0.86f, h * 0.56f)
            lineTo(w * (0.86f - 0.18f * r), h * (0.56f + 0.13f * r))
            lineTo(w * (0.86f - 0.30f * r), h * (0.56f + 0.22f * r))
            lineTo(w * (0.86f - 0.22f * r), h * (0.56f + 0.38f * r))
        }
        drawCrackStroke(crack2, accent)
    }

    // Stage 3: Shattered center crest seam + white broken armor gap
    if (s >= 3) {
        val crack3 = Path().apply {
            moveTo(w * 0.35f, h * 0.80f)
            lineTo(w * 0.48f, h * 0.68f)
            lineTo(w * 0.58f, h * 0.78f)
            lineTo(w * 0.72f, h * 0.90f)
        }
        drawCrackStroke(crack3, Color.White)
        // Exposed triangular chipped armor plate cutout near shoulder
        val chipHole = Path().apply {
            moveTo(w * 0.16f, h * 0.70f)
            lineTo(w * 0.31f, h * 0.74f)
            lineTo(w * 0.24f, h * 0.89f)
            close()
        }
        drawPath(chipHole, color = Color(0xFF0E0B10).copy(alpha = 0.72f * r))
        drawPath(chipHole, color = Color.White.copy(alpha = 0.75f * r), style = Stroke(width = 1.4.dp.toPx()))
    }

    // Stage 4: Heavy critical armor shatter with glowing drama rim
    if (s >= 4) {
        val chipHole2 = Path().apply {
            moveTo(w * 0.84f, h * 0.66f)
            lineTo(w * 0.68f, h * 0.72f)
            lineTo(w * 0.76f, h * 0.88f)
            close()
        }
        drawPath(chipHole2, color = accent.copy(alpha = 0.42f * r))
        drawPath(chipHole2, color = Color(0xFF0E0B10).copy(alpha = 0.85f * r), style = Stroke(width = 2.dp.toPx()))
    }
}

private fun DrawScope.drawCrackStroke(path: Path, highlight: Color) {
    drawPath(
        path = path,
        color = Color(0xFF0E0B10).copy(alpha = 0.92f),
        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter),
    )
    drawPath(
        path = path,
        color = highlight.copy(alpha = 0.92f),
        style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter),
    )
}

/**
 * Draws classic manga emotion marks (diagonal blush hatch marks, shock spark,
 * and tiny sweatdrop) when a character takes armor damage.
 */
private fun DrawScope.drawMangaEmotionMarks(
    stage: Int,
    accent: Color,
    pulse: Float,
) {
    val w = size.width
    val h = size.height

    // Classic diagonal manga blush hatch lines across cheeks
    val hatchColor = accent.copy(alpha = 0.72f)
    for (i in 0..2) {
        val dx = i * 4.5.dp.toPx()
        drawLine(
            color = hatchColor,
            start = Offset(w * 0.28f + dx, h * 0.43f),
            end = Offset(w * 0.25f + dx, h * 0.49f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = hatchColor,
            start = Offset(w * 0.66f + dx, h * 0.43f),
            end = Offset(w * 0.63f + dx, h * 0.49f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Tiny manga sweatdrop near temple on stage >= 2
    if (stage >= 2) {
        val dropY = h * 0.22f + pulse * 4.dp.toPx()
        val dropX = w * 0.80f
        val dropPath = Path().apply {
            moveTo(dropX, dropY - 5.dp.toPx())
            quadraticTo(dropX + 4.5.dp.toPx(), dropY + 2.dp.toPx(), dropX, dropY + 6.dp.toPx())
            quadraticTo(dropX - 4.5.dp.toPx(), dropY + 2.dp.toPx(), dropX, dropY - 5.dp.toPx())
            close()
        }
        drawPath(dropPath, color = Color(0xFFE9F8FF))
        drawPath(dropPath, color = Color(0xFF0E0B10), style = Stroke(width = 1.3.dp.toPx()))
    }
}

/**
 * Tilted comic/manga sound-effect stamp (e.g. "CRACK!", "SHATTER!", "BREAK!").
 */
@Composable
fun MangaSfxStamp(
    text: String,
    accent: Color,
    fontSize: TextUnit = 13.sp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = -6f }
            .background(Color(0xFF0E0B10), RoundedCornerShape(4.dp))
            .padding(2.dp)
            .background(accent, RoundedCornerShape(3.dp))
            .border(1.2.dp, Color.White, RoundedCornerShape(3.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            letterSpacing = 0.8.sp,
            color = Color(0xFF0E0B10),
            maxLines = 1,
        )
    }
}

/**
 * Compact 4-segment armor plate bar rendered under a rival knight's HUD badge
 * to visualize progressive armor loss across the match.
 */
@Composable
fun ArmorIntegrityBar(
    armorBreakStage: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    segmentHeight: Dp = 3.5.dp,
) {
    val intactPlates = (4 - armorBreakStage.coerceIn(0, 4)).coerceIn(0, 4)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(4) { idx ->
            val intact = idx < intactPlates
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(segmentHeight)
                    .clip(RoundedCornerShape(1.dp))
                    .background(
                        if (intact) accent else Color(0xFF2B2430),
                    )
                    .border(
                        width = 0.5.dp,
                        color = if (intact) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(1.dp),
                    ),
            )
        }
    }
}
