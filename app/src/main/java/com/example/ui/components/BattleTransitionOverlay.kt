package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BattleTransitionEvent
import com.example.game.BattleTransitionKind
import com.example.game.ChessPieceType
import com.example.game.Player
import com.example.game.RivalSkin
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.BloodRose
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EmeraldRelic
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.VelvetPlumVoid
import com.example.ui.theme.WarmIvory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class TransitionPalette(
    val primary: Color,
    val secondary: Color,
    val darkBack: Color,
    val flashTint: Color,
)

private fun paletteFor(kind: BattleTransitionKind): TransitionPalette = when (kind) {
    BattleTransitionKind.PLAYER_CAPTURE -> TransitionPalette(
        primary = BloodRose,
        secondary = BrassGoldBright,
        darkBack = Color(0xFF1A0710),
        flashTint = Color(0xFFFFD89B),
    )
    BattleTransitionKind.ENEMY_CAPTURE -> TransitionPalette(
        primary = Color(0xFFA97AE8),
        secondary = BloodRose,
        darkBack = Color(0xFF140822),
        flashTint = Color(0xFFE7D1FF),
    )
    BattleTransitionKind.PLAYER_DEFENDED -> TransitionPalette(
        primary = Color(0xFF56C2D6),
        secondary = EmeraldRelic,
        darkBack = Color(0xFF061A22),
        flashTint = Color(0xFFC2F5FF),
    )
    BattleTransitionKind.ENEMY_DEFENDED -> TransitionPalette(
        primary = Color(0xFF63A8E8),
        secondary = BrassGoldBright,
        darkBack = Color(0xFF0B1424),
        flashTint = Color(0xFFD6EAFF),
    )
    BattleTransitionKind.PIERCE_BREAK -> TransitionPalette(
        primary = BrassGoldBright,
        secondary = BloodRose,
        darkBack = Color(0xFF211205),
        flashTint = Color.White,
    )
    BattleTransitionKind.THORN_COUNTER -> TransitionPalette(
        primary = Color(0xFFFF4D6D),
        secondary = Color(0xFFC99B3B),
        darkBack = Color(0xFF1E050D),
        flashTint = Color(0xFFFFC2CE),
    )
}

/**
 * Full-width stylized anime RPG battle transition overlay for Roguelike captures,
 * ward-defended clashes, armor-pierce breakthroughs, and Thorn Mail retaliations.
 *
 * Plays an animated split-diagonal shutter wipe, impact frame flash, speed lines,
 * slashing arcs or hexagonal ward shockwaves, and tap-to-skip instant dismissal.
 */
@Composable
fun AnimeBattleTransitionOverlay(
    event: BattleTransitionEvent?,
    yandereModeActive: Boolean,
    playerSkin: RivalSkin,
    opponentSkin: RivalSkin,
    playerCustomPath: String?,
    opponentCustomPath: String?,
    onDismiss: () -> Unit,
    playerArmorBreakStage: Int = 0,
    opponentArmorBreakStage: Int = 0,
    modifier: Modifier = Modifier,
) {
    if (event == null) return

    val quality = LocalGraphicsQuality.current
    val vfx = rememberBandaiVfxPack()
    val progress = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = event.durationMs.toInt().coerceIn(480, 1200),
                easing = LinearEasing,
            ),
        )
        onDismiss()
    }

    val p = progress.value
    val palette = remember(event.kind) { paletteFor(event.kind) }

    // 3-phase anime transition envelope: snap in (0..0.18), impact hold (0.18..0.72), split wipe out (0.72..1.0)
    val enterT = (p / 0.18f).coerceIn(0f, 1f)
    val enterEased = 1f - (1f - enterT) * (1f - enterT) * (1f - enterT)
    val exitT = ((p - 0.72f) / 0.28f).coerceIn(0f, 1f)
    val exitEased = exitT * exitT
    val bandOpen = enterEased * (1f - exitEased)
    val impactFlash = when {
        p in 0.16f..0.28f -> (1f - ((p - 0.16f) / 0.12f)).coerceIn(0f, 1f) * 0.72f
        else -> 0f
    }
    val actionT = ((p - 0.14f) / 0.56f).coerceIn(0f, 1f)
    val isRightward = event.isPlayerAttacking

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onDismiss,
            )
            .testTag("battle_transition_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle dim vignette framing the diagonal clash strip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.44f * bandOpen)),
        )

        // Full-screen Canvas for diagonal shutter curtains, speed lines, slashes, shield barriers & impact flash
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h * 0.5f
            val halfBand = h * 0.21f * bandOpen
            val tilt = h * 0.065f * (if (isRightward) -1f else 1f)

            // Main slanted anime battle curtain
            val curtainPath = Path().apply {
                moveTo(0f, cy - halfBand - tilt)
                lineTo(w, cy - halfBand + tilt)
                lineTo(w, cy + halfBand + tilt)
                lineTo(0f, cy + halfBand - tilt)
                close()
            }
            drawPath(
                path = curtainPath,
                brush = Brush.horizontalGradient(
                    colors = if (isRightward) {
                        listOf(palette.darkBack.copy(alpha = 0.96f), palette.primary.copy(alpha = 0.40f), ObsidianNight.copy(alpha = 0.95f))
                    } else {
                        listOf(ObsidianNight.copy(alpha = 0.95f), palette.primary.copy(alpha = 0.40f), palette.darkBack.copy(alpha = 0.96f))
                    },
                ),
            )

            // Glowing razor top & bottom borders of the slanted clash band
            drawLine(
                color = palette.secondary.copy(alpha = 0.92f * bandOpen),
                start = Offset(0f, cy - halfBand - tilt),
                end = Offset(w, cy - halfBand + tilt),
                strokeWidth = 3.5.dp.toPx(),
            )
            drawLine(
                color = palette.primary.copy(alpha = 0.92f * bandOpen),
                start = Offset(0f, cy + halfBand - tilt),
                end = Offset(w, cy + halfBand + tilt),
                strokeWidth = 3.5.dp.toPx(),
            )

            // Tapered anime speed lines & painted Bandai VFX inside the clash window
            if (quality != GraphicsQuality.LOW && bandOpen > 0.15f) {
                drawTaperedRadialSpeedlines(
                    center = Offset(w * 0.5f, cy),
                    innerRadius = minOf(w, h) * 0.16f,
                    outerRadius = w * 0.78f,
                    count = if (quality.enableSpecularBloom) 24 else 14,
                    color = palette.secondary,
                    alpha = 0.22f * bandOpen,
                    phaseOffsetRad = p * (if (isRightward) 1.1f else -1.1f),
                    seed = 13,
                )

                // Kind-specific dramatic anime impact graphics using painted VFX plates
                when (event.kind) {
                    BattleTransitionKind.PLAYER_DEFENDED,
                    BattleTransitionKind.ENEMY_DEFENDED,
                    -> {
                        drawVfxSprite(
                            image = vfx.magicCircle,
                            center = Offset(w * 0.5f, cy),
                            widthPx = minOf(w, h) * (0.46f + actionT * 0.12f),
                            rotationDeg = actionT * 75f,
                            tint = palette.primary,
                            alpha = 0.85f * bandOpen,
                            blendMode = androidx.compose.ui.graphics.BlendMode.Screen,
                            dualCore = true,
                        )
                        drawHexWardBarrier(
                            center = Offset(w * 0.5f, cy),
                            baseRadius = minOf(w, h) * 0.20f,
                            actionT = actionT,
                            bandOpen = bandOpen,
                            palette = palette,
                            cracked = event.kind == BattleTransitionKind.ENEMY_DEFENDED,
                            ultra = quality.enableSpecularBloom,
                        )
                    }

                    BattleTransitionKind.PIERCE_BREAK -> {
                        drawVfxSprite(
                            image = vfx.starburst,
                            center = Offset(w * 0.5f, cy),
                            widthPx = minOf(w, h) * (0.58f + actionT * 0.34f),
                            rotationDeg = actionT * 24f,
                            tint = palette.primary,
                            alpha = 0.92f * bandOpen,
                            blendMode = androidx.compose.ui.graphics.BlendMode.Screen,
                            dualCore = true,
                        )
                        drawVfxSprite(
                            image = vfx.slash,
                            center = Offset(w * 0.5f, cy),
                            widthPx = w * 0.96f,
                            rotationDeg = if (isRightward) -10f else 10f,
                            tint = palette.secondary,
                            alpha = 0.95f * bandOpen,
                            blendMode = androidx.compose.ui.graphics.BlendMode.Screen,
                            dualCore = true,
                            flipX = !isRightward,
                        )
                        drawAnamorphicFlare(
                            center = Offset(w * 0.5f, cy),
                            radius = minOf(w, h) * 0.28f,
                            color = palette.primary,
                            alpha = 0.85f * bandOpen,
                        )
                        drawPierceShatter(
                            center = Offset(w * 0.5f, cy),
                            w = w,
                            bandH = halfBand * 2f,
                            actionT = actionT,
                            bandOpen = bandOpen,
                            palette = palette,
                            ultra = quality.enableSpecularBloom,
                        )
                    }

                    BattleTransitionKind.THORN_COUNTER -> {
                        drawVfxSprite(
                            image = vfx.starburst,
                            center = Offset(w * 0.5f, cy),
                            widthPx = minOf(w, h) * (0.52f + actionT * 0.26f),
                            rotationDeg = -actionT * 22f,
                            tint = palette.primary,
                            alpha = 0.90f * bandOpen,
                            blendMode = androidx.compose.ui.graphics.BlendMode.Screen,
                            dualCore = true,
                        )
                        drawThornRetaliation(
                            center = Offset(w * 0.5f, cy),
                            baseRadius = minOf(w, h) * 0.26f,
                            actionT = actionT,
                            bandOpen = bandOpen,
                            palette = palette,
                        )
                    }

                    BattleTransitionKind.PLAYER_CAPTURE,
                    BattleTransitionKind.ENEMY_CAPTURE,
                    -> {
                        drawVfxSprite(
                            image = vfx.slash,
                            center = Offset(w * 0.5f, cy),
                            widthPx = w * (0.86f + actionT * 0.16f),
                            rotationDeg = if (isRightward) -12f else 12f,
                            tint = palette.primary,
                            alpha = 0.94f * bandOpen,
                            blendMode = androidx.compose.ui.graphics.BlendMode.Screen,
                            dualCore = true,
                            flipX = !isRightward,
                        )
                        drawVfxSprite(
                            image = vfx.starburst,
                            center = Offset(w * 0.5f, cy),
                            widthPx = minOf(w, h) * (0.46f + actionT * 0.28f),
                            rotationDeg = actionT * 28f,
                            tint = palette.secondary,
                            alpha = 0.78f * bandOpen,
                            blendMode = androidx.compose.ui.graphics.BlendMode.Screen,
                            dualCore = true,
                        )
                        drawAnamorphicFlare(
                            center = Offset(w * 0.5f, cy),
                            radius = minOf(w, h) * 0.22f,
                            color = palette.primary,
                            alpha = 0.72f * bandOpen,
                        )
                    }
                }

                // Manga halftone edge dots + shattering metallic armor plate burst on piece captures!
                drawHalftoneDots(
                    dotColor = Color.Black.copy(alpha = 0.22f * bandOpen),
                    spacing = 12.dp.toPx(),
                    maxRadius = 2.4.dp.toPx(),
                    edgeFocus = true,
                )
                if (!event.isDefendedBattle || event.kind == BattleTransitionKind.PIERCE_BREAK) {
                    val defenderX = if (isRightward) w * 0.78f else w * 0.22f
                    drawArmorBreakShards(
                        progress = actionT,
                        primarySteel = Color(0xFFDDE3EC),
                        accent = palette.primary,
                        origin = Offset(defenderX, cy),
                        shardCount = if (quality.enableSpecularBloom) 14 else 9,
                    )
                }
            }

            // Crisp 1-2 frame anime impact flash across the center seam
            if (impactFlash > 0.01f) {
                drawRect(
                    color = palette.flashTint.copy(alpha = impactFlash * 0.55f),
                )
            }
        }

        // Foreground slanted clash banner content: Attacker vs Defender + bold anime headline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .graphicsLayer {
                    val slideDir = if (isRightward) -1f else 1f
                    translationX = slideDir * (1f - enterEased) * 180f + (-slideDir) * exitEased * 220f
                    scaleX = 0.88f + 0.12f * enterEased + 0.06f * exitEased
                    scaleY = 0.88f + 0.12f * enterEased
                    alpha = bandOpen.coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Top clash strip: Badge + Synergy callout
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = palette.primary.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, palette.secondary),
                    ) {
                        Text(
                            text = if (event.isBossFloor) "BOSS • ${event.kind.badge}" else "CRYPT ${event.floor} • ${event.kind.badge}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = ObsidianNight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    event.synergyCallout?.let { callout ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = VelvetPlumVoid.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, BrassGoldBright),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = BrassGoldBright,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = callout,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrassGoldBright,
                                )
                            }
                        }
                    }
                }

                // Center Clash Row: Attacker emblem | Headline + Subline | Defender emblem
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ClashCombatantCrest(
                        owner = event.attackerOwner,
                        isKing = event.attackerIsKing,
                        chessType = event.attackerChessType,
                        hasShield = false,
                        hasThorn = false,
                        accent = if (event.attackerOwner == Player.RED) BloodRose else Color(0xFFA97AE8),
                        yandereModeActive = yandereModeActive,
                        rivalSkin = if (event.attackerOwner == Player.RED) playerSkin else opponentSkin,
                        customPath = if (event.attackerOwner == Player.RED) playerCustomPath else opponentCustomPath,
                        label = if (event.attackerOwner == Player.RED) "YOU" else "FOE",
                        armorBreakStage = if (event.attackerOwner == Player.RED) playerArmorBreakStage else opponentArmorBreakStage,
                        armorBroken = false,
                        eventKey = event.id,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = event.headline,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 0.8.sp,
                            ),
                            color = WarmIvory,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.rotate(-2f),
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ObsidianNight.copy(alpha = 0.86f),
                            border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.72f)),
                        ) {
                            Text(
                                text = event.subline,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.secondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }

                    val defenderOwner = event.attackerOwner.opponent()
                    val defenderArmorLost = !event.isDefendedBattle || event.kind == BattleTransitionKind.PIERCE_BREAK
                    val defenderStage = if (defenderOwner == Player.RED) playerArmorBreakStage else opponentArmorBreakStage
                    ClashCombatantCrest(
                        owner = defenderOwner,
                        isKing = event.defenderIsKing,
                        chessType = event.defenderChessType,
                        hasShield = event.defenderShieldsBefore > 0,
                        hasThorn = event.defenderHasThorn,
                        accent = when {
                            event.isDefendedBattle -> palette.primary
                            defenderOwner == Player.RED -> BloodRose
                            else -> Color(0xFFA97AE8)
                        },
                        yandereModeActive = yandereModeActive,
                        rivalSkin = if (defenderOwner == Player.RED) playerSkin else opponentSkin,
                        customPath = if (defenderOwner == Player.RED) playerCustomPath else opponentCustomPath,
                        label = when {
                            event.isDefendedBattle -> "GUARD"
                            defenderOwner == Player.RED -> "YOU"
                            else -> "FOE"
                        },
                        armorBreakStage = if (defenderArmorLost) defenderStage.coerceAtLeast(1) else defenderStage,
                        armorBroken = defenderArmorLost,
                        eventKey = event.id,
                    )
                }

                // Tilted manga SFX stamp when armor shatters on a piece capture
                if (!event.isDefendedBattle || event.kind == BattleTransitionKind.PIERCE_BREAK) {
                    MangaSfxStamp(
                        text = when (event.kind) {
                            BattleTransitionKind.PIERCE_BREAK -> "ARMOR PIERCE!"
                            BattleTransitionKind.THORN_COUNTER -> "COUNTER!"
                            else -> "ARMOR BREAK!"
                        },
                        accent = palette.secondary,
                        fontSize = 11.sp,
                    )
                }

                // Optional Yandere Mode rival banter quote integrated right into the transition
                if (!event.banterLine.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VelvetPlumVoid.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.72f)),
                    ) {
                        Text(
                            text = "\"${event.banterLine}\"",
                            style = MaterialTheme.typography.labelMedium,
                            fontStyle = FontStyle.Italic,
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClashCombatantCrest(
    owner: Player,
    isKing: Boolean,
    chessType: ChessPieceType,
    hasShield: Boolean,
    hasThorn: Boolean,
    accent: Color,
    yandereModeActive: Boolean,
    rivalSkin: RivalSkin,
    customPath: String?,
    label: String,
    armorBreakStage: Int = 0,
    armorBroken: Boolean = false,
    eventKey: Any? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (owner == Player.RED) Color(0xFF2B0A16) else Color(0xFF140F29))
                .border(2.2.dp, accent, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (yandereModeActive) {
                MangaCharacterPortrait(
                    skin = rivalSkin,
                    customPath = customPath,
                    contentDescription = if (rivalSkin.isLewdVariant) "$label lewd anime clash portrait" else "$label manga clash portrait",
                    armorBreakStage = armorBreakStage,
                    armorBroken = armorBroken,
                    accent = accent,
                    eventKey = eventKey,
                    showEmotionTicks = armorBroken || rivalSkin.isLewdVariant,
                    lewdAnimeFrame = rivalSkin.isLewdVariant,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val icon = when {
                    hasShield -> Icons.Filled.GppGood
                    hasThorn -> Icons.Filled.Whatshot
                    chessType == ChessPieceType.ROOK -> Icons.Filled.Castle
                    chessType == ChessPieceType.KNIGHT -> Icons.Filled.Shield
                    chessType == ChessPieceType.ASSASSIN -> Icons.Filled.Whatshot
                    isKing -> Icons.Filled.WorkspacePremium
                    else -> Icons.Filled.Close
                }
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(30.dp),
                )
            }
            if (hasShield && yandereModeActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0A2230))
                        .border(1.dp, Color(0xFF56C2D6), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.GppGood,
                        contentDescription = "Ward active",
                        tint = Color(0xFF56C2D6),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = ObsidianNight.copy(alpha = 0.88f),
            border = BorderStroke(0.75.dp, accent.copy(alpha = 0.7f)),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

private fun DrawScope.drawSlashArc(
    w: Float,
    cy: Float,
    halfBand: Float,
    actionT: Float,
    bandOpen: Float,
    isRightward: Boolean,
    palette: TransitionPalette,
    ultra: Boolean,
) {
    val sweep = actionT.coerceIn(0f, 1f)
    val x0 = if (isRightward) w * 0.06f else w * 0.94f
    val x1 = if (isRightward) w * (0.06f + 0.88f * sweep) else w * (0.94f - 0.88f * sweep)
    val y0 = cy + halfBand * 0.65f
    val y1 = cy - halfBand * 0.65f

    val slashPath = Path().apply {
        moveTo(x0, y0)
        quadraticTo(w * 0.5f, cy - halfBand * 0.05f, x1, y1)
    }
    drawPath(
        path = slashPath,
        color = palette.primary.copy(alpha = 0.58f * bandOpen),
        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round),
    )
    drawPath(
        path = slashPath,
        color = palette.secondary.copy(alpha = 0.95f * bandOpen),
        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round),
    )
    drawPath(
        path = slashPath,
        color = Color.White.copy(alpha = 0.85f * bandOpen),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
    )

    if (ultra) {
        val sparkCount = 10
        val head = Offset(x1, y1)
        for (i in 0 until sparkCount) {
            val angle = (i * 36.0 + actionT * 90.0) * PI / 180.0
            val dist = (14f + (i % 3) * 18f) * (0.4f + actionT)
            val pt = Offset(head.x + cos(angle).toFloat() * dist, head.y + sin(angle).toFloat() * dist)
            drawCircle(
                color = if (i % 2 == 0) palette.secondary else Color.White,
                radius = (2.2f + (i % 2) * 1.4f).dp.toPx() * bandOpen,
                center = pt,
            )
        }
    }
}

private fun DrawScope.drawHexWardBarrier(
    center: Offset,
    baseRadius: Float,
    actionT: Float,
    bandOpen: Float,
    palette: TransitionPalette,
    cracked: Boolean,
    ultra: Boolean,
) {
    // Expanding shockwave ring
    val waveR = baseRadius * (0.75f + 0.95f * actionT)
    drawCircle(
        color = palette.primary.copy(alpha = (1f - actionT) * 0.85f * bandOpen),
        radius = waveR,
        center = center,
        style = Stroke(width = 4.dp.toPx()),
    )

    // Glowing hexagonal aegis shield rune
    val hexR = baseRadius * (0.95f + 0.12f * sin(actionT * PI).toFloat())
    val hexPath = Path().apply {
        for (i in 0..5) {
            val angle = ((i * 60.0) - 30.0) * PI / 180.0
            val x = center.x + cos(angle).toFloat() * hexR
            val y = center.y + sin(angle).toFloat() * hexR
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(
        path = hexPath,
        color = palette.primary.copy(alpha = 0.22f * bandOpen),
    )
    drawPath(
        path = hexPath,
        color = palette.secondary.copy(alpha = 0.92f * bandOpen),
        style = Stroke(width = 3.dp.toPx()),
    )

    if (ultra) {
        drawCircle(
            color = palette.primary.copy(alpha = 0.48f * bandOpen),
            radius = hexR * 1.18f,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
    }

    // If enemy ward cracked / Carapace hit, draw sharp crystalline fracture lines
    if (cracked && actionT > 0.1f) {
        val crackPath = Path().apply {
            moveTo(center.x - hexR * 0.45f, center.y - hexR * 0.55f)
            lineTo(center.x - hexR * 0.08f, center.y - hexR * 0.05f)
            lineTo(center.x + hexR * 0.22f, center.y + hexR * 0.12f)
            lineTo(center.x + hexR * 0.48f, center.y + hexR * 0.58f)
        }
        drawPath(
            path = crackPath,
            color = Color.White.copy(alpha = 0.92f * bandOpen),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawPierceShatter(
    center: Offset,
    w: Float,
    bandH: Float,
    actionT: Float,
    bandOpen: Float,
    palette: TransitionPalette,
    ultra: Boolean,
) {
    // Blinding horizontal-diagonal piercing beam
    val beamHalfH = (bandH * 0.12f) * (1f - actionT * 0.55f)
    drawLine(
        color = palette.primary.copy(alpha = 0.72f * bandOpen),
        start = Offset(0f, center.y + 18f),
        end = Offset(w, center.y - 18f),
        strokeWidth = (beamHalfH * 2f).coerceAtLeast(4f),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color.White.copy(alpha = 0.95f * bandOpen),
        start = Offset(0f, center.y + 18f),
        end = Offset(w, center.y - 18f),
        strokeWidth = 4.dp.toPx(),
        cap = StrokeCap.Round,
    )

    // Flying crystalline ward shards
    val shardCount = if (ultra) 12 else 7
    for (i in 0 until shardCount) {
        val angle = (i * (360.0 / shardCount) + 15.0) * PI / 180.0
        val dist = 36f + actionT * (140f + (i % 3) * 48f)
        val cx = center.x + cos(angle).toFloat() * dist
        val cy = center.y + sin(angle).toFloat() * dist * 0.6f
        val sz = (7f + (i % 3) * 4f).dp.toPx()
        val shard = Path().apply {
            moveTo(cx, cy - sz)
            lineTo(cx + sz * 0.8f, cy)
            lineTo(cx - sz * 0.2f, cy + sz)
            close()
        }
        drawPath(
            path = shard,
            color = (if (i % 2 == 0) Color.White else palette.primary).copy(alpha = (1f - actionT * 0.65f) * bandOpen),
        )
    }
}

private fun DrawScope.drawThornRetaliation(
    center: Offset,
    baseRadius: Float,
    actionT: Float,
    bandOpen: Float,
    palette: TransitionPalette,
) {
    // Radiating crimson bramble spikes
    val spikeCount = 10
    for (i in 0 until spikeCount) {
        val angle = (i * (360.0 / spikeCount)) * PI / 180.0
        val innerR = baseRadius * 0.22f
        val outerR = baseRadius * (0.55f + actionT * 0.85f)
        val perp = angle + PI / 2.0
        val halfBase = 6.dp.toPx()
        val spike = Path().apply {
            moveTo(center.x + cos(perp).toFloat() * halfBase, center.y + sin(perp).toFloat() * halfBase)
            lineTo(center.x + cos(angle).toFloat() * outerR, center.y + sin(angle).toFloat() * outerR)
            lineTo(center.x - cos(perp).toFloat() * halfBase, center.y - sin(perp).toFloat() * halfBase)
            close()
        }
        drawPath(
            path = spike,
            color = (if (i % 2 == 0) palette.primary else palette.secondary).copy(alpha = 0.72f * bandOpen),
        )
    }
    // Crisp X counter-clash lines
    val r = baseRadius * 0.42f * (0.6f + actionT * 0.6f)
    drawLine(Color.White.copy(alpha = 0.9f * bandOpen), Offset(center.x - r, center.y - r), Offset(center.x + r, center.y + r), 4.dp.toPx(), StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.9f * bandOpen), Offset(center.x + r, center.y - r), Offset(center.x - r, center.y + r), 4.dp.toPx(), StrokeCap.Round)
}
