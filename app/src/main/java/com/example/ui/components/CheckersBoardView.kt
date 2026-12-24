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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
import com.example.game.SquarePos
import kotlin.math.PI
import kotlin.math.hypot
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
    onSquareTap: (row: Int, col: Int) -> Unit,
    onPieceDragStart: (pieceId: Int) -> Unit = {},
    onPieceDrop: (pieceId: Int, toRow: Int, toCol: Int) -> Unit = { _, _, _ -> },
    onDragActiveChange: (Boolean) -> Unit = {},
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeCounter) {
        if (shakeCounter > 0) {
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
        if (latestBigEffect != null) {
            flashColor = latestBigEffect.color
            flashAlpha.snapTo(0.28f)
            flashAlpha.animateTo(0f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "boardPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseVal",
    )
    // Continuous ambient phase (0..1) driving shimmering shields, orbiting pyre embers, sparkles & candlelight
    val ambientPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ambientPhase",
    )
    // Longer 11-second living cycle driving periodic forest beetles, lightning strikes & ember-moths
    val livingPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "livingPhase",
    )

    var dragState by remember { mutableStateOf<ActiveDragState?>(null) }
    var snapPieceTarget by remember { mutableStateOf<Pair<Int, SquarePos>?>(null) }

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

    val latestBoard by rememberUpdatedState(board)
    val latestLegalMoves by rememberUpdatedState(legalMoves)
    val latestSelectableIds by rememberUpdatedState(selectableIds)
    val latestOnSquareTap by rememberUpdatedState(onSquareTap)
    val latestOnDragStart by rememberUpdatedState(onPieceDragStart)
    val latestOnPieceDrop by rememberUpdatedState(onPieceDrop)
    val latestOnDragActiveChange by rememberUpdatedState(onDragActiveChange)

    val framePaddingDp = 6.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeOffset.value }
            .padding(framePaddingDp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(24.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(boardSkin.frameColor)
                .border(1.5.dp, boardSkin.frameAccent.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                .padding(10.dp)
                .testTag("checkers_board"),
        ) {
        // Gothic corner diamond finials + warm flickering candlelight glow
        Canvas(modifier = Modifier.matchParentSize()) {
            val stud = 5.dp.toPx()
            val inset = 2.dp.toPx()
            val flicker = 0.55f + 0.25f * sin(ambientPhase * 4f * PI).toFloat()
            val corners = listOf(
                Offset(inset, inset),
                Offset(size.width - inset, inset),
                Offset(inset, size.height - inset),
                Offset(size.width - inset, size.height - inset),
            )
            for (pt in corners) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(boardSkin.frameAccent.copy(alpha = 0.28f * flicker), Color.Transparent),
                        center = pt,
                        radius = 22.dp.toPx(),
                    ),
                    radius = 22.dp.toPx(),
                    center = pt,
                )
                val diamond = Path().apply {
                    moveTo(pt.x, pt.y - stud)
                    lineTo(pt.x + stud, pt.y)
                    lineTo(pt.x, pt.y + stud)
                    lineTo(pt.x - stud, pt.y)
                    close()
                }
                drawPath(diamond, color = boardSkin.frameAccent.copy(alpha = 0.92f))
                drawCircle(Color.White.copy(alpha = 0.55f), 1.3.dp.toPx(), pt)
            }
            // Inner gilt filigree frame hairline
            drawRoundRect(
                color = boardSkin.frameAccent.copy(alpha = 0.34f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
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
                .pointerInput(Unit) {
                    val holdTimeoutMs = 105L
                    val slopPx = viewConfiguration.touchSlop
                    val dragStartThreshold = (slopPx * 0.25f).coerceAtLeast(4f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val boardW = size.width.toFloat().coerceAtLeast(1f)
                        val cell = boardW / CheckersEngine.BOARD_SIZE
                        val liftOffset = cell * 0.14f
                        val startRow = (down.position.y / cell).toInt()
                        val startCol = (down.position.x / cell).toInt()
                        if (!CheckersEngine.inBounds(startRow, startCol)) return@awaitEachGesture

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
                            val hover = resolveDropTarget(clamped, liftOffset, cell, pieceLegalMoves)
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
                                val hover = resolveDropTarget(clamped, liftOffset, cell, activeMoves)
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
            val cellPx = boardPx / CheckersEngine.BOARD_SIZE
            val hoverSquare = dragState?.hoverSquare

            // Layer 1: Ornate Board tiles & move highlights
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = size.width / CheckersEngine.BOARD_SIZE
                for (r in 0 until CheckersEngine.BOARD_SIZE) {
                    for (c in 0 until CheckersEngine.BOARD_SIZE) {
                        val isDark = CheckersEngine.isDarkSquare(r, c)
                        val baseColor = if (isDark) boardSkin.darkSquare else boardSkin.lightSquare
                        val topLeft = Offset(c * cell, r * cell)
                        drawRect(color = baseColor, topLeft = topLeft, size = Size(cell, cell))
                        drawOrnateSquareTexture(boardSkin.style, topLeft, cell, boardSkin.frameAccent, isDark, r, c)

                        val pos = SquarePos(r, c)
                        if (pos == lastMoveFrom || pos == lastMoveTo) {
                            drawRect(
                                color = boardSkin.validMoveColor.copy(alpha = if (pos == lastMoveTo) 0.25f else 0.13f),
                                topLeft = topLeft,
                                size = Size(cell, cell),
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
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(boardSkin.validMoveColor.copy(alpha = if (isHoveredValidDest) 0.55f else 0.34f * pulse), Color.Transparent),
                                        center = center,
                                        radius = cell * 0.44f,
                                    ),
                                    radius = cell * 0.44f,
                                    center = center,
                                )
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

                // Subtle vignette depth across the board surface
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.26f)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.76f,
                    ),
                    size = size,
                )
            }

            // Layer 2: Accessibility semantics nodes for dark squares
            val cellDp = maxWidth / CheckersEngine.BOARD_SIZE
            for (r in 0 until CheckersEngine.BOARD_SIZE) {
                for (c in 0 until CheckersEngine.BOARD_SIZE) {
                    if (!CheckersEngine.isDarkSquare(r, c)) continue
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((c * cellPx).roundToInt(), (r * cellPx).roundToInt()) }
                            .size(cellDp)
                            .semantics { contentDescription = "Square row ${r + 1} column ${c + 1}" },
                    )
                }
            }

            // Layer 3: Animated eye-candy piece sprites
            val pieceCellDp = maxWidth / CheckersEngine.BOARD_SIZE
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
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
                        label = "pieceScale",
                    )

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
                                scaleX = scale
                                scaleY = scale
                                alpha = if (isBeingDragged) 0.28f else 1f
                            },
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension * 0.37f

                        if (isSelected) {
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
                                color = boardSkin.validMoveColor.copy(alpha = 0.78f * pulse),
                                radius = radius * 1.18f,
                                center = center,
                                style = Stroke(width = size.minDimension * 0.055f),
                            )
                        } else if (isSelectable && piece.owner == Player.RED && !isBeingDragged) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.16f),
                                radius = radius * 1.10f,
                                center = center,
                                style = Stroke(width = size.minDimension * 0.025f),
                            )
                        }

                        if (combo > 0) {
                            drawComboPieceReaction(
                                center = center,
                                radius = radius,
                                combo = combo,
                                skin = comboSkin,
                                animPhase = ambientPhase,
                                isPlayerPiece = piece.owner == Player.RED,
                            )
                        }

                        drawStyledCheckerPiece(
                            center = center,
                            radius = radius,
                            piece = piece,
                            pieceSkin = pieceSkin,
                            animPhase = ambientPhase,
                        )
                    }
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
            ComboCenterBurstOverlay(
                combo = combo,
                bonusScore = lastComboBonusScore,
                bonusCoins = lastComboBonusCoins,
                pulseKey = comboPulseKey,
                skin = comboSkin,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Layer 7: Living frame + board overlay (growing vines, forest insects, lightning & embers)
        if (boardSkin.isAnimated) {
            AnimatedBoardThemeOverlay(
                style = boardSkin.style,
                livingPhase = livingPhase,
                ambientPhase = ambientPhase,
                modifier = Modifier.matchParentSize(),
                isMiniPreview = false,
            )
        }
        }

        // Layer 8: Unclipped combo-reactive outer board flames / lightning / vines / glow
        if (combo > 0) {
            ComboOuterFrameOverlay(
                combo = combo,
                skin = comboSkin,
                ambientPhase = ambientPhase,
                frameInsetPx = 0f,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

private fun squareAt(position: Offset, cellPx: Float): SquarePos? {
    val row = (position.y / cellPx).toInt()
    val col = (position.x / cellPx).toInt()
    return if (CheckersEngine.inBounds(row, col)) SquarePos(row, col) else null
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
): SquarePos? {
    val visualCenter = Offset(pointerPx.x, (pointerPx.y - liftOffsetPx).coerceAtLeast(0f))
    val visualSquare = squareAt(visualCenter, cellPx)
    if (visualSquare != null && pieceLegalMoves.any { it.toRow == visualSquare.row && it.toCol == visualSquare.col }) {
        return visualSquare
    }
    val pointerSquare = squareAt(pointerPx, cellPx)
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
