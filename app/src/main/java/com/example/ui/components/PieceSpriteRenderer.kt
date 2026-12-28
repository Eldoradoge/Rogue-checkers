package com.example.ui.components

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
import com.example.game.BoardSkinStyle
import com.example.game.CheckerPiece
import com.example.game.ChessPieceType
import com.example.game.PieceSkin
import com.example.game.PieceSkinStyle
import com.example.game.Player
import com.example.ui.GraphicsQuality
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rich, multi-layered procedural board tile textures for each board skin.
 */
fun DrawScope.drawOrnateSquareTexture(
    style: BoardSkinStyle,
    topLeft: Offset,
    cell: Float,
    accent: Color,
    isDark: Boolean,
    row: Int,
    col: Int,
    quality: GraphicsQuality = GraphicsQuality.DEFAULT,
) {
    // LOW: crisp flat board squares with zero bevels or procedural textures
    if (!quality.enableTileTextures) return

    val seed = ((row * 31 + col * 17) and 0xFF) / 255f
    val isUltra = quality.enable25DDepth

    // Recessed bevel on every tile (stronger sculpted 2.5D chamfer on ULTRA)
    drawLine(
        color = Color.White.copy(alpha = if (isDark) (if (isUltra) 0.11f else 0.06f) else (if (isUltra) 0.18f else 0.10f)),
        start = Offset(topLeft.x, topLeft.y + 1f),
        end = Offset(topLeft.x + cell, topLeft.y + 1f),
        strokeWidth = if (isUltra) 1.6f else 1.2f,
    )
    drawLine(
        color = Color.Black.copy(alpha = if (isDark) (if (isUltra) 0.42f else 0.28f) else (if (isUltra) 0.22f else 0.14f)),
        start = Offset(topLeft.x, topLeft.y + cell - 1f),
        end = Offset(topLeft.x + cell, topLeft.y + cell - 1f),
        strokeWidth = if (isUltra) 1.9f else 1.4f,
    )

    if (isUltra) {
        // Side bevel lighting (left edge catches warm key light; right edge drops into cool shadow)
        drawLine(
            color = Color.White.copy(alpha = if (isDark) 0.065f else 0.11f),
            start = Offset(topLeft.x + 1f, topLeft.y),
            end = Offset(topLeft.x + 1f, topLeft.y + cell),
            strokeWidth = 1.2f,
        )
        drawLine(
            color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.16f),
            start = Offset(topLeft.x + cell - 1f, topLeft.y),
            end = Offset(topLeft.x + cell - 1f, topLeft.y + cell),
            strokeWidth = 1.4f,
        )
        // Subtle 2.5D recessed inner shadow well on dark tiles, lifted cushion highlight on light tiles
        if (isDark) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent, Color.White.copy(alpha = 0.04f)),
                    start = topLeft,
                    end = Offset(topLeft.x + cell, topLeft.y + cell),
                ),
                topLeft = topLeft,
                size = Size(cell, cell),
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(topLeft.x + 1.5f, topLeft.y + 1.5f),
                size = Size(cell - 3f, cell - 3f),
                style = Stroke(width = 1.0f),
            )
        } else {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.17f), Color.Transparent, Color.Black.copy(alpha = 0.10f)),
                    start = topLeft,
                    end = Offset(topLeft.x + cell, topLeft.y + cell),
                ),
                topLeft = topLeft,
                size = Size(cell, cell),
            )
        }
    }

    if (!isDark) {
        if (!isUltra) {
            // Soft sunlit inner sheen on light tiles
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                    start = topLeft,
                    end = Offset(topLeft.x + cell, topLeft.y + cell),
                ),
                topLeft = topLeft,
                size = Size(cell, cell),
            )
        }
        return
    }

    // MEDIUM draws the clean bevel frame above without dense procedural inner textures
    if (!quality.enableRichTileDetail) {
        drawRect(
            color = accent.copy(alpha = 0.08f),
            topLeft = Offset(topLeft.x + cell * 0.08f, topLeft.y + cell * 0.08f),
            size = Size(cell * 0.84f, cell * 0.84f),
            style = Stroke(width = 1.0f),
        )
        return
    }

    when (style) {
        BoardSkinStyle.WOOD -> {
            // Layered hardwood grain ribbons
            for (i in 1..4) {
                val yOff = cell * (0.18f * i + (seed - 0.5f) * 0.05f)
                val wave = (if (i % 2 == 0) 1 else -1) * cell * 0.04f
                val path = Path().apply {
                    moveTo(topLeft.x, topLeft.y + yOff)
                    quadraticTo(
                        topLeft.x + cell * 0.5f,
                        topLeft.y + yOff + wave,
                        topLeft.x + cell,
                        topLeft.y + yOff - wave * 0.4f,
                    )
                }
                drawPath(
                    path = path,
                    color = if (i % 2 == 0) Color.Black.copy(alpha = 0.18f) else Color(0xFFFFD8A8).copy(alpha = 0.05f),
                    style = Stroke(width = 1.4f),
                )
            }
        }
        BoardSkinStyle.MARBLE -> {
            // Diagonal gilded veining
            val vein = Path().apply {
                moveTo(topLeft.x + cell * (0.05f + seed * 0.2f), topLeft.y + cell * 0.92f)
                quadraticTo(
                    topLeft.x + cell * 0.48f,
                    topLeft.y + cell * (0.35f + seed * 0.2f),
                    topLeft.x + cell * 0.94f,
                    topLeft.y + cell * (0.12f + seed * 0.15f),
                )
            }
            drawPath(vein, color = accent.copy(alpha = 0.24f), style = Stroke(width = 1.5f))
            drawPath(vein, color = Color.White.copy(alpha = 0.09f), style = Stroke(width = 0.6f))
        }
        BoardSkinStyle.FROST -> {
            // Crystalline ice facets
            val cx = topLeft.x + cell * (0.28f + seed * 0.4f)
            val cy = topLeft.y + cell * (0.30f + seed * 0.3f)
            drawLine(Color.White.copy(alpha = 0.16f), Offset(cx, cy), Offset(cx + cell * 0.26f, cy - cell * 0.14f), 1.2f)
            drawLine(Color.White.copy(alpha = 0.12f), Offset(cx, cy), Offset(cx - cell * 0.16f, cy + cell * 0.24f), 1.0f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFC8F1FF).copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = cell * 0.42f,
                ),
                radius = cell * 0.42f,
                center = Offset(cx, cy),
            )
        }
        BoardSkinStyle.FELT -> {
            // Fine baize woven texture dots
            drawRect(
                color = Color.Black.copy(alpha = 0.14f),
                topLeft = Offset(topLeft.x + 2f, topLeft.y + 2f),
                size = Size(cell - 4f, cell - 4f),
                style = Stroke(width = 1f),
            )
            drawCircle(Color.White.copy(alpha = 0.04f), cell * 0.04f, Offset(topLeft.x + cell * 0.25f, topLeft.y + cell * 0.30f))
            drawCircle(Color.White.copy(alpha = 0.04f), cell * 0.04f, Offset(topLeft.x + cell * 0.72f, topLeft.y + cell * 0.68f))
        }
        BoardSkinStyle.VELVET -> {
            // Subtle royal damask diamond in center of dark square
            val cx = topLeft.x + cell / 2f
            val cy = topLeft.y + cell / 2f
            val d = cell * 0.24f
            val diamond = Path().apply {
                moveTo(cx, cy - d)
                lineTo(cx + d, cy)
                lineTo(cx, cy + d)
                lineTo(cx - d, cy)
                close()
            }
            drawPath(diamond, color = accent.copy(alpha = 0.09f), style = Stroke(width = 1.1f))
        }
        BoardSkinStyle.SLATE -> {
            // Carved cathedral flagstone inner frame + subtle fracture
            drawRect(
                color = accent.copy(alpha = 0.07f),
                topLeft = Offset(topLeft.x + cell * 0.08f, topLeft.y + cell * 0.08f),
                size = Size(cell * 0.84f, cell * 0.84f),
                style = Stroke(width = 0.9f),
            )
            if (seed > 0.55f) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.22f),
                    start = Offset(topLeft.x + cell * 0.14f, topLeft.y + cell * 0.22f),
                    end = Offset(topLeft.x + cell * 0.42f, topLeft.y + cell * 0.46f),
                    strokeWidth = 0.9f,
                )
            }
        }
        BoardSkinStyle.RUNE_RING -> {
            // Shattered golden ring fractures etched into dark basalt
            val cx = topLeft.x + cell * 0.5f
            val cy = topLeft.y + cell * 0.5f
            val ringR = cell * 0.34f
            drawArc(
                color = accent.copy(alpha = 0.22f),
                startAngle = seed * 180f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(cx - ringR, cy - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = 1.6f, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color(0xFFFFF1B8).copy(alpha = 0.14f),
                startAngle = seed * 180f + 165f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(cx - ringR * 0.72f, cy - ringR * 0.72f),
                size = Size(ringR * 1.44f, ringR * 1.44f),
                style = Stroke(width = 1.0f, cap = StrokeCap.Round),
            )
            drawLine(
                color = accent.copy(alpha = 0.18f),
                start = Offset(cx, topLeft.y + cell * 0.12f),
                end = Offset(cx, topLeft.y + cell * 0.88f),
                strokeWidth = 0.9f,
            )
        }
        BoardSkinStyle.HELLFORGE -> {
            // Volcanic magma fissures glowing between scorched iron plates
            val fissure = Path().apply {
                moveTo(topLeft.x + cell * (0.08f + seed * 0.25f), topLeft.y + cell * 0.14f)
                lineTo(topLeft.x + cell * 0.42f, topLeft.y + cell * (0.38f + seed * 0.16f))
                lineTo(topLeft.x + cell * 0.66f, topLeft.y + cell * 0.52f)
                lineTo(topLeft.x + cell * (0.86f - seed * 0.14f), topLeft.y + cell * 0.88f)
            }
            drawPath(fissure, color = Color(0xFFFF4D1A).copy(alpha = 0.30f), style = Stroke(width = 2.8f, cap = StrokeCap.Round))
            drawPath(fissure, color = Color(0xFFFFD36A).copy(alpha = 0.26f), style = Stroke(width = 1.0f, cap = StrokeCap.Round))
            drawRect(
                color = Color.Black.copy(alpha = 0.28f),
                topLeft = Offset(topLeft.x + cell * 0.06f, topLeft.y + cell * 0.06f),
                size = Size(cell * 0.88f, cell * 0.88f),
                style = Stroke(width = 1.1f),
            )
        }
        BoardSkinStyle.NIGHT_CIRCUIT -> {
            // Rain-slick neon circuit board traces with glowing nodes
            val traceColor = if ((row + col) % 2 == 0) Color(0xFF00F0FF) else Color(0xFFFF3E8B)
            val startX = topLeft.x + cell * 0.16f
            val midX = topLeft.x + cell * 0.48f
            val endX = topLeft.x + cell * 0.84f
            val y1 = topLeft.y + cell * (0.28f + seed * 0.18f)
            val y2 = topLeft.y + cell * (0.72f - seed * 0.12f)
            val trace = Path().apply {
                moveTo(startX, y1)
                lineTo(midX, y1)
                lineTo(midX + cell * 0.14f, y2)
                lineTo(endX, y2)
            }
            drawPath(trace, color = traceColor.copy(alpha = 0.24f), style = Stroke(width = 1.3f, cap = StrokeCap.Round))
            drawCircle(traceColor.copy(alpha = 0.45f), cell * 0.045f, Offset(startX, y1))
            drawCircle(traceColor.copy(alpha = 0.45f), cell * 0.045f, Offset(endX, y2))
        }
        BoardSkinStyle.ORBITAL -> {
            // Brushed titanium hex-alloy deck plate with sapphire hard-light corner pips
            val cx = topLeft.x + cell * 0.5f
            val cy = topLeft.y + cell * 0.5f
            val hr = cell * 0.34f
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val a = (2.0 * PI * i / 6.0).toFloat()
                    val px = cx + cos(a) * hr
                    val py = cy + sin(a) * hr
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(hex, color = accent.copy(alpha = 0.20f), style = Stroke(width = 1.1f))
            drawLine(
                color = Color.White.copy(alpha = 0.07f),
                start = Offset(topLeft.x + cell * 0.1f, topLeft.y + cell * 0.22f),
                end = Offset(topLeft.x + cell * 0.9f, topLeft.y + cell * 0.22f),
                strokeWidth = 0.8f,
            )
            drawCircle(accent.copy(alpha = 0.34f), cell * 0.035f, Offset(topLeft.x + cell * 0.14f, topLeft.y + cell * 0.14f))
            drawCircle(accent.copy(alpha = 0.34f), cell * 0.035f, Offset(topLeft.x + cell * 0.86f, topLeft.y + cell * 0.86f))
        }
        BoardSkinStyle.ASHEN_CHURCH -> {
            // Victorian cobblestone joints + pale silver lantern halo
            val midY = topLeft.y + cell * 0.5f
            drawLine(Color.Black.copy(alpha = 0.26f), Offset(topLeft.x, midY), Offset(topLeft.x + cell, midY), 1.1f)
            drawLine(Color.Black.copy(alpha = 0.24f), Offset(topLeft.x + cell * 0.5f, topLeft.y), Offset(topLeft.x + cell * 0.5f, midY), 1.0f)
            drawLine(Color.Black.copy(alpha = 0.24f), Offset(topLeft.x + cell * 0.28f, midY), Offset(topLeft.x + cell * 0.28f, topLeft.y + cell), 1.0f)
            val cx = topLeft.x + cell * 0.5f
            val cy = topLeft.y + cell * 0.5f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = cell * 0.38f,
                ),
                radius = cell * 0.38f,
                center = Offset(cx, cy),
            )
        }
        BoardSkinStyle.STARLIT_VALE -> {
            // Celestial slate shrine diamond + glowing star flecks
            val cx = topLeft.x + cell * 0.5f
            val cy = topLeft.y + cell * 0.5f
            val d = cell * 0.30f
            val glyph = Path().apply {
                moveTo(cx, cy - d)
                lineTo(cx + d, cy)
                lineTo(cx, cy + d)
                lineTo(cx - d, cy)
                close()
            }
            drawPath(glyph, color = accent.copy(alpha = 0.22f), style = Stroke(width = 1.2f))
            drawCircle(accent.copy(alpha = 0.28f), cell * 0.09f, Offset(cx, cy), style = Stroke(width = 1.0f))
            drawSparkleStar(
                center = Offset(topLeft.x + cell * (0.20f + seed * 0.55f), topLeft.y + cell * (0.22f + (1f - seed) * 0.52f)),
                size = cell * 0.06f,
                color = Color(0xFFFFE58F).copy(alpha = 0.32f),
            )
        }
        BoardSkinStyle.VERDANT_FOREST -> {
            // Mossy flagstones dappled with soft emerald moss patches and fallen leaf flecks
            drawRect(
                color = accent.copy(alpha = 0.14f),
                topLeft = Offset(topLeft.x + cell * 0.07f, topLeft.y + cell * 0.07f),
                size = Size(cell * 0.86f, cell * 0.86f),
                style = Stroke(width = 1.0f),
            )
            val mossCenter = Offset(topLeft.x + cell * (0.22f + seed * 0.56f), topLeft.y + cell * (0.24f + (1f - seed) * 0.52f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF5DC44A).copy(alpha = 0.24f), Color.Transparent),
                    center = mossCenter,
                    radius = cell * 0.38f,
                ),
                radius = cell * 0.38f,
                center = mossCenter,
            )
            // Subtle root hairline crossing the stone
            val root = Path().apply {
                moveTo(topLeft.x, topLeft.y + cell * (0.72f - seed * 0.3f))
                quadraticTo(
                    topLeft.x + cell * 0.45f,
                    topLeft.y + cell * (0.48f + seed * 0.22f),
                    topLeft.x + cell,
                    topLeft.y + cell * (0.28f + seed * 0.3f),
                )
            }
            drawPath(root, color = Color(0xFF8EF06E).copy(alpha = 0.16f), style = Stroke(width = 1.2f, cap = StrokeCap.Round))
        }
        BoardSkinStyle.ABYSSAL_TEMPEST -> {
            // Wet deep-sea slate etched with undulating current ripples
            for (i in 0..1) {
                val y = topLeft.y + cell * (0.34f + i * 0.32f + (seed - 0.5f) * 0.1f)
                val ripple = Path().apply {
                    moveTo(topLeft.x + cell * 0.08f, y)
                    quadraticTo(topLeft.x + cell * 0.35f, y - cell * 0.08f, topLeft.x + cell * 0.52f, y)
                    quadraticTo(topLeft.x + cell * 0.72f, y + cell * 0.08f, topLeft.x + cell * 0.92f, y)
                }
                drawPath(ripple, color = accent.copy(alpha = 0.22f), style = Stroke(width = 1.2f, cap = StrokeCap.Round))
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF56D2FF).copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.5f),
                    radius = cell * 0.44f,
                ),
                radius = cell * 0.44f,
                center = Offset(topLeft.x + cell * 0.5f, topLeft.y + cell * 0.5f),
            )
        }
        BoardSkinStyle.EMBER_SANCTUARY -> {
            // Cracked obsidian slabs lit from below by molten dragonfire
            val cx = topLeft.x + cell * 0.5f
            val cy = topLeft.y + cell * 0.5f
            val crack = Path().apply {
                moveTo(topLeft.x + cell * (0.12f + seed * 0.2f), topLeft.y + cell * 0.08f)
                lineTo(cx, cy)
                lineTo(topLeft.x + cell * (0.86f - seed * 0.2f), topLeft.y + cell * 0.92f)
                moveTo(cx, cy)
                lineTo(topLeft.x + cell * 0.16f, topLeft.y + cell * (0.68f + seed * 0.15f))
            }
            drawPath(crack, color = Color(0xFFFF5E1A).copy(alpha = 0.34f), style = Stroke(width = 2.6f, cap = StrokeCap.Round))
            drawPath(crack, color = Color(0xFFFFDE6E).copy(alpha = 0.28f), style = Stroke(width = 0.9f, cap = StrokeCap.Round))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF7A26).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = cell * 0.40f,
                ),
                radius = cell * 0.40f,
                center = Offset(cx, cy),
            )
        }
        BoardSkinStyle.YANDERE_HEART -> {
            // Velvet-plum & sakura-pink tiles inlaid with glowing recessed heart crests
            val cx = topLeft.x + cell * 0.5f
            val cy = topLeft.y + cell * 0.52f
            val hs = cell * 0.24f
            val heart = Path().apply {
                moveTo(cx, cy + hs * 0.85f)
                cubicTo(cx - hs * 1.15f, cy + hs * 0.15f, cx - hs * 1.05f, cy - hs * 0.90f, cx, cy - hs * 0.26f)
                cubicTo(cx + hs * 1.05f, cy - hs * 0.90f, cx + hs * 1.15f, cy + hs * 0.15f, cx, cy + hs * 0.85f)
                close()
            }
            drawPath(
                path = heart,
                color = if (isDark) accent.copy(alpha = 0.28f) else Color(0xFFB51763).copy(alpha = 0.18f),
            )
            drawPath(
                path = heart,
                color = if (isDark) Color(0xFFFFB5DE).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.42f),
                style = Stroke(width = 1.1f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF4DA6).copy(alpha = if (isDark) 0.20f else 0.12f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = cell * 0.46f,
                ),
                radius = cell * 0.46f,
                center = Offset(cx, cy),
            )
        }
        BoardSkinStyle.VELVET_BOUDOIR -> {
            // Quilted satin diamond stitching + soft rose-pearl corner studs & glossy silk sheen
            val cx = topLeft.x + cell * 0.5f
            val cy = topLeft.y + cell * 0.5f
            val seamColor = if (isDark) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.30f)
            drawLine(seamColor, Offset(topLeft.x, cy), Offset(cx, topLeft.y), strokeWidth = 1f)
            drawLine(seamColor, Offset(cx, topLeft.y), Offset(topLeft.x + cell, cy), strokeWidth = 1f)
            drawLine(seamColor, Offset(topLeft.x + cell, cy), Offset(cx, topLeft.y + cell), strokeWidth = 1f)
            drawLine(seamColor, Offset(cx, topLeft.y + cell), Offset(topLeft.x, cy), strokeWidth = 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD6EC).copy(alpha = if (isDark) 0.16f else 0.26f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = cell * 0.44f,
                ),
                radius = cell * 0.44f,
                center = Offset(cx, cy),
            )
            // Pearl tufted button at diamond vertices
            drawCircle(
                color = if (isDark) accent.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.56f),
                radius = (cell * 0.045f).coerceAtLeast(1.4f),
                center = Offset(cx, cy),
            )
        }
        BoardSkinStyle.CRIMSON_LACE -> {
            // Intricate gothic-boudoir lace mesh & scalloped inner border filigree
            val inset = cell * 0.10f
            val laceColor = if (isDark) Color(0xFFFF9EC9).copy(alpha = 0.24f) else Color(0xFF2B0615).copy(alpha = 0.22f)
            drawRect(
                color = laceColor,
                topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
                size = Size(cell - inset * 2f, cell - inset * 2f),
                style = Stroke(width = 1.1f),
            )
            // Delicate diagonal fishnet/lace crosshatch
            val steps = 3
            for (i in 1 until steps) {
                val frac = i / steps.toFloat()
                val off = cell * frac
                drawLine(laceColor, Offset(topLeft.x + off, topLeft.y), Offset(topLeft.x, topLeft.y + off), strokeWidth = 0.7f)
                drawLine(laceColor, Offset(topLeft.x + cell, topLeft.y + off), Offset(topLeft.x + off, topLeft.y + cell), strokeWidth = 0.7f)
            }
            val cx = topLeft.x + cell * 0.5f
            val cy = topLeft.y + cell * 0.5f
            drawCircle(
                color = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                radius = cell * 0.20f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.3f),
            )
        }
    }
}

/**
 * High-detail eye-candy medallion sprite renderer supporting all 12 piece skins
 * and animated roguelike ability auras.
 */
fun DrawScope.drawStyledCheckerPiece(
    center: Offset,
    radius: Float,
    piece: CheckerPiece,
    pieceSkin: PieceSkin,
    animPhase: Float = 0f, // 0f..1f looping ambient phase
    quality: GraphicsQuality = GraphicsQuality.DEFAULT,
    liftFactor: Float = 0f, // 0f resting on tile, 1f lifted while dragging
) {
    val bodyColor = if (piece.owner == Player.RED) pieceSkin.redPrimary else pieceSkin.darkPrimary
    val rimColor = if (piece.owner == Player.RED) pieceSkin.redRim else pieceSkin.darkRim
    val brightBody = liftColor(bodyColor, if (quality.enable25DDepth) 0.30f else 0.24f)
    val deepBody = darkenColor(bodyColor, if (quality.enable25DDepth) 0.42f else 0.36f)
    val brightRim = liftColor(rimColor, if (quality.enable25DDepth) 0.34f else 0.28f)
    val deepRim = darkenColor(rimColor, if (quality.enable25DDepth) 0.42f else 0.34f)
    val pulseSin = if (quality.enableAmbientAnimations) (sin(animPhase * 2f * PI).toFloat() + 1f) * 0.5f else 0.5f

    // LOW tier: crisp flat token for maximum battery life and speed
    if (quality == GraphicsQuality.LOW) {
        drawCircle(color = Color.Black.copy(alpha = 0.32f), radius = radius * 1.02f, center = Offset(center.x, center.y + radius * 0.05f))
        drawCircle(color = rimColor, radius = radius, center = center)
        drawCircle(color = bodyColor, radius = radius * 0.84f, center = center)
        drawCircle(color = rimColor.copy(alpha = 0.65f), radius = radius * 0.62f, center = center, style = Stroke(width = radius * 0.07f))
        when (piece.chessType) {
            ChessPieceType.KNIGHT -> drawKnightEmblem(center, radius, pieceSkin.crownColor, isLow = true, isUltra = false)
            ChessPieceType.ROOK -> drawRookEmblem(center, radius, pieceSkin.crownColor, isLow = true, isUltra = false)
            ChessPieceType.ASSASSIN -> drawAssassinEmblem(center, radius, pieceSkin.crownColor, isLow = true, isUltra = false)
            ChessPieceType.NONE -> if (piece.isKing) {
                val w = radius * 0.50f
                val h = radius * 0.38f
                val crownPath = Path().apply {
                    moveTo(center.x - w, center.y + h * 0.65f)
                    lineTo(center.x - w, center.y - h * 0.50f)
                    lineTo(center.x - w * 0.35f, center.y + h * 0.05f)
                    lineTo(center.x, center.y - h * 0.78f)
                    lineTo(center.x + w * 0.35f, center.y + h * 0.05f)
                    lineTo(center.x + w, center.y - h * 0.50f)
                    lineTo(center.x + w, center.y + h * 0.65f)
                    close()
                }
                drawPath(crownPath, color = pieceSkin.crownColor)
            }
        }
        if (piece.hasThornMail) {
            drawCircle(Color(0xFFFF4A4A), radius * 1.08f, center, style = Stroke(width = radius * 0.09f))
        }
        if (piece.shieldCharges > 0) {
            drawCircle(Color(0xFF7DD3FC), radius * 1.12f, center, style = Stroke(width = radius * 0.08f))
        }
        if (piece.frozenTurns > 0) {
            drawCircle(Color(0xFF38BDF8).copy(alpha = 0.38f), radius * 1.02f, center)
            drawCircle(Color(0xFFE0F2FE), radius * 1.04f, center, style = Stroke(width = radius * 0.08f))
        }
        return
    }

    val isUltra = quality.enable25DDepth
    val isElevated = piece.isKing || piece.chessType != ChessPieceType.NONE
    // On ULTRA, Kings and Chess pieces visibly sit taller as a double-stacked 2.5D sculpture
    val topCenter = if (isUltra) {
        val stackLift = if (isElevated) radius * 0.14f else radius * 0.05f
        Offset(center.x, center.y - stackLift - liftFactor * radius * 0.10f)
    } else {
        center
    }

    // 1. Directional cast shadow + ambient occlusion crevice + enchanted piece glow
    if (isUltra) {
        val shadowOffX = radius * (0.14f + liftFactor * 0.22f)
        val shadowOffY = radius * (0.26f + (if (isElevated) 0.08f else 0f) + liftFactor * 0.28f)
        val shadowCenter = Offset(center.x + shadowOffX, center.y + shadowOffY)
        // Soft wide outer penumbra cast down-right from upper-left key light
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.56f - liftFactor * 0.16f),
                    Color.Black.copy(alpha = 0.22f - liftFactor * 0.08f),
                    Color.Transparent,
                ),
                center = shadowCenter,
                radius = radius * (1.28f + liftFactor * 0.22f),
            ),
            topLeft = Offset(shadowCenter.x - radius * (1.24f + liftFactor * 0.18f), shadowCenter.y - radius * (1.02f + liftFactor * 0.14f)),
            size = Size(radius * (2.48f + liftFactor * 0.36f), radius * (2.04f + liftFactor * 0.28f)),
        )
        // Tight contact ambient-occlusion ring directly beneath resting piece base
        if (liftFactor < 0.5f) {
            drawOval(
                color = Color.Black.copy(alpha = 0.62f * (1f - liftFactor)),
                topLeft = Offset(center.x - radius * 1.03f, center.y - radius * 0.80f + radius * 0.16f),
                size = Size(radius * 2.06f, radius * 1.88f),
            )
        }
    } else {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = if (quality.enableRichShadows) 0.62f else 0.44f), Color.Transparent),
                center = Offset(center.x, center.y + radius * 0.16f),
                radius = radius * (if (quality.enableRichShadows) 1.24f else 1.12f),
            ),
            radius = radius * (if (quality.enableRichShadows) 1.24f else 1.12f),
            center = Offset(center.x, center.y + radius * 0.16f),
        )
    }

    if (piece.hasEmberCapture && piece.isKing && quality.enableRichShadows) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF7A2E).copy(alpha = 0.34f + pulseSin * 0.18f), Color.Transparent),
                center = topCenter,
                radius = radius * (if (isUltra) 1.50f else 1.38f),
            ),
            radius = radius * (if (isUltra) 1.50f else 1.38f),
            center = topCenter,
        )
    }

    // 2. Forged 2.5D extruded cylinder rim / double-height sculpted stack
    if (isUltra) {
        val wallHeight = if (isElevated) radius * 0.30f else radius * 0.20f
        val layers = if (isElevated) 5 else 3
        for (layer in layers downTo 1) {
            val frac = layer.toFloat() / layers.toFloat()
            val layerY = topCenter.y + wallHeight * frac
            val layerR = radius * (1.0f + frac * 0.025f)
            val wallBrush = Brush.horizontalGradient(
                colors = listOf(
                    darkenColor(rimColor, 0.46f),
                    darkenColor(bodyColor, 0.14f),
                    brightRim.copy(alpha = 0.90f),
                    deepBody,
                    darkenColor(rimColor, 0.56f),
                ),
                startX = topCenter.x - layerR,
                endX = topCenter.x + layerR,
            )
            drawCircle(brush = wallBrush, radius = layerR, center = Offset(topCenter.x, layerY))
        }
        // Dark dividing groove between stacked King discs so the double-tier height reads instantly
        if (isElevated) {
            drawArc(
                color = Color.Black.copy(alpha = 0.55f),
                startAngle = 12f,
                sweepAngle = 156f,
                useCenter = false,
                topLeft = Offset(topCenter.x - radius * 1.01f, topCenter.y - radius * 0.86f + wallHeight * 0.52f),
                size = Size(radius * 2.02f, radius * 1.98f),
                style = Stroke(width = radius * 0.055f),
            )
            // Subtle brass gleam rim on lower King tier
            drawArc(
                color = liftColor(pieceSkin.crownColor, 0.22f).copy(alpha = 0.55f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(topCenter.x - radius * 1.01f, topCenter.y - radius * 0.86f + wallHeight * 0.60f),
                size = Size(radius * 2.02f, radius * 1.98f),
                style = Stroke(width = radius * 0.032f),
            )
        }
        // Side fluting notches catching light along the front curve
        drawArc(
            color = Color.White.copy(alpha = 0.22f),
            startAngle = 18f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(topCenter.x - radius * 1.00f, topCenter.y - radius * 0.86f + wallHeight * 0.28f),
            size = Size(radius * 2.00f, radius * 1.96f),
            style = Stroke(width = radius * 0.035f, cap = StrokeCap.Round),
        )
    } else {
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(deepBody, Color.Black.copy(alpha = 0.85f)),
                startY = topCenter.y - radius * 0.4f,
                endY = topCenter.y + radius * 1.18f,
            ),
            radius = radius * 1.02f,
            center = Offset(topCenter.x, topCenter.y + radius * 0.11f),
        )
    }

    // 3. Outer sculpted bezel ring with warm key light and cool opposite bounce rim
    drawCircle(
        brush = Brush.linearGradient(
            colors = if (isUltra) listOf(liftColor(brightRim, 0.18f), rimColor, deepRim, liftColor(rimColor, 0.14f))
            else listOf(brightRim, rimColor, deepRim),
            start = Offset(topCenter.x - radius, topCenter.y - radius),
            end = Offset(topCenter.x + radius, topCenter.y + radius),
        ),
        radius = radius,
        center = topCenter,
    )

    if (isUltra) {
        // Fine chamfered outer highlight edge (upper-left)
        drawArc(
            color = Color.White.copy(alpha = 0.48f),
            startAngle = 195f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(topCenter.x - radius * 0.96f, topCenter.y - radius * 0.96f),
            size = Size(radius * 1.92f, radius * 1.92f),
            style = Stroke(width = radius * 0.036f, cap = StrokeCap.Round),
        )
        // Subtle warm bounce rim light on lower-right edge
        drawArc(
            color = brightRim.copy(alpha = 0.42f),
            startAngle = 22f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(topCenter.x - radius * 0.96f, topCenter.y - radius * 0.96f),
            size = Size(radius * 1.92f, radius * 1.92f),
            style = Stroke(width = radius * 0.032f, cap = StrokeCap.Round),
        )
    }

    // 4. Recessed medallion face with radial top-left illumination
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (isUltra) listOf(liftColor(brightBody, 0.14f), brightBody, bodyColor, deepBody)
            else listOf(brightBody, bodyColor, deepBody),
            center = Offset(topCenter.x - radius * 0.30f, topCenter.y - radius * 0.34f),
            radius = radius * (if (isUltra) 1.28f else 1.35f),
        ),
        radius = radius * 0.86f,
        center = topCenter,
    )

    // Recessed inner dish AO rim on ULTRA so the medallion looks deeply carved
    if (isUltra) {
        drawArc(
            color = Color.Black.copy(alpha = 0.45f),
            startAngle = 192f,
            sweepAngle = 148f,
            useCenter = false,
            topLeft = Offset(topCenter.x - radius * 0.84f, topCenter.y - radius * 0.84f),
            size = Size(radius * 1.68f, radius * 1.68f),
            style = Stroke(width = radius * 0.055f),
        )
        drawArc(
            color = Color.White.copy(alpha = 0.24f),
            startAngle = 20f,
            sweepAngle = 135f,
            useCenter = false,
            topLeft = Offset(topCenter.x - radius * 0.84f, topCenter.y - radius * 0.84f),
            size = Size(radius * 1.68f, radius * 1.68f),
            style = Stroke(width = radius * 0.042f),
        )
    }

    // Fine metallic inner collar
    drawCircle(
        color = brightRim.copy(alpha = if (pieceSkin.style == PieceSkinStyle.NEON) 0.95f else if (isUltra) 0.78f else 0.65f),
        radius = radius * 0.85f,
        center = topCenter,
        style = Stroke(width = radius * 0.055f),
    )

    // Shift subsequent emblems, gloss, and crowns onto the elevated 2.5D top disc
    val drawCenter = topCenter
    @Suppress("NAME_SHADOWING")
    val center = drawCenter

    // 5. Skin-specific handcrafted centerpiece emblem
    when (pieceSkin.style) {
        PieceSkinStyle.RIVETED -> {
            // 10 hammered brass rivets + bolted iron ring
            for (i in 0 until 10) {
                val angle = (2.0 * PI * i / 10.0).toFloat()
                val rx = center.x + cos(angle) * radius * 0.72f
                val ry = center.y + sin(angle) * radius * 0.72f
                drawCircle(Color.Black.copy(alpha = 0.55f), radius * 0.08f, Offset(rx, ry + radius * 0.02f))
                drawCircle(brightRim, radius * 0.068f, Offset(rx, ry))
                drawCircle(Color.White.copy(alpha = 0.55f), radius * 0.025f, Offset(rx - radius * 0.02f, ry - radius * 0.02f))
            }
            drawCircle(
                color = rimColor.copy(alpha = 0.62f),
                radius = radius * 0.54f,
                center = center,
                style = Stroke(width = radius * 0.07f),
            )
            // Forged cross-brace behind crown/emblem
            for (i in 0 until 4) {
                val a = (PI * 0.25 + PI * 0.5 * i).toFloat()
                drawLine(
                    color = rimColor.copy(alpha = 0.35f),
                    start = Offset(center.x + cos(a) * radius * 0.22f, center.y + sin(a) * radius * 0.22f),
                    end = Offset(center.x + cos(a) * radius * 0.52f, center.y + sin(a) * radius * 0.52f),
                    strokeWidth = radius * 0.06f,
                    cap = StrokeCap.Round,
                )
            }
        }
        PieceSkinStyle.SUNBURST -> {
            // 12 alternating radiant solar flares
            for (i in 0 until 12) {
                val angle = (2.0 * PI * i / 12.0).toFloat() + animPhase * 0.25f
                val len = if (i % 2 == 0) 0.77f else 0.58f
                drawLine(
                    color = if (i % 2 == 0) brightRim.copy(alpha = 0.85f) else rimColor.copy(alpha = 0.52f),
                    start = Offset(center.x + cos(angle) * radius * 0.24f, center.y + sin(angle) * radius * 0.24f),
                    end = Offset(center.x + cos(angle) * radius * len, center.y + sin(angle) * radius * len),
                    strokeWidth = radius * if (i % 2 == 0) 0.075f else 0.045f,
                    cap = StrokeCap.Round,
                )
            }
            if (!piece.isKing) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFF4C2), brightRim, rimColor),
                        center = center,
                        radius = radius * 0.30f,
                    ),
                    radius = radius * 0.24f,
                    center = center,
                )
            }
        }
        PieceSkinStyle.JEWEL -> {
            // Faceted cathedral gemstone cut
            val outerR = radius * 0.68f
            val innerR = radius * 0.38f
            for (i in 0 until 8) {
                val a1 = (2.0 * PI * i / 8.0).toFloat()
                val a2 = (2.0 * PI * (i + 1) / 8.0).toFloat()
                val facet = Path().apply {
                    moveTo(center.x + cos(a1) * innerR, center.y + sin(a1) * innerR)
                    lineTo(center.x + cos(a1) * outerR, center.y + sin(a1) * outerR)
                    lineTo(center.x + cos(a2) * outerR, center.y + sin(a2) * outerR)
                    lineTo(center.x + cos(a2) * innerR, center.y + sin(a2) * innerR)
                    close()
                }
                val facetAlpha = if (i % 2 == 0) 0.24f else 0.08f
                drawPath(facet, color = if (i < 4) Color.White.copy(alpha = facetAlpha) else Color.Black.copy(alpha = facetAlpha))
                drawPath(facet, color = brightRim.copy(alpha = 0.55f), style = Stroke(width = radius * 0.032f))
            }
            // Pinpoint star sparkle
            val spX = center.x - radius * 0.26f
            val spY = center.y - radius * 0.28f
            drawSparkleStar(Offset(spX, spY), radius * (0.14f + pulseSin * 0.05f), Color.White.copy(alpha = 0.85f))
        }
        PieceSkinStyle.MARBLE -> {
            // Carved stone veins + double gilt ring
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = radius * 0.62f,
                center = center,
                style = Stroke(width = radius * 0.05f),
            )
            val swirl = Path().apply {
                moveTo(center.x - radius * 0.58f, center.y + radius * 0.24f)
                quadraticTo(center.x - radius * 0.06f, center.y - radius * 0.14f, center.x + radius * 0.52f, center.y - radius * 0.36f)
            }
            drawPath(swirl, color = Color.White.copy(alpha = 0.26f), style = Stroke(width = radius * 0.055f, cap = StrokeCap.Round))
            drawPath(
                swirl,
                color = brightRim.copy(alpha = 0.30f),
                style = Stroke(width = radius * 0.025f, cap = StrokeCap.Round),
            )
        }
        PieceSkinStyle.NEON -> {
            // Glowing hexagonal cyber circuit core
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val a = (2.0 * PI * i / 6.0).toFloat()
                    val px = center.x + cos(a) * radius * 0.58f
                    val py = center.y + sin(a) * radius * 0.58f
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawCircle(
                color = rimColor.copy(alpha = 0.32f + pulseSin * 0.22f),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.18f),
            )
            drawPath(hex, color = rimColor.copy(alpha = 0.9f), style = Stroke(width = radius * 0.07f, join = StrokeJoin.Round))
            drawPath(hex, color = Color.White.copy(alpha = 0.6f), style = Stroke(width = radius * 0.025f, join = StrokeJoin.Round))
        }
        PieceSkinStyle.CLASSIC -> {
            // Fluted classic tournament rings + subtle gothic diamond rosette
            drawCircle(color = Color.Black.copy(alpha = 0.32f), radius = radius * 0.70f, center = center, style = Stroke(radius * 0.055f))
            drawCircle(color = rimColor.copy(alpha = 0.55f), radius = radius * 0.63f, center = center, style = Stroke(radius * 0.045f))
            drawCircle(color = Color.Black.copy(alpha = 0.26f), radius = radius * 0.48f, center = center, style = Stroke(radius * 0.04f))
            if (!piece.isKing) {
                val d = radius * 0.24f
                val rosette = Path().apply {
                    moveTo(center.x, center.y - d)
                    lineTo(center.x + d * 0.72f, center.y)
                    lineTo(center.x, center.y + d)
                    lineTo(center.x - d * 0.72f, center.y)
                    close()
                }
                drawPath(rosette, color = rimColor.copy(alpha = 0.45f), style = Stroke(width = radius * 0.05f))
            }
        }
        PieceSkinStyle.GRACE_SIGIL -> {
            // Interlocking shattered golden ring halo + central grace spear
            val rSub = radius * 0.34f
            val glowAlpha = 0.68f + pulseSin * 0.28f
            drawCircle(brightRim.copy(alpha = glowAlpha), rSub, Offset(center.x, center.y - radius * 0.20f), style = Stroke(radius * 0.065f))
            drawCircle(rimColor.copy(alpha = glowAlpha * 0.9f), rSub, Offset(center.x - radius * 0.20f, center.y + radius * 0.14f), style = Stroke(radius * 0.055f))
            drawCircle(rimColor.copy(alpha = glowAlpha * 0.9f), rSub, Offset(center.x + radius * 0.20f, center.y + radius * 0.14f), style = Stroke(radius * 0.055f))
            // Grace arc + vertical spine
            drawArc(
                color = Color(0xFFFFF0B8).copy(alpha = glowAlpha),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.64f, center.y - radius * 0.76f),
                size = Size(radius * 1.28f, radius * 0.86f),
                style = Stroke(width = radius * 0.06f, cap = StrokeCap.Round),
            )
            if (!piece.isKing) {
                drawLine(
                    color = Color(0xFFFFF4CC).copy(alpha = glowAlpha),
                    start = Offset(center.x, center.y - radius * 0.62f),
                    end = Offset(center.x, center.y + radius * 0.54f),
                    strokeWidth = radius * 0.065f,
                    cap = StrokeCap.Round,
                )
            }
        }
        PieceSkinStyle.ARGENT_CORE -> {
            // Armored reactor housing with outer notches and blazing core
            for (i in 0 until 8) {
                val a = (2.0 * PI * i / 8.0).toFloat()
                drawLine(
                    color = rimColor.copy(alpha = 0.75f),
                    start = Offset(center.x + cos(a) * radius * 0.58f, center.y + sin(a) * radius * 0.58f),
                    end = Offset(center.x + cos(a) * radius * 0.82f, center.y + sin(a) * radius * 0.82f),
                    strokeWidth = radius * 0.12f,
                    cap = StrokeCap.Butt,
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF3C4), rimColor, bodyColor),
                    center = center,
                    radius = radius * 0.50f,
                ),
                radius = radius * (0.42f + pulseSin * 0.05f),
                center = center,
            )
            drawCircle(Color.Black.copy(alpha = 0.65f), radius * 0.52f, center, style = Stroke(radius * 0.08f))
            if (!piece.isKing) {
                val rune = Path().apply {
                    moveTo(center.x, center.y - radius * 0.30f)
                    lineTo(center.x + radius * 0.24f, center.y)
                    lineTo(center.x, center.y + radius * 0.30f)
                    lineTo(center.x - radius * 0.24f, center.y)
                    close()
                }
                drawPath(rune, color = Color(0xFFFFF7D6).copy(alpha = 0.9f), style = Stroke(radius * 0.05f))
            }
        }
        PieceSkinStyle.CHROME_RONIN -> {
            // Dual pulsing neon cyber visor arcs + diagonal katana-slash accent
            drawArc(
                color = rimColor.copy(alpha = 0.42f + pulseSin * 0.28f),
                startAngle = -55f + animPhase * 90f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.94f),
                size = Size(radius * 1.88f, radius * 1.88f),
                style = Stroke(width = radius * 0.16f, cap = StrokeCap.Round),
            )
            drawArc(
                color = rimColor,
                startAngle = 145f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.66f, center.y - radius * 0.66f),
                size = Size(radius * 1.32f, radius * 1.32f),
                style = Stroke(width = radius * 0.08f, cap = StrokeCap.Round),
            )
            drawLine(
                color = pieceSkin.crownColor.copy(alpha = 0.85f),
                start = Offset(center.x - radius * 0.56f, center.y + radius * 0.42f),
                end = Offset(center.x + radius * 0.56f, center.y - radius * 0.42f),
                strokeWidth = radius * 0.07f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.72f),
                start = Offset(center.x - radius * 0.44f, center.y + radius * 0.33f),
                end = Offset(center.x + radius * 0.44f, center.y - radius * 0.33f),
                strokeWidth = radius * 0.025f,
                cap = StrokeCap.Round,
            )
        }
        PieceSkinStyle.SPARTAN_CREST -> {
            // Angled tactical shield visor plate with corner armor rivets
            val shield = Path().apply {
                moveTo(center.x - radius * 0.50f, center.y - radius * 0.34f)
                lineTo(center.x + radius * 0.50f, center.y - radius * 0.34f)
                lineTo(center.x + radius * 0.60f, center.y + radius * 0.06f)
                lineTo(center.x, center.y + radius * 0.54f)
                lineTo(center.x - radius * 0.60f, center.y + radius * 0.06f)
                close()
            }
            drawPath(
                path = shield,
                brush = Brush.linearGradient(
                    colors = listOf(liftColor(rimColor, 0.25f), rimColor, darkenColor(rimColor, 0.28f)),
                    start = Offset(center.x - radius * 0.5f, center.y - radius * 0.35f),
                    end = Offset(center.x + radius * 0.5f, center.y + radius * 0.5f),
                ),
            )
            drawPath(shield, color = Color.Black.copy(alpha = 0.55f), style = Stroke(radius * 0.06f, join = StrokeJoin.Round))
            // Reflective diagonal visor band
            drawLine(
                color = Color.White.copy(alpha = 0.60f),
                start = Offset(center.x - radius * 0.36f, center.y - radius * 0.14f),
                end = Offset(center.x + radius * 0.14f, center.y + radius * 0.24f),
                strokeWidth = radius * 0.12f,
                cap = StrokeCap.Round,
            )
            if (!piece.isKing) {
                val chev = Path().apply {
                    moveTo(center.x - radius * 0.26f, center.y - radius * 0.04f)
                    lineTo(center.x, center.y - radius * 0.22f)
                    lineTo(center.x + radius * 0.26f, center.y - radius * 0.04f)
                }
                drawPath(chev, color = bodyColor.copy(alpha = 0.78f), style = Stroke(radius * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        PieceSkinStyle.HUNTER_LANTERN -> {
            // Ornate Gothic silver wheel + moon-pale lantern pearl core
            for (i in 0 until 8) {
                val a = (2.0 * PI * i / 8.0).toFloat()
                drawLine(
                    color = rimColor.copy(alpha = 0.66f),
                    start = Offset(center.x + cos(a) * radius * 0.26f, center.y + sin(a) * radius * 0.26f),
                    end = Offset(center.x + cos(a) * radius * 0.76f, center.y + sin(a) * radius * 0.76f),
                    strokeWidth = radius * 0.048f,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(rimColor.copy(alpha = 0.72f), radius * 0.62f, center, style = Stroke(radius * 0.055f))
            // Moon-lantern pearl
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFDCE8FF).copy(alpha = 0.85f), Color.Transparent),
                    center = center,
                    radius = radius * (0.40f + pulseSin * 0.08f),
                ),
                radius = radius * (0.40f + pulseSin * 0.08f),
                center = center,
            )
            if (!piece.isKing) {
                drawCircle(Color(0xFFF5F8FF), radius * 0.20f, center)
                drawSparkleStar(center, radius * (0.28f + pulseSin * 0.05f), Color.White.copy(alpha = 0.85f))
            }
        }
        PieceSkinStyle.TRIAD_RELIC -> {
            // Radiant triple-triangle relic emblem inside sacred ring
            drawCircle(
                color = rimColor.copy(alpha = 0.34f + pulseSin * 0.22f),
                radius = radius * 0.72f,
                center = center,
                style = Stroke(width = radius * 0.06f),
            )
            val s = radius * 0.26f
            fun drawMiniTri(cx: Float, cy: Float) {
                val tri = Path().apply {
                    moveTo(cx, cy - s * 0.86f)
                    lineTo(cx + s * 0.94f, cy + s * 0.76f)
                    lineTo(cx - s * 0.94f, cy + s * 0.76f)
                    close()
                }
                drawPath(
                    path = tri,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFF5BF), pieceSkin.crownColor, darkenColor(pieceSkin.crownColor, 0.22f)),
                        startY = cy - s,
                        endY = cy + s,
                    ),
                )
                drawPath(tri, color = Color(0xFF4F3400).copy(alpha = 0.55f), style = Stroke(radius * 0.032f, join = StrokeJoin.Round))
            }
            if (!piece.isKing) {
                drawMiniTri(center.x, center.y - s * 0.72f)
                drawMiniTri(center.x - s * 0.92f, center.y + s * 0.80f)
                drawMiniTri(center.x + s * 0.92f, center.y + s * 0.80f)
                drawSparkleStar(center, radius * (0.14f + pulseSin * 0.06f), Color.White.copy(alpha = 0.9f))
            } else {
                drawMiniTri(center.x - radius * 0.34f, center.y + radius * 0.36f)
                drawMiniTri(center.x + radius * 0.34f, center.y + radius * 0.36f)
            }
        }
        PieceSkinStyle.SYLVAN_AMBER -> {
            // Living vine wreath wrapped around medallion + glowing amber core + drifting pollen motes
            drawCircle(
                color = Color(0xFF63D95B).copy(alpha = 0.40f + pulseSin * 0.24f),
                radius = radius * 0.74f,
                center = center,
                style = Stroke(width = radius * 0.08f),
            )
            for (i in 0 until 6) {
                val a = (2.0 * PI * i / 6.0).toFloat() + animPhase * 0.35f
                val lx = center.x + cos(a) * radius * 0.72f
                val ly = center.y + sin(a) * radius * 0.72f
                drawCircle(Color(0xFF9DF26E).copy(alpha = 0.85f), radius * 0.095f, Offset(lx, ly))
            }
            if (!piece.isKing) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFF4C4), rimColor, bodyColor),
                        center = center,
                        radius = radius * 0.36f,
                    ),
                    radius = radius * 0.28f,
                    center = center,
                )
            }
            // Orbiting golden pollen firefly mote
            val moteAngle = (animPhase * 2.0 * PI).toFloat()
            val mp = Offset(center.x + cos(moteAngle) * radius * 0.90f, center.y + sin(moteAngle) * radius * 0.90f)
            drawCircle(Color(0xFFE0FF8C).copy(alpha = 0.9f), radius * 0.075f, mp)
        }
        PieceSkinStyle.STORM_LEVIATHAN -> {
            // Deep-sea trident glyph + crackling orbiting lightning arcs
            val orbitStart = animPhase * 360f
            drawArc(
                color = Color(0xFF7BE3FF).copy(alpha = 0.75f + pulseSin * 0.25f),
                startAngle = orbitStart,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.96f, center.y - radius * 0.96f),
                size = Size(radius * 1.92f, radius * 1.92f),
                style = Stroke(width = radius * 0.11f, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color(0xFFE5F9FF).copy(alpha = 0.90f),
                startAngle = orbitStart + 180f,
                sweepAngle = 52f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.96f, center.y - radius * 0.96f),
                size = Size(radius * 1.92f, radius * 1.92f),
                style = Stroke(width = radius * 0.06f, cap = StrokeCap.Round),
            )
            if (!piece.isKing) {
                // Stylized trident crest
                drawLine(rimColor, Offset(center.x, center.y - radius * 0.44f), Offset(center.x, center.y + radius * 0.42f), radius * 0.075f, StrokeCap.Round)
                drawArc(
                    color = rimColor,
                    startAngle = 10f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.34f, center.y - radius * 0.36f),
                    size = Size(radius * 0.68f, radius * 0.48f),
                    style = Stroke(width = radius * 0.07f, cap = StrokeCap.Round),
                )
            }
            val sparkAngle = (animPhase * 4.0 * PI).toFloat()
            drawSparkleStar(
                center = Offset(center.x + cos(sparkAngle) * radius * 0.62f, center.y + sin(sparkAngle) * radius * 0.62f),
                size = radius * 0.15f,
                color = Color(0xFFE8FAFF).copy(alpha = 0.9f),
            )
        }
        PieceSkinStyle.PHOENIX_HEART -> {
            // Radiant solar fire halo + twin rising flame wings + orbiting sparks
            drawCircle(
                color = Color(0xFFFF6E24).copy(alpha = 0.46f + pulseSin * 0.30f),
                radius = radius * 0.95f,
                center = center,
                style = Stroke(width = radius * 0.16f),
            )
            val wingLift = radius * (0.06f + pulseSin * 0.08f)
            val wingL = Path().apply {
                moveTo(center.x - radius * 0.16f, center.y + radius * 0.22f)
                quadraticTo(center.x - radius * 0.66f, center.y - radius * 0.08f - wingLift, center.x - radius * 0.56f, center.y - radius * 0.48f - wingLift)
                quadraticTo(center.x - radius * 0.28f, center.y - radius * 0.22f, center.x - radius * 0.12f, center.y + radius * 0.08f)
                close()
            }
            val wingR = Path().apply {
                moveTo(center.x + radius * 0.16f, center.y + radius * 0.22f)
                quadraticTo(center.x + radius * 0.66f, center.y - radius * 0.08f - wingLift, center.x + radius * 0.56f, center.y - radius * 0.48f - wingLift)
                quadraticTo(center.x + radius * 0.28f, center.y - radius * 0.22f, center.x + radius * 0.12f, center.y + radius * 0.08f)
                close()
            }
            drawPath(wingL, color = Color(0xFFFFC14D).copy(alpha = 0.88f))
            drawPath(wingR, color = Color(0xFFFFC14D).copy(alpha = 0.88f))
            if (!piece.isKing) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFFAD1), Color(0xFFFF9A2E), Color(0xFFB32419)),
                        center = center,
                        radius = radius * 0.34f,
                    ),
                    radius = radius * (0.24f + pulseSin * 0.04f),
                    center = center,
                )
            }
            for (i in 0..1) {
                val ea = (animPhase * 2.0 * PI + i * PI).toFloat()
                drawCircle(
                    color = Color(0xFFFFE57F),
                    radius = radius * 0.075f,
                    center = Offset(center.x + cos(ea) * radius * 0.92f, center.y + sin(ea) * radius * 0.92f),
                )
            }
        }
        PieceSkinStyle.YANDERE_HEART -> {
            // Neon hot-pink heart halo + sculpted glossy heart crest + orbiting blushing hearts
            drawCircle(
                color = Color(0xFFFF2E93).copy(alpha = 0.48f + pulseSin * 0.28f),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.14f),
            )
            if (!piece.isKing) {
                val hs = radius * (0.40f + pulseSin * 0.05f)
                val cy = center.y + hs * 0.06f
                val heart = Path().apply {
                    moveTo(center.x, cy + hs * 0.78f)
                    cubicTo(center.x - hs * 1.12f, cy + hs * 0.10f, center.x - hs * 1.02f, cy - hs * 0.88f, center.x, cy - hs * 0.26f)
                    cubicTo(center.x + hs * 1.02f, cy - hs * 0.88f, center.x + hs * 1.12f, cy + hs * 0.10f, center.x, cy + hs * 0.78f)
                    close()
                }
                drawPath(
                    path = heart,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFE8F5), Color(0xFFFF75B8), Color(0xFFFF1F85)),
                        startY = cy - hs,
                        endY = cy + hs,
                    ),
                )
                drawPath(
                    path = heart,
                    color = Color.White.copy(alpha = 0.72f),
                    style = Stroke(width = radius * 0.045f),
                )
            }
            for (i in 0..1) {
                val ha = (animPhase * 2.0 * PI + i * PI).toFloat()
                val hx = center.x + cos(ha) * radius * 0.92f
                val hy = center.y + sin(ha) * radius * 0.92f
                val ms = radius * 0.13f
                val mini = Path().apply {
                    moveTo(hx, hy + ms * 0.72f)
                    cubicTo(hx - ms * 1.1f, hy + ms * 0.1f, hx - ms * 1.0f, hy - ms * 0.85f, hx, hy - ms * 0.24f)
                    cubicTo(hx + ms * 1.0f, hy - ms * 0.85f, hx + ms * 1.1f, hy + ms * 0.1f, hx, hy + ms * 0.72f)
                    close()
                }
                drawPath(mini, color = Color(0xFFFFCBE8))
            }
        }
        PieceSkinStyle.CORSET_JEWEL -> {
            // Pulsing satin-lace rim + criss-cross ivory corset ribbon lacing + rose-gold eyelets
            drawCircle(
                color = rimColor.copy(alpha = 0.42f + pulseSin * 0.25f),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.12f),
            )
            if (!piece.isKing) {
                val rx = radius * 0.34f
                val ys = listOf(-0.34f, -0.06f, 0.22f)
                val ribbonColor = Color(0xFFFFEAF2)
                for (idx in 0 until ys.lastIndex) {
                    val y0 = center.y + radius * ys[idx]
                    val y1 = center.y + radius * ys[idx + 1]
                    drawLine(ribbonColor, Offset(center.x - rx, y0), Offset(center.x + rx, y1), strokeWidth = (radius * 0.09f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                    drawLine(ribbonColor, Offset(center.x + rx, y0), Offset(center.x - rx, y1), strokeWidth = (radius * 0.09f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                }
                ys.forEach { yf ->
                    val y = center.y + radius * yf
                    drawCircle(Color(0xFFFFD166), radius = (radius * 0.07f).coerceAtLeast(1.2f), center = Offset(center.x - rx, y))
                    drawCircle(Color(0xFFFFD166), radius = (radius * 0.07f).coerceAtLeast(1.2f), center = Offset(center.x + rx, y))
                }
                // Little bow tie at top of corset lacing
                val bowY = center.y - radius * 0.44f
                drawCircle(Color(0xFFFF4D8D), radius = (radius * 0.10f).coerceAtLeast(1.6f), center = Offset(center.x - radius * 0.14f, bowY))
                drawCircle(Color(0xFFFF4D8D), radius = (radius * 0.10f).coerceAtLeast(1.6f), center = Offset(center.x + radius * 0.14f, bowY))
                drawCircle(ribbonColor, radius = (radius * 0.065f).coerceAtLeast(1.1f), center = Offset(center.x, bowY))
            }
        }
        PieceSkinStyle.SUCCUBUS_KISS -> {
            // Glossy neon-magenta halo + sculpted scarlet lipstick-kiss stamp + orbiting kiss sparks
            drawCircle(
                color = Color(0xFFFF2E88).copy(alpha = 0.50f + pulseSin * 0.28f),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.14f),
            )
            if (!piece.isKing) {
                val hw = radius * (0.46f + pulseSin * 0.03f)
                val hh = radius * 0.26f
                val cy = center.y + radius * 0.04f
                val upper = Path().apply {
                    moveTo(center.x - hw, cy)
                    quadraticTo(center.x - hw * 0.45f, cy - hh * 1.45f, center.x, cy - hh * 0.45f)
                    quadraticTo(center.x + hw * 0.45f, cy - hh * 1.45f, center.x + hw, cy)
                    quadraticTo(center.x, cy - hh * 0.05f, center.x - hw, cy)
                    close()
                }
                val lower = Path().apply {
                    moveTo(center.x - hw * 0.88f, cy + hh * 0.12f)
                    quadraticTo(center.x, cy + hh * 1.55f, center.x + hw * 0.88f, cy + hh * 0.12f)
                    quadraticTo(center.x, cy + hh * 0.30f, center.x - hw * 0.88f, cy + hh * 0.12f)
                    close()
                }
                val lipBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFB3D1), Color(0xFFFF1F7A), Color(0xFF9F1239)),
                    startY = cy - hh,
                    endY = cy + hh * 1.5f,
                )
                drawPath(upper, brush = lipBrush)
                drawPath(lower, brush = lipBrush)
                drawLine(
                    color = Color.White.copy(alpha = 0.82f),
                    start = Offset(center.x - hw * 0.32f, cy + hh * 0.62f),
                    end = Offset(center.x + hw * 0.16f, cy + hh * 0.62f),
                    strokeWidth = (radius * 0.05f).coerceAtLeast(1.0f),
                    cap = StrokeCap.Round,
                )
            }
            for (i in 0..2) {
                val ha = (animPhase * 2.0 * PI + i * (2.0 * PI / 3.0)).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) Color(0xFFFFD1EB) else Color(0xFFFF4DA6),
                    radius = (radius * 0.09f).coerceAtLeast(1.4f),
                    center = Offset(center.x + cos(ha) * radius * 0.94f, center.y + sin(ha) * radius * 0.94f),
                )
            }
        }
    }

    // 6. Glossy curved lacquer/glass top specular highlight (richer multi-pass dome on ULTRA)
    if (isUltra) {
        // Broad soft dome sheen across upper-left face
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(center.x - radius * 0.26f, center.y - radius * 0.38f),
                radius = radius * 0.68f,
            ),
            topLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.78f),
            size = Size(radius * 1.24f, radius * 0.78f),
        )
        // Crisp curved glass specular arc
        drawArc(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.56f), Color.Transparent),
                startY = center.y - radius * 0.84f,
                endY = center.y - radius * 0.08f,
            ),
            startAngle = 202f,
            sweepAngle = 136f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.76f, center.y - radius * 0.76f),
            size = Size(radius * 1.52f, radius * 1.12f),
            style = Stroke(width = radius * 0.14f, cap = StrokeCap.Round),
        )
        // Pinpoint specular glint dot
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = radius * 0.055f,
            center = Offset(center.x - radius * 0.42f, center.y - radius * 0.48f),
        )
    } else {
        drawArc(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                startY = center.y - radius * 0.85f,
                endY = center.y - radius * 0.10f,
            ),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.76f, center.y - radius * 0.76f),
            size = Size(radius * 1.52f, radius * 1.15f),
            style = Stroke(width = radius * 0.12f, cap = StrokeCap.Round),
        )
    }

    // 7. Thorn Mail — sculpted triangular iron-crimson spikes
    if (piece.hasThornMail) {
        val spikeCount = 8
        for (i in 0 until spikeCount) {
            val angle = (2.0 * PI * i / spikeCount).toFloat() + 0.18f
            val baseAngleL = angle - 0.14f
            val baseAngleR = angle + 0.14f
            val innerR = radius * 0.88f
            val tipR = radius * (1.18f + pulseSin * 0.05f)
            val spike = Path().apply {
                moveTo(center.x + cos(baseAngleL) * innerR, center.y + sin(baseAngleL) * innerR)
                lineTo(center.x + cos(angle) * tipR, center.y + sin(angle) * tipR)
                lineTo(center.x + cos(baseAngleR) * innerR, center.y + sin(baseAngleR) * innerR)
                close()
            }
            drawPath(spike, color = Color(0xFFFF4A4A))
            drawPath(spike, color = Color(0xFF4A0A12), style = Stroke(width = radius * 0.04f, join = StrokeJoin.Round))
        }
    }

    // 8. Ember Capture (Pyre) — molten ring + orbiting flame motes
    if (piece.hasEmberCapture && piece.isKing) {
        drawCircle(
            color = Color(0xFFFF8A3D).copy(alpha = 0.75f + pulseSin * 0.22f),
            radius = radius * 0.80f,
            center = center,
            style = Stroke(width = radius * 0.075f),
        )
        for (i in 0 until 3) {
            val orbitAngle = (animPhase * 2.0 * PI + i * 2.0 * PI / 3.0).toFloat()
            val motePos = Offset(
                center.x + cos(orbitAngle) * radius * 0.96f,
                center.y + sin(orbitAngle) * radius * 0.96f,
            )
            drawCircle(Color(0xFFFF7024).copy(alpha = 0.85f), radius * 0.11f, motePos)
            drawCircle(Color(0xFFFFE59A), radius * 0.055f, motePos)
        }
    }

    // 9. Vanguard Backstep — glowing dual emerald wing chevrons on pawns
    if (piece.hasBackstep && !piece.isKing && piece.chessType == ChessPieceType.NONE) {
        val chevronGlow = Color(0xFF2EA878)
        val path = Path().apply {
            moveTo(center.x - radius * 0.32f, center.y - radius * 0.14f)
            lineTo(center.x, center.y - radius * 0.38f)
            lineTo(center.x + radius * 0.32f, center.y - radius * 0.14f)
            moveTo(center.x - radius * 0.32f, center.y + radius * 0.14f)
            lineTo(center.x, center.y + radius * 0.38f)
            lineTo(center.x + radius * 0.32f, center.y + radius * 0.14f)
        }
        drawPath(path, color = chevronGlow.copy(alpha = 0.35f + pulseSin * 0.25f), style = Stroke(width = radius * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, color = Color(0xFF8CFFCE), style = Stroke(width = radius * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // 10. Sculpted Chess Piece Emblems or Jeweled Gothic Crown for Kings/Regents
    if (piece.chessType == ChessPieceType.KNIGHT) {
        drawKnightEmblem(center, radius, pieceSkin.crownColor, isLow = false, isUltra = isUltra, owner = piece.owner)
    } else if (piece.chessType == ChessPieceType.ROOK) {
        drawRookEmblem(center, radius, pieceSkin.crownColor, isLow = false, isUltra = isUltra, owner = piece.owner)
    } else if (piece.chessType == ChessPieceType.ASSASSIN) {
        drawAssassinEmblem(center, radius, pieceSkin.crownColor, isLow = false, isUltra = isUltra, owner = piece.owner)
    } else if (piece.isKing) {
        val w = radius * 0.58f
        val h = radius * 0.44f
        val crownShadow = Path().apply {
            moveTo(center.x - w, center.y + h * 0.82f)
            lineTo(center.x - w * 1.08f, center.y - h * 0.46f)
            lineTo(center.x - w * 0.40f, center.y + h * 0.12f)
            lineTo(center.x, center.y - h * 0.78f)
            lineTo(center.x + w * 0.40f, center.y + h * 0.12f)
            lineTo(center.x + w * 1.08f, center.y - h * 0.46f)
            lineTo(center.x + w, center.y + h * 0.82f)
            close()
        }
        if (isUltra) {
            // Soft golden radial aura halo behind sculpted ULTRA crown
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(pieceSkin.crownColor.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(center.x, center.y - h * 0.10f),
                    radius = radius * 0.88f,
                ),
                radius = radius * 0.88f,
                center = Offset(center.x, center.y - h * 0.10f),
            )
        }
        drawPath(crownShadow, color = Color.Black.copy(alpha = if (isUltra) 0.62f else 0.5f))

        val crownPath = Path().apply {
            moveTo(center.x - w, center.y + h * 0.70f)
            lineTo(center.x - w * 1.08f, center.y - h * 0.58f)
            lineTo(center.x - w * 0.40f, center.y + h * 0.02f)
            lineTo(center.x, center.y - h * 0.90f)
            lineTo(center.x + w * 0.40f, center.y + h * 0.02f)
            lineTo(center.x + w * 1.08f, center.y - h * 0.58f)
            lineTo(center.x + w, center.y + h * 0.70f)
            close()
        }
        drawPath(
            path = crownPath,
            brush = Brush.verticalGradient(
                colors = if (isUltra) listOf(liftColor(pieceSkin.crownColor, 0.44f), liftColor(pieceSkin.crownColor, 0.14f), pieceSkin.crownColor, darkenColor(pieceSkin.crownColor, 0.38f))
                else listOf(liftColor(pieceSkin.crownColor, 0.32f), pieceSkin.crownColor, darkenColor(pieceSkin.crownColor, 0.30f)),
                startY = center.y - h,
                endY = center.y + h * 0.75f,
            ),
        )
        drawPath(crownPath, color = Color.Black.copy(alpha = if (isUltra) 0.55f else 0.45f), style = Stroke(width = radius * 0.055f, join = StrokeJoin.Round))

        // Spire orb finials
        val finialOffsets = listOf(
            Offset(center.x - w * 1.06f, center.y - h * 0.62f),
            Offset(center.x, center.y - h * 0.94f),
            Offset(center.x + w * 1.06f, center.y - h * 0.62f),
        )
        for (orb in finialOffsets) {
            drawCircle(liftColor(pieceSkin.crownColor, 0.42f), radius * 0.09f, orb)
            drawCircle(Color.White.copy(alpha = 0.7f), radius * 0.032f, Offset(orb.x - radius * 0.025f, orb.y - radius * 0.025f))
        }

        // Velvet crown band
        drawLine(
            color = if (piece.owner == Player.RED) Color(0xFF7A1224) else Color(0xFF2B213A),
            start = Offset(center.x - w * 0.92f, center.y + h * 0.50f),
            end = Offset(center.x + w * 0.92f, center.y + h * 0.50f),
            strokeWidth = radius * 0.10f,
            cap = StrokeCap.Round,
        )

        // Flying King spectral amethyst gem with twinkle
        if (piece.hasFlyingKing) {
            val gemCenter = Offset(center.x, center.y + h * 0.08f)
            drawCircle(Color(0xFFC084FC).copy(alpha = 0.45f + pulseSin * 0.3f), radius * 0.24f, gemCenter)
            drawCircle(Color(0xFFD8B4FE), radius * 0.135f, gemCenter)
            drawSparkleStar(gemCenter, radius * (0.14f + pulseSin * 0.05f), Color.White.copy(alpha = 0.9f))
        } else {
            // Subtle ruby jewel in crown center
            drawCircle(
                color = if (piece.owner == Player.RED) Color(0xFFFF6B81) else Color(0xFF83C9FF),
                radius = radius * 0.095f,
                center = Offset(center.x, center.y + h * 0.08f),
            )
        }
    }

    // 11. Aegis Spectral Ward — luminous rotating double barrier + charge shield pips
    if (piece.shieldCharges > 0) {
        drawCircle(
            color = Color(0xFF5CAEF7).copy(alpha = 0.26f + pulseSin * 0.14f),
            radius = radius * 1.15f,
            center = center,
            style = Stroke(width = radius * 0.22f),
        )
        drawCircle(
            color = Color(0xFF9EE0FF).copy(alpha = 0.90f),
            radius = radius * 1.12f,
            center = center,
            style = Stroke(width = radius * 0.075f),
        )
        // Orbiting arcane shimmer arc
        drawArc(
            color = Color.White.copy(alpha = 0.82f),
            startAngle = animPhase * 360f,
            sweepAngle = 58f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 1.12f, center.y - radius * 1.12f),
            size = Size(radius * 2.24f, radius * 2.24f),
            style = Stroke(width = radius * 0.08f, cap = StrokeCap.Round),
        )
        // Top-right charge crest
        val pipCenter = Offset(center.x + radius * 0.74f, center.y - radius * 0.72f)
        drawCircle(Color(0xFF0C1E33), radius * 0.27f, pipCenter)
        drawCircle(Color(0xFF7DD3FC), radius * 0.27f, pipCenter, style = Stroke(width = radius * 0.06f))
        if (piece.shieldCharges >= 2) {
            drawRoundRect(
                color = Color(0xFFBAE6FD),
                topLeft = Offset(pipCenter.x - radius * 0.10f, pipCenter.y - radius * 0.10f),
                size = Size(radius * 0.20f, radius * 0.20f),
                cornerRadius = CornerRadius(3f, 3f),
            )
        } else {
            drawCircle(Color(0xFFB3E5FC), radius * 0.095f, pipCenter)
        }
    }

    // 12. Frostbite freeze overlay — crystalline cyan ring & frost glint
    if (piece.frozenTurns > 0) {
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.28f),
            radius = radius * 1.04f,
            center = center,
        )
        drawCircle(
            color = Color(0xFFE0F2FE).copy(alpha = 0.88f),
            radius = radius * 1.06f,
            center = center,
            style = Stroke(width = radius * 0.09f),
        )
        drawSparkleStar(
            center = Offset(center.x - radius * 0.52f, center.y - radius * 0.50f),
            size = radius * 0.22f,
            color = Color(0xFFE0F2FE),
        )
    }
}

private fun DrawScope.drawKnightEmblem(
    center: Offset,
    radius: Float,
    accentColor: Color,
    isLow: Boolean,
    isUltra: Boolean,
    owner: Player = Player.RED,
) {
    val w = radius * 0.56f
    val h = radius * 0.58f
    fun buildHorsePath(dy: Float = 0f): Path = Path().apply {
        val cy = center.y + dy
        // Base plinth
        moveTo(center.x - w * 0.62f, cy + h * 0.88f)
        lineTo(center.x + w * 0.68f, cy + h * 0.88f)
        lineTo(center.x + w * 0.62f, cy + h * 0.58f)
        // Curved chest/mane sweeping up right
        lineTo(center.x + w * 0.42f, cy + h * 0.42f)
        cubicTo(
            center.x + w * 0.66f, cy - h * 0.08f,
            center.x + w * 0.58f, cy - h * 0.58f,
            center.x + w * 0.22f, cy - h * 0.84f,
        )
        // Rear ear
        lineTo(center.x + w * 0.16f, cy - h * 1.04f)
        lineTo(center.x + w * 0.01f, cy - h * 0.86f)
        // Front ear
        lineTo(center.x - w * 0.10f, cy - h * 1.02f)
        lineTo(center.x - w * 0.18f, cy - h * 0.72f)
        // Forehead & snout pointing left
        lineTo(center.x - w * 0.72f, cy - h * 0.18f)
        lineTo(center.x - w * 0.66f, cy + h * 0.10f)
        lineTo(center.x - w * 0.36f, cy + h * 0.10f)
        // Jaw tuck
        lineTo(center.x - w * 0.12f, cy - h * 0.02f)
        // Throat sweeping down to plinth
        cubicTo(
            center.x - w * 0.06f, cy + h * 0.28f,
            center.x - w * 0.44f, cy + h * 0.38f,
            center.x - w * 0.56f, cy + h * 0.58f,
        )
        close()
    }

    if (isLow) {
        drawPath(buildHorsePath(), color = accentColor)
        return
    }

    if (isUltra) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.34f), Color.Transparent),
                center = center,
                radius = radius * 0.88f,
            ),
            radius = radius * 0.88f,
            center = center,
        )
    }

    // Cast shadow beneath sculpted horse head
    drawPath(buildHorsePath(dy = h * 0.12f), color = Color.Black.copy(alpha = if (isUltra) 0.64f else 0.50f))

    val horsePath = buildHorsePath()
    drawPath(
        path = horsePath,
        brush = Brush.verticalGradient(
            colors = if (isUltra) {
                listOf(
                    liftColor(accentColor, 0.46f),
                    liftColor(accentColor, 0.16f),
                    accentColor,
                    darkenColor(accentColor, 0.38f),
                )
            } else {
                listOf(liftColor(accentColor, 0.32f), accentColor, darkenColor(accentColor, 0.28f))
            },
            startY = center.y - h,
            endY = center.y + h * 0.90f,
        ),
    )
    drawPath(
        path = horsePath,
        color = Color.Black.copy(alpha = if (isUltra) 0.60f else 0.48f),
        style = Stroke(width = radius * 0.055f, join = StrokeJoin.Round),
    )

    // Pedestal collar stripe
    drawLine(
        color = if (owner == Player.RED) Color(0xFF7A1224) else Color(0xFF2B213A),
        start = Offset(center.x - w * 0.52f, center.y + h * 0.66f),
        end = Offset(center.x + w * 0.58f, center.y + h * 0.66f),
        strokeWidth = radius * 0.085f,
        cap = StrokeCap.Round,
    )

    // Gleaming eye dot & mane ridge detail
    drawCircle(
        color = Color(0xFF1A1024),
        radius = radius * 0.06f,
        center = Offset(center.x - w * 0.18f, center.y - h * 0.44f),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = radius * 0.024f,
        center = Offset(center.x - w * 0.20f, center.y - h * 0.46f),
    )
    if (isUltra) {
        drawLine(
            color = liftColor(accentColor, 0.48f).copy(alpha = 0.72f),
            start = Offset(center.x + w * 0.26f, center.y - h * 0.56f),
            end = Offset(center.x + w * 0.34f, center.y + h * 0.28f),
            strokeWidth = radius * 0.045f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawRookEmblem(
    center: Offset,
    radius: Float,
    accentColor: Color,
    isLow: Boolean,
    isUltra: Boolean,
    owner: Player = Player.RED,
) {
    val w = radius * 0.50f
    val h = radius * 0.56f
    fun buildTowerPath(dy: Float = 0f): Path = Path().apply {
        val cy = center.y + dy
        // Wide plinth base
        moveTo(center.x - w * 0.88f, cy + h * 0.90f)
        lineTo(center.x + w * 0.88f, cy + h * 0.90f)
        lineTo(center.x + w * 0.78f, cy + h * 0.56f)
        lineTo(center.x + w * 0.52f, cy + h * 0.42f)
        // Tapered tower shaft right wall
        lineTo(center.x + w * 0.44f, cy - h * 0.24f)
        // Turret ledge
        lineTo(center.x + w * 0.78f, cy - h * 0.40f)
        // Right merlon
        lineTo(center.x + w * 0.78f, cy - h * 0.94f)
        lineTo(center.x + w * 0.36f, cy - h * 0.94f)
        lineTo(center.x + w * 0.36f, cy - h * 0.62f)
        // Center merlon
        lineTo(center.x + w * 0.20f, cy - h * 0.62f)
        lineTo(center.x + w * 0.20f, cy - h * 0.94f)
        lineTo(center.x - w * 0.20f, cy - h * 0.94f)
        lineTo(center.x - w * 0.20f, cy - h * 0.62f)
        // Left merlon
        lineTo(center.x - w * 0.36f, cy - h * 0.62f)
        lineTo(center.x - w * 0.36f, cy - h * 0.94f)
        lineTo(center.x - w * 0.78f, cy - h * 0.94f)
        lineTo(center.x - w * 0.78f, cy - h * 0.40f)
        // Tapered tower shaft left wall
        lineTo(center.x - w * 0.44f, cy - h * 0.24f)
        lineTo(center.x - w * 0.52f, cy + h * 0.42f)
        lineTo(center.x - w * 0.78f, cy + h * 0.56f)
        close()
    }

    if (isLow) {
        drawPath(buildTowerPath(), color = accentColor)
        return
    }

    if (isUltra) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.34f), Color.Transparent),
                center = center,
                radius = radius * 0.88f,
            ),
            radius = radius * 0.88f,
            center = center,
        )
    }

    // Cast shadow beneath sculpted citadel tower
    drawPath(buildTowerPath(dy = h * 0.12f), color = Color.Black.copy(alpha = if (isUltra) 0.64f else 0.50f))

    val towerPath = buildTowerPath()
    drawPath(
        path = towerPath,
        brush = Brush.verticalGradient(
            colors = if (isUltra) {
                listOf(
                    liftColor(accentColor, 0.46f),
                    liftColor(accentColor, 0.14f),
                    accentColor,
                    darkenColor(accentColor, 0.38f),
                )
            } else {
                listOf(liftColor(accentColor, 0.32f), accentColor, darkenColor(accentColor, 0.28f))
            },
            startY = center.y - h,
            endY = center.y + h * 0.92f,
        ),
    )
    drawPath(
        path = towerPath,
        color = Color.Black.copy(alpha = if (isUltra) 0.60f else 0.48f),
        style = Stroke(width = radius * 0.055f, join = StrokeJoin.Round),
    )

    // Turret collar & base bands
    val bandColor = if (owner == Player.RED) Color(0xFF7A1224) else Color(0xFF2B213A)
    drawLine(
        color = bandColor,
        start = Offset(center.x - w * 0.46f, center.y - h * 0.28f),
        end = Offset(center.x + w * 0.46f, center.y - h * 0.28f),
        strokeWidth = radius * 0.08f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = bandColor,
        start = Offset(center.x - w * 0.72f, center.y + h * 0.66f),
        end = Offset(center.x + w * 0.72f, center.y + h * 0.66f),
        strokeWidth = radius * 0.08f,
        cap = StrokeCap.Round,
    )

    // Dark recessed arched arrow-slit doorway
    val archW = w * 0.26f
    val archTop = center.y - h * 0.02f
    val archBottom = center.y + h * 0.44f
    val slitPath = Path().apply {
        moveTo(center.x - archW, archBottom)
        lineTo(center.x - archW, archTop + archW)
        quadraticTo(center.x, archTop - archW * 0.45f, center.x + archW, archTop + archW)
        lineTo(center.x + archW, archBottom)
        close()
    }
    drawPath(slitPath, color = Color(0xFF1A1024).copy(alpha = 0.88f))
    if (isUltra) {
        drawPath(
            slitPath,
            color = liftColor(accentColor, 0.36f).copy(alpha = 0.55f),
            style = Stroke(width = radius * 0.032f),
        )
    }
}

private fun DrawScope.drawAssassinEmblem(
    center: Offset,
    radius: Float,
    accentColor: Color,
    isLow: Boolean,
    isUltra: Boolean,
    owner: Player = Player.RED,
) {
    val s = radius * 0.56f
    val bladeColor = if (owner == Player.RED) liftColor(accentColor, 0.25f) else Color(0xFFD8D0F5)
    val shadowColor = Color.Black.copy(alpha = 0.55f)
    val leftBlade = Path().apply {
        moveTo(center.x - s * 0.78f, center.y - s * 0.80f)
        lineTo(center.x + s * 0.22f, center.y - s * 0.05f)
        lineTo(center.x + s * 0.34f, center.y + s * 0.34f)
        lineTo(center.x - s * 0.05f, center.y + s * 0.22f)
        close()
    }
    val rightBlade = Path().apply {
        moveTo(center.x + s * 0.78f, center.y - s * 0.80f)
        lineTo(center.x + s * 0.05f, center.y + s * 0.22f)
        lineTo(center.x - s * 0.34f, center.y + s * 0.34f)
        lineTo(center.x - s * 0.22f, center.y - s * 0.05f)
        close()
    }
    if (isLow) {
        drawPath(leftBlade, color = accentColor)
        drawPath(rightBlade, color = accentColor)
        return
    }
    if (isUltra) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFA855F7).copy(alpha = 0.38f), Color.Transparent),
                center = center,
                radius = radius * 0.88f,
            ),
            radius = radius * 0.88f,
            center = center,
        )
    }
    // Crossed shadow silhouette
    drawPath(leftBlade, color = shadowColor, style = Stroke(width = radius * 0.14f, join = StrokeJoin.Round))
    drawPath(rightBlade, color = shadowColor, style = Stroke(width = radius * 0.14f, join = StrokeJoin.Round))
    // Steel dagger blades
    drawPath(leftBlade, color = bladeColor)
    drawPath(rightBlade, color = bladeColor)
    // Hilts & crossguards
    drawLine(
        color = accentColor,
        start = Offset(center.x - s * 0.42f, center.y + s * 0.28f),
        end = Offset(center.x - s * 0.04f, center.y + s * 0.66f),
        strokeWidth = radius * 0.11f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = accentColor,
        start = Offset(center.x + s * 0.42f, center.y + s * 0.28f),
        end = Offset(center.x + s * 0.04f, center.y + s * 0.66f),
        strokeWidth = radius * 0.11f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF2B1B3D),
        start = Offset(center.x + s * 0.20f, center.y + s * 0.20f),
        end = Offset(center.x + s * 0.56f, center.y + s * 0.64f),
        strokeWidth = radius * 0.11f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF2B1B3D),
        start = Offset(center.x - s * 0.20f, center.y + s * 0.20f),
        end = Offset(center.x - s * 0.56f, center.y + s * 0.64f),
        strokeWidth = radius * 0.11f,
        cap = StrokeCap.Round,
    )
    // Glowing diamond shadow gem at blade crossing
    drawCircle(
        color = Color(0xFFD946EF),
        radius = radius * 0.11f,
        center = Offset(center.x, center.y + s * 0.06f),
    )
    drawCircle(
        color = Color.White,
        radius = radius * 0.045f,
        center = Offset(center.x, center.y + s * 0.06f),
    )
}

fun DrawScope.drawSparkleStar(center: Offset, size: Float, color: Color) {
    val inner = size * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - size)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + size, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + size)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - size, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color = color)
}

private fun liftColor(c: Color, delta: Float): Color = Color(
    red = (c.red + delta).coerceIn(0f, 1f),
    green = (c.green + delta * 0.85f).coerceIn(0f, 1f),
    blue = (c.blue + delta * 0.78f).coerceIn(0f, 1f),
    alpha = c.alpha,
)

private fun darkenColor(c: Color, delta: Float): Color = Color(
    red = (c.red * (1f - delta)).coerceIn(0f, 1f),
    green = (c.green * (1f - delta)).coerceIn(0f, 1f),
    blue = (c.blue * (1f - delta)).coerceIn(0f, 1f),
    alpha = c.alpha,
)
