package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.EclipseMagenta
import com.example.ui.theme.LocalYandereMode
import com.example.ui.theme.RoyalArmorGold
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.SakuraRose
import kotlin.math.PI
import kotlin.math.sin

private data class AmbientPetal(
    val xSeed: Float,
    val yOffset: Float,
    val speed: Float,
    val size: Float,
    val drift: Float,
    val isHeart: Boolean,
    val colorIndex: Int,
)

/**
 * Full-app drifting rose petals, glowing heart embers, and anime sparkles
 * rendered smoothly behind content whenever Yandere Mode is active.
 */
@Composable
fun YandereAmbientBackdrop(
    modifier: Modifier = Modifier,
) {
    val yandere = LocalYandereMode.current
    val quality = LocalGraphicsQuality.current
    if (!yandere || quality == GraphicsQuality.LOW) return

    val count = when (quality) {
        GraphicsQuality.LOW -> 0
        GraphicsQuality.MEDIUM -> 12
        GraphicsQuality.HIGH -> 20
        GraphicsQuality.ULTRA -> 28
    }

    val petals = remember(count) {
        List(count) { idx ->
            val seed = (idx * 37 + 13) % 100
            AmbientPetal(
                xSeed = ((idx * 71 + 19) % 100) / 100f,
                yOffset = (seed / 100f),
                speed = 0.65f + (idx % 5) * 0.14f,
                size = 5f + (idx % 4) * 2.4f,
                drift = 18f + (idx % 6) * 8f,
                isHeart = idx % 4 == 0,
                colorIndex = idx % 4,
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "yandereAmbient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "petalPhase",
    )

    val colors = remember {
        listOf(
            SakuraRose.copy(alpha = 0.42f),
            SakuraBlush.copy(alpha = 0.34f),
            EclipseMagenta.copy(alpha = 0.28f),
            RoyalArmorGold.copy(alpha = 0.28f),
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        for (p in petals) {
            val t = (phase * p.speed + p.yOffset) % 1f
            val y = if (p.isHeart) {
                h * (1.05f - t * 1.15f)
            } else {
                h * (-0.08f + t * 1.16f)
            }
            val sway = sin((t * 2f * PI + p.yOffset * 6f).toDouble()).toFloat() * p.drift
            val x = (p.xSeed * w + sway).coerceIn(-16f, w + 16f)
            val tint = colors[p.colorIndex]

            if (p.isHeart) {
                val hs = p.size * 1.15f
                val heart = Path().apply {
                    moveTo(x, y + hs * 0.65f)
                    cubicTo(x - hs * 1.1f, y - hs * 0.1f, x - hs * 0.55f, y - hs * 1.0f, x, y - hs * 0.32f)
                    cubicTo(x + hs * 0.55f, y - hs * 1.0f, x + hs * 1.1f, y - hs * 0.1f, x, y + hs * 0.65f)
                    close()
                }
                drawPath(heart, color = tint)
            } else {
                val angle = t * 360f + p.yOffset * 180f
                rotate(degrees = angle, pivot = Offset(x, y)) {
                    val petal = Path().apply {
                        moveTo(x, y - p.size * 1.2f)
                        quadraticTo(x + p.size * 0.9f, y, x, y + p.size * 1.0f)
                        quadraticTo(x - p.size * 0.9f, y, x, y - p.size * 1.2f)
                        close()
                    }
                    drawPath(petal, color = tint)
                }
            }
        }
    }
}
