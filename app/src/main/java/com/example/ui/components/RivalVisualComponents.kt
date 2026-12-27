package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.RivalCutInEvent
import com.example.audio.RivalSpeaker
import com.example.audio.RivalUiReactionEvent
import com.example.game.RivalSkin
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoyalArmorGold
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.SakuraRose
import com.example.ui.theme.VelvetPlumVoid
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
import java.io.File

/**
 * Shared Coil 2 async portrait loader that supports both bundled dark-fantasy anime
 * drawables and user-imported local Photo Picker files.
 */
@Composable
fun RivalPortraitImage(
    skin: RivalSkin,
    customPath: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.TopCenter,
) {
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
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        alignment = alignment,
        modifier = modifier,
    )
}

/**
 * Compact framed portrait pair rendered above the checkers board showing your armored
 * knight vs. the rival knight. Glowing frame pulses when speaking; tap to poke!
 */
@Composable
fun GameRivalPortraitHud(
    playerSkin: RivalSkin,
    opponentSkin: RivalSkin,
    playerCustomPath: String?,
    opponentCustomPath: String?,
    speakingSide: RivalSpeaker?,
    onPokePlayer: () -> Unit,
    onPokeOpponent: () -> Unit,
    playerArmorBreakStage: Int = 0,
    opponentArmorBreakStage: Int = 0,
    modifier: Modifier = Modifier,
) {
    val quality = LocalGraphicsQuality.current
    val pulse by if (speakingSide != null && quality.enableAmbientAnimations) {
        rememberInfiniteTransition(label = "rivalHudPulse").animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "glowPulse",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0.85f) }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RivalBadgePill(
            skin = playerSkin,
            customPath = playerCustomPath,
            isSpeaking = speakingSide == RivalSpeaker.PLAYER,
            pulse = pulse,
            alignEnd = false,
            armorBreakStage = playerArmorBreakStage,
            onClick = onPokePlayer,
            testTag = "game_player_rival_badge",
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "VS",
            style = MaterialTheme.typography.labelSmall,
            color = RoyalArmorGold.copy(alpha = 0.8f),
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.width(8.dp))
        RivalBadgePill(
            skin = opponentSkin,
            customPath = opponentCustomPath,
            isSpeaking = speakingSide == RivalSpeaker.OPPONENT,
            pulse = pulse,
            alignEnd = true,
            armorBreakStage = opponentArmorBreakStage,
            onClick = onPokeOpponent,
            testTag = "game_opponent_rival_badge",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RivalBadgePill(
    skin: RivalSkin,
    customPath: String?,
    isSpeaking: Boolean,
    pulse: Float,
    alignEnd: Boolean,
    armorBreakStage: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val accent = skin.primaryAccent
    val borderColor = when {
        isSpeaking -> accent.copy(alpha = pulse)
        armorBreakStage >= 3 -> SakuraRose.copy(alpha = 0.72f)
        else -> accent.copy(alpha = 0.42f)
    }
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isSpeaking) 0.96f else 0.82f),
        border = BorderStroke(if (isSpeaking) 1.6.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
        ) {
            if (!alignEnd) {
                PortraitCircle(skin, customPath, accent, isSpeaking, armorBreakStage)
                Spacer(Modifier.width(7.dp))
            }
            Column(
                horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = skin.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSpeaking) accent else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        isSpeaking -> "Speaking..."
                        armorBreakStage >= 4 -> "Armor Shattered!"
                        armorBreakStage >= 2 -> "Armor Cracked"
                        else -> skin.personality
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isSpeaking || armorBreakStage >= 3 -> SakuraBlush
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ArmorIntegrityBar(
                    armorBreakStage = armorBreakStage,
                    accent = accent,
                )
            }
            if (alignEnd) {
                Spacer(Modifier.width(7.dp))
                PortraitCircle(skin, customPath, accent, isSpeaking, armorBreakStage)
            }
        }
    }
}

@Composable
private fun PortraitCircle(
    skin: RivalSkin,
    customPath: String?,
    accent: Color,
    isSpeaking: Boolean,
    armorBreakStage: Int,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(ObsidianNight)
            .border(if (isSpeaking) 2.dp else 1.dp, accent, CircleShape),
    ) {
        if (armorBreakStage > 0 || skin.isLewdVariant) {
            MangaCharacterPortrait(
                skin = skin,
                customPath = customPath,
                contentDescription = "${skin.name} portrait",
                armorBreakStage = armorBreakStage,
                armorBroken = false,
                accent = accent,
                eventKey = armorBreakStage,
                showEmotionTicks = armorBreakStage >= 2 || skin.isLewdVariant,
                lewdAnimeFrame = skin.isLewdVariant,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            RivalPortraitImage(
                skin = skin,
                customPath = customPath,
                contentDescription = "${skin.name} portrait",
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Dramatic non-blocking animated MANGA-STYLE battle cut-in panel that sweeps in
 * with high-contrast ink art, radial speed lines, screentone halftone dots, and
 * flying shattered armor plates whenever a piece gets taken.
 */
@Composable
fun RivalBattleCutInOverlay(
    cutIn: RivalCutInEvent?,
    playerSkin: RivalSkin,
    opponentSkin: RivalSkin,
    playerCustomPath: String?,
    opponentCustomPath: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val quality = LocalGraphicsQuality.current
    LaunchedEffect(cutIn?.id) {
        if (cutIn != null) {
            delay(if (cutIn.armorBroken) 1680L else 1420L)
            onDismiss()
        }
    }

    val isPlayer = cutIn?.speaker != RivalSpeaker.OPPONENT
    val skin = if (isPlayer) playerSkin else opponentSkin
    val customPath = if (isPlayer) playerCustomPath else opponentCustomPath
    val accent = skin.primaryAccent
    val paperBg = Color(0xFFF6F1E6)
    val inkBlack = Color(0xFF0E0B10)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = cutIn != null,
            enter = fadeIn(tween(110)) + slideInHorizontally(
                initialOffsetX = { if (isPlayer) -it else it },
                animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
            ),
            exit = fadeOut(tween(170)) + slideOutHorizontally(
                targetOffsetX = { if (isPlayer) it else -it },
                animationSpec = tween(170),
            ),
        ) {
            if (cutIn != null) {
                val isArmorBreak = cutIn.armorBroken
                val breakStage = cutIn.armorBreakStage.coerceIn(0, 4)
                val isLewdFrame = skin.isLewdVariant
                val sfxLabel = when {
                    isArmorBreak && breakStage >= 4 -> "SHATTER!!"
                    isArmorBreak && breakStage >= 3 -> "BREAK!"
                    isArmorBreak && breakStage >= 2 -> "CRACK!"
                    isArmorBreak -> "CHIP!"
                    isLewdFrame -> "TEMPT!"
                    else -> "SLASH!"
                }

                val outerBg = if (isLewdFrame) Color(0xFF280519) else inkBlack
                val innerTrim = if (isLewdFrame) SakuraRose else paperBg
                val borderLineColor = if (isLewdFrame) Color(0xFFFFD6E7) else inkBlack
                val primaryTextColor = if (isLewdFrame) Color(0xFFFFEBF4) else inkBlack
                val bubbleBg = if (isLewdFrame) Color(0xFF3E0825).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f)
                val bubbleBorder = if (isLewdFrame) SakuraBlush else inkBlack
                val bubbleTextColor = if (isLewdFrame) Color(0xFFFFF2F8) else inkBlack

                // Frame: sumptuous rose-gold velvet anime panel for lewd variants, heavy ink manga gutter for standard
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(146.dp)
                        .shadow(if (isLewdFrame) 24.dp else 18.dp, RoundedCornerShape(if (isLewdFrame) 14.dp else 4.dp))
                        .background(outerBg, RoundedCornerShape(if (isLewdFrame) 14.dp else 4.dp))
                        .padding(3.dp)
                        .background(innerTrim, RoundedCornerShape(if (isLewdFrame) 12.dp else 2.dp))
                        .padding(2.dp)
                        .clip(RoundedCornerShape(if (isLewdFrame) 10.dp else 2.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isLewdFrame) {
                                    if (isPlayer) {
                                        listOf(Color(0xFF380620), Color(0xFF6B103D), accent.copy(alpha = 0.65f))
                                    } else {
                                        listOf(accent.copy(alpha = 0.65f), Color(0xFF6B103D), Color(0xFF380620))
                                    }
                                } else {
                                    if (isPlayer) {
                                        listOf(paperBg, Color(0xFFECE3D2), accent.copy(alpha = 0.16f))
                                    } else {
                                        listOf(accent.copy(alpha = 0.16f), Color(0xFFECE3D2), paperBg)
                                    }
                                },
                            ),
                        )
                        .border(2.dp, borderLineColor, RoundedCornerShape(if (isLewdFrame) 10.dp else 2.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("rival_cutin_overlay"),
                ) {
                    // Animated background FX: glowing hearts/petals & rose speedlines vs monochrome manga speedlines
                    if (quality != GraphicsQuality.LOW) {
                        MangaSpeedLinesCanvas(
                            accent = if (isLewdFrame) SakuraBlush else accent,
                            isLeftFocused = isPlayer,
                            isArmorBreak = isArmorBreak || isLewdFrame,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (isLewdFrame) {
                                drawLewdAnimeHeartsAndPetals(
                                    accent = accent,
                                    phase = 0.5f,
                                    intensity = 0.65f,
                                )
                            } else {
                                drawHalftoneDots(
                                    dotColor = inkBlack.copy(alpha = 0.15f),
                                    spacing = 10.dp.toPx(),
                                    maxRadius = 2.2.dp.toPx(),
                                    edgeFocus = true,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isPlayer) {
                            MangaCharacterPortrait(
                                skin = skin,
                                customPath = customPath,
                                contentDescription = if (isLewdFrame) "${skin.name} lewd anime cut-in" else "${skin.name} manga battle cut-in",
                                armorBreakStage = breakStage,
                                armorBroken = isArmorBreak,
                                accent = accent,
                                eventKey = cutIn.id,
                                lewdAnimeFrame = isLewdFrame,
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(136.dp)
                                    .padding(2.dp),
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalAlignment = if (isPlayer) Alignment.Start else Alignment.End,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(if (isLewdFrame) 6.dp else 2.dp),
                                    color = if (isLewdFrame) Color(0xFF4D092D) else inkBlack,
                                    border = BorderStroke(1.dp, if (isLewdFrame) SakuraBlush else accent),
                                ) {
                                    Text(
                                        text = when {
                                            isArmorBreak && breakStage > 0 -> "ARMOR $breakStage/4"
                                            isLewdFrame -> "♥ ANIME FRAME • ${cutIn.mood.label.uppercase()}"
                                            else -> "${cutIn.badge} • ${cutIn.mood.label.uppercase()}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isArmorBreak || isLewdFrame) SakuraBlush else WarmIvory,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                if (isArmorBreak || isLewdFrame) {
                                    MangaSfxStamp(
                                        text = sfxLabel,
                                        accent = if (isLewdFrame) Color(0xFFFF85C0) else accent,
                                    )
                                }
                            }

                            Text(
                                text = skin.name.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryTextColor,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                            )

                            Surface(
                                shape = RoundedCornerShape(if (isLewdFrame) 12.dp else 8.dp),
                                color = bubbleBg,
                                border = BorderStroke(1.6.dp, bubbleBorder),
                            ) {
                                Text(
                                    text = "\"${cutIn.text}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Bold,
                                    color = bubbleTextColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (!isPlayer) {
                            MangaCharacterPortrait(
                                skin = skin,
                                customPath = customPath,
                                contentDescription = if (isLewdFrame) "${skin.name} lewd anime cut-in" else "${skin.name} manga battle cut-in",
                                armorBreakStage = breakStage,
                                armorBroken = isArmorBreak,
                                accent = accent,
                                eventKey = cutIn.id,
                                lewdAnimeFrame = isLewdFrame,
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(136.dp)
                                    .padding(2.dp),
                            )
                        }
                    }

                    // Diagonal panel slash divider ribbon across seam
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val slashX = if (isPlayer) 126.dp.toPx() else size.width - 126.dp.toPx()
                        drawLine(
                            color = if (isLewdFrame) Color(0xFFFFD6E7) else inkBlack,
                            start = Offset(slashX + (if (isPlayer) 8f else -8f), 0f),
                            end = Offset(slashX + (if (isPlayer) -8f else 8f), size.height),
                            strokeWidth = 3.5.dp.toPx(),
                        )
                        drawLine(
                            color = accent,
                            start = Offset(slashX + (if (isPlayer) 13f else -13f), 0f),
                            end = Offset(slashX + (if (isPlayer) -3f else 3f), size.height),
                            strokeWidth = 1.6.dp.toPx(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * App-wide non-blocking interactive rival companion bust + speech bubble.
 * Appears while Yandere Mode is active to flirt and vie for the user's attention
 * as they navigate and interact with the UI. Tap the portrait to poke for a bonus reaction!
 */
@Composable
fun RivalCompanionOverlay(
    reaction: RivalUiReactionEvent?,
    playerSkin: RivalSkin,
    opponentSkin: RivalSkin,
    playerCustomPath: String?,
    opponentCustomPath: String?,
    onPokeSpeaker: (RivalSpeaker) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(reaction?.id) {
        if (reaction != null) {
            delay(4200L)
            onDismiss()
        }
    }

    val isPlayer = reaction?.speaker != RivalSpeaker.OPPONENT
    val skin = if (isPlayer) playerSkin else opponentSkin
    val customPath = if (isPlayer) playerCustomPath else opponentCustomPath
    val accent = skin.primaryAccent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = reaction != null,
            enter = fadeIn(tween(180)) + slideInHorizontally(
                initialOffsetX = { if (isPlayer) -it / 2 else it / 2 },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            ),
            exit = fadeOut(tween(200)) + slideOutHorizontally(
                targetOffsetX = { if (isPlayer) -it / 2 else it / 2 },
                animationSpec = tween(180),
            ),
        ) {
            if (reaction != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VelvetPlumVoid.copy(alpha = 0.96f),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .testTag("yandere_companion_bubble"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, accent, RoundedCornerShape(12.dp))
                                .clickable { onPokeSpeaker(reaction.speaker) }
                                .testTag("yandere_companion_poke"),
                        ) {
                            RivalPortraitImage(
                                skin = skin,
                                customPath = customPath,
                                contentDescription = "Tap to tease ${skin.name}",
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                shape = CircleShape,
                                color = SakuraRose.copy(alpha = 0.88f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(2.dp)
                                    .size(18.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = WarmIvory,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onPokeSpeaker(reaction.speaker) },
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = skin.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = SakuraRose.copy(alpha = 0.22f),
                                ) {
                                    Text(
                                        text = reaction.mood.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SakuraBlush,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = "\"${reaction.line}\"",
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = WarmIvory,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("yandere_companion_dismiss"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss rival message",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
