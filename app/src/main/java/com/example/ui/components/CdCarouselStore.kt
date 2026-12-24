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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.game.BoardSkin
import com.example.game.ComboSkin
import com.example.game.MusicTrack
import com.example.game.PieceSkin
import com.example.game.SkinTier
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.sin

/**
 * Flickable 3D cover-flow CD jewel case carousel modeled after flipping through old music CDs.
 */
@Composable
fun CdCarouselPager(
    pagerState: PagerState,
    itemCount: Int,
    onStepPrev: () -> Unit,
    onStepNext: () -> Unit,
    modifier: Modifier = Modifier,
    pageContent: @Composable (page: Int, isCentered: Boolean) -> Unit,
) {
    val density = LocalDensity.current.density

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 56.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
                .testTag("cd_carousel_pager"),
        ) { page ->
            val signedOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            val absOffset = signedOffset.absoluteValue.coerceIn(0f, 1f)
            val isCentered = page == pagerState.currentPage && absOffset < 0.35f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = lerp(1f, 0.80f, absOffset)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1f, 0.56f, absOffset)
                        rotationY = (signedOffset.coerceIn(-1.2f, 1.2f)) * 26f
                        translationY = absOffset * 18f
                        cameraDistance = 12f * density
                    },
                contentAlignment = Alignment.Center,
            ) {
                pageContent(page, isCentered)
            }
        }

        // Scrubber row with accessible < / > step buttons and track counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            IconButton(
                onClick = onStepPrev,
                enabled = pagerState.currentPage > 0,
                modifier = Modifier.testTag("carousel_prev_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous disc",
                    tint = if (pagerState.currentPage > 0) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Album,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = if (itemCount == 0) "00 / 00" else "%02d / %02d".format(pagerState.currentPage + 1, itemCount),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrassGoldBright,
                    )
                }
            }
            IconButton(
                onClick = onStepNext,
                enabled = pagerState.currentPage < (itemCount - 1).coerceAtLeast(0),
                modifier = Modifier.testTag("carousel_next_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next disc",
                    tint = if (pagerState.currentPage < itemCount - 1) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                )
            }
        }
    }
}

/**
 * Nostalgic acrylic CD Jewel Case shell with left ribbed spine, subtle glass sheen,
 * peeking iridescent compact disc, and genre-specific live cover artwork.
 */
@Composable
fun CdJewelCaseCard(
    indexLabel: String,
    title: String,
    subtitle: String,
    tier: SkinTier,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    surfaceColor: Color,
    unlocked: Boolean,
    equipped: Boolean,
    isSpinning: Boolean,
    isSecretLocked: Boolean,
    costCoins: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit,
) {
    val spinTransition = rememberInfiniteTransition(label = "cdSpin")
    val discAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "cdRotation",
    )

    val borderColor = when {
        equipped -> EmeraldRelic
        isSecretLocked -> Color(0xFFA97AE8).copy(alpha = 0.78f)
        tier == SkinTier.MYTHIC -> tier.accentColor.copy(alpha = 0.90f)
        tier == SkinTier.LEGENDARY -> BrassGoldBright.copy(alpha = 0.88f)
        else -> Color(0xFFD6DAE6).copy(alpha = 0.42f)
    }

    Box(
        modifier = modifier
            .width(246.dp)
            .height(250.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Peeking metallic iridescent CD disc sticking slightly out the right side of the jewel case
        IridescentCdDisc(
            primaryColor = if (isSecretLocked) Color(0xFF452E6E) else primaryColor,
            accentColor = if (isSecretLocked) Color(0xFFD0A8FF) else accentColor,
            modifier = Modifier
                .size(188.dp)
                .align(Alignment.CenterEnd)
                .offset(x = if (isSpinning) 10.dp else 2.dp)
                .rotate(if (isSpinning) discAngle else 18f),
        )

        // Acrylic CD Jewel Case outer body
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            color = if (isSecretLocked) Color(0xFF151020) else surfaceColor,
            border = BorderStroke(if (equipped) 2.dp else 1.4.dp, borderColor),
            shadowElevation = if (equipped || isSpinning) 16.dp else 10.dp,
            modifier = Modifier
                .width(214.dp)
                .fillMaxHeight(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Ribbed plastic CD hinge spine (left edge)
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .fillMaxHeight()
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 6.dp.toPx()
                            var y = 6.dp.toPx()
                            while (y < size.height - 6.dp.toPx()) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.12f),
                                    start = Offset(2.dp.toPx(), y),
                                    end = Offset(size.width - 2.dp.toPx(), y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                                y += step
                            }
                        }
                        Text(
                            text = indexLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor.copy(alpha = 0.85f),
                            modifier = Modifier.rotate(-90f),
                            maxLines = 1,
                        )
                    }

                    // Cover Sleeve interior
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        (if (isSecretLocked) Color(0xFF281A3D) else primaryColor).copy(alpha = 0.30f),
                                        surfaceColor,
                                        (if (isSecretLocked) Color(0xFF140D1F) else secondaryColor).copy(alpha = 0.35f),
                                    ),
                                ),
                            )
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Top metadata strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = tier.accentColor.copy(alpha = 0.20f),
                                border = BorderStroke(0.75.dp, tier.accentColor.copy(alpha = 0.65f)),
                            ) {
                                Text(
                                    text = if (isSecretLocked) "SECRET" else tier.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSecretLocked) Color(0xFFD8B8FF) else tier.accentColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                            when {
                                equipped -> Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Equipped",
                                    tint = EmeraldRelic,
                                    modifier = Modifier.size(16.dp),
                                )
                                !unlocked && !isSecretLocked -> Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Locked",
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "$costCoins",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrassGoldBright,
                                    )
                                }
                            }
                        }

                        // Central artwork window
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSecretLocked) {
                                SecretSleeveArtwork()
                            } else {
                                artwork()
                            }
                        }

                        // Printed cover title & subtitle
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = if (isSecretLocked) "??? MYSTERY DISC" else title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSecretLocked) Color(0xFFD8B8FF) else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (isSecretLocked) "Secret Achievement" else subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSecretLocked) Color(0xFFA98ED4) else accentColor.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Subtle diagonal acrylic glass jewel-case reflection sheen
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                            start = Offset(0f, 0f),
                            end = Offset(size.width * 0.72f, size.height * 0.55f),
                        ),
                        start = Offset(0f, size.height * 0.18f),
                        end = Offset(size.width * 0.45f, 0f),
                        strokeWidth = 24.dp.toPx(),
                    )
                }
            }
        }
    }
}

@Composable
fun IridescentCdDisc(
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        // Metallic iridescent foil sweep
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFF8C92A4),
                    primaryColor.copy(alpha = 0.85f),
                    Color(0xFFE9EEFA),
                    accentColor.copy(alpha = 0.85f),
                    Color(0xFF6B7388),
                    Color(0xFFD8B8FF).copy(alpha = 0.75f),
                    Color(0xFF8C92A4),
                ),
                center = center,
            ),
            radius = r,
            center = center,
        )
        // Laser track grooves
        listOf(0.88f, 0.76f, 0.64f, 0.52f).forEach { frac ->
            drawCircle(
                color = Color.Black.copy(alpha = 0.18f),
                radius = r * frac,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        // Clear plastic clamp ring + dark center spindle hole
        drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = r * 0.31f, center = center)
        drawCircle(color = Color(0xFF14111C), radius = r * 0.15f, center = center)
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = r * 0.16f,
            center = center,
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

@Composable
fun MusicAlbumCoverArtwork(
    track: MusicTrack,
    isSpinning: Boolean,
    modifier: Modifier = Modifier,
) {
    val eqTransition = rememberInfiniteTransition(label = "eqBars")
    val eqPhase by eqTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "eqPhase",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        track.primaryColor.copy(alpha = 0.48f),
                        track.surfaceColor,
                        Color.Black.copy(alpha = 0.65f),
                    ),
                ),
            )
            .border(1.dp, track.accentColor.copy(alpha = 0.38f), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        // Decorative gothic vinyl/cd grid rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = track.accentColor.copy(alpha = 0.18f),
                radius = size.minDimension * 0.42f,
                center = c,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = track.primaryColor.copy(alpha = 0.25f),
                radius = size.minDimension * 0.30f,
                center = c,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            // Retro 16-bit equalizer bars across bottom when playing
            val barCount = 11
            val barW = size.width / (barCount * 1.9f)
            val gap = barW * 0.9f
            val totalW = barCount * barW + (barCount - 1) * gap
            val startX = (size.width - totalW) / 2f
            for (i in 0 until barCount) {
                val frac = if (isSpinning) {
                    (0.28f + 0.62f * ((sin(eqPhase + i * 0.85f) + 1f) * 0.5f))
                } else {
                    0.18f + 0.24f * ((i * 37 % 10) / 10f)
                }
                val bh = size.height * 0.28f * frac
                drawRect(
                    color = (if (i % 2 == 0) track.accentColor else track.primaryColor).copy(alpha = if (isSpinning) 0.85f else 0.42f),
                    topLeft = Offset(startX + i * (barW + gap), size.height - bh - 6.dp.toPx()),
                    size = Size(barW, bh),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (isSpinning) Icons.Filled.GraphicEq else Icons.Filled.Album,
                contentDescription = null,
                tint = track.accentColor,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = "${track.bpm} BPM • ${track.musicalKey}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = track.accentColor.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
fun BoardCoverArtwork(
    boardSkin: BoardSkin,
    pieceSkin: PieceSkin,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        MiniBoardPreview(
            boardSkin = boardSkin,
            pieceSkin = pieceSkin,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun ComboCoverArtwork(
    comboSkin: ComboSkin,
    pulseKey: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(comboSkin.surfaceColor.copy(alpha = 0.92f))
            .border(1.dp, comboSkin.accentColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        ComboMeterView(
            combo = 4,
            skin = comboSkin,
            pulseKey = pulseKey,
            bestCombo = 8,
        )
    }
}

@Composable
private fun SecretSleeveArtwork() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF452A73).copy(alpha = 0.55f), Color(0xFF140D21)),
                ),
            )
            .border(1.dp, Color(0xFFA97AE8).copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Secret unlock",
                tint = Color(0xFFD8B8FF),
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = "???",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD8B8FF),
            )
        }
    }
}
