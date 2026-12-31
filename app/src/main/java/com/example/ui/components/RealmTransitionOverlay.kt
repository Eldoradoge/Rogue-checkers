package com.example.ui.components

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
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
import com.example.game.RealmTransitionKind
import com.example.game.RoguelikeScaling
import com.example.game.TowerClimbEvent
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ObsidianNight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen animated transitions for Hell (Floors 100–299) and Valhalla (Floors 300+):
 * - TOWER_COLLAPSE (Floor 100): tower cracks, shakes, crumbles downward into molten Hell
 * - HELL_DESCENT (Floors 101–299): vertical downward plunge through the abyss
 * - VALHALLA_PORTAL (Floor 300): spinning runic portal rips open from Hell into Valhalla
 * - VALHALLA_MARCH (Floors 301+): horizontal left-to-right march across the celestial bridge
 */
@Composable
internal fun RealmTransitionScene(
    event: TowerClimbEvent,
    p: Float,
    yandereModeActive: Boolean,
    onDismiss: () -> Unit,
) {
    val quality = LocalGraphicsQuality.current
    val isPreview = LocalInspectionMode.current
    val vfx = rememberBandaiVfxPack()
    val kind = event.transitionKind
    val isHell = kind == RealmTransitionKind.TOWER_COLLAPSE || kind == RealmTransitionKind.HELL_DESCENT
    val isCollapse = kind == RealmTransitionKind.TOWER_COLLAPSE
    val isPortal = kind == RealmTransitionKind.VALHALLA_PORTAL
    val isValhallaHorizontal = kind == RealmTransitionKind.VALHALLA_MARCH

    val accent = when (kind) {
        RealmTransitionKind.TOWER_COLLAPSE, RealmTransitionKind.HELL_DESCENT -> Color(0xFFFF6B35)
        RealmTransitionKind.VALHALLA_PORTAL -> Color(0xFF7BE8FF)
        RealmTransitionKind.VALHALLA_MARCH -> Color(0xFFFFD86B)
        RealmTransitionKind.TOWER_ASCENT -> BrassGoldBright
    }
    val secondaryAccent = when (kind) {
        RealmTransitionKind.TOWER_COLLAPSE, RealmTransitionKind.HELL_DESCENT -> Color(0xFFFF2E4C)
        RealmTransitionKind.VALHALLA_PORTAL -> Color(0xFFFFE17D)
        RealmTransitionKind.VALHALLA_MARCH -> Color(0xFF67E8F9)
        RealmTransitionKind.TOWER_ASCENT -> BrassGoldBright
    }
    val panelBase = if (isHell) Color(0xFF140707) else Color(0xFF0A1024)

    val shakeIntensity = when {
        isCollapse && p < 0.72f -> (1f - (p - 0.32f).coerceAtLeast(0f) / 0.40f) * 18f
        isPortal && p in 0.22f..0.62f -> 8f * sin(p * PI.toFloat() * 14f)
        else -> 0f
    }
    val shakeX = if (shakeIntensity > 0f) sin(p * 115f) * shakeIntensity else 0f
    val shakeY = if (shakeIntensity > 0f) cos(p * 97f) * shakeIntensity * 0.65f else 0f

    val hellBg = R.drawable.img_hell_descent_bg_1798677282344
    val valhallaBg = R.drawable.img_valhalla_realm_bg_1798677282868
    val towerBg = if (yandereModeActive) R.drawable.img_tower_yandere_bg_1798493207884 else R.drawable.img_tower_default_bg_1798493207600
    val hellCrest = R.drawable.img_hell_crest_1798677282785
    val valhallaCrest = R.drawable.img_valhalla_crest_1798677283911
    val towerCrest = if (yandereModeActive) R.drawable.img_tower_spire_yandere_1798493207554 else R.drawable.img_tower_spire_default_1798493207645

    val visibleFloors = remember(event.fromFloor, event.toFloor) {
        val start = (event.fromFloor - 1).coerceAtLeast(1)
        val end = (event.toFloor + 2).coerceAtLeast(start + 3)
        (start..end).toList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(panelBase)
            .graphicsLayer {
                translationX = shakeX
                translationY = shakeY
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .testTag("tower_climb_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // 1. Realm Backdrop(s) with smooth cinematic cross-fades & directional parallax
        when (kind) {
            RealmTransitionKind.TOWER_COLLAPSE -> {
                val hellMix = ((p - 0.30f) / 0.42f).coerceIn(0f, 1f)
                AsyncImage(
                    model = towerBg,
                    contentDescription = "Collapsing tower backdrop",
                    placeholder = if (isPreview) painterResource(towerBg) else null,
                    error = painterResource(towerBg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - hellMix
                            scaleX = 1.18f + 0.08f * p
                            scaleY = 1.18f + 0.08f * p
                            translationY = p * size.height * 0.24f
                        },
                )
                AsyncImage(
                    model = hellBg,
                    contentDescription = "Abyssal Hell descent backdrop",
                    placeholder = if (isPreview) painterResource(hellBg) else null,
                    error = painterResource(hellBg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = hellMix
                            scaleX = 1.16f + (1f - hellMix) * 0.12f
                            scaleY = 1.16f + (1f - hellMix) * 0.12f
                            translationY = (hellMix - 0.5f) * -size.height * 0.10f
                        },
                )
            }
            RealmTransitionKind.HELL_DESCENT -> {
                AsyncImage(
                    model = hellBg,
                    contentDescription = "Infernal Hell descent backdrop",
                    placeholder = if (isPreview) painterResource(hellBg) else null,
                    error = painterResource(hellBg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.18f + 0.04f * p
                            scaleY = 1.18f + 0.04f * p
                            // Scrolling downward: backdrop moves UP past the falling camera
                            translationY = (0.5f - p) * size.height * 0.14f
                        },
                )
            }
            RealmTransitionKind.VALHALLA_PORTAL -> {
                val valhallaMix = ((p - 0.34f) / 0.38f).coerceIn(0f, 1f)
                AsyncImage(
                    model = hellBg,
                    contentDescription = "Hell fading behind portal",
                    placeholder = if (isPreview) painterResource(hellBg) else null,
                    error = painterResource(hellBg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - valhallaMix
                            scaleX = 1.14f + valhallaMix * 0.35f
                            scaleY = 1.14f + valhallaMix * 0.35f
                        },
                )
                AsyncImage(
                    model = valhallaBg,
                    contentDescription = "Valhalla horizon backdrop",
                    placeholder = if (isPreview) painterResource(valhallaBg) else null,
                    error = painterResource(valhallaBg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = valhallaMix
                            scaleX = 1.24f - 0.08f * valhallaMix
                            scaleY = 1.24f - 0.08f * valhallaMix
                            translationX = (0.5f - valhallaMix) * size.width * 0.08f
                        },
                )
            }
            RealmTransitionKind.VALHALLA_MARCH -> {
                AsyncImage(
                    model = valhallaBg,
                    contentDescription = "Valhalla celestial sky-bridge backdrop",
                    placeholder = if (isPreview) painterResource(valhallaBg) else null,
                    error = painterResource(valhallaBg),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.22f
                            scaleY = 1.22f
                            // Horizontal march: camera travels left -> right so backdrop shifts right -> left
                            translationX = (0.5f - p) * size.width * 0.16f
                        },
                )
            }
            RealmTransitionKind.TOWER_ASCENT -> Unit
        }

        // 2. Atmospheric scrim for crisp readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isHell) {
                            listOf(
                                Color(0xFF1A0606).copy(alpha = 0.72f),
                                Color(0xFF280A08).copy(alpha = 0.28f),
                                Color(0xFF1D0707).copy(alpha = 0.42f),
                                Color(0xFF120404).copy(alpha = 0.88f),
                            )
                        } else {
                            listOf(
                                Color(0xFF0A1128).copy(alpha = 0.70f),
                                Color(0xFF132044).copy(alpha = 0.26f),
                                Color(0xFF0F1B3B).copy(alpha = 0.36f),
                                Color(0xFF080E20).copy(alpha = 0.86f),
                            )
                        },
                    ),
                ),
        )

        // 3. Dedicated directional Canvas choreography per transition mode
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.54f

            when (kind) {
                RealmTransitionKind.TOWER_COLLAPSE -> {
                    // Glowing magma cracks splitting the falling tower shaft
                    val crackAlpha = (1f - ((p - 0.65f).coerceAtLeast(0f) / 0.35f)).coerceIn(0f, 1f)
                    val towerW = (w * 0.46f).coerceIn(180f, 350f)
                    val dropY = (p * p) * h * 0.52f
                    val shaftLeft = cx - towerW / 2f
                    if (crackAlpha > 0.02f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF201826).copy(alpha = 0.72f * crackAlpha), Color(0xFF42100E).copy(alpha = 0.82f * crackAlpha)),
                            ),
                            topLeft = Offset(shaftLeft, dropY - h * 0.1f),
                            size = Size(towerW, h * 0.85f),
                        )
                        // Jagged glowing fissure down the center
                        val crackPath = Path().apply {
                            moveTo(cx, dropY)
                            lineTo(cx - towerW * 0.16f, dropY + h * 0.16f)
                            lineTo(cx + towerW * 0.12f, dropY + h * 0.32f)
                            lineTo(cx - towerW * 0.20f, dropY + h * 0.48f)
                            lineTo(cx + towerW * 0.08f, dropY + h * 0.66f)
                        }
                        drawPath(crackPath, color = Color(0xFFFF6B35).copy(alpha = crackAlpha * 0.9f), style = Stroke(width = 16f * p + 4f, cap = StrokeCap.Round))
                        drawPath(crackPath, color = Color(0xFFFFF3C4).copy(alpha = crackAlpha), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                    }

                    // Tumbling masonry blocks plummeting downward
                    for (i in 0 until 18) {
                        val seedX = (((i * 73 + 19) % 100) / 100f) * 0.86f + 0.07f
                        val startY = ((i * 37 % 70) / 100f) * h - h * 0.15f
                        val fallSpeed = 0.85f + (i % 4) * 0.32f
                        val bx = w * seedX + sin(p * 6f + i) * 24f
                        val by = startY + (p * p) * h * fallSpeed
                        val bw = 18f + (i % 5) * 9f
                        val bh = 12f + (i % 3) * 8f
                        rotate(degrees = p * (if (i % 2 == 0) 240f else -210f) + i * 25f, pivot = Offset(bx, by)) {
                            drawRoundRect(
                                color = if (i % 3 == 0) Color(0xFF4A1814) else Color(0xFF2B2233),
                                topLeft = Offset(bx - bw / 2f, by - bh / 2f),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius(3f, 3f),
                            )
                            drawRoundRect(
                                color = accent.copy(alpha = 0.55f),
                                topLeft = Offset(bx - bw / 2f, by - bh / 2f),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius(3f, 3f),
                                style = Stroke(width = 1.6f),
                            )
                        }
                    }

                    // Hellfire impact shockwave as the floor breaks open below
                    if (p > 0.38f) {
                        val bp = ((p - 0.38f) / 0.62f).coerceIn(0f, 1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFB74D).copy(alpha = (1f - bp) * 0.55f), Color(0xFFFF3D00).copy(alpha = (1f - bp) * 0.35f), Color.Transparent),
                                center = Offset(cx, h * 0.86f),
                                radius = w * (0.25f + bp * 0.95f),
                            ),
                            radius = w * (0.25f + bp * 0.95f),
                            center = Offset(cx, h * 0.86f),
                        )
                    }
                    // Rising ember ash storm
                    if (quality.enableAmbientAnimations) {
                        val count = (36 * quality.particleScale).toInt().coerceAtLeast(14)
                        for (i in 0 until count) {
                            val ex = (((i * 89 + 11) % 100) / 100f) * w + sin(p * 8f + i) * 28f
                            val ey = (h - ((i * 53 % 100) / 100f) * h - p * h * (0.5f + (i % 4) * 0.22f) + h * 3f) % h
                            drawCircle(
                                color = (if (i % 3 == 0) Color(0xFFFFD166) else accent).copy(alpha = 0.72f),
                                radius = 2.2f + (i % 4) * 1.4f,
                                center = Offset(ex, ey),
                            )
                        }
                    }
                }
                RealmTransitionKind.HELL_DESCENT -> {
                    val shaftW = (w * 0.48f).coerceIn(190f, 360f)
                    val shaftLeft = cx - shaftW / 2f
                    val floorStepPx = h * 0.145f
                    val cameraShift = p * floorStepPx

                    // Searing crimson aura below the plunging crest
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.30f), secondaryAccent.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = w * 0.62f,
                        ),
                        radius = w * 0.62f,
                        center = Offset(cx, cy),
                    )
                    // Volcanic pit walls
                    drawLine(color = accent.copy(alpha = 0.78f), start = Offset(shaftLeft, 0f), end = Offset(shaftLeft, h), strokeWidth = 3.5f)
                    drawLine(color = accent.copy(alpha = 0.78f), start = Offset(shaftLeft + shaftW, 0f), end = Offset(shaftLeft + shaftW, h), strokeWidth = 3.5f)
                    drawLine(color = secondaryAccent.copy(alpha = 0.30f), start = Offset(cx, 0f), end = Offset(cx, h), strokeWidth = 4f)

                    // Depth ledges scrolling UPWARD as you plummet downward into Hell
                    visibleFloors.forEach { fl ->
                        val offsetFloors = fl - event.fromFloor
                        val y = cy + offsetFloors * floorStepPx - cameraShift
                        if (y < -floorStepPx || y > h + floorStepPx) return@forEach
                        val isTarget = fl == event.toFloor
                        val isBoss = CheckersEngine.isBossFloor(fl)
                        val ledgeColor = if (isTarget) Color(0xFFFFD166) else if (isBoss) Color(0xFFFF2E4C) else accent
                        drawRoundRect(
                            color = ledgeColor.copy(alpha = if (isTarget) 0.94f else 0.48f),
                            topLeft = Offset(shaftLeft - 14f, y - 34f),
                            size = Size(shaftW + 28f, if (isTarget || isBoss) 7f else 5f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }

                    // Downward blazing comet wake trailing ABOVE the descending crest
                    val tailLen = floorStepPx * 1.25f * (0.30f + p * 0.70f)
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, secondaryAccent.copy(alpha = 0.45f), accent.copy(alpha = 0.95f)),
                            startY = cy - tailLen,
                            endY = cy,
                        ),
                        start = Offset(cx, cy - tailLen),
                        end = Offset(cx, cy),
                        strokeWidth = 15f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.88f)),
                            startY = cy - tailLen * 0.65f,
                            endY = cy,
                        ),
                        start = Offset(cx, cy - tailLen * 0.65f),
                        end = Offset(cx, cy),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round,
                    )

                    if (quality.enableAmbientAnimations) {
                        val count = (30 * quality.particleScale).toInt().coerceAtLeast(12)
                        for (i in 0 until count) {
                            val sx = (((i * 97 + 13) % 100) / 100f) * w + sin(p * PI.toFloat() * 3f + i) * 20f
                            val baseSy = ((i * 53 % 100) / 100f) * h
                            val sy = (baseSy - cameraShift * (0.55f + (i % 4) * 0.22f) + h * 3f) % h
                            drawCircle(
                                color = (if (i % 3 == 0) Color(0xFFFFD166) else accent).copy(alpha = 0.68f),
                                radius = 2.0f + (i % 3) * 1.5f,
                                center = Offset(sx, sy),
                            )
                        }
                    }
                }
                RealmTransitionKind.VALHALLA_PORTAL -> {
                    // Expanding spinning celestial portal vortex from Hell into Valhalla
                    val portalProgress = (p / 0.78f).coerceIn(0f, 1f)
                    val portalR = (w.coerceAtLeast(h) * 0.68f) * (0.10f + portalProgress * 0.90f)
                    val coreR = w * (0.18f + portalProgress * 0.36f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (1f - (p - 0.55f).coerceAtLeast(0f) / 0.45f) * 0.85f),
                                Color(0xFF7BE8FF).copy(alpha = 0.58f),
                                Color(0xFFFFD86B).copy(alpha = 0.30f),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = portalR,
                        ),
                        radius = portalR,
                        center = Offset(cx, cy),
                    )
                    // Rotating Bandai rune circle sprite inside portal
                    drawVfxSprite(
                        image = vfx.magicCircle,
                        center = Offset(cx, cy),
                        widthPx = coreR * 2.4f,
                        rotationDeg = p * 210f,
                        tint = Color(0xFF7BE8FF),
                        alpha = 0.92f,
                        blendMode = BlendMode.Screen,
                        dualCore = true,
                    )
                    drawVfxSprite(
                        image = vfx.magicCircle,
                        center = Offset(cx, cy),
                        widthPx = coreR * 1.65f,
                        rotationDeg = -p * 170f,
                        tint = Color(0xFFFFE082),
                        alpha = 0.84f,
                        blendMode = BlendMode.Screen,
                    )
                    // Concentric dimensional warp rings
                    for (rIdx in 0 until 3) {
                        val ringPhase = (portalProgress + rIdx * 0.33f) % 1f
                        val rr = w * (0.12f + ringPhase * 0.72f)
                        drawCircle(
                            color = (if (rIdx % 2 == 0) accent else secondaryAccent).copy(alpha = (1f - ringPhase) * 0.75f),
                            radius = rr,
                            center = Offset(cx, cy),
                            style = Stroke(width = 6f * (1f - ringPhase) + 1.5f),
                        )
                    }
                    // Speedline rays pulling the player into Valhalla
                    for (i in 0 until 16) {
                        val angle = (2.0 * PI * i / 16.0).toFloat() + p * 1.2f
                        val d1 = coreR * 0.75f
                        val d2 = portalR * 0.98f
                        drawLine(
                            color = (if (i % 2 == 0) Color.White else accent).copy(alpha = 0.42f * (1f - p * 0.4f)),
                            start = Offset(cx + cos(angle) * d1, cy + sin(angle) * d1),
                            end = Offset(cx + cos(angle) * d2, cy + sin(angle) * d2),
                            strokeWidth = if (i % 3 == 0) 3.5f else 1.8f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
                RealmTransitionKind.VALHALLA_MARCH -> {
                    // Horizontal golden sky-bridge lane across the center!
                    val bridgeH = (h * 0.22f).coerceIn(140f, 240f)
                    val bridgeTop = cy - bridgeH / 2f
                    val stepPx = w * 0.36f
                    val marchShift = p * stepPx

                    // Soft aurora glow behind horizontal bridge
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, secondaryAccent.copy(alpha = 0.18f), accent.copy(alpha = 0.24f), Color.Transparent),
                            startY = bridgeTop - 40f,
                            endY = bridgeTop + bridgeH + 40f,
                        ),
                        topLeft = Offset(0f, bridgeTop - 40f),
                        size = Size(w, bridgeH + 80f),
                    )
                    // Translucent marble sky-bridge deck
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF102044).copy(alpha = 0.56f),
                                Color(0xFF233A6E).copy(alpha = 0.36f),
                                Color(0xFF102044).copy(alpha = 0.56f),
                            ),
                        ),
                        topLeft = Offset(0f, bridgeTop),
                        size = Size(w, bridgeH),
                    )
                    drawLine(color = accent.copy(alpha = 0.85f), start = Offset(0f, bridgeTop), end = Offset(w, bridgeTop), strokeWidth = 3.2f)
                    drawLine(color = accent.copy(alpha = 0.85f), start = Offset(0f, bridgeTop + bridgeH), end = Offset(w, bridgeTop + bridgeH), strokeWidth = 3.2f)
                    drawLine(color = secondaryAccent.copy(alpha = 0.38f), start = Offset(0f, cy), end = Offset(w, cy), strokeWidth = 4f)

                    // Hall arches scrolling RIGHT -> LEFT as the hero advances horizontally LEFT -> RIGHT
                    visibleFloors.forEach { fl ->
                        val offsetFloors = fl - event.fromFloor
                        val x = cx + offsetFloors * stepPx - marchShift
                        if (x < -stepPx || x > w + stepPx) return@forEach
                        val isTarget = fl == event.toFloor
                        val isBoss = CheckersEngine.isBossFloor(fl)
                        val archColor = if (isTarget) secondaryAccent else if (isBoss) Color(0xFFFF9F43) else accent
                        // Nordic arch gateway pillar
                        drawRoundRect(
                            color = archColor.copy(alpha = if (isTarget) 0.94f else 0.45f),
                            topLeft = Offset(x - 4f, bridgeTop - 18f),
                            size = Size(if (isTarget) 8f else 5f, bridgeH + 36f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                        if (isTarget) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(archColor.copy(alpha = 0.48f), Color.Transparent),
                                    center = Offset(x, cy),
                                    radius = bridgeH * 0.8f,
                                ),
                                radius = bridgeH * 0.8f,
                                center = Offset(x, cy),
                            )
                        }
                    }

                    // Horizontal comet wake trailing behind (to the LEFT of) the advancing crest
                    val tailLen = stepPx * 1.15f * (0.35f + p * 0.65f)
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, secondaryAccent.copy(alpha = 0.50f), accent.copy(alpha = 0.95f)),
                            startX = cx - tailLen,
                            endX = cx,
                        ),
                        start = Offset(cx - tailLen, cy),
                        end = Offset(cx, cy),
                        strokeWidth = 14f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.92f)),
                            startX = cx - tailLen * 0.72f,
                            endX = cx,
                        ),
                        start = Offset(cx - tailLen * 0.72f, cy),
                        end = Offset(cx, cy),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round,
                    )

                    // Streaming golden/cyan astral wind motes rushing right-to-left
                    if (quality.enableAmbientAnimations) {
                        val count = (28 * quality.particleScale).toInt().coerceAtLeast(12)
                        for (i in 0 until count) {
                            val baseX = ((i * 79 % 100) / 100f) * w
                            val mx = (baseX - marchShift * (0.8f + (i % 4) * 0.25f) + w * 4f) % w
                            val my = (((i * 47 + 9) % 100) / 100f) * h + sin(p * 6f + i) * 14f
                            drawLine(
                                color = (if (i % 2 == 0) accent else secondaryAccent).copy(alpha = 0.62f),
                                start = Offset(mx, my),
                                end = Offset(mx + 18f + (i % 3) * 10f, my),
                                strokeWidth = 2.2f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                RealmTransitionKind.TOWER_ASCENT -> Unit
            }
        }

        // 4. Center Forged Crest Medallion (morphs cleanly at Floor 100 Collapse & Floor 300 Portal!)
        val activeCrest = when {
            isCollapse -> if (p < 0.45f) towerCrest else hellCrest
            kind == RealmTransitionKind.HELL_DESCENT -> hellCrest
            isPortal -> if (p < 0.50f) hellCrest else valhallaCrest
            else -> valhallaCrest
        }
        val crestScale = when {
            isCollapse && p in 0.35f..0.55f -> 0.86f + 0.32f * sin(((p - 0.35f) / 0.20f) * PI.toFloat())
            isPortal && p in 0.40f..0.62f -> 0.84f + 0.36f * sin(((p - 0.40f) / 0.22f) * PI.toFloat())
            else -> 0.94f + 0.14f * sin(p * PI.toFloat())
        }
        val crestSize = if (isCollapse || isPortal) 118.dp else 104.dp
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val anchorTop = (maxHeight * 0.54f) - (crestSize / 2f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = anchorTop)
                    .graphicsLayer {
                        scaleX = crestScale
                        scaleY = crestScale
                        rotationZ = when {
                            isCollapse -> sin(p * PI.toFloat() * 5f) * 8f * (1f - p * 0.6f)
                            isPortal -> p * 360f
                            isValhallaHorizontal -> 0f
                            else -> sin(p * PI.toFloat() * 2f) * 4f
                        }
                    }
                    .size(crestSize)
                    .shadow(22.dp, CircleShape, ambientColor = accent, spotColor = secondaryAccent)
                    .clip(CircleShape)
                    .border(2.8.dp, accent.copy(alpha = 0.95f), CircleShape)
                    .background(panelBase.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = activeCrest,
                    contentDescription = if (isHell) "Hell realm crest medallion" else "Valhalla realm crest medallion",
                    placeholder = if (isPreview) painterResource(activeCrest) else null,
                    error = painterResource(activeCrest),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            }
        }

        // 5. Top Realm Header
        val badgeText = when (kind) {
            RealmTransitionKind.TOWER_COLLAPSE -> "THE TOWER COLLAPSES • INTO HELL"
            RealmTransitionKind.HELL_DESCENT -> "DESCENDING INTO HELL • DEPTH ${RoguelikeScaling.hellDepthFor(event.toFloor)}"
            RealmTransitionKind.VALHALLA_PORTAL -> "PORTAL OPENED • ENTERING VALHALLA"
            RealmTransitionKind.VALHALLA_MARCH -> "VALHALLA • HALL ${RoguelikeScaling.valhallaHallFor(event.toFloor)}"
            RealmTransitionKind.TOWER_ASCENT -> "CLIMBING THE TOWER"
        }
        val headlineText = when (kind) {
            RealmTransitionKind.TOWER_COLLAPSE -> "FLOOR ${event.fromFloor}  ↓  HELL ${event.toFloor}"
            RealmTransitionKind.HELL_DESCENT -> "HELL ${event.fromFloor}  ↓  HELL ${event.toFloor}"
            RealmTransitionKind.VALHALLA_PORTAL -> "HELL ${event.fromFloor}  ⟶  VALHALLA ${event.toFloor}"
            RealmTransitionKind.VALHALLA_MARCH -> "HALL ${RoguelikeScaling.valhallaHallFor(event.fromFloor)}  →  HALL ${RoguelikeScaling.valhallaHallFor(event.toFloor)}"
            RealmTransitionKind.TOWER_ASCENT -> "FLOOR ${event.fromFloor}  →  FLOOR ${event.toFloor}"
        }
        val badgeIcon = when (kind) {
            RealmTransitionKind.TOWER_COLLAPSE, RealmTransitionKind.HELL_DESCENT -> Icons.Filled.KeyboardArrowDown
            RealmTransitionKind.VALHALLA_PORTAL -> Icons.Filled.AutoAwesome
            RealmTransitionKind.VALHALLA_MARCH -> Icons.AutoMirrored.Filled.ArrowForward
            RealmTransitionKind.TOWER_ASCENT -> Icons.AutoMirrored.Filled.TrendingUp
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = panelBase.copy(alpha = 0.82f),
                border = BorderStroke(1.3.dp, accent.copy(alpha = 0.88f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                    )
                }
            }
            Text(
                text = headlineText,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (isHell) Color(0xFFFFE2C6) else Color(0xFFEAFBFF),
                textAlign = TextAlign.Center,
            )
        }

        // 6. Bottom Arrival Banner
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 58.dp, start = 24.dp, end = 24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isCollapse || isPortal) {
                Surface(
                    shape = CircleShape,
                    color = (if (isCollapse) Color(0xFFC62828) else Color(0xFF0284C7)).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                ) {
                    Text(
                        text = if (isCollapse) {
                            "REALM SHIFT • NOW DESCENDING DOWNWARD"
                        } else {
                            "REALM SHIFT • NOW BATTLING HORIZONTALLY"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = panelBase.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.86f)),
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
                        if (event.isBossFloor || isCollapse) {
                            Icon(
                                imageVector = Icons.Filled.Whatshot,
                                contentDescription = "Realm milestone",
                                tint = secondaryAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        } else if (isPortal || isValhallaHorizontal) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Valhalla hall",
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
                    Text(
                        text = buildString {
                            append(event.realm.displayName.uppercase())
                            append(" • FLOOR ${event.toFloor}")
                            if (event.isBossFloor) append(" • BOSS")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    event.synergyUnlocked?.let { syn ->
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "SYNERGY AWAKENED: $syn",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isHell) Color(0xFFFFD166) else Color(0xFF7BE8FF),
                        )
                    }
                }
            }
            Text(
                text = "Tap anywhere to skip",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.alpha(0.85f),
            )
        }
    }
}
