package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Whatshot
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.CheckersEngine
import com.example.game.TowerClimbEvent
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.SakuraRose
import com.example.ui.theme.VelvetPlumVoid
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Full-screen animated "Climb the Tower" interlude played when ascending between Roguelike floors.
 * Uses dedicated painterly tower backdrops and 3D forged crest medallions for both the default
 * gothic cathedral theme and the Yandere velvet-sakura crystal tower theme, layered with
 * textured masonry/filigree arches, parallax motion, drifting particles, and 10-floor NPC
 * escalation tier badges. Tap anywhere to skip immediately.
 */
@Composable
fun TowerClimbOverlay(
    event: TowerClimbEvent?,
    yandereModeActive: Boolean = false,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val quality = LocalGraphicsQuality.current
    val isPreview = LocalInspectionMode.current
    val progress = remember(event?.id) { Animatable(0f) }

    LaunchedEffect(event?.id) {
        if (event == null) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = (event.durationMs * 0.72f).toInt().coerceAtLeast(650),
                easing = FastOutSlowInEasing,
            ),
        )
        delay((event.durationMs * 0.28f).toLong().coerceAtLeast(250L))
        onDismiss()
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(280)),
        modifier = modifier,
    ) {
        if (event == null) return@AnimatedVisibility
        val p = progress.value
        if (event.transitionKind != com.example.game.RealmTransitionKind.TOWER_ASCENT) {
            RealmTransitionScene(
                event = event,
                p = p,
                yandereModeActive = yandereModeActive,
                onDismiss = onDismiss,
            )
            return@AnimatedVisibility
        }
        val crossedDecadeBoundary = event.decadeTier > 0 && (event.toFloor / 10) > (event.fromFloor / 10)

        val bgRes = if (yandereModeActive) {
            R.drawable.img_tower_yandere_bg_1798493207884
        } else {
            R.drawable.img_tower_default_bg_1798493207600
        }
        val crestRes = if (yandereModeActive) {
            R.drawable.img_tower_spire_yandere_1798493207554
        } else {
            R.drawable.img_tower_spire_default_1798493207645
        }

        val accent = when {
            yandereModeActive && event.toFloor >= 100 -> Color(0xFFFFA8E2)
            yandereModeActive && event.isBossFloor -> Color(0xFFFF4D8D)
            yandereModeActive -> SakuraRose
            event.toFloor >= 100 -> Color(0xFFFF7AD9)
            event.toFloor >= 81 -> Color(0xFFFF3366)
            event.toFloor >= 66 -> Color(0xFFC084FC)
            event.toFloor >= 51 -> Color(0xFF38BDF8)
            event.isBossFloor -> BloodRose
            else -> BrassGoldBright
        }

        val titleColor = if (yandereModeActive) SakuraBlush else BrassGoldBright
        val panelBase = if (yandereModeActive) VelvetPlumVoid else ObsidianNight

        val visibleFloors = remember(event.fromFloor, event.toFloor) {
            val start = (event.fromFloor - 1).coerceAtLeast(1)
            val end = (event.toFloor + 2).coerceAtLeast(start + 3)
            (start..end).toList()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(panelBase)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .testTag("tower_climb_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            // 1. Parallax-scrolling painted tower environment backdrop
            AsyncImage(
                model = bgRes,
                contentDescription = if (yandereModeActive) {
                    "Sakura crystal tower backdrop"
                } else {
                    "Gothic stone tower backdrop"
                },
                placeholder = if (isPreview) painterResource(bgRes) else null,
                error = painterResource(bgRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.18f + 0.04f * p
                        scaleY = 1.18f + 0.04f * p
                        translationY = (0.5f - p) * -size.height * 0.12f
                    },
            )

            // 2. Atmospheric theme scrim for crisp readability over painted textures
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (yandereModeActive) {
                                listOf(
                                    VelvetPlumVoid.copy(alpha = 0.72f),
                                    Color(0xFF280D23).copy(alpha = 0.36f),
                                    Color(0xFF1D0819).copy(alpha = 0.44f),
                                    VelvetPlumVoid.copy(alpha = 0.86f),
                                )
                            } else {
                                listOf(
                                    ObsidianNight.copy(alpha = 0.74f),
                                    Color(0xFF120E1D).copy(alpha = 0.34f),
                                    Color(0xFF0E0A16).copy(alpha = 0.48f),
                                    ObsidianNight.copy(alpha = 0.88f),
                                )
                            },
                        ),
                    ),
            )

            // 3. Textured architectural spire shaft, floor chambers, comet trail & theme particles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val towerWidth = (w * 0.48f).coerceIn(190f, 360f)
                val towerLeft = (w - towerWidth) / 2f
                val floorStepPx = h * 0.145f
                val cameraShift = p * floorStepPx
                val centerX = w / 2f

                // Radiant aura behind the active ascent shaft
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = if (yandereModeActive) 0.28f else 0.22f), Color.Transparent),
                        center = Offset(centerX, h * 0.50f),
                        radius = w * 0.62f,
                    ),
                    radius = w * 0.62f,
                    center = Offset(centerX, h * 0.50f),
                )

                // Semi-transparent textured central spire column (lets painted arches breathe on both sides)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = if (yandereModeActive) {
                            listOf(
                                Color(0xFF220A1E).copy(alpha = 0.78f),
                                Color(0xFF3A1332).copy(alpha = 0.52f),
                                Color(0xFF220A1E).copy(alpha = 0.78f),
                            )
                        } else {
                            listOf(
                                Color(0xFF120E1C).copy(alpha = 0.80f),
                                Color(0xFF221C33).copy(alpha = 0.54f),
                                Color(0xFF120E1C).copy(alpha = 0.80f),
                            )
                        },
                        startX = towerLeft,
                        endX = towerLeft + towerWidth,
                    ),
                    topLeft = Offset(towerLeft, -40f),
                    size = Size(towerWidth, h + 80f),
                )

                // Scrolling masonry / rose-lace horizontal seam courses along the column
                val courseH = 38f
                val courseOffset = (cameraShift * 0.85f) % courseH
                var cy = -courseH + courseOffset
                var rowIdx = 0
                while (cy < h + courseH) {
                    val lineAlpha = if (yandereModeActive) 0.16f else 0.14f
                    val seamColor = if (yandereModeActive) SakuraBlush else Color(0xFF9E92B5)
                    drawLine(
                        color = seamColor.copy(alpha = lineAlpha),
                        start = Offset(towerLeft + 6f, cy),
                        end = Offset(towerLeft + towerWidth - 6f, cy),
                        strokeWidth = 1.2f,
                    )
                    // Staggered ashlar mortar joints
                    val cols = 3
                    val segW = towerWidth / cols
                    val stagger = if (rowIdx % 2 == 0) 0f else segW * 0.5f
                    for (c in 0..cols) {
                        val jx = towerLeft + c * segW + stagger
                        if (jx > towerLeft + 8f && jx < towerLeft + towerWidth - 8f) {
                            drawLine(
                                color = seamColor.copy(alpha = lineAlpha * 0.75f),
                                start = Offset(jx, cy),
                                end = Offset(jx, cy + courseH),
                                strokeWidth = 1f,
                            )
                        }
                    }
                    cy += courseH
                    rowIdx++
                }

                // Ornate outer tower trim pillars
                val pillarColor = if (yandereModeActive) SakuraRose else accent
                drawLine(
                    color = pillarColor.copy(alpha = 0.72f),
                    start = Offset(towerLeft, 0f),
                    end = Offset(towerLeft, h),
                    strokeWidth = 3.5f,
                )
                drawLine(
                    color = pillarColor.copy(alpha = 0.72f),
                    start = Offset(towerLeft + towerWidth, 0f),
                    end = Offset(towerLeft + towerWidth, h),
                    strokeWidth = 3.5f,
                )
                // Inner filigree double lines
                drawLine(
                    color = pillarColor.copy(alpha = 0.28f),
                    start = Offset(towerLeft + 10f, 0f),
                    end = Offset(towerLeft + 10f, h),
                    strokeWidth = 1.2f,
                )
                drawLine(
                    color = pillarColor.copy(alpha = 0.28f),
                    start = Offset(towerLeft + towerWidth - 10f, 0f),
                    end = Offset(towerLeft + towerWidth - 10f, h),
                    strokeWidth = 1.2f,
                )

                // Glowing central ascent guide rail
                drawLine(
                    color = accent.copy(alpha = 0.30f),
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, h),
                    strokeWidth = 4.5f,
                )

                // Floor chambers anchored from "fromFloor" scrolling upward to "toFloor"
                val fromAnchorY = h * 0.56f
                visibleFloors.forEach { fl ->
                    val offsetFloors = fl - event.fromFloor
                    val y = fromAnchorY - offsetFloors * floorStepPx + cameraShift
                    if (y < -floorStepPx || y > h + floorStepPx) return@forEach

                    val isBoss = CheckersEngine.isBossFloor(fl)
                    val isDecade = fl % 10 == 0
                    val isTarget = fl == event.toFloor
                    val isCleared = fl < event.toFloor || (fl == event.toFloor && p > 0.85f)
                    val roomAccent = when {
                        isDecade && !yandereModeActive -> Color(0xFFFF9E44)
                        isDecade && yandereModeActive -> Color(0xFFFF70C6)
                        fl >= 100 -> Color(0xFFFF7AD9)
                        fl >= 81 -> Color(0xFFFF3366)
                        fl >= 66 -> Color(0xFFC084FC)
                        fl >= 51 -> Color(0xFF38BDF8)
                        isBoss -> if (yandereModeActive) SakuraRose else BloodRose
                        isTarget -> accent
                        isCleared -> if (yandereModeActive) SakuraBlush else BrassGold
                        else -> Color(0xFF7B6F91)
                    }

                    // Floor ledge cornice
                    drawRoundRect(
                        color = roomAccent.copy(alpha = if (isTarget) 0.92f else if (isDecade) 0.72f else 0.38f),
                        topLeft = Offset(towerLeft - 14f, y + 32f),
                        size = Size(towerWidth + 28f, if (isDecade || isTarget) 7f else 5f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )

                    // Pointed lancet / rose arch chamber window
                    val winW = towerWidth * 0.38f
                    val winH = floorStepPx * 0.48f
                    val winX = centerX - winW / 2f
                    val winY = y - winH * 0.54f
                    drawRoundRect(
                        color = roomAccent.copy(alpha = if (isTarget) 0.28f + 0.24f * p else if (isCleared) 0.16f else 0.08f),
                        topLeft = Offset(winX, winY),
                        size = Size(winW, winH),
                        cornerRadius = CornerRadius(winW / 2f, winW / 2f),
                    )
                    drawRoundRect(
                        color = roomAccent.copy(alpha = if (isTarget) 0.96f else if (isDecade) 0.75f else 0.45f),
                        topLeft = Offset(winX, winY),
                        size = Size(winW, winH),
                        cornerRadius = CornerRadius(winW / 2f, winW / 2f),
                        style = Stroke(width = if (isTarget) 3.4f else if (isDecade) 2.6f else 1.6f),
                    )

                    // Target floor arrival bloom
                    if (isTarget) {
                        val pulse = 0.58f + 0.42f * sin(p * PI.toFloat() * 4f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(roomAccent.copy(alpha = 0.52f * pulse), Color.Transparent),
                                center = Offset(centerX, y),
                                radius = towerWidth * 0.66f,
                            ),
                            radius = towerWidth * 0.66f,
                            center = Offset(centerX, y),
                        )
                    }
                }

                // Glowing comet wake trailing behind the rising crest medallion
                val crestY = fromAnchorY
                val tailLen = floorStepPx * 1.15f * (0.28f + p * 0.72f)
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(accent.copy(alpha = 0.95f), accent.copy(alpha = 0.25f), Color.Transparent),
                        startY = crestY,
                        endY = crestY + tailLen,
                    ),
                    start = Offset(centerX, crestY),
                    end = Offset(centerX, crestY + tailLen),
                    strokeWidth = 14f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.9f), Color.Transparent),
                        startY = crestY,
                        endY = crestY + tailLen * 0.7f,
                    ),
                    start = Offset(centerX, crestY),
                    end = Offset(centerX, crestY + tailLen * 0.7f),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round,
                )

                // Soft radiant halo beneath the 3D crest medallion
                val haloRadius = 64f + 16f * sin(p * PI.toFloat())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(centerX, crestY),
                        radius = haloRadius * 1.7f,
                    ),
                    radius = haloRadius * 1.7f,
                    center = Offset(centerX, crestY),
                )

                // Theme-matched ambient particles: glowing embers (Default) vs sakura petals (Yandere)
                if (quality.enableAmbientAnimations) {
                    val count = (30 * quality.particleScale).toInt().coerceAtLeast(12)
                    for (i in 0 until count) {
                        val driftX = sin(p * PI.toFloat() * 2.5f + i * 1.1f) * 26f
                        val sx = (((i * 97 + 13) % 100) / 100f) * w + driftX
                        val baseSy = ((i * 53 % 100) / 100f) * h
                        val sy = (baseSy + cameraShift * (0.42f + (i % 4) * 0.18f)) % h
                        val a = 0.25f + 0.55f * (0.5f + 0.5f * cos(p * PI.toFloat() * 3f + i))

                        if (yandereModeActive) {
                            // Drifting glowing sakura petal oval
                            val angle = p * 220f + i * 37f
                            rotate(degrees = angle, pivot = Offset(sx, sy)) {
                                drawOval(
                                    color = (if (i % 3 == 0) SakuraBlush else SakuraRose).copy(alpha = a),
                                    topLeft = Offset(sx - 6f, sy - 3.5f),
                                    size = Size(12f, 7f),
                                )
                            }
                        } else {
                            // Rising golden/amber spark ember
                            drawCircle(
                                color = (if (i % 3 == 0) accent else BrassGoldBright).copy(alpha = a),
                                radius = 2.0f + (i % 3) * 1.4f,
                                center = Offset(sx, sy),
                            )
                        }
                    }
                }
            }

            // 4. Rising 3D Forged Crest Medallion Model aligned exactly to canvas anchorY = h * 0.56f
            val crestScale = 0.94f + 0.14f * sin(p * PI.toFloat())
            val crestSize = 104.dp
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val anchorTop = (maxHeight * 0.56f) - (crestSize / 2f)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = anchorTop)
                        .graphicsLayer {
                            scaleX = crestScale
                            scaleY = crestScale
                            rotationZ = sin(p * PI.toFloat() * 2f) * 4f
                        }
                        .size(crestSize)
                        .shadow(20.dp, CircleShape, ambientColor = accent, spotColor = accent)
                        .clip(CircleShape)
                        .border(2.5.dp, accent.copy(alpha = 0.92f), CircleShape)
                        .background(panelBase.copy(alpha = 0.90f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = crestRes,
                        contentDescription = if (yandereModeActive) {
                            "Sakura heart crest medallion"
                        } else {
                            "Winged knight crest medallion"
                        },
                        placeholder = if (isPreview) painterResource(crestRes) else null,
                        error = painterResource(crestRes),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                }
            }

            // 5. Top Tower Climb Title Header
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = panelBase.copy(alpha = 0.78f),
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.80f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (yandereModeActive) Icons.Filled.Favorite else Icons.Filled.KeyboardArrowUp,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (yandereModeActive) {
                                "BLOSSOM SPIRE • ${event.difficultyLabel.uppercase()}"
                            } else {
                                "CLIMBING THE TOWER • ${event.difficultyLabel.uppercase()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
                Text(
                    text = "FLOOR ${event.fromFloor}  →  FLOOR ${event.toFloor}",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = titleColor,
                    textAlign = TextAlign.Center,
                )
            }

            // 6. Bottom Floor Arrival Banner with 10-floor NPC Escalation Tier Badge
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 58.dp, start = 24.dp, end = 24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (crossedDecadeBoundary) {
                    Surface(
                        shape = CircleShape,
                        color = (if (yandereModeActive) SakuraRose else BloodRose).copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, titleColor.copy(alpha = 0.85f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = "NPC difficulty increased",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "TIER ${event.decadeTier + 1} ESCALATION • ENEMIES STRONGER",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = panelBase.copy(alpha = 0.90f),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.82f)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (event.isBossFloor) {
                                Icon(
                                    imageVector = Icons.Filled.Whatshot,
                                    contentDescription = "Boss floor",
                                    tint = if (yandereModeActive) SakuraRose else BloodRose,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else if (event.ascensionLabel.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Tier floor",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = event.floorTitle.uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                textAlign = TextAlign.Center,
                            )
                        }
                        val subTag = buildString {
                            if (event.ascensionLabel.isNotEmpty()) append(event.ascensionLabel)
                            if (event.decadeTier > 0 && !event.ascensionLabel.contains("TIER")) {
                                if (isNotEmpty()) append(" • ")
                                append("TIER ${event.decadeTier + 1}")
                            }
                            if (event.isBossFloor) {
                                if (isNotEmpty()) append(" • ")
                                append("BOSS FLOOR")
                            }
                        }
                        if (subTag.isNotEmpty()) {
                            Text(
                                text = subTag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        event.synergyUnlocked?.let { syn ->
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "SYNERGY AWAKENED: $syn",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = titleColor,
                            )
                        }
                    }
                }
                Text(
                    text = "Tap anywhere to skip",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.62f),
                    modifier = Modifier.alpha(0.85f),
                )
            }
        }
    }
}
