package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.WaifuPullResult
import com.example.game.WaifuRarity
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.SakuraRose
import com.example.ui.theme.VelvetPlumVoid
import com.example.ui.theme.WarmIvory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class ClashSpark(
    val angleRad: Float,
    val speed: Float,
    val length: Float,
    val radius: Float,
    val delay: Float,
    val hueVariant: Int,
)

private const val PORTRAIT_ASPECT = 896f / 1200f

/**
 * High-impact Bandai-style per-theme pack opening clash animation played before revealing pulled cards:
 * - Default (Classic Gothic) theme: Over a painted cathedral summon hall with a rotating arcane astrolabe,
 *   two forged Damascus pendulum battle-axes sweep down leaving crescent plasma trails, hitstop-clash with
 *   a 2-frame Sakuga impact flash, and erupt into painted starburst shockwaves & rarity-colored spark streaks.
 * - Yandere theme: Over a painted crimson-rose eclipse shrine, full upper-body portraits of Aurelia & Carmilla
 *   (not card frames) slam together from opposite sides with tapered ink speedlines and glowing love-heart eyes
 *   lit in the highest pulled card's rarity color.
 */
@Composable
fun PackOpeningAnimationOverlay(
    results: List<WaifuPullResult>,
    yandereModeActive: Boolean,
    animationKey: Any,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val highestCard = remember(results) {
        results.maxByOrNull { it.card.rarity.sortOrder }?.card
    } ?: return
    val rarity = highestCard.rarity
    val isSecret = rarity.isSecret
    val progress = remember(animationKey) { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    val vfx = rememberBandaiVfxPack()
    val sparks = remember(animationKey) {
        val rng = Random(animationKey.hashCode())
        List(56) { idx ->
            ClashSpark(
                angleRad = (rng.nextFloat() * 2f * PI.toFloat()),
                speed = 0.28f + rng.nextFloat() * 0.96f,
                length = 28f + rng.nextFloat() * 68f,
                radius = 2.6f + rng.nextFloat() * 5.6f,
                delay = rng.nextFloat() * 0.08f,
                hueVariant = idx % 3,
            )
        }
    }

    LaunchedEffect(animationKey) {
        val duration = if (yandereModeActive) 2250 else 2100
        var impacted = false
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = LinearEasing),
        ) {
            if (!impacted && value >= 0.40f) {
                impacted = true
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
        onFinished()
    }

    val p = progress.value
    val masterAlpha = when {
        p < 0.05f -> (p / 0.05f).coerceIn(0f, 1f)
        p > 0.89f -> ((1f - p) / 0.11f).coerceIn(0f, 1f)
        else -> 1f
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f)
            .alpha(masterAlpha)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onFinished,
            )
            .testTag(if (yandereModeActive) "pack_anim_yandere" else "pack_anim_pendulum"),
    ) {
        if (yandereModeActive) {
            YandereRivalSlamScene(
                progress = p,
                rarity = rarity,
                isSecret = isSecret,
                sparks = sparks,
                vfx = vfx,
            )
        } else {
            GothicPendulumAxesScene(
                progress = p,
                rarity = rarity,
                isSecret = isSecret,
                sparks = sparks,
                vfx = vfx,
            )
        }

        // Gilded rarity reveal crest banner after impact
        val badgeAlpha = ((p - 0.46f) / 0.15f).coerceIn(0f, 1f)
        if (badgeAlpha > 0f) {
            val badgeAccent = rarity.accentColor
            val bannerTitle = when {
                isSecret -> "SECRET RELIC AWAKENED!"
                yandereModeActive -> "${rarity.displayName.uppercase()} DEVOTION!"
                else -> "${rarity.displayName.uppercase()} FORGED!"
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp, start = 24.dp, end = 24.dp)
                    .graphicsLayer {
                        alpha = badgeAlpha
                        val pop = 0.84f + 0.16f * badgeAlpha
                        scaleX = pop
                        scaleY = pop
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = (if (yandereModeActive) VelvetPlumVoid else ObsidianNight).copy(alpha = 0.92f),
                    border = BorderStroke(1.8.dp, badgeAccent),
                    shadowElevation = 16.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Icon(
                            imageVector = if (yandereModeActive) Icons.Filled.Favorite else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = badgeAccent,
                            modifier = Modifier.size(21.dp),
                        )
                        Text(
                            text = bannerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 1.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            color = WarmIvory,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Text(
                    text = "Tap anywhere to reveal",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmIvory.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun GothicPendulumAxesScene(
    progress: Float,
    rarity: WaifuRarity,
    isSecret: Boolean,
    sparks: List<ClashSpark>,
    vfx: BandaiVfxPack,
) {
    val impactT = 0.42f
    // Brief Sakuga hitstop hold at the instant of collision (0.42..0.46)
    val swingFraction = when {
        progress <= impactT -> {
            val t = (progress / impactT).coerceIn(0f, 1f)
            t * t * (1.28f - 0.28f * t)
        }
        progress <= impactT + 0.045f -> 1f
        progress <= 0.72f -> {
            val r = (progress - impactT - 0.045f) / 0.255f
            1f - sin(r * PI.toFloat()) * 0.13f
        }
        else -> 0.96f
    }
    val impactAge = ((progress - impactT) / (1f - impactT)).coerceIn(0f, 1f)
    val isImpactFrame = progress in impactT..(impactT + 0.036f)
    val cameraZoom = when {
        progress < impactT -> 1.03f + swingFraction * 0.08f
        progress < impactT + 0.14f -> 1.15f - ((progress - impactT) / 0.14f) * 0.07f
        else -> 1.08f - impactAge * 0.04f
    }
    val shakeIntensity = if (progress in impactT..(impactT + 0.18f)) {
        (1f - (progress - impactT) / 0.18f) * 24f
    } else 0f
    val shakeX = sin(progress * 175f) * shakeIntensity
    val shakeY = cos(progress * 145f) * shakeIntensity * 0.72f

    val primarySpark = rarity.accentColor
    val secondarySpark = if (isSecret) Color(0xFFFFD54F) else rarity.glowColor
    val tertiarySpark = if (isSecret) Color(0xFFFF4D9E) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .graphicsLayer {
                scaleX = cameraZoom
                scaleY = cameraZoom
                translationX = shakeX
                translationY = shakeY
            },
    ) {
        // Painted Bandai cathedral summon hall backdrop
        Image(
            painter = painterResource(R.drawable.img_arena_gothic_hall_1798552786362),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Cinematic lighting grade + painted VFX + forged axes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.47f
            val minDim = minOf(w, h)

            // Deep dramatic vignette framing the clash center
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primarySpark.copy(alpha = if (progress >= impactT) 0.22f * (1f - impactAge * 0.4f) else 0.08f),
                        Color(0x8808050C),
                        Color(0xDD040207),
                    ),
                    center = Offset(cx, cy),
                    radius = maxOf(w, h) * 0.72f,
                ),
            )

            // Rotating ornate gothic summoning astrolabe behind the altar
            val circleSize = minDim * (0.72f + if (progress >= impactT) impactAge * 0.16f else swingFraction * 0.08f)
            val circleAlpha = when {
                progress < impactT -> 0.24f + swingFraction * 0.40f
                else -> (0.78f - impactAge * 0.26f).coerceIn(0.35f, 0.85f)
            }
            drawVfxSprite(
                image = vfx.magicCircle,
                center = Offset(cx, cy),
                widthPx = circleSize,
                heightPx = circleSize,
                rotationDeg = progress * (if (progress < impactT) 110f else 175f),
                tint = primarySpark,
                alpha = circleAlpha,
                blendMode = BlendMode.Screen,
                dualCore = isSecret || progress >= impactT,
            )

            // Tapered speedlines surging during the drop and impact
            val speedAlpha = when {
                progress < impactT -> swingFraction * 0.28f
                progress < impactT + 0.22f -> (1f - (progress - impactT) / 0.22f) * 0.56f
                else -> 0.10f
            }
            drawTaperedRadialSpeedlines(
                center = Offset(cx, cy),
                innerRadius = minDim * (0.14f + impactAge * 0.18f),
                outerRadius = maxOf(w, h) * 0.85f,
                count = 28,
                color = if (isImpactFrame) Color.White else primarySpark,
                alpha = speedAlpha,
                phaseOffsetRad = progress * 1.4f,
                seed = 7,
            )

            // Pendulum pivot geometry
            val leftPivot = Offset(w * 0.06f, -h * 0.04f)
            val rightPivot = Offset(w * 0.94f, -h * 0.04f)
            val dx = cx - leftPivot.x
            val dy = cy - leftPivot.y
            val armLen = sqrt(dx * dx + dy * dy)
            val clashAngleLeft = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dy.toDouble())).toFloat()
            val leftAngleFromVert = (1f - swingFraction) * (-76f) + swingFraction * (clashAngleLeft - 2.5f)
            val rightAngleFromVert = -leftAngleFromVert

            // Painted metallic slash crescent ribbons trailing behind each swinging blade
            if (progress in 0.10f..0.64f) {
                val trailAlpha = when {
                    progress < impactT -> ((progress - 0.10f) / 0.32f).coerceIn(0f, 1f) * 0.88f
                    else -> (1f - (progress - impactT) / 0.22f).coerceIn(0f, 1f) * 0.92f
                }
                val slashW = minDim * 0.78f
                drawVfxSprite(
                    image = vfx.slash,
                    center = Offset(cx - w * 0.10f * (1f - swingFraction * 0.85f), cy),
                    widthPx = slashW,
                    rotationDeg = 28f - swingFraction * 12f,
                    tint = primarySpark,
                    alpha = trailAlpha,
                    blendMode = BlendMode.Screen,
                    dualCore = true,
                )
                drawVfxSprite(
                    image = vfx.slash,
                    center = Offset(cx + w * 0.10f * (1f - swingFraction * 0.85f), cy),
                    widthPx = slashW,
                    rotationDeg = -28f + swingFraction * 12f,
                    tint = secondarySpark,
                    alpha = trailAlpha,
                    blendMode = BlendMode.Screen,
                    dualCore = true,
                    flipX = true,
                )
            }

            // Two heavy forged Damascus battle-axes
            drawForgedPendulumAxe(
                pivot = leftPivot,
                armLength = armLen,
                angleFromVerticalDeg = leftAngleFromVert,
                bladeFacesRight = true,
                glowColor = primarySpark,
                glowAlpha = if (progress >= impactT) 0.95f else swingFraction * 0.55f,
            )
            drawForgedPendulumAxe(
                pivot = rightPivot,
                armLength = armLen,
                angleFromVerticalDeg = rightAngleFromVert,
                bladeFacesRight = false,
                glowColor = primarySpark,
                glowAlpha = if (progress >= impactT) 0.95f else swingFraction * 0.55f,
            )

            // Impact eruption: starburst + anamorphic flare + shockwave rings + diamond ember streaks
            if (progress >= impactT) {
                val burstAlpha = (1f - impactAge * 0.95f).coerceIn(0f, 1f)
                val burstSize = minDim * (0.42f + impactAge * 0.95f)
                drawVfxSprite(
                    image = vfx.starburst,
                    center = Offset(cx, cy),
                    widthPx = burstSize,
                    heightPx = burstSize,
                    rotationDeg = impactAge * 24f,
                    tint = primarySpark,
                    alpha = burstAlpha,
                    blendMode = BlendMode.Screen,
                    dualCore = true,
                )
                drawAnamorphicFlare(
                    center = Offset(cx, cy),
                    radius = minDim * (0.34f - impactAge * 0.08f).coerceAtLeast(18f),
                    color = primarySpark,
                    alpha = (1f - impactAge * 1.15f).coerceIn(0f, 1f),
                )

                // Refracting dual shockwave rings
                val ringR1 = minDim * (0.06f + impactAge * 0.80f)
                val ringR2 = minDim * (0.03f + (impactAge * 1.18f).coerceAtMost(1f) * 0.52f)
                drawCircle(
                    color = primarySpark.copy(alpha = (1f - impactAge).coerceIn(0f, 1f) * 0.88f),
                    radius = ringR1,
                    center = Offset(cx, cy),
                    style = Stroke(width = (20f * (1f - impactAge)).coerceAtLeast(2f)),
                )
                drawCircle(
                    color = tertiarySpark.copy(alpha = (1f - impactAge).coerceIn(0f, 1f) * 0.85f),
                    radius = ringR2,
                    center = Offset(cx, cy),
                    style = Stroke(width = (9f * (1f - impactAge)).coerceAtLeast(1.5f)),
                )

                // Tapered diamond-shard ballistic ember streaks
                val maxDist = minDim * 0.78f
                for (spark in sparks) {
                    val st = ((impactAge - spark.delay) / (1f - spark.delay)).coerceIn(0f, 1f)
                    if (st <= 0f) continue
                    val ease = 1f - (1f - st) * (1f - st) * (1f - st)
                    val dist = ease * maxDist * spark.speed
                    val gravity = st * st * h * 0.24f
                    val px = cx + cos(spark.angleRad) * dist
                    val py = cy + sin(spark.angleRad) * dist + gravity
                    val tailDist = (dist - spark.length * (1.1f - st * 0.55f)).coerceAtLeast(0f)
                    val tx = cx + cos(spark.angleRad) * tailDist
                    val ty = cy + sin(spark.angleRad) * tailDist + gravity * 0.72f
                    val sparkColor = when (spark.hueVariant) {
                        0 -> primarySpark
                        1 -> secondarySpark
                        else -> tertiarySpark
                    }
                    drawTaperedSparkStreak(
                        head = Offset(px, py),
                        tail = Offset(tx, ty),
                        widthPx = (spark.radius * (1.2f - st * 0.4f)).coerceAtLeast(1.5f),
                        color = sparkColor,
                        alpha = (1f - st).coerceIn(0f, 1f),
                    )
                }
            }

            // Crisp 2-frame Bandai/Sakuga high-contrast impact flash
            if (isImpactFrame) {
                drawRect(color = Color.White.copy(alpha = 0.62f))
                drawTaperedRadialSpeedlines(
                    center = Offset(cx, cy),
                    innerRadius = minDim * 0.12f,
                    outerRadius = maxOf(w, h) * 0.9f,
                    count = 22,
                    color = ObsidianNight,
                    alpha = 0.58f,
                    seed = 19,
                )
            } else if (progress in (impactT + 0.036f)..(impactT + 0.14f)) {
                val f = 1f - (progress - (impactT + 0.036f)) / 0.104f
                drawRect(
                    color = primarySpark.copy(alpha = f * 0.36f),
                    blendMode = BlendMode.Screen,
                )
            }
        }
    }
}

private fun DrawScope.drawForgedPendulumAxe(
    pivot: Offset,
    armLength: Float,
    angleFromVerticalDeg: Float,
    bladeFacesRight: Boolean,
    glowColor: Color,
    glowAlpha: Float,
) {
    val dir = if (bladeFacesRight) 1f else -1f
    withTransform({
        translate(left = pivot.x, top = pivot.y)
        rotate(degrees = -angleFromVerticalDeg, pivot = Offset.Zero)
    }) {
        // Dark wrought-iron shaft with specular metallic highlight ridge
        drawLine(
            color = Color(0xFF140E18),
            start = Offset.Zero,
            end = Offset(0f, armLength + 28f),
            strokeWidth = 24f,
            cap = StrokeCap.Round,
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF28202F), Color(0xFF7D7489), Color(0xFF241E28)),
                startX = -10f,
                endX = 10f,
            ),
            start = Offset.Zero,
            end = Offset(0f, armLength + 22f),
            strokeWidth = 14f,
            cap = StrokeCap.Round,
        )
        // Engraved brass grip bands with rivet highlights
        for (bandFrac in listOf(0.24f, 0.48f, 0.72f, 0.86f)) {
            val by = armLength * bandFrac
            drawLine(
                color = Color(0xFF3E2B0D),
                start = Offset(-15f, by),
                end = Offset(15f, by),
                strokeWidth = 11f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = BrassGoldBright,
                start = Offset(-12f, by - 1f),
                end = Offset(12f, by - 1f),
                strokeWidth = 5.5f,
                cap = StrokeCap.Round,
            )
        }

        val headY = armLength - 14f
        // Outer dark forged body of heavy crescent executioner blade
        val bladePath = Path().apply {
            moveTo(0f, headY - 56f)
            quadraticTo(dir * 56f, headY - 42f, dir * 114f, headY - 88f)
            quadraticTo(dir * 156f, headY, dir * 118f, headY + 98f)
            quadraticTo(dir * 58f, headY + 48f, 0f, headY + 56f)
            close()
        }
        // Inner beveled steel fuller plane for 3D metallic depth
        val innerBevel = Path().apply {
            moveTo(dir * 16f, headY - 38f)
            quadraticTo(dir * 58f, headY - 28f, dir * 92f, headY - 62f)
            quadraticTo(dir * 114f, headY, dir * 94f, headY + 68f)
            quadraticTo(dir * 58f, headY + 32f, dir * 16f, headY + 38f)
            close()
        }
        val edgeCurve = Path().apply {
            moveTo(dir * 114f, headY - 88f)
            quadraticTo(dir * 156f, headY, dir * 118f, headY + 98f)
        }

        // Drop shadow halo behind blade
        drawPath(
            path = bladePath,
            color = Color.Black.copy(alpha = 0.55f),
            style = Stroke(width = 10f, join = StrokeJoin.Round),
        )
        // Damascus steel multi-stop sheen
        drawPath(
            path = bladePath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF282633), Color(0xFF8C94A8), Color(0xFFE7ECF5), Color(0xFF47495A)),
                start = Offset(0f, headY - 78f),
                end = Offset(dir * 144f, headY + 72f),
            ),
        )
        // Recessed fuller darkening for crisp forged silhouette
        drawPath(
            path = innerBevel,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1F1B26), Color(0xFF484459), Color(0xFF1D1924)),
                start = Offset(dir * 14f, headY - 40f),
                end = Offset(dir * 100f, headY + 40f),
            ),
        )
        // Gilded filigree collar trim
        drawPath(
            path = bladePath,
            color = BrassGold.copy(alpha = 0.85f),
            style = Stroke(width = 4f, join = StrokeJoin.Round),
        )
        // Glowing rarity rune channel along the inner arc
        drawPath(
            path = innerBevel,
            color = glowColor.copy(alpha = glowAlpha * 0.65f),
            style = Stroke(width = 2.8f),
        )
        // Razor incandescent cutting edge glow
        drawPath(
            path = edgeCurve,
            color = glowColor.copy(alpha = glowAlpha * 0.78f),
            style = Stroke(width = 15f, cap = StrokeCap.Round),
        )
        drawPath(
            path = edgeCurve,
            color = Color.White.copy(alpha = glowAlpha * 0.96f),
            style = Stroke(width = 4f, cap = StrokeCap.Round),
        )

        // Forged back counter-spike
        val spikePath = Path().apply {
            moveTo(0f, headY - 20f)
            lineTo(-dir * 52f, headY)
            lineTo(0f, headY + 20f)
            close()
        }
        drawPath(
            path = spikePath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF3E3B4A), Color(0xFFD5DCE8), Color(0xFF2B2834)),
                start = Offset(0f, headY - 20f),
                end = Offset(-dir * 52f, headY + 12f),
            ),
        )
        drawPath(path = spikePath, color = BrassGold, style = Stroke(width = 2.2f))

        // Riveted brass socket medallion
        drawCircle(color = Color(0xFF2E1E0A), radius = 19f, center = Offset(0f, headY))
        drawCircle(color = BrassGoldBright, radius = 14f, center = Offset(0f, headY))
        drawCircle(color = glowColor.copy(alpha = glowAlpha.coerceAtLeast(0.4f)), radius = 7f, center = Offset(0f, headY))
    }
}

@Composable
private fun YandereRivalSlamScene(
    progress: Float,
    rarity: WaifuRarity,
    isSecret: Boolean,
    sparks: List<ClashSpark>,
    vfx: BandaiVfxPack,
) {
    val impactT = 0.38f
    val slideFraction = when {
        progress <= impactT -> {
            val t = (progress / impactT).coerceIn(0f, 1f)
            t * t * t
        }
        progress <= impactT + 0.04f -> 1f // brief hitstop lock
        progress <= 0.60f -> {
            val r = (progress - impactT - 0.04f) / 0.18f
            1f - sin(r * PI.toFloat()) * 0.07f
        }
        else -> 1f
    }
    val impactAge = ((progress - impactT) / (1f - impactT)).coerceIn(0f, 1f)
    val isImpactFrame = progress in impactT..(impactT + 0.035f)
    val cameraZoom = when {
        progress < impactT -> 1.02f + slideFraction * 0.06f
        progress < impactT + 0.14f -> 1.13f - ((progress - impactT) / 0.14f) * 0.06f
        else -> 1.07f - impactAge * 0.03f
    }
    val shakeIntensity = if (progress in impactT..(impactT + 0.17f)) {
        (1f - (progress - impactT) / 0.17f) * 24f
    } else 0f
    val shakeX = sin(progress * 185f) * shakeIntensity
    val shakeY = cos(progress * 145f) * shakeIntensity * 0.65f

    val heartEyeGlow = if (progress >= impactT) {
        val ramp = ((progress - impactT) / 0.11f).coerceIn(0f, 1f)
        val pulse = 0.90f + 0.16f * sin((progress - impactT) * 28f)
        (ramp * pulse).coerceIn(0f, 1.18f)
    } else 0f

    val heartColor = rarity.accentColor
    val heartSecondary = if (isSecret) Color(0xFFFFD54F) else rarity.glowColor

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VelvetPlumVoid)
            .graphicsLayer {
                scaleX = cameraZoom
                scaleY = cameraZoom
                translationX = shakeX
                translationY = shakeY
            },
    ) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val offscreenX = screenW * 0.74f

        // Painted Bandai crimson-rose eclipse shrine backdrop
        Image(
            painter = painterResource(R.drawable.img_arena_yandere_shrine_1798552786971),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Atmosphere, rotating arcane eclipse circle & tapered speedlines behind portraits
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.44f
            val minDim = minOf(size.width, size.height)

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        heartColor.copy(alpha = 0.12f + 0.30f * heartEyeGlow.coerceAtMost(1f)),
                        SakuraRose.copy(alpha = 0.12f),
                        Color(0xBB0D030D),
                    ),
                    center = Offset(cx, cy),
                    radius = maxOf(size.width, size.height) * 0.72f,
                ),
            )
            drawVfxSprite(
                image = vfx.magicCircle,
                center = Offset(cx, cy),
                widthPx = minDim * (0.76f + impactAge * 0.14f),
                heightPx = minDim * (0.76f + impactAge * 0.14f),
                rotationDeg = -progress * 120f,
                tint = heartColor,
                alpha = 0.34f + 0.38f * heartEyeGlow.coerceAtMost(1f),
                blendMode = BlendMode.Screen,
                dualCore = isSecret || progress >= impactT,
            )
            drawTaperedRadialSpeedlines(
                center = Offset(cx, cy),
                innerRadius = minDim * 0.18f,
                outerRadius = maxOf(size.width, size.height) * 0.88f,
                count = 26,
                color = if (progress < 0.50f) SakuraBlush else heartColor,
                alpha = if (progress < 0.52f) 0.28f else 0.12f,
                phaseOffsetRad = -progress * 1.2f,
                seed = 31,
            )
        }

        // Left half: Aurelia (full upper-body portrait — NOT a card frame)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.54f)
                .fillMaxHeight(0.86f)
                .graphicsLayer {
                    translationX = -offscreenX * (1f - slideFraction)
                    rotationZ = (1f - slideFraction) * -6.5f
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            RivalPortraitWithHeartEyes(
                drawableRes = R.drawable.img_rival_aurelia_1798339319506,
                leftEye = Offset(0.425f, 0.340f),
                rightEye = Offset(0.525f, 0.308f),
                headTiltDeg = -16f,
                eyeHeartScale = 0.054f,
                heartColor = heartColor,
                heartSecondary = heartSecondary,
                glowStrength = heartEyeGlow,
                sideTint = BrassGoldBright,
                alignRightEdge = true,
            )
        }

        // Right half: Carmilla (full upper-body portrait — NOT a card frame)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.54f)
                .fillMaxHeight(0.86f)
                .graphicsLayer {
                    translationX = offscreenX * (1f - slideFraction)
                    rotationZ = (1f - slideFraction) * 6.5f
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            RivalPortraitWithHeartEyes(
                drawableRes = R.drawable.img_rival_carmilla_1798339320294,
                leftEye = Offset(0.382f, 0.285f),
                rightEye = Offset(0.502f, 0.258f),
                headTiltDeg = -13f,
                eyeHeartScale = 0.060f,
                heartColor = heartColor,
                heartSecondary = heartSecondary,
                glowStrength = heartEyeGlow,
                sideTint = SakuraRose,
                alignRightEdge = false,
            )
        }

        // Foreground clash seam, painted starburst, slash arcs, heart shockwave & spark burst
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.44f
            val minDim = minOf(size.width, size.height)

            if (progress >= impactT) {
                val seamAlpha = (1f - impactAge * 0.42f).coerceIn(0f, 1f)
                // Luminous split seam where Aurelia & Carmilla collide
                drawLine(
                    color = heartColor.copy(alpha = seamAlpha * 0.88f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = 14f * seamAlpha + 2f,
                )
                drawLine(
                    color = Color.White.copy(alpha = seamAlpha * 0.96f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = 3.5f,
                )

                // Painted starburst + crossed energy crescent slash arcs
                drawVfxSprite(
                    image = vfx.starburst,
                    center = Offset(cx, cy),
                    widthPx = minDim * (0.40f + impactAge * 0.72f),
                    heightPx = minDim * (0.40f + impactAge * 0.72f),
                    rotationDeg = impactAge * 20f,
                    tint = heartColor,
                    alpha = (1f - impactAge * 0.95f).coerceIn(0f, 1f),
                    blendMode = BlendMode.Screen,
                    dualCore = true,
                )
                drawVfxSprite(
                    image = vfx.slash,
                    center = Offset(cx, cy),
                    widthPx = minDim * 0.88f,
                    rotationDeg = 76f,
                    tint = heartSecondary,
                    alpha = (1f - impactAge * 1.45f).coerceIn(0f, 1f) * 0.86f,
                    blendMode = BlendMode.Screen,
                    dualCore = true,
                )
                drawAnamorphicFlare(
                    center = Offset(cx, cy),
                    radius = minDim * 0.30f,
                    color = heartColor,
                    alpha = (1f - impactAge * 1.25f).coerceIn(0f, 1f),
                )

                // Expanding glowing heart shockwave ring
                val waveRadius = minDim * 0.32f * (0.14f + impactAge * 1.50f)
                drawHeartShape(
                    center = Offset(cx, cy),
                    radius = waveRadius,
                    color = heartColor.copy(alpha = (1f - impactAge).coerceIn(0f, 1f) * 0.86f),
                    strokeWidth = (14f * (1f - impactAge)).coerceAtLeast(2f),
                )

                // Burst of mini rarity hearts & tapered diamond sparkles
                val maxDist = minOf(screenW, screenH) * 0.68f
                for (spark in sparks.take(40)) {
                    val st = ((impactAge - spark.delay) / (1f - spark.delay)).coerceIn(0f, 1f)
                    if (st <= 0f) continue
                    val ease = 1f - (1f - st) * (1f - st) * (1f - st)
                    val dist = ease * maxDist * spark.speed
                    val px = cx + cos(spark.angleRad) * dist
                    val py = cy + sin(spark.angleRad) * dist - st * size.height * 0.11f
                    val alpha = (1f - st).coerceIn(0f, 1f)
                    val col = when (spark.hueVariant) {
                        0 -> heartColor
                        1 -> heartSecondary
                        else -> SakuraBlush
                    }
                    if (spark.hueVariant == 0) {
                        drawHeartShape(
                            center = Offset(px, py),
                            radius = (spark.radius * 3.1f * (1.1f - st * 0.32f)).coerceAtLeast(5f),
                            color = col.copy(alpha = alpha * 0.92f),
                            strokeWidth = null,
                        )
                    } else {
                        val tailDist = (dist - spark.length * 0.55f).coerceAtLeast(0f)
                        drawTaperedSparkStreak(
                            head = Offset(px, py),
                            tail = Offset(cx + cos(spark.angleRad) * tailDist, cy + sin(spark.angleRad) * tailDist - st * size.height * 0.08f),
                            widthPx = (spark.radius * 0.9f).coerceAtLeast(1.4f),
                            color = col,
                            alpha = alpha,
                        )
                    }
                }
            }

            if (isImpactFrame) {
                drawRect(color = Color.White.copy(alpha = 0.56f))
            } else if (progress in (impactT + 0.035f)..(impactT + 0.13f)) {
                val f = 1f - (progress - (impactT + 0.035f)) / 0.095f
                drawRect(
                    color = heartColor.copy(alpha = f * 0.38f),
                    blendMode = BlendMode.Screen,
                )
            }
        }
    }
}

@Composable
private fun RivalPortraitWithHeartEyes(
    drawableRes: Int,
    leftEye: Offset,
    rightEye: Offset,
    headTiltDeg: Float,
    eyeHeartScale: Float,
    heartColor: Color,
    heartSecondary: Color,
    glowStrength: Float,
    sideTint: Color,
    alignRightEdge: Boolean,
) {
    // Render inside a locked 896:1200 box so normalized eye coordinates hit the exact eyes on every screen!
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(PORTRAIT_ASPECT, matchHeightConstraintsFirst = true),
    ) {
        Image(
            painter = painterResource(drawableRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Atmospheric bottom fade into velvet eclipse backdrop (no card border!)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Transparent, VelvetPlumVoid.copy(alpha = 0.90f)),
                    startY = size.height * 0.58f,
                    endY = size.height,
                ),
            )
            // Rim light highlight along the colliding edge
            val edgeBrush = if (alignRightEdge) {
                Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, sideTint.copy(alpha = 0.55f * glowStrength.coerceAtLeast(0.35f))),
                    startX = size.width * 0.74f,
                    endX = size.width,
                )
            } else {
                Brush.horizontalGradient(
                    colors = listOf(sideTint.copy(alpha = 0.55f * glowStrength.coerceAtLeast(0.35f)), Color.Transparent),
                    startX = 0f,
                    endX = size.width * 0.26f,
                )
            }
            drawRect(brush = edgeBrush)

            // Studio-grade volumetric love-heart eyes in the pulled card's rarity color
            if (glowStrength > 0f) {
                val eyeRadius = size.width * eyeHeartScale * (0.94f + 0.16f * glowStrength)
                val g = glowStrength.coerceAtMost(1f)
                listOf(leftEye, rightEye).forEach { normEye ->
                    val center = Offset(size.width * normEye.x, size.height * normEye.y)
                    // Wide atmospheric bloom aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                heartColor.copy(alpha = 0.85f * g),
                                heartSecondary.copy(alpha = 0.42f * g),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = eyeRadius * 3.6f,
                        ),
                        radius = eyeRadius * 3.6f,
                        center = center,
                        blendMode = BlendMode.Screen,
                    )
                    // Subtle anime horizontal eye-flare glint
                    drawAnamorphicFlare(
                        center = center,
                        radius = eyeRadius * 1.45f,
                        color = heartColor,
                        alpha = 0.55f * g,
                    )
                    // Tilted glowing faceted heart pupil + white-hot core + glossy glint
                    rotate(degrees = headTiltDeg, pivot = center) {
                        drawHeartShape(
                            center = center,
                            radius = eyeRadius * 1.18f,
                            color = heartColor.copy(alpha = 0.98f * g),
                            strokeWidth = null,
                        )
                        drawHeartShape(
                            center = center,
                            radius = eyeRadius * 0.62f,
                            color = Color.White.copy(alpha = 0.92f * g),
                            strokeWidth = null,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.95f * g),
                            radius = eyeRadius * 0.20f,
                            center = Offset(center.x - eyeRadius * 0.32f, center.y - eyeRadius * 0.28f),
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawHeartShape(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float?,
) {
    if (radius <= 0.5f) return
    val path = Path().apply {
        val topCenterY = center.y - radius * 0.25f
        moveTo(center.x, center.y + radius * 0.85f)
        cubicTo(
            center.x - radius * 1.25f, center.y + radius * 0.08f,
            center.x - radius * 1.15f, center.y - radius * 0.95f,
            center.x, topCenterY,
        )
        cubicTo(
            center.x + radius * 1.15f, center.y - radius * 0.95f,
            center.x + radius * 1.25f, center.y + radius * 0.08f,
            center.x, center.y + radius * 0.85f,
        )
        close()
    }
    if (strokeWidth == null) {
        drawPath(path = path, color = color)
    } else {
        drawPath(path = path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    }
}
