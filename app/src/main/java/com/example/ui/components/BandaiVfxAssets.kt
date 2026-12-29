package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Shared studio-grade VFX texture loader and DrawScope compositing helpers.
 *
 * Unpacks black-background monochrome VFX plates into true alpha-channel bitmaps
 * once per process (luminance -> alpha, stripping dark JPEG dust below threshold)
 * so every glow, slash crescent, starburst, and summoning circle composites cleanly
 * with zero black boxes on any device or software preview renderer.
 */
object BandaiVfxAssets {
    @Volatile
    private var starburstCache: ImageBitmap? = null

    @Volatile
    private var slashCache: ImageBitmap? = null

    @Volatile
    private var magicCircleCache: ImageBitmap? = null

    fun starburst(context: Context): ImageBitmap =
        starburstCache ?: synchronized(this) {
            starburstCache ?: loadLuminanceAlphaBitmap(
                context = context,
                resId = R.drawable.img_vfx_impact_starburst_1798552788923,
                maxDim = 512,
                dustFloor = 10,
            ).also { starburstCache = it }
        }

    fun slashCrescent(context: Context): ImageBitmap =
        slashCache ?: synchronized(this) {
            slashCache ?: loadLuminanceAlphaBitmap(
                context = context,
                resId = R.drawable.img_vfx_slash_crescent_1798552788995,
                maxDim = 640,
                dustFloor = 12,
            ).also { slashCache = it }
        }

    fun magicCircle(context: Context): ImageBitmap =
        magicCircleCache ?: synchronized(this) {
            magicCircleCache ?: loadLuminanceAlphaBitmap(
                context = context,
                resId = R.drawable.img_vfx_magic_circle_1798552789598,
                maxDim = 640,
                dustFloor = 14,
            ).also { magicCircleCache = it }
        }

    private fun loadLuminanceAlphaBitmap(
        context: Context,
        @DrawableRes resId: Int,
        maxDim: Int,
        dustFloor: Int,
    ): ImageBitmap {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
        var sample = 1
        val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        val decoded = BitmapFactory.decodeResource(context.resources, resId, opts)
            ?: return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).asImageBitmap()

        val scale = if (max(decoded.width, decoded.height) > maxDim) {
            maxDim.toFloat() / max(decoded.width, decoded.height).toFloat()
        } else 1f
        val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val working = if (scale < 1f) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            if (decoded.isMutable) decoded else decoded.copy(Bitmap.Config.ARGB_8888, true).also {
                if (it !== decoded) decoded.recycle()
            }
        }

        val count = working.width * working.height
        val pixels = IntArray(count)
        working.getPixels(pixels, 0, working.width, 0, 0, working.width, working.height)
        val denom = (255 - dustFloor).coerceAtLeast(1).toFloat()
        for (i in 0 until count) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val lum = max(r, max(g, b))
            if (lum <= dustFloor) {
                pixels[i] = 0x00000000
            } else {
                val normalized = ((lum - dustFloor) / denom).coerceIn(0f, 1f)
                // Gentle boost to keep bright energy cores crisp and crisp soft tails clean
                val a = (normalized * 255f).roundToInt().coerceIn(0, 255)
                val outR = (r.toFloat() / lum.toFloat() * 255f).roundToInt().coerceIn(0, 255)
                val outG = (g.toFloat() / lum.toFloat() * 255f).roundToInt().coerceIn(0, 255)
                val outB = (b.toFloat() / lum.toFloat() * 255f).roundToInt().coerceIn(0, 255)
                pixels[i] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }
        working.setPixels(pixels, 0, working.width, 0, 0, working.width, working.height)
        return working.asImageBitmap()
    }
}

data class BandaiVfxPack(
    val starburst: ImageBitmap,
    val slash: ImageBitmap,
    val magicCircle: ImageBitmap,
)

@Composable
fun rememberBandaiVfxPack(): BandaiVfxPack {
    val context = LocalContext.current
    return remember(context) {
        BandaiVfxPack(
            starburst = BandaiVfxAssets.starburst(context),
            slash = BandaiVfxAssets.slashCrescent(context),
            magicCircle = BandaiVfxAssets.magicCircle(context),
        )
    }
}

/**
 * Draws a centered, rotated, aspect-preserving alpha-unpacked VFX sprite tinted to [tint].
 * Pass [dualCore] = true to stack a tighter white-hot incandescent core on top for Bandai-style bloom.
 */
fun DrawScope.drawVfxSprite(
    image: ImageBitmap,
    center: Offset,
    widthPx: Float,
    heightPx: Float = widthPx * (image.height.toFloat() / image.width.toFloat().coerceAtLeast(1f)),
    rotationDeg: Float = 0f,
    tint: Color = Color.White,
    alpha: Float = 1f,
    blendMode: BlendMode = BlendMode.SrcOver,
    dualCore: Boolean = false,
    flipX: Boolean = false,
) {
    if (alpha <= 0.005f || widthPx <= 1f || heightPx <= 1f) return
    val clamped = alpha.coerceIn(0f, 1f)
    rotate(degrees = rotationDeg, pivot = center) {
        val dstW = widthPx.roundToInt().coerceAtLeast(1)
        val dstH = heightPx.roundToInt().coerceAtLeast(1)
        val dstOffset = IntOffset(
            x = (center.x - dstW / 2f).roundToInt(),
            y = (center.y - dstH / 2f).roundToInt(),
        )
        if (flipX) {
            drawContext.canvas.save()
            drawContext.canvas.scale(-1f, 1f)
            val mirroredOffset = IntOffset(
                x = (-center.x - dstW / 2f).roundToInt(),
                y = dstOffset.y,
            )
            drawImage(
                image = image,
                srcSize = IntSize(image.width, image.height),
                dstOffset = mirroredOffset,
                dstSize = IntSize(dstW, dstH),
                alpha = clamped,
                colorFilter = ColorFilter.tint(tint, BlendMode.Modulate),
                blendMode = blendMode,
            )
            if (dualCore) {
                val cw = (dstW * 0.68f).roundToInt().coerceAtLeast(1)
                val ch = (dstH * 0.68f).roundToInt().coerceAtLeast(1)
                drawImage(
                    image = image,
                    srcSize = IntSize(image.width, image.height),
                    dstOffset = IntOffset((-center.x - cw / 2f).roundToInt(), (center.y - ch / 2f).roundToInt()),
                    dstSize = IntSize(cw, ch),
                    alpha = (clamped * 0.85f).coerceIn(0f, 1f),
                    blendMode = BlendMode.SrcOver,
                )
            }
            drawContext.canvas.restore()
        } else {
            drawImage(
                image = image,
                srcSize = IntSize(image.width, image.height),
                dstOffset = dstOffset,
                dstSize = IntSize(dstW, dstH),
                alpha = clamped,
                colorFilter = ColorFilter.tint(tint, BlendMode.Modulate),
                blendMode = blendMode,
            )
            if (dualCore) {
                val cw = (dstW * 0.68f).roundToInt().coerceAtLeast(1)
                val ch = (dstH * 0.68f).roundToInt().coerceAtLeast(1)
                drawImage(
                    image = image,
                    srcSize = IntSize(image.width, image.height),
                    dstOffset = IntOffset((center.x - cw / 2f).roundToInt(), (center.y - ch / 2f).roundToInt()),
                    dstSize = IntSize(cw, ch),
                    alpha = (clamped * 0.85f).coerceIn(0f, 1f),
                    blendMode = BlendMode.SrcOver,
                )
            }
        }
    }
}

/**
 * Draws sharp tapered radial anime/manga speedlines emanating from [center]
 * (classic Bandai clash / super-attack framing).
 */
fun DrawScope.drawTaperedRadialSpeedlines(
    center: Offset,
    innerRadius: Float,
    outerRadius: Float,
    count: Int,
    color: Color,
    alpha: Float,
    phaseOffsetRad: Float = 0f,
    seed: Int = 17,
) {
    if (alpha <= 0.01f || count <= 0) return
    val clampedAlpha = alpha.coerceIn(0f, 1f)
    for (i in 0 until count) {
        val hash = ((i * 73 + seed * 31) and 0xFF) / 255f
        val angle = (2.0 * PI * i / count).toFloat() + phaseOffsetRad + (hash - 0.5f) * 0.08f
        val r0 = innerRadius * (0.82f + hash * 0.45f)
        val r1 = outerRadius * (0.95f + hash * 0.30f)
        val halfW = (3.5f + hash * 10.5f)
        val perpX = -sin(angle)
        val perpY = cos(angle)
        val path = Path().apply {
            moveTo(center.x + cos(angle) * r0, center.y + sin(angle) * r0)
            lineTo(center.x + cos(angle) * r1 + perpX * halfW, center.y + sin(angle) * r1 + perpY * halfW)
            lineTo(center.x + cos(angle) * r1 - perpX * halfW, center.y + sin(angle) * r1 - perpY * halfW)
            close()
        }
        drawPath(
            path = path,
            color = color.copy(alpha = clampedAlpha * (0.45f + hash * 0.55f)),
        )
    }
}

/**
 * Draws a tapered incandescent velocity-aligned spark streak (diamond-shard + hot white core)
 * instead of flat uniform circles or rounded lines.
 */
fun DrawScope.drawTaperedSparkStreak(
    head: Offset,
    tail: Offset,
    widthPx: Float,
    color: Color,
    alpha: Float,
) {
    if (alpha <= 0.01f || widthPx <= 0.4f) return
    val dx = head.x - tail.x
    val dy = head.y - tail.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy)
    if (len < 1f) return
    val nx = -dy / len
    val ny = dx / len
    val midX = tail.x + dx * 0.72f
    val midY = tail.y + dy * 0.72f
    val outer = Path().apply {
        moveTo(head.x, head.y)
        lineTo(midX + nx * widthPx, midY + ny * widthPx)
        lineTo(tail.x, tail.y)
        lineTo(midX - nx * widthPx, midY - ny * widthPx)
        close()
    }
    drawPath(outer, color = color.copy(alpha = alpha.coerceIn(0f, 1f)))
    val innerW = widthPx * 0.42f
    val core = Path().apply {
        moveTo(head.x, head.y)
        lineTo(midX + nx * innerW, midY + ny * innerW)
        lineTo(tail.x + dx * 0.45f, tail.y + dy * 0.45f)
        lineTo(midX - nx * innerW, midY - ny * innerW)
        close()
    }
    drawPath(core, color = Color.White.copy(alpha = (alpha * 0.92f).coerceIn(0f, 1f)))
}

/**
 * Renders a soft multi-stop volumetric lens-flare glint & horizontal anamorphic streak.
 */
fun DrawScope.drawAnamorphicFlare(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float,
) {
    if (alpha <= 0.01f || radius <= 2f) return
    val a = alpha.coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = a * 0.90f),
                color.copy(alpha = a * 0.55f),
                color.copy(alpha = a * 0.14f),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
        blendMode = BlendMode.Screen,
    )
    val streakW = radius * 3.1f
    val streakH = radius * 0.12f
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, color.copy(alpha = a * 0.65f), Color.White.copy(alpha = a * 0.95f), color.copy(alpha = a * 0.65f), Color.Transparent),
            startX = center.x - streakW / 2f,
            endX = center.x + streakW / 2f,
        ),
        topLeft = Offset(center.x - streakW / 2f, center.y - streakH / 2f),
        size = Size(streakW, streakH),
        blendMode = BlendMode.Screen,
    )
}
