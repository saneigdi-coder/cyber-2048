package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AnimationSpeed
import com.example.game.Cyber2048Engine
import com.example.game.Direction
import com.example.game.Tile
import com.example.ui.theme.CyberAbyss
import com.example.ui.theme.CyberBorderMuted
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberSlotEmpty
import com.example.ui.theme.CyberTilePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.OrbitronFontFamily
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

private val SlideEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

fun Modifier.cyberSwipeInput(
    enabled: Boolean,
    onSwipe: (Direction) -> Unit,
): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    val thresholdPx = 24.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var totalDx = 0f
        var totalDy = 0f
        var fired = false

        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
            if (change == null || !change.pressed) {
                break
            }
            val delta = change.position - change.previousPosition
            totalDx += delta.x
            totalDy += delta.y
            change.consume()

            if (!fired && hypot(totalDx, totalDy) >= thresholdPx) {
                fired = true
                val direction = if (abs(totalDx) > abs(totalDy)) {
                    if (totalDx > 0f) Direction.RIGHT else Direction.LEFT
                } else {
                    if (totalDy > 0f) Direction.DOWN else Direction.UP
                }
                onSwipe(direction)
            }
        }
    }
}

@Composable
fun CyberBoard(
    board: List<List<Tile?>>,
    moveSequence: Long,
    animationSpeed: AnimationSpeed,
    gestureEnabled: Boolean,
    onSwipe: (Direction) -> Unit,
    modifier: Modifier = Modifier,
    overlay: @Composable () -> Unit = {},
) {
    val boardDescription = stringResource(R.string.cd_game_board)
    val boardShape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("game_board")
            .semantics { contentDescription = boardDescription }
            .clip(boardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0C1220), CyberAbyss),
                )
            )
            .border(1.25.dp, CyberBorderMuted, boardShape)
            .cyberSwipeInput(enabled = gestureEnabled, onSwipe = onSwipe)
    ) {
        // Technical chassis corner brackets & subtle inner glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bracketLen = size.minDimension * 0.055f
            val inset = 5.dp.toPx()
            val stroke = 1.75.dp.toPx()
            val cornerColor = NeonCyan.copy(alpha = 0.55f)

            // Top-left bracket
            drawLine(cornerColor, Offset(inset, inset), Offset(inset + bracketLen, inset), stroke, StrokeCap.Square)
            drawLine(cornerColor, Offset(inset, inset), Offset(inset, inset + bracketLen), stroke, StrokeCap.Square)
            // Top-right bracket
            drawLine(cornerColor, Offset(size.width - inset, inset), Offset(size.width - inset - bracketLen, inset), stroke, StrokeCap.Square)
            drawLine(cornerColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + bracketLen), stroke, StrokeCap.Square)
            // Bottom-left bracket
            drawLine(cornerColor, Offset(inset, size.height - inset), Offset(inset + bracketLen, size.height - inset), stroke, StrokeCap.Square)
            drawLine(cornerColor, Offset(inset, size.height - inset), Offset(inset, size.height - inset - bracketLen), stroke, StrokeCap.Square)
            // Bottom-right bracket
            drawLine(cornerColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - bracketLen, size.height - inset), stroke, StrokeCap.Square)
            drawLine(cornerColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - bracketLen), stroke, StrokeCap.Square)
        }

        val boardPadding = 11.dp
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(boardPadding)
        ) {
            val density = LocalDensity.current
            val spacingDp: Dp = (maxWidth * 0.032f).coerceIn(6.dp, 12.dp)
            val tileSizeDp: Dp = (maxWidth - spacingDp * (Cyber2048Engine.GRID_SIZE - 1)) / Cyber2048Engine.GRID_SIZE
            val stepPx = with(density) { (tileSizeDp + spacingDp).toPx() }
            val cornerRadiusDp = (tileSizeDp * 0.14f).coerceIn(6.dp, 12.dp)

            // Static 4x4 inset cell slots
            for (r in 0 until Cyber2048Engine.GRID_SIZE) {
                for (c in 0 until Cyber2048Engine.GRID_SIZE) {
                    val slotX = (tileSizeDp + spacingDp) * c
                    val slotY = (tileSizeDp + spacingDp) * r
                    Box(
                        modifier = Modifier
                            .offset(x = slotX, y = slotY)
                            .size(tileSizeDp)
                            .clip(RoundedCornerShape(cornerRadiusDp))
                            .background(CyberSlotEmpty)
                            .border(
                                width = 0.75.dp,
                                color = Color(0xFF1D2940),
                                shape = RoundedCornerShape(cornerRadiusDp),
                            )
                    )
                }
            }

            // Collect flattened tiles cleanly
            val activeTiles = remember(board) {
                board.flatten().filterNotNull()
            }

            // 1. Render sliding source tiles for merges on this moveSequence
            if (animationSpeed.slideDurationMs > 0) {
                activeTiles.forEach { mergedTile ->
                    val pair = mergedTile.mergedFrom
                    if (pair != null) {
                        key("ghost_${moveSequence}_${pair.first.id}") {
                            MergeSourceTileView(
                                tile = pair.first,
                                targetRow = mergedTile.row,
                                targetCol = mergedTile.col,
                                tileSizeDp = tileSizeDp,
                                stepPx = stepPx,
                                cornerRadiusDp = cornerRadiusDp,
                                durationMs = animationSpeed.slideDurationMs,
                            )
                        }
                        key("ghost_${moveSequence}_${pair.second.id}") {
                            MergeSourceTileView(
                                tile = pair.second,
                                targetRow = mergedTile.row,
                                targetCol = mergedTile.col,
                                tileSizeDp = tileSizeDp,
                                stepPx = stepPx,
                                cornerRadiusDp = cornerRadiusDp,
                                durationMs = animationSpeed.slideDurationMs,
                            )
                        }
                    }
                }
            }

            // 2. Render active tiles keyed by unique stable Tile.id
            activeTiles.forEach { tile ->
                key(tile.id) {
                    AnimatedTileView(
                        tile = tile,
                        moveSequence = moveSequence,
                        tileSizeDp = tileSizeDp,
                        stepPx = stepPx,
                        cornerRadiusDp = cornerRadiusDp,
                        animationSpeed = animationSpeed,
                    )
                }
            }
        }

        // Win or Game-Over HUD overlay scoped cleanly to the board
        overlay()
    }
}

@Composable
private fun MergeSourceTileView(
    tile: Tile,
    targetRow: Int,
    targetCol: Int,
    tileSizeDp: Dp,
    stepPx: Float,
    cornerRadiusDp: Dp,
    durationMs: Int,
) {
    val startRow = (tile.previousRow ?: targetRow).toFloat()
    val startCol = (tile.previousCol ?: targetCol).toFloat()

    val animRow = remember { Animatable(startRow) }
    val animCol = remember { Animatable(startCol) }
    val animAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                animRow.animateTo(
                    targetValue = targetRow.toFloat(),
                    animationSpec = tween(durationMillis = durationMs, easing = SlideEasing),
                )
            }
            launch {
                animCol.animateTo(
                    targetValue = targetCol.toFloat(),
                    animationSpec = tween(durationMillis = durationMs, easing = SlideEasing),
                )
            }
            launch {
                delay((durationMs * 0.72f).toLong())
                animAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = (durationMs * 0.28f).toInt().coerceAtLeast(16)),
                )
            }
        }
    }

    TileVisual(
        value = tile.value,
        tileSizeDp = tileSizeDp,
        cornerRadiusDp = cornerRadiusDp,
        pulseFraction = 0f,
        modifier = Modifier.graphicsLayer {
            translationX = animCol.value * stepPx
            translationY = animRow.value * stepPx
            alpha = animAlpha.value
        },
    )
}

@Composable
private fun AnimatedTileView(
    tile: Tile,
    moveSequence: Long,
    tileSizeDp: Dp,
    stepPx: Float,
    cornerRadiusDp: Dp,
    animationSpeed: AnimationSpeed,
) {
    val initialRow = (tile.previousRow ?: tile.row).toFloat()
    val initialCol = (tile.previousCol ?: tile.col).toFloat()

    val animRow = remember { Animatable(initialRow) }
    val animCol = remember { Animatable(initialCol) }
    val animScale = remember {
        Animatable(
            when {
                animationSpeed == AnimationSpeed.MINIMAL -> 1f
                tile.isNew -> 0.28f
                tile.mergedFrom != null -> 0.72f
                else -> 1f
            }
        )
    }
    val animAlpha = remember {
        Animatable(
            when {
                animationSpeed == AnimationSpeed.MINIMAL -> 1f
                tile.isNew -> 0f
                tile.mergedFrom != null -> 0f
                else -> 1f
            }
        )
    }
    val mergePulse = remember { Animatable(0f) }

    // Trigger spawn or merge pop on initial composition of this tile ID
    LaunchedEffect(Unit) {
        if (animationSpeed == AnimationSpeed.MINIMAL) return@LaunchedEffect

        if (tile.isNew) {
            coroutineScope {
                launch {
                    animAlpha.animateTo(1f, tween(durationMillis = 90, easing = FastOutSlowInEasing))
                }
                launch {
                    animScale.animateTo(
                        targetValue = 1.05f,
                        animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing),
                    )
                    animScale.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    mergePulse.snapTo(0.65f)
                    mergePulse.animateTo(0f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
                }
            }
        } else if (tile.mergedFrom != null) {
            val waitMs = (animationSpeed.slideDurationMs * 0.55f).toLong()
            if (waitMs > 0L) delay(waitMs)
            animAlpha.snapTo(1f)
            val popHalf = (animationSpeed.mergeDurationMs * 0.55f).toInt().coerceAtLeast(35)
            val settleHalf = (animationSpeed.mergeDurationMs * 0.45f).toInt().coerceAtLeast(30)
            coroutineScope {
                launch {
                    animScale.animateTo(
                        targetValue = if (tile.value >= 2048) 1.18f else 1.13f,
                        animationSpec = tween(durationMillis = popHalf, easing = FastOutSlowInEasing),
                    )
                    animScale.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = settleHalf, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    mergePulse.snapTo(1f)
                    mergePulse.animateTo(0f, tween(durationMillis = animationSpeed.mergeDurationMs + 90))
                }
            }
        }
    }

    // Smoothly slide to target (row, col) whenever position updates (supports rapid mid-flight retargeting)
    LaunchedEffect(tile.row, tile.col, moveSequence) {
        if (animationSpeed == AnimationSpeed.MINIMAL) {
            animRow.snapTo(tile.row.toFloat())
            animCol.snapTo(tile.col.toFloat())
            animScale.snapTo(1f)
            animAlpha.snapTo(1f)
            return@LaunchedEffect
        }

        val targetR = tile.row.toFloat()
        val targetC = tile.col.toFloat()
        if (animRow.value != targetR || animCol.value != targetC) {
            // Ensure tile is visible if a rapid swipe interrupted a merge spawn delay
            if (animAlpha.value < 1f) animAlpha.snapTo(1f)
            if (animScale.value < 0.85f) animScale.snapTo(1f)

            coroutineScope {
                launch {
                    animRow.animateTo(
                        targetValue = targetR,
                        animationSpec = tween(durationMillis = animationSpeed.slideDurationMs, easing = SlideEasing),
                    )
                }
                launch {
                    animCol.animateTo(
                        targetValue = targetC,
                        animationSpec = tween(durationMillis = animationSpeed.slideDurationMs, easing = SlideEasing),
                    )
                }
            }
        }
    }

    TileVisual(
        value = tile.value,
        tileSizeDp = tileSizeDp,
        cornerRadiusDp = cornerRadiusDp,
        pulseFraction = mergePulse.value,
        modifier = Modifier
            .testTag("tile_${tile.row}_${tile.col}_${tile.value}")
            .graphicsLayer {
                translationX = animCol.value * stepPx
                translationY = animRow.value * stepPx
                scaleX = animScale.value
                scaleY = animScale.value
                alpha = animAlpha.value
            },
    )
}

@Composable
private fun TileVisual(
    value: Int,
    tileSizeDp: Dp,
    cornerRadiusDp: Dp,
    pulseFraction: Float,
    modifier: Modifier = Modifier,
) {
    val style = CyberTilePalette.styleFor(value)
    val shape = RoundedCornerShape(cornerRadiusDp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(tileSizeDp)
            .clip(shape),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radiusPx = cornerRadiusDp.toPx()

            // Base metallic cyberpunk gradient
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(style.bgTop, style.bgBottom),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
            )

            // Subtle inner energy radial glow (stronger for higher tiles and during merge pulse)
            val glowAlpha = (style.glowStrength * 0.45f + pulseFraction * 0.42f).coerceIn(0f, 0.85f)
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        style.glow.copy(alpha = glowAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.minDimension * 0.72f,
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
            )

            // Top specular highlight edge
            drawLine(
                color = Color.White.copy(alpha = if (value >= 128) 0.24f else 0.12f),
                start = Offset(radiusPx, 1.5.dp.toPx()),
                end = Offset(size.width - radiusPx, 1.5.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )

            // Crisp neon border (double accent for 2048+)
            val borderWidth = if (value >= 2048) 2.dp.toPx() else if (value >= 64) 1.5.dp.toPx() else 1.1.dp.toPx()
            drawRoundRect(
                color = if (pulseFraction > 0.1f) {
                    style.border.copy(alpha = 1f)
                } else {
                    style.border.copy(alpha = 0.88f)
                },
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = borderWidth),
            )

            if (value >= 2048) {
                val inset = 4.dp.toPx()
                drawRoundRect(
                    color = if (value == 2048) NeonCyan.copy(alpha = 0.5f) else NeonMagenta.copy(alpha = 0.55f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius((radiusPx - inset).coerceAtLeast(2f)),
                    style = Stroke(width = 0.9.dp.toPx()),
                )
            }

            // Pulse shockwave ring on merge/spawn
            if (pulseFraction > 0.02f) {
                drawRoundRect(
                    color = (if (value >= 2048) CyberGold else style.glow).copy(alpha = pulseFraction * 0.7f),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = (1.5f + pulseFraction * 2.5f).dp.toPx()),
                )
            }
        }

        // Crisp, responsive Orbitron numeral
        val label = value.toString()
        val baseDim = tileSizeDp.value
        val fontSizeSp = when (label.length) {
            1 -> (baseDim * 0.40f).coerceIn(22f, 36f)
            2 -> (baseDim * 0.35f).coerceIn(20f, 32f)
            3 -> (baseDim * 0.28f).coerceIn(16f, 26f)
            4 -> (baseDim * 0.22f).coerceIn(13f, 21f)
            else -> (baseDim * 0.175f).coerceIn(11f, 17f)
        }

        Text(
            text = label,
            color = style.text,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSizeSp.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
    }
}
