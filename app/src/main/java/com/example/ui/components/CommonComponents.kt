package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.example.game.BoardSkin
import com.example.game.CheckerPiece
import com.example.game.PieceSkin
import com.example.game.Player
import com.example.game.RogueModifier
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BurnishedCrimson
import com.example.ui.theme.EclipseMagenta
import com.example.ui.theme.LocalYandereMode
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.RoyalArmorGold
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.SakuraRose
import com.example.ui.theme.VelvetPlumOutline
import com.example.ui.theme.VelvetPlumVoid

/**
 * Subtle ambient candlelight and oxblood radial glow layered over the crypt void.
 */
@Composable
fun Modifier.gothicCryptBackdrop(): Modifier {
    val quality = LocalGraphicsQuality.current
    val yandere = LocalYandereMode.current
    return this.drawBehind {
        if (yandere) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(VelvetPlumVoid, Color(0xFF260D21), VelvetPlumVoid),
                ),
            )
        } else {
            drawRect(ObsidianNight)
        }
        if (quality == GraphicsQuality.LOW) return@drawBehind

        val glowScale = when (quality) {
            GraphicsQuality.LOW -> 0f
            GraphicsQuality.MEDIUM -> 0.7f
            GraphicsQuality.HIGH -> 1.0f
            GraphicsQuality.ULTRA -> 1.32f
        }
        val topLeftGlow = if (yandere) SakuraRose else BurnishedCrimson
        val rightGlow = if (yandere) EclipseMagenta else BrassGold
        val shaftColor = if (yandere) SakuraBlush else BrassGoldBright
        val bottomRim = if (yandere) RoyalArmorGold.copy(alpha = 0.09f) else Color(0xFF3E4E7A).copy(alpha = 0.08f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(topLeftGlow.copy(alpha = (if (yandere) 0.22f else 0.14f) * glowScale), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.10f),
                radius = size.width * 0.95f,
            ),
            center = Offset(size.width * 0.15f, size.height * 0.10f),
            radius = size.width * 0.95f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(rightGlow.copy(alpha = (if (yandere) 0.18f else 0.10f) * glowScale), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.22f),
                radius = size.width * 0.85f,
            ),
            center = Offset(size.width * 0.88f, size.height * 0.22f),
            radius = size.width * 0.85f,
        )
        if (yandere) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SakuraRose.copy(alpha = 0.14f * glowScale), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.92f),
                    radius = size.width * 0.9f,
                ),
                center = Offset(size.width * 0.50f, size.height * 0.92f),
                radius = size.width * 0.9f,
            )
        }
        if (quality.enableSpecularBloom) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        shaftColor.copy(alpha = 0.085f),
                        Color.Transparent,
                        bottomRim,
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                ),
            )
            val shaft = Path().apply {
                moveTo(size.width * 0.08f, 0f)
                lineTo(size.width * 0.36f, 0f)
                lineTo(size.width * 0.78f, size.height)
                lineTo(size.width * 0.44f, size.height)
                close()
            }
            drawPath(
                path = shaft,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        shaftColor.copy(alpha = 0.06f),
                        rightGlow.copy(alpha = 0.018f),
                        Color.Transparent,
                    ),
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = if (yandere) 0.28f else 0.34f)),
                    center = Offset(size.width / 2f, size.height * 0.44f),
                    radius = size.maxDimension * 0.68f,
                ),
            )
        }
    }
}

/**
 * Ornate Gothic stone divider with centered tarnished gold diamond filigree.
 */
@Composable
fun GothicDivider(
    modifier: Modifier = Modifier,
    color: Color = BrassGold.copy(alpha = 0.45f),
) {
    Row(
        modifier = modifier.fillMaxWidth().height(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, color),
                    ),
                ),
        )
        Canvas(modifier = Modifier.size(10.dp).padding(horizontal = 1.dp)) {
            val path = Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height / 2f)
                close()
            }
            drawPath(path, color = color)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(color, Color.Transparent),
                    ),
                ),
        )
    }
}

/**
 * Dark cathedral stone card with double filigree iron/brass hairline framing.
 */
@Composable
fun GothicFrameCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ObsidianOutline.copy(alpha = 0.7f),
    innerLineColor: Color = BrassGold.copy(alpha = 0.22f),
    content: @Composable ColumnScope.() -> Unit,
) {
    val quality = LocalGraphicsQuality.current
    val yandere = LocalYandereMode.current
    val resolvedBorder = if (yandere && borderColor == ObsidianOutline.copy(alpha = 0.7f)) {
        VelvetPlumOutline.copy(alpha = 0.85f)
    } else borderColor
    val resolvedInner = if (yandere && innerLineColor == BrassGold.copy(alpha = 0.22f)) {
        SakuraRose.copy(alpha = 0.30f)
    } else innerLineColor
    val elevation = when (quality) {
        GraphicsQuality.LOW -> 0.dp
        GraphicsQuality.MEDIUM -> 4.dp
        GraphicsQuality.HIGH -> 8.dp
        GraphicsQuality.ULTRA -> 14.dp
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (yandere) 14.dp else 10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (quality.enable25DDepth) 1.25.dp else 1.dp,
            color = if (quality.enable25DDepth) resolvedBorder.copy(alpha = 0.92f) else resolvedBorder,
        ),
        shadowElevation = elevation,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (quality.enable25DDepth) {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.055f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.18f),
                                ),
                            ),
                        )
                    } else Modifier,
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp)
                    .then(
                        if (quality >= GraphicsQuality.MEDIUM) {
                            Modifier.border(0.75.dp, resolvedInner, RoundedCornerShape(if (yandere) 10.dp else 7.dp))
                        } else Modifier,
                    )
                    .padding(14.dp),
                content = content,
            )
        }
    }
}

@Composable
fun CoinPill(
    coins: Long,
    modifier: Modifier = Modifier,
) {
    val formatted = remember(coins) {
        java.text.NumberFormat.getIntegerInstance().format(coins)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = "Gold Sovereigns",
                tint = BrassGoldBright,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = formatted,
                style = MaterialTheme.typography.labelLarge,
                color = BrassGoldBright,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun ModifierChip(
    modifierItem: RogueModifier,
    stacks: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(modifierItem.category.accentColor.copy(alpha = 0.14f))
            .border(1.dp, modifierItem.category.accentColor.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(modifier = Modifier.size(6.dp)) {
            val d = Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(size.width / 2f, size.height)
                lineTo(0f, size.height / 2f)
                close()
            }
            drawPath(d, color = modifierItem.category.accentColor)
        }
        Text(
            text = if (stacks > 1) "${modifierItem.shortTag} ×$stacks" else modifierItem.shortTag,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun MiniBoardPreview(
    boardSkin: BoardSkin,
    pieceSkin: PieceSkin,
    modifier: Modifier = Modifier,
    qualityOverride: GraphicsQuality? = null,
) {
    val quality = qualityOverride ?: LocalGraphicsQuality.current
    val shouldAnimate = (boardSkin.isAnimated || pieceSkin.isAnimated) && quality.enableAmbientAnimations
    val ambientPhase: Float
    val livingPhase: Float
    if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "miniPreviewAnim")
        val amb by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "miniAmb",
        )
        val liv by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "miniLiv",
        )
        ambientPhase = amb
        livingPhase = liv
    } else {
        ambientPhase = 0f
        livingPhase = 0.2f
    }

    val plinthDepth = if (quality.enable25DDepth) 5.dp else 0.dp
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (quality.enable25DDepth) Color(0xFF0A080D) else boardSkin.frameColor,
            )
            .padding(bottom = plinthDepth)
            .clip(RoundedCornerShape(8.dp))
            .background(boardSkin.frameColor)
            .border(
                width = if (quality.enable25DDepth) 1.5.dp else 1.2.dp,
                color = boardSkin.frameAccent.copy(alpha = if (quality == GraphicsQuality.LOW) 0.45f else 0.85f),
                shape = RoundedCornerShape(8.dp),
            )
            .padding(5.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp)),
        ) {
            val grid = 4
            val cell = size.width / grid
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val isDark = (r + c) % 2 == 1
                    val topLeft = Offset(c * cell, r * cell)
                    drawRect(
                        color = if (isDark) boardSkin.darkSquare else boardSkin.lightSquare,
                        topLeft = topLeft,
                        size = Size(cell, cell),
                    )
                    drawOrnateSquareTexture(
                        style = boardSkin.style,
                        topLeft = topLeft,
                        cell = cell,
                        accent = boardSkin.frameAccent,
                        isDark = isDark,
                        row = r,
                        col = c,
                        quality = quality,
                    )
                }
            }
            if (quality.enable25DDepth) {
                // Warm upper-left key light wash across the mini 2.5D board
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.22f)),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                    size = size,
                )
            }
            val demoPieces = listOf(
                CheckerPiece(1, 0, 1, Player.DARK, isKing = true),
                CheckerPiece(2, 1, 2, Player.DARK),
                CheckerPiece(3, 2, 1, Player.RED, shieldCharges = 1),
                CheckerPiece(4, 3, 2, Player.RED, isKing = true),
            )
            for (p in demoPieces) {
                val center = Offset(p.col * cell + cell / 2f, p.row * cell + cell / 2f)
                drawStyledCheckerPiece(
                    center = center,
                    radius = cell * 0.36f,
                    piece = p,
                    pieceSkin = pieceSkin,
                    animPhase = ambientPhase,
                    quality = quality,
                )
            }
        }
        if (boardSkin.isAnimated && quality.enableLivingOverlays) {
            AnimatedBoardThemeOverlay(
                style = boardSkin.style,
                livingPhase = livingPhase,
                ambientPhase = ambientPhase,
                modifier = Modifier.fillMaxSize(),
                isMiniPreview = true,
                quality = quality,
            )
        }
    }
}

@Composable
fun EditNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text("Inscribe Your Name", style = MaterialTheme.typography.headlineMedium) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 24) text = it },
                singleLine = true,
                label = { Text("Public Title") },
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text.trim()) },
                enabled = text.trim().isNotEmpty(),
            ) {
                Text("Seal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
