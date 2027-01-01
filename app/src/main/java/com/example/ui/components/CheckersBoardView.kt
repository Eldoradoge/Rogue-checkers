package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.GraphicsQuality
import com.example.ui.LocalGraphicsQuality
import com.example.audio.RivalSpeaker
import com.example.audio.RivalVoiceCue
import com.example.game.BoardEffect
import com.example.game.BoardSkin
import com.example.game.CheckerMove
import com.example.game.CheckerPiece
import com.example.game.CheckersEngine
import com.example.game.ComboSkin
import com.example.game.ComboSkinCatalog
import com.example.game.EffectType
import com.example.game.PieceSkin
import com.example.game.Player
import com.example.game.SpecialTile
import com.example.game.SpecialTileType
import com.example.game.SquarePos
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

private data class ActiveDragState(
    val piece: CheckerPiece,
    val pointerPx: Offset,
    val hoverSquare: SquarePos?,
)

@Composable
fun CheckersBoardView(
    board: List<CheckerPiece>,
    selectedPieceId: Int?,
    legalMoves: List<CheckerMove>,
    lastMoveFrom: SquarePos?,
    lastMoveTo: SquarePos?,
    activeEffects: List<BoardEffect>,
    shakeCounter: Int,
    boardSkin: BoardSkin,
    pieceSkin: PieceSkin,
    modifier: Modifier = Modifier,
    combo: Int = 0,
    comboSkin: ComboSkin = ComboSkinCatalog.comboSkins.first(),
    comboPulseKey: Int = 0,
    lastComboBonusScore: Int = 0,
    lastComboBonusCoins: Int = 0,
    darkCombo: Int = 0,
    darkComboSkin: ComboSkin = remember(comboSkin) { ComboSkinCatalog.darkPlayerVariant(comboSkin) },
    darkComboPulseKey: Int = 0,
    darkLastComboBonusScore: Int = 0,
    darkLastComboBonusCoins: Int = 0,
    activeComboOwner: Player? = null,
    isLocalPvp: Boolean = false,
    talkingCue: RivalVoiceCue? = null,
    boardSize: Int = CheckersEngine.BOARD_SIZE,
    specialTiles: List<SpecialTile> = emptyList(),
    pendingJudgmentCoords: List<SquarePos> = emptyList(),
    onSquareTap: (row: Int, col: Int) -> Unit,
    onPieceDragStart: (pieceId: Int) -> Unit = {},
    onPieceDrop: (pieceId: Int, toRow: Int, toCol: Int) -> Unit = { _, _, _ -> },
    onDragActiveChange: (Boolean) -> Unit = {},
) {
    val quality = LocalGraphicsQuality.current
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeCounter) {
        if (shakeCounter > 0 && quality != GraphicsQuality.LOW) {
            for (delta in listOf(10f, -9f, 7f, -5f, 2.5f, 0f)) {
                shakeOffset.animateTo(delta, tween(34))
            }
        }
    }

    // Brief full-board glow flash when major roguelike abilities trigger
    val flashAlpha = remember { Animatable(0f) }
    var flashColor by remember { mutableStateOf(Color.Transparent) }
    val latestBigEffect = activeEffects.lastOrNull {
        it.type == EffectType.EMBER_BLAST ||
            it.type == EffectType.CROWN_SMITE ||
            it.type == EffectType.CROWNED ||
            it.type == EffectType.THORN_STRIKE ||
            it.type == EffectType.SHIELD_BREAK ||
            it.type == EffectType.REVIVE
    }
    LaunchedEffect(latestBigEffect?.id) {
        if (latestBigEffect != null && quality != GraphicsQuality.LOW) {
            flashColor = latestBigEffect.color
            flashAlpha.snapTo(if (quality.enableSpecularBloom) 0.34f else 0.28f)
            flashAlpha.animateTo(0f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }

    // Rhythmic pulse + live heart fountain timeline whenever a Yandere Heart piece speaks
    val talkProgress = remember { Animatable(0f) }
    LaunchedEffect(talkingCue?.id) {
        if (talkingCue != null) {
            talkProgress.snapTo(0f)
            talkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2200, easing = LinearEasing),
            )
        } else {
            talkProgress.snapTo(0f)
        }
    }

    val pulse: Float
    val ambientPhase: Float
    val livingPhase: Float
    if (quality.enableAmbientAnimations) {
        val pulseTransition = rememberInfiniteTransition(label = "boardPulse")
        val p by pulseTransition.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulseVal",
        )
        // Continuous ambient phase (0..1) driving shimmering shields, orbiting pyre embers, sparkles & candlelight
        val amb by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambientPhase",
        )
        // Longer 11-second living cycle driving periodic forest beetles, lightning strikes & ember-moths
        val liv by pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "livingPhase",
        )
        pulse = p
        ambientPhase = amb
        livingPhase = liv
    } else {
        pulse = 0.90f
        ambientPhase = 0.08f
        livingPhase = 0.25f
    }

    var dragState by remember { mutableStateOf<ActiveDragState?>(null) }
    var snapPieceTarget by remember { mutableStateOf<Pair<Int, SquarePos>?>(null) }
    var mouseHoverSquare by remember { mutableStateOf<SquarePos?>(null) }

    val activeHighlightPieceId = dragState?.piece?.id ?: selectedPieceId
    val validDestinations = remember(legalMoves, activeHighlightPieceId) {
        if (activeHighlightPieceId == null) emptySet()
        else legalMoves.filter { it.pieceId == activeHighlightPieceId }
            .map { SquarePos(it.toRow, it.toCol) }
            .toSet()
    }
    val captureOrigins = remember(legalMoves) {
        legalMoves.filter { it.isCapture }.map { it.pieceId }.toSet()
    }
    val selectableIds = remember(legalMoves) {
        legalMoves.map { it.pieceId }.toSet()
    }
    val hasMandatoryCapture = remember(legalMoves) {
        legalMoves.isNotEmpty() && legalMoves.all { it.isCapture }
    }
    val isSingleForcedMove = remember(legalMoves) {
        legalMoves.size == 1 && legalMoves.first().isCapture
    }
    val singleForcedMove = remember(legalMoves, isSingleForcedMove) {
        if (isSingleForcedMove) legalMoves.first() else null
    }
    val activeTurnOwner = remember(board, selectableIds) {
        board.firstOrNull { it.id in selectableIds }?.owner
    }

    val latestBoard by rememberUpdatedState(board)
    val latestLegalMoves by rememberUpdatedState(legalMoves)
    val latestSelectableIds by rememberUpdatedState(selectableIds)
    val latestOnSquareTap by rememberUpdatedState(onSquareTap)
    val latestOnDragStart by rememberUpdatedState(onPieceDragStart)
    val latestOnPieceDrop by rememberUpdatedState(onPieceDrop)
    val latestOnDragActiveChange by rememberUpdatedState(onDragActiveChange)

    val framePaddingDp = 6.dp

    val boardElevation = when (quality) {
        GraphicsQuality.LOW -> 0.dp
        GraphicsQuality.MEDIUM -> 10.dp
        GraphicsQuality.HIGH -> 24.dp
        GraphicsQuality.ULTRA -> 34.dp
    }
    val plinthSkirtDp = if (quality.enable25DDepth) 9.dp else 0.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeOffset.value }
            .padding(framePaddingDp),
    ) {
        // 2.5D extruded board slab plinth skirt (visible thick front bevel lip on ULTRA)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(boardElevation, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (quality.enable25DDepth) {
                        Brush.verticalGradient(
                            colors = listOf(
                                boardSkin.frameColor.copy(alpha = 0.92f),
                                Color(0xFF0A070C),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(listOf(boardSkin.frameColor, boardSkin.frameColor))
                    },
                )
                .padding(bottom = plinthSkirtDp),
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (quality.enable25DDepth) {
                        Brush.linearGradient(
                            colors = listOf(
                                boardSkin.frameColor.copy(alpha = 0.98f),
                                Color(
                                    red = (boardSkin.frameColor.red * 1.12f).coerceIn(0f, 1f),
                                    green = (boardSkin.frameColor.green * 1.10f).coerceIn(0f, 1f),
                                    blue = (boardSkin.frameColor.blue * 1.08f).coerceIn(0f, 1f),
                                    alpha = 1f,
                                ),
                                Color(
                                    red = (boardSkin.frameColor.red * 0.72f).coerceIn(0f, 1f),
                                    green = (boardSkin.frameColor.green * 0.72f).coerceIn(0f, 1f),
                                    blue = (boardSkin.frameColor.blue * 0.74f).coerceIn(0f, 1f),
                                    alpha = 1f,
                                ),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(listOf(boardSkin.frameColor, boardSkin.frameColor))
                    },
                )
                .border(
                    width = if (quality.enable25DDepth) 1.75.dp else 1.5.dp,
                    color = boardSkin.frameAccent.copy(alpha = if (quality == GraphicsQuality.LOW) 0.5f else 0.84f),
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(10.dp)
                .testTag("checkers_board"),
        ) {
        // Gothic corner diamond finials + warm flickering candlelight glow + 2.5D bevel rim
        if (quality != GraphicsQuality.LOW) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stud = 5.dp.toPx()
                val inset = 2.dp.toPx()
                val flicker = if (quality.enableAmbientAnimations) 0.55f + 0.25f * sin(ambientPhase * 4f * PI).toFloat() else 0.72f
                val corners = listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset),
                )
                for (pt in corners) {
                    if (quality.enableRichShadows) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(boardSkin.frameAccent.copy(alpha = (if (quality.enable25DDepth) 0.36f else 0.28f) * flicker), Color.Transparent),
                                center = pt,
                                radius = (if (quality.enable25DDepth) 28.dp else 22.dp).toPx(),
                            ),
                            radius = (if (quality.enable25DDepth) 28.dp else 22.dp).toPx(),
                            center = pt,
                        )
                    }
                    val diamond = Path().apply {
                        moveTo(pt.x, pt.y - stud)
                        lineTo(pt.x + stud, pt.y)
                        lineTo(pt.x, pt.y + stud)
                        lineTo(pt.x - stud, pt.y)
                        close()
                    }
                    drawPath(diamond, color = boardSkin.frameAccent.copy(alpha = 0.94f))
                    drawCircle(Color.White.copy(alpha = if (quality.enable25DDepth) 0.80f else 0.55f), 1.4.dp.toPx(), pt)
                }
                // Inner gilt filigree frame hairline
                drawRoundRect(
                    color = boardSkin.frameAccent.copy(alpha = if (quality.enable25DDepth) 0.46f else 0.34f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = if (quality.enable25DDepth) 1.25.dp.toPx() else 1.dp.toPx()),
                )
                if (quality.enable25DDepth) {
                    // Crisp upper specular chamfer edge along the top frame lip
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(10.dp.toPx(), 1.dp.toPx()),
                        end = Offset(size.width - 10.dp.toPx(), 1.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx(),
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, boardSkin.frameAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .semantics {
                    contentDescription = "Checkers board. Tap and drag a piece onto a highlighted square to move."
                }
                // Non-consuming pointer hover listener for Google Play Games on PC / desktop mouse cursors
                .pointerInput(boardSize) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            when (event.type) {
                                PointerEventType.Move, PointerEventType.Enter -> {
                                    val pos = event.changes.firstOrNull()?.position
                                    val boardW = size.width.toFloat().coerceAtLeast(1f)
                                    val cell = boardW / boardSize
                                    mouseHoverSquare = pos?.let { squareAt(it, cell, boardSize) }
                                }
                                PointerEventType.Exit -> mouseHoverSquare = null
                                else -> Unit
                            }
                        }
                    }
                }
                .pointerInput(boardSize) {
                    val holdTimeoutMs = 105L
                    val slopPx = viewConfiguration.touchSlop
                    val dragStartThreshold = (slopPx * 0.25f).coerceAtLeast(4f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val boardW = size.width.toFloat().coerceAtLeast(1f)
                        val cell = boardW / boardSize
                        val liftOffset = cell * 0.14f
                        val startRow = (down.position.y / cell).toInt()
                        val startCol = (down.position.x / cell).toInt()
                        if (!CheckersEngine.inBounds(startRow, startCol, boardSize)) return@awaitEachGesture

                        val draggable = latestBoard.firstOrNull {
                            it.row == startRow && it.col == startCol && it.id in latestSelectableIds
                        }

                        var latestPos = down.position

                        if (draggable == null) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                latestPos = change.position
                                if (!change.pressed) {
                                    if ((latestPos - down.position).getDistance() < slopPx * 1.4f) {
                                        latestOnSquareTap(startRow, startCol)
                                    }
                                    break
                                }
                                if ((latestPos - down.position).getDistance() > slopPx * 1.4f) {
                                    break
                                }
                            }
                            return@awaitEachGesture
                        }

                        // Immediately claim the pointer so parent scrolling never steals a piece drag
                        down.consume()
                        val pieceLegalMoves = latestLegalMoves.filter { it.pieceId == draggable.id }
                        var isDragging = false
                        var releasedEarly = false

                        val holdTriggered = withTimeoutOrNull(holdTimeoutMs) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                latestPos = change.position
                                if (!change.pressed) {
                                    change.consume()
                                    releasedEarly = true
                                    return@withTimeoutOrNull false
                                }
                                if ((latestPos - down.position).getDistance() > dragStartThreshold) {
                                    change.consume()
                                    return@withTimeoutOrNull true
                                }
                            }
                            @Suppress("UNREACHABLE_CODE")
                            false
                        }

                        if (releasedEarly) {
                            latestOnSquareTap(startRow, startCol)
                            return@awaitEachGesture
                        }

                        if (holdTriggered == null || holdTriggered == true) {
                            isDragging = true
                            latestOnDragActiveChange(true)
                            latestOnDragStart(draggable.id)
                            val clamped = Offset(
                                x = latestPos.x.coerceIn(0f, boardW),
                                y = latestPos.y.coerceIn(0f, boardW),
                            )
                            val hover = resolveDropTarget(clamped, liftOffset, cell, pieceLegalMoves, boardSize)
                            dragState = ActiveDragState(draggable, clamped, hover)
                        }

                        if (!isDragging) return@awaitEachGesture

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                latestPos = change.position
                                change.consume()
                                val clamped = Offset(
                                    x = latestPos.x.coerceIn(0f, boardW),
                                    y = latestPos.y.coerceIn(0f, boardW),
                                )
                                val activeMoves = latestLegalMoves.filter { it.pieceId == draggable.id }
                                val hover = resolveDropTarget(clamped, liftOffset, cell, activeMoves, boardSize)
                                dragState = ActiveDragState(draggable, clamped, hover)
                                if (!change.pressed) {
                                    if (hover != null && activeMoves.any { it.toRow == hover.row && it.toCol == hover.col }) {
                                        snapPieceTarget = draggable.id to hover
                                        latestOnPieceDrop(draggable.id, hover.row, hover.col)
                                    }
                                    break
                                }
                            }
                        } finally {
                            dragState = null
                            latestOnDragActiveChange(false)
                        }
                    }
                },
        ) {
            val density = LocalDensity.current
            val boardPx = with(density) { maxWidth.toPx() }
            val cellPx = boardPx / boardSize
            val hoverSquare = dragState?.hoverSquare

            // Layer 1: Ornate Board tiles & move highlights
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = size.width / boardSize
                for (r in 0 until boardSize) {
                    for (c in 0 until boardSize) {
                        val isDark = CheckersEngine.isDarkSquare(r, c)
                        val baseColor = if (isDark) boardSkin.darkSquare else boardSkin.lightSquare
                        val topLeft = Offset(c * cell, r * cell)
                        drawRect(color = baseColor, topLeft = topLeft, size = Size(cell, cell))
                        drawOrnateSquareTexture(boardSkin.style, topLeft, cell, boardSkin.frameAccent, isDark, r, c, quality = quality)

                        val pos = SquarePos(r, c)
                        val activeTile = specialTiles.firstOrNull { !it.consumed && it.row == r && it.col == c }
                        if (activeTile != null) {
                            drawSpecialTile(
                                tile = activeTile,
                                topLeft = topLeft,
                                cell = cell,
                                pulse = pulse,
                                ambientPhase = ambientPhase,
                            )
                        }
                        if (pos in pendingJudgmentCoords) {
                            drawTelegraphReticle(
                                topLeft = topLeft,
                                cell = cell,
                                color = Color(0xFFFFD86B),
                                pulse = pulse,
                            )
                        }
                        if (pos == lastMoveFrom || pos == lastMoveTo) {
                            drawRect(
                                color = boardSkin.validMoveColor.copy(alpha = if (pos == lastMoveTo) 0.25f else 0.13f),
                                topLeft = topLeft,
                                size = Size(cell, cell),
                            )
                        }

                        // Subtle desktop mouse hover highlight (Play Games on PC)
                        if (dragState == null && pos == mouseHoverSquare && (pos in validDestinations || board.any { it.row == r && it.col == c && it.id in selectableIds })) {
                            drawRect(
                                color = boardSkin.validMoveColor.copy(alpha = 0.16f),
                                topLeft = topLeft,
                                size = Size(cell, cell),
                            )
                            drawRect(
                                color = Color.White.copy(alpha = 0.35f),
                                topLeft = Offset(topLeft.x + 1.5f, topLeft.y + 1.5f),
                                size = Size(cell - 3f, cell - 3f),
                                style = Stroke(width = 1.5.dp.toPx()),
                            )
                        }

                        val isValidDest = pos in validDestinations
                        val isHoveredValidDest = dragState != null && isValidDest && pos == hoverSquare

                        if (isHoveredValidDest) {
                            drawRect(
                                color = boardSkin.validMoveColor.copy(alpha = 0.36f),
                                topLeft = topLeft,
                                size = Size(cell, cell),
                            )
                            drawRect(
                                color = boardSkin.validMoveColor,
                                topLeft = Offset(topLeft.x + 2f, topLeft.y + 2f),
                                size = Size(cell - 4f, cell - 4f),
                                style = Stroke(width = 3.dp.toPx()),
                            )
                        }

                        if (isValidDest) {
                            val center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
                            val isJumpDest = legalMoves.any {
                                it.pieceId == activeHighlightPieceId && it.toRow == r && it.toCol == c && it.isCapture
                            }
                            if (isJumpDest) {
                                if (quality != GraphicsQuality.LOW) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            listOf(boardSkin.validMoveColor.copy(alpha = if (isHoveredValidDest) 0.55f else 0.34f * pulse), Color.Transparent),
                                            center = center,
                                            radius = cell * 0.44f,
                                        ),
                                        radius = cell * 0.44f,
                                        center = center,
                                    )
                                }
                                drawCircle(
                                    color = boardSkin.validMoveColor,
                                    radius = cell * 0.23f,
                                    center = center,
                                    style = Stroke(width = cell * 0.065f),
                                )
                                drawSparkleStar(center, cell * 0.11f * pulse, Color.White.copy(alpha = 0.85f))
                            } else {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(boardSkin.validMoveColor.copy(alpha = if (isHoveredValidDest) 0.96f else 0.78f * pulse), boardSkin.validMoveColor.copy(alpha = 0.15f)),
                                        center = center,
                                        radius = cell * if (isHoveredValidDest) 0.24f else 0.18f,
                                    ),
                                    radius = cell * if (isHoveredValidDest) 0.22f else 0.16f,
                                    center = center,
                                )
                            }
                        }
                    }
                }

                // 2.5D directional key-light & vignette depth across the board surface
                if (quality.enable25DDepth) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFF2D4).copy(alpha = 0.08f),
                                Color.Transparent,
                                Color(0xFF0A0D1A).copy(alpha = 0.20f),
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                        size = size,
                    )
                }
                if (quality != GraphicsQuality.LOW) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = if (quality.enable25DDepth) 0.30f else 0.26f)),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.width * 0.76f,
                        ),
                        size = size,
                    )
                }
            }

            // Layer 2: Accessibility semantics nodes for dark squares and any occupied/targeted light squares (e.g. Knight/Rook)
            val cellDp = maxWidth / boardSize
            for (r in 0 until boardSize) {
                for (c in 0 until boardSize) {
                    val pos = SquarePos(r, c)
                    val pieceHere = board.firstOrNull { it.row == r && it.col == c }
                    if (!CheckersEngine.isDarkSquare(r, c) && pieceHere == null && pos !in validDestinations) continue
                    val pieceDesc = when (pieceHere?.chessType) {
                        com.example.game.ChessPieceType.KNIGHT -> ", ${pieceHere.owner.name.lowercase()} knight"
                        com.example.game.ChessPieceType.ROOK -> ", ${pieceHere.owner.name.lowercase()} rook"
                        com.example.game.ChessPieceType.ASSASSIN -> ", ${pieceHere.owner.name.lowercase()} assassin"
                        else -> ""
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((c * cellPx).roundToInt(), (r * cellPx).roundToInt()) }
                            .size(cellDp)
                            .semantics { contentDescription = "Square row ${r + 1} column ${c + 1}$pieceDesc" },
                    )
                }
            }

            // Layer 3: Animated eye-candy piece sprites
            val pieceCellDp = maxWidth / boardSize
            val draggedId = dragState?.piece?.id
            for (piece in board) {
                key(piece.id) {
                    val rowAnim = remember { Animatable(piece.row.toFloat()) }
                    val colAnim = remember { Animatable(piece.col.toFloat()) }
                    LaunchedEffect(piece.row, piece.col) {
                        val pos = SquarePos(piece.row, piece.col)
                        if (snapPieceTarget == (piece.id to pos)) {
                            rowAnim.snapTo(piece.row.toFloat())
                            colAnim.snapTo(piece.col.toFloat())
                            snapPieceTarget = null
                        } else {
                            launch { rowAnim.animateTo(piece.row.toFloat(), spring(dampingRatio = 0.70f, stiffness = 350f)) }
                            launch { colAnim.animateTo(piece.col.toFloat(), spring(dampingRatio = 0.70f, stiffness = 350f)) }
                        }
                    }
                    val isBeingDragged = piece.id == draggedId
                    val isSelected = piece.id == selectedPieceId && !isBeingDragged
                    val isForcedCapture = piece.id in captureOrigins
                    val isSelectable = piece.id in selectableIds
                    val activeCue = talkingCue
                    val talkP = talkProgress.value
                    val talkingOwner = activeCue?.let {
                        if (it.speaker == RivalSpeaker.PLAYER) Player.RED else Player.DARK
                    }
                    val isTalkingPiece = activeCue != null &&
                        talkP < 0.995f &&
                        !isBeingDragged &&
                        if (activeCue.pieceId != null) {
                            piece.id == activeCue.pieceId
                        } else {
                            piece.owner == talkingOwner
                        }
                    val talkEnvelope = if (isTalkingPiece) {
                        ((talkP / 0.06f).coerceIn(0f, 1f) * ((1f - talkP) / 0.22f).coerceIn(0f, 1f))
                    } else {
                        0f
                    }
                    val talkBeat = if (isTalkingPiece) {
                        abs(sin(talkP * 6.5 * PI)).toFloat().pow(0.7f)
                    } else {
                        0f
                    }
                    val talkScaleBoost = 0.17f * talkEnvelope * talkBeat
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
                        label = "pieceScale",
                    )

                    val dimForForcedCapture = hasMandatoryCapture &&
                        !isSelectable &&
                        piece.owner == activeTurnOwner &&
                        !isBeingDragged
                    Canvas(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (colAnim.value * cellPx).roundToInt(),
                                    (rowAnim.value * cellPx).roundToInt(),
                                )
                            }
                            .size(pieceCellDp)
                            .graphicsLayer {
                                val effectiveScale = scale + talkScaleBoost
                                scaleX = effectiveScale
                                scaleY = effectiveScale
                                alpha = when {
                                    isBeingDragged -> 0.28f
                                    dimForForcedCapture && isSingleForcedMove -> 0.36f
                                    dimForForcedCapture -> 0.56f
                                    else -> 1f
                                }
                            },
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension * 0.37f

                        if (isSingleForcedMove && isSelectable && !isBeingDragged) {
                            val forcedGold = Color(0xFFFBBF24)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(forcedGold.copy(alpha = 0.54f * pulse), Color.Transparent),
                                    center = center,
                                    radius = radius * 1.56f,
                                ),
                                radius = radius * 1.56f,
                                center = center,
                            )
                            drawCircle(
                                color = forcedGold.copy(alpha = 0.96f),
                                radius = radius * 1.24f,
                                center = center,
                                style = Stroke(width = size.minDimension * 0.072f),
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.78f * pulse),
                                radius = radius * 1.38f,
                                center = center,
                                style = Stroke(width = size.minDimension * 0.028f),
                            )
                        } else if (isSelected) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(boardSkin.validMoveColor.copy(alpha = 0.42f), Color.Transparent),
                                    center = center,
                                    radius = radius * 1.42f,
                                ),
                                radius = radius * 1.42f,
                                center = center,
                            )
                            drawCircle(
                                color = boardSkin.validMoveColor.copy(alpha = 0.94f),
                                radius = radius * 1.19f,
                                center = center,
                                style = Stroke(width = size.minDimension * 0.065f),
                            )
                        } else if (isForcedCapture && !isBeingDragged) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(boardSkin.validMoveColor.copy(alpha = 0.30f * pulse), Color.Transparent),
                                    center = center,
                                    radius = radius * 1.42f,
                                ),
                                radius = radius * 1.42f,
                                center = center,
                            )
                            drawCircle(
                                color = boardSkin.validMoveColor.copy(alpha = 0.88f * pulse),
                                radius = radius * 1.20f,
                                center = center,
                                style = Stroke(width = size.minDimension * 0.062f),
                            )
                            drawCircle(
                                color = Color(0xFFFBBF24).copy(alpha = 0.55f * pulse),
                                radius = radius * 1.32f,
                                center = center,
                                style = Stroke(width = size.minDimension * 0.025f),
                            )
                        } else if (isSelectable && piece.owner == Player.RED && !isBeingDragged) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.16f),
                                radius = radius * 1.10f,
                                center = center,
                                style = Stroke(width = size.minDimension * 0.025f),
                            )
                        }

                        if (isTalkingPiece && activeCue != null) {
                            val primary = if (activeCue.speaker == RivalSpeaker.PLAYER) {
                                Color(0xFFFF2E93)
                            } else {
                                Color(0xFFC259FF)
                            }
                            val accent = if (activeCue.speaker == RivalSpeaker.PLAYER) {
                                Color(0xFFFF85C2)
                            } else {
                                Color(0xFFFF4DA6)
                            }
                            // Pulsing radial aura behind the speaking piece
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(
                                        accent.copy(alpha = (0.35f + 0.45f * talkBeat) * talkEnvelope),
                                        primary.copy(alpha = 0.24f * talkEnvelope),
                                        Color.Transparent,
                                    ),
                                    center = center,
                                    radius = radius * (1.42f + 0.28f * talkBeat),
                                ),
                                radius = radius * (1.42f + 0.28f * talkBeat),
                                center = center,
                            )
                            // Two staggered expanding heartbeat pulse rings
                            for (ringIdx in 0..1) {
                                val ringPhase = (talkP * 3.2f + ringIdx * 0.5f) % 1f
                                val ringAlpha = (1f - ringPhase).pow(1.4f) * talkEnvelope * 0.92f
                                drawCircle(
                                    color = (if (ringIdx == 0) primary else accent).copy(alpha = ringAlpha),
                                    radius = radius * (1.02f + ringPhase * 0.96f),
                                    center = center,
                                    style = Stroke(width = size.minDimension * (0.068f * (1f - ringPhase * 0.45f))),
                                )
                            }
                        }

                        if (isLocalPvp) {
                            val pieceCombo = if (piece.owner == Player.RED) combo else darkCombo
                            if (pieceCombo > 0) {
                                drawComboPieceReaction(
                                    center = center,
                                    radius = radius,
                                    combo = pieceCombo,
                                    skin = if (piece.owner == Player.RED) comboSkin else darkComboSkin,
                                    animPhase = ambientPhase,
                                    isPlayerPiece = true,
                                    quality = quality,
                                )
                            }
                        } else if (combo > 0) {
                            drawComboPieceReaction(
                                center = center,
                                radius = radius,
                                combo = combo,
                                skin = comboSkin,
                                animPhase = ambientPhase,
                                isPlayerPiece = piece.owner == Player.RED,
                                quality = quality,
                            )
                        }

                        drawStyledCheckerPiece(
                            center = center,
                            radius = radius,
                            piece = piece,
                            pieceSkin = pieceSkin,
                            animPhase = ambientPhase,
                            quality = quality,
                        )

                        // Crisp flash sheen over the speaking piece on every voice beat
                        if (isTalkingPiece && activeCue != null) {
                            val flashTint = if (activeCue.speaker == RivalSpeaker.PLAYER) {
                                Color(0xFFFFE6F5)
                            } else {
                                Color(0xFFF3D4FF)
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(
                                        flashTint.copy(alpha = 0.52f * talkBeat * talkEnvelope),
                                        flashTint.copy(alpha = 0.14f * talkBeat * talkEnvelope),
                                        Color.Transparent,
                                    ),
                                    center = center,
                                    radius = radius * 1.05f,
                                ),
                                radius = radius * 1.05f,
                                center = center,
                            )
                        }
                    }
                }
            }

            // Layer 3b: Single forced-capture trajectory arrow & crimson target reticle
            if (singleForcedMove != null && dragState == null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val fromCenter = Offset(
                        (singleForcedMove.fromCol + 0.5f) * cellPx,
                        (singleForcedMove.fromRow + 0.5f) * cellPx,
                    )
                    val toCenter = Offset(
                        (singleForcedMove.toCol + 0.5f) * cellPx,
                        (singleForcedMove.toRow + 0.5f) * cellPx,
                    )
                    val forcedGold = Color(0xFFFBBF24)
                    val targetCrimson = Color(0xFFF43F5E)

                    // Highlight captured enemy square with pulsing crimson target ring & X
                    val capR = singleForcedMove.capturedRow
                    val capC = singleForcedMove.capturedCol
                    if (capR != null && capC != null) {
                        val capCenter = Offset((capC + 0.5f) * cellPx, (capR + 0.5f) * cellPx)
                        drawCircle(
                            color = targetCrimson.copy(alpha = 0.28f * pulse),
                            radius = cellPx * 0.44f,
                            center = capCenter,
                        )
                        drawCircle(
                            color = targetCrimson.copy(alpha = 0.92f),
                            radius = cellPx * 0.40f,
                            center = capCenter,
                            style = Stroke(width = cellPx * 0.055f),
                        )
                        val xSpan = cellPx * 0.18f
                        drawLine(
                            color = Color.White.copy(alpha = 0.90f),
                            start = Offset(capCenter.x - xSpan, capCenter.y - xSpan),
                            end = Offset(capCenter.x + xSpan, capCenter.y + xSpan),
                            strokeWidth = cellPx * 0.055f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.90f),
                            start = Offset(capCenter.x + xSpan, capCenter.y - xSpan),
                            end = Offset(capCenter.x - xSpan, capCenter.y + xSpan),
                            strokeWidth = cellPx * 0.055f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Trajectory line & directional arrowhead toward the only legal destination
                    val dx = toCenter.x - fromCenter.x
                    val dy = toCenter.y - fromCenter.y
                    val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val ux = dx / dist
                    val uy = dy / dist
                    val lineStart = Offset(fromCenter.x + ux * cellPx * 0.30f, fromCenter.y + uy * cellPx * 0.30f)
                    val lineEnd = Offset(toCenter.x - ux * cellPx * 0.24f, toCenter.y - uy * cellPx * 0.24f)

                    drawLine(
                        color = Color.Black.copy(alpha = 0.48f),
                        start = lineStart,
                        end = lineEnd,
                        strokeWidth = cellPx * 0.105f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = forcedGold.copy(alpha = 0.92f * pulse),
                        start = lineStart,
                        end = lineEnd,
                        strokeWidth = cellPx * 0.062f,
                        cap = StrokeCap.Round,
                    )
                    val headLen = cellPx * 0.20f
                    val px = -uy
                    val py = ux
                    val arrowTip = Offset(toCenter.x - ux * cellPx * 0.14f, toCenter.y - uy * cellPx * 0.14f)
                    val arrowPath = Path().apply {
                        moveTo(arrowTip.x, arrowTip.y)
                        lineTo(arrowTip.x - ux * headLen + px * headLen * 0.60f, arrowTip.y - uy * headLen + py * headLen * 0.60f)
                        lineTo(arrowTip.x - ux * headLen - px * headLen * 0.60f, arrowTip.y - uy * headLen - py * headLen * 0.60f)
                        close()
                    }
                    drawPath(arrowPath, color = forcedGold.copy(alpha = 0.96f))

                    // High-contrast pulsing landing target ring
                    drawCircle(
                        color = forcedGold.copy(alpha = 0.95f),
                        radius = cellPx * (0.28f + 0.04f * (pulse - 0.8f)),
                        center = toCenter,
                        style = Stroke(width = cellPx * 0.068f),
                    )
                }
            }

            // Layer 4: Ability trigger special effects + floating callouts
            for (effect in activeEffects) {
                key(effect.id) {
                    AbilityEffectOverlay(
                        effect = effect,
                        cellPx = cellPx,
                        cellDp = pieceCellDp,
                    )
                }
            }

            // Layer 5: Floating lifted piece during tap-and-drag
            dragState?.let { active ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = cellPx * 0.37f * 1.22f
                    val liftOffset = cellPx * 0.14f
                    val rawCenter = Offset(
                        x = active.pointerPx.x.coerceIn(radius * 0.35f, size.width - radius * 0.35f),
                        y = (active.pointerPx.y - liftOffset).coerceIn(radius * 0.35f, size.height - radius * 0.35f),
                    )
                    val drawCenter = active.hoverSquare?.takeIf { it in validDestinations }?.let { dest ->
                        val targetCenter = Offset((dest.col + 0.5f) * cellPx, (dest.row + 0.5f) * cellPx)
                        // Subtle magnetic pull toward valid destination so release feels crisp & unmistakable
                        Offset(
                            x = rawCenter.x * 0.65f + targetCenter.x * 0.35f,
                            y = rawCenter.y * 0.65f + targetCenter.y * 0.35f,
                        )
                    } ?: rawCenter
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent),
                            center = Offset(drawCenter.x, drawCenter.y + radius * 0.24f),
                            radius = radius * 1.18f,
                        ),
                        radius = radius * 1.18f,
                        center = Offset(drawCenter.x, drawCenter.y + radius * 0.24f),
                    )
                    drawCircle(
                        color = boardSkin.validMoveColor.copy(alpha = if (active.hoverSquare in validDestinations) 1f else 0.85f),
                        radius = radius * 1.18f,
                        center = drawCenter,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    drawStyledCheckerPiece(
                        center = drawCenter,
                        radius = radius,
                        piece = active.piece,
                        pieceSkin = pieceSkin,
                        animPhase = ambientPhase,
                        quality = quality,
                        liftFactor = 1f,
                    )
                }
            }

            // Layer 6: Subtle edge bloom flash on major ability triggers
            if (flashAlpha.value > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, flashColor.copy(alpha = flashAlpha.value)),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.width * 0.72f,
                        ),
                        size = size,
                    )
                }
            }
            // Layer 6b: Center-board eye-candy combo pop-up burst (non-blocking)
            val burstIsDark = isLocalPvp && activeComboOwner == Player.DARK && darkCombo > 0
            val burstCombo = if (burstIsDark) darkCombo else combo
            val burstSkin = if (burstIsDark) darkComboSkin else comboSkin
            val burstPulseRaw = if (burstIsDark) darkComboPulseKey else comboPulseKey
            val burstPulseKey = if (burstPulseRaw > 0) {
                (if (burstIsDark) 1_000_000 else 0) + burstPulseRaw
            } else 0
            val burstScore = if (burstIsDark) darkLastComboBonusScore else lastComboBonusScore
            val burstCoins = if (burstIsDark) darkLastComboBonusCoins else lastComboBonusCoins
            val burstTag = if (isLocalPvp) (if (burstIsDark) "P2" else "P1") else null
            ComboCenterBurstOverlay(
                combo = burstCombo,
                bonusScore = burstScore,
                bonusCoins = burstCoins,
                pulseKey = burstPulseKey,
                skin = burstSkin,
                playerTag = burstTag,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Layer 7: Living frame + board overlay (growing vines, forest insects, lightning & embers)
        if (boardSkin.isAnimated && quality.enableLivingOverlays) {
            AnimatedBoardThemeOverlay(
                style = boardSkin.style,
                livingPhase = livingPhase,
                ambientPhase = ambientPhase,
                modifier = Modifier.matchParentSize(),
                isMiniPreview = false,
                quality = quality,
            )
        }
        }
        }

        // Layer 8: Unclipped combo-reactive outer board flames / lightning / vines / glow
        val frameIsDark = isLocalPvp && ((activeComboOwner == Player.DARK && darkCombo > 0) || (combo <= 0 && darkCombo > 0))
        val frameCombo = if (frameIsDark) darkCombo else combo
        val frameSkin = if (frameIsDark) darkComboSkin else comboSkin
        if (frameCombo > 0) {
            ComboOuterFrameOverlay(
                combo = frameCombo,
                skin = frameSkin,
                ambientPhase = ambientPhase,
                frameInsetPx = 0f,
                modifier = Modifier.matchParentSize(),
            )
        }

        // Layer 9: Unclipped live hearts spewing out of the talking Yandere Heart piece
        val activeTalkCue = talkingCue
        val activeTalkProgress = talkProgress.value
        if (activeTalkCue != null && activeTalkProgress < 0.995f) {
            val targetOwner = if (activeTalkCue.speaker == RivalSpeaker.PLAYER) Player.RED else Player.DARK
            val heartAnchors = remember(activeTalkCue.id, board) {
                val exact = activeTalkCue.pieceId?.let { id -> board.firstOrNull { it.id == id } }
                if (exact != null) {
                    listOf(exact)
                } else {
                    // For unlock/general cues with no single pieceId, highlight up to 3 kings/front pieces
                    board.filter { it.owner == targetOwner }
                        .sortedByDescending { (if (it.isKing) 100 else 0) + (if (targetOwner == Player.RED) ((boardSize - 1) - it.row) else it.row) }
                        .take(3)
                }
            }
            if (heartAnchors.isNotEmpty()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val frameInset = 10.dp.toPx()
                    val boardSide = (size.width - frameInset * 2f).coerceAtLeast(1f)
                    val cell = boardSide / boardSize
                    val baseHeartCount = if (heartAnchors.size == 1) 20 else 9
                    val heartCount = (baseHeartCount * quality.particleScale).roundToInt().coerceAtLeast(6)
                    for (anchor in heartAnchors) {
                        val origin = Offset(
                            x = frameInset + (anchor.col + 0.5f) * cell,
                            y = frameInset + (anchor.row + 0.5f) * cell,
                        )
                        drawTalkingHeartFountain(
                            origin = origin,
                            cellPx = cell,
                            progress = activeTalkProgress,
                            speaker = activeTalkCue.speaker,
                            seed = (activeTalkCue.id xor (anchor.id.toLong() * 2654435761L)).toInt(),
                            heartCount = heartCount,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawTalkingHeartFountain(
    origin: Offset,
    cellPx: Float,
    progress: Float,
    speaker: RivalSpeaker,
    seed: Int,
    heartCount: Int,
) {
    val palette = if (speaker == RivalSpeaker.PLAYER) {
        listOf(Color(0xFFFF2E93), Color(0xFFFF85C2), Color(0xFFFFE6F5))
    } else {
        listOf(Color(0xFFC259FF), Color(0xFFFF4DA6), Color(0xFFF1CCFF))
    }

    for (i in 0 until heartCount) {
        val hash = ((seed * 31 + i * 1103515245 + 12345) ushr 16) and 0x7FFF
        val randA = (hash % 1000) / 1000f
        val hashB = ((hash * 7 + i * 97 + 53) and 0x7FFF)
        val randB = (hashB % 1000) / 1000f
        val hashC = ((hashB * 13 + i * 41 + 19) and 0x7FFF)
        val randC = (hashC % 1000) / 1000f

        val birth = (i.toFloat() / heartCount.toFloat()) * 0.56f
        val lifeDuration = 0.42f + randA * 0.14f
        val rawLife = (progress - birth) / lifeDuration
        if (rawLife <= 0f || rawLife >= 1f) continue

        val easeOut = 1f - (1f - rawLife) * (1f - rawLife)
        // Fan upward/outward centered straight up (-PI/2) so hearts visibly spew out of the piece
        val spreadAngle = -PI.toFloat() / 2f + (randB - 0.5f) * 2.15f
        val maxDist = cellPx * (1.25f + randC * 1.55f)
        val dist = easeOut * maxDist
        val sway = sin(rawLife * (4.2f + randA * 2.8f) * PI.toFloat() + randB * 6.28f) * cellPx * 0.18f * rawLife

        val pos = Offset(
            x = origin.x + cos(spreadAngle) * dist + sway,
            y = origin.y + sin(spreadAngle) * dist - cellPx * 0.25f * rawLife * rawLife,
        )

        val popIn = when {
            rawLife < 0.14f -> (rawLife / 0.14f) * 1.18f
            rawLife < 0.24f -> 1.18f - ((rawLife - 0.14f) / 0.10f) * 0.18f
            else -> 1f
        }
        val fadeOut = ((1f - rawLife) / 0.30f).coerceIn(0f, 1f)
        val scale = popIn * (0.65f + 0.35f * fadeOut)
        val heartRadius = cellPx * (0.14f + randA * 0.10f) * scale
        if (heartRadius < 1f) continue

        val mainColor = palette[i % palette.size]
        val rimColor = palette[(i + 1) % palette.size]
        val tiltDeg = (randB - 0.5f) * 32f + sin(rawLife * 6.5f + i) * 14f

        // Soft glowing aura behind each flying heart
        drawCircle(
            brush = Brush.radialGradient(
                listOf(mainColor.copy(alpha = 0.48f * fadeOut), Color.Transparent),
                center = pos,
                radius = heartRadius * 2.2f,
            ),
            radius = heartRadius * 2.2f,
            center = pos,
        )

        rotate(degrees = tiltDeg, pivot = pos) {
            drawGlossyHeart(
                center = pos,
                radius = heartRadius,
                fillColor = mainColor.copy(alpha = 0.94f * fadeOut),
                rimColor = rimColor.copy(alpha = 0.96f * fadeOut),
                highlightAlpha = 0.85f * fadeOut,
            )
        }

        // Occasional fluttering anime sparkle next to every third heart
        if (i % 3 == 0) {
            val sparklePos = Offset(
                x = pos.x + heartRadius * 1.2f * (if (i % 2 == 0) 1f else -1f),
                y = pos.y - heartRadius * 0.85f,
            )
            drawSparkleStar(
                center = sparklePos,
                size = heartRadius * 0.46f,
                color = Color.White.copy(alpha = 0.88f * fadeOut),
            )
        }
    }
}

private fun DrawScope.drawGlossyHeart(
    center: Offset,
    radius: Float,
    fillColor: Color,
    rimColor: Color,
    highlightAlpha: Float,
) {
    val w = radius * 1.18f
    val h = radius * 1.12f
    val path = Path().apply {
        moveTo(center.x, center.y + h * 0.88f)
        cubicTo(
            center.x - w * 1.32f,
            center.y + h * 0.14f,
            center.x - w * 1.18f,
            center.y - h * 0.96f,
            center.x,
            center.y - h * 0.28f,
        )
        cubicTo(
            center.x + w * 1.18f,
            center.y - h * 0.96f,
            center.x + w * 1.32f,
            center.y + h * 0.14f,
            center.x,
            center.y + h * 0.88f,
        )
        close()
    }
    drawPath(path, color = fillColor)
    drawPath(path, color = rimColor, style = Stroke(width = (radius * 0.14f).coerceAtLeast(1f)))
    // Specular bubble sheen dot on the upper-left lobe
    drawCircle(
        color = Color.White.copy(alpha = highlightAlpha),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.36f, center.y - radius * 0.22f),
    )
}

private fun squareAt(position: Offset, cellPx: Float, boardSize: Int): SquarePos? {
    val row = (position.y / cellPx).toInt()
    val col = (position.x / cellPx).toInt()
    return if (CheckersEngine.inBounds(row, col, boardSize)) SquarePos(row, col) else null
}

/**
 * Resolves the intended drop/hover square during drag:
 * 1) Prefers the lifted piece's visual center if it sits over a legal destination.
 * 2) Falls back to the raw pointer square if that is a legal destination.
 * 3) Applies a magnetic snap if the piece center is within 0.65 cells of a legal destination.
 */
private fun resolveDropTarget(
    pointerPx: Offset,
    liftOffsetPx: Float,
    cellPx: Float,
    pieceLegalMoves: List<CheckerMove>,
    boardSize: Int,
): SquarePos? {
    val visualCenter = Offset(pointerPx.x, (pointerPx.y - liftOffsetPx).coerceAtLeast(0f))
    val visualSquare = squareAt(visualCenter, cellPx, boardSize)
    if (visualSquare != null && pieceLegalMoves.any { it.toRow == visualSquare.row && it.toCol == visualSquare.col }) {
        return visualSquare
    }
    val pointerSquare = squareAt(pointerPx, cellPx, boardSize)
    if (pointerSquare != null && pieceLegalMoves.any { it.toRow == pointerSquare.row && it.toCol == pointerSquare.col }) {
        return pointerSquare
    }
    val maxSnapDist = cellPx * 0.65f
    var closest: SquarePos? = null
    var closestDist = maxSnapDist
    for (move in pieceLegalMoves) {
        val centerX = (move.toCol + 0.5f) * cellPx
        val centerY = (move.toRow + 0.5f) * cellPx
        val dist = hypot(visualCenter.x - centerX, visualCenter.y - centerY)
        if (dist <= closestDist) {
            closestDist = dist
            closest = SquarePos(move.toRow, move.toCol)
        }
    }
    return closest ?: visualSquare
}

private fun DrawScope.drawSpecialTile(
    tile: SpecialTile,
    topLeft: Offset,
    cell: Float,
    pulse: Float,
    ambientPhase: Float,
) {
    val center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
    val pad = cell * 0.08f
    val innerSize = Size(cell - pad * 2f, cell - pad * 2f)
    val innerTopLeft = Offset(topLeft.x + pad, topLeft.y + pad)

    if (tile.warningTurns > 0) {
        drawTelegraphReticle(
            topLeft = topLeft,
            cell = cell,
            color = if (tile.type == SpecialTileType.LAVA) Color(0xFFFF6B35) else Color(0xFFFFD86B),
            pulse = pulse,
        )
        return
    }

    when (tile.type) {
        SpecialTileType.LAVA -> {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFF8C24).copy(alpha = 0.58f + 0.18f * pulse),
                        Color(0xFFC8280B).copy(alpha = 0.52f),
                        Color(0xFF420A04).copy(alpha = 0.42f),
                    ),
                    center = center,
                    radius = cell * 0.56f,
                ),
                topLeft = topLeft,
                size = Size(cell, cell),
            )
            val strokeW = (cell * 0.045f).coerceAtLeast(1.8f)
            drawRect(
                color = Color(0xFFFF7A3D).copy(alpha = 0.65f + 0.25f * pulse),
                topLeft = innerTopLeft,
                size = innerSize,
                style = Stroke(width = strokeW),
            )
            val crack = Path().apply {
                moveTo(center.x - cell * 0.28f, center.y - cell * 0.12f)
                lineTo(center.x - cell * 0.06f, center.y + cell * 0.04f)
                lineTo(center.x + cell * 0.08f, center.y - cell * 0.10f)
                lineTo(center.x + cell * 0.26f, center.y + cell * 0.14f)
            }
            drawPath(
                path = crack,
                color = Color(0xFFFFD27D).copy(alpha = 0.68f + 0.25f * pulse),
                style = Stroke(width = strokeW * 0.9f),
            )
        }
        SpecialTileType.RUNE_AEGIS -> {
            val glow = Color(0xFF60A5FA)
            drawCircle(
                color = glow.copy(alpha = 0.18f + 0.12f * pulse),
                radius = cell * 0.40f,
                center = center,
            )
            val diamond = Path().apply {
                moveTo(center.x, center.y - cell * 0.30f)
                lineTo(center.x + cell * 0.24f, center.y)
                lineTo(center.x, center.y + cell * 0.30f)
                lineTo(center.x - cell * 0.24f, center.y)
                close()
            }
            drawPath(diamond, color = glow.copy(alpha = 0.28f))
            drawPath(diamond, color = Color(0xFFBFDBFE).copy(alpha = 0.85f), style = Stroke(width = (cell * 0.045f).coerceAtLeast(1.8f)))
            drawCircle(color = Color(0xFFDBEAFE), radius = cell * 0.09f, center = center)
        }
        SpecialTileType.RUNE_CROWN -> {
            val gold = Color(0xFFFFD86B)
            drawCircle(
                color = gold.copy(alpha = 0.22f + 0.14f * pulse),
                radius = cell * 0.42f,
                center = center,
            )
            val crown = Path().apply {
                moveTo(center.x - cell * 0.24f, center.y + cell * 0.14f)
                lineTo(center.x - cell * 0.22f, center.y - cell * 0.12f)
                lineTo(center.x - cell * 0.08f, center.y + cell * 0.01f)
                lineTo(center.x, center.y - cell * 0.20f)
                lineTo(center.x + cell * 0.08f, center.y + cell * 0.01f)
                lineTo(center.x + cell * 0.22f, center.y - cell * 0.12f)
                lineTo(center.x + cell * 0.24f, center.y + cell * 0.14f)
                close()
            }
            drawPath(crown, color = gold.copy(alpha = 0.45f))
            drawPath(crown, color = Color(0xFFFFF1B8), style = Stroke(width = (cell * 0.04f).coerceAtLeast(1.6f)))
        }
        SpecialTileType.RUNE_SOVEREIGN -> {
            val cyan = Color(0xFF4CF0FF)
            drawCircle(
                color = cyan.copy(alpha = 0.20f + 0.16f * pulse),
                radius = cell * 0.42f,
                center = center,
            )
            val bolt = Path().apply {
                moveTo(center.x + cell * 0.06f, center.y - cell * 0.28f)
                lineTo(center.x - cell * 0.14f, center.y + cell * 0.02f)
                lineTo(center.x + cell * 0.02f, center.y + cell * 0.02f)
                lineTo(center.x - cell * 0.06f, center.y + cell * 0.28f)
                lineTo(center.x + cell * 0.16f, center.y - cell * 0.03f)
                lineTo(center.x - cell * 0.01f, center.y - cell * 0.03f)
                close()
            }
            drawPath(bolt, color = cyan.copy(alpha = 0.78f))
            drawPath(bolt, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = (cell * 0.03f).coerceAtLeast(1.2f)))
        }
        SpecialTileType.PORTAL -> {
            val primary = when (tile.pairId) {
                2 -> Color(0xFFFB7185)
                3 -> Color(0xFF67E8F9)
                else -> Color(0xFFC084FC)
            }
            val secondary = when (tile.pairId) {
                2 -> Color(0xFFFFD86B)
                3 -> Color(0xFFFFD86B)
                else -> Color(0xFF67E8F9)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.48f), primary.copy(alpha = 0.36f), Color.Transparent),
                    center = center,
                    radius = cell * 0.46f,
                ),
                radius = cell * 0.46f,
                center = center,
            )
            rotate(degrees = ambientPhase * 360f, pivot = center) {
                drawCircle(
                    color = primary.copy(alpha = 0.9f),
                    radius = cell * 0.30f,
                    center = center,
                    style = Stroke(width = (cell * 0.055f).coerceAtLeast(2.2f)),
                )
                drawArc(
                    color = secondary.copy(alpha = 0.92f),
                    startAngle = 0f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(center.x - cell * 0.20f, center.y - cell * 0.20f),
                    size = Size(cell * 0.40f, cell * 0.40f),
                    style = Stroke(width = (cell * 0.045f).coerceAtLeast(1.8f)),
                )
            }
        }
    }
}

private fun DrawScope.drawTelegraphReticle(
    topLeft: Offset,
    cell: Float,
    color: Color,
    pulse: Float,
) {
    val center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
    val strokeW = (cell * 0.055f).coerceAtLeast(2.2f)
    drawRect(
        color = color.copy(alpha = 0.14f + 0.18f * pulse),
        topLeft = topLeft,
        size = Size(cell, cell),
    )
    drawCircle(
        color = color.copy(alpha = 0.55f + 0.40f * pulse),
        radius = cell * (0.28f + 0.07f * pulse),
        center = center,
        style = Stroke(width = strokeW),
    )
    drawCircle(
        color = color.copy(alpha = 0.85f),
        radius = cell * 0.07f,
        center = center,
    )
}

