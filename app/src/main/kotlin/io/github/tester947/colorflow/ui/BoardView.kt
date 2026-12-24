package io.github.tester947.colorflow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.tester947.colorflow.R
import io.github.tester947.colorflow.core.Dir
import io.github.tester947.colorflow.core.Level

/** Draws the board and turns finger movement into cell visits. */
@Composable
fun BoardView(
    state: GameUiState,
    theme: GameTheme,
    letters: Boolean,
    onPress: (Int) -> Unit,
    onMove: (Int) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = state.level
    val press by rememberUpdatedState(onPress)
    val move by rememberUpdatedState(onMove)
    val release by rememberUpdatedState(onRelease)
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val description = stringResource(
        R.string.board_description, level.size, state.connected.size, level.flows.size,
    )
    Canvas(
        modifier
            .aspectRatio(1f)
            .testTag("board")
            .semantics { contentDescription = description }
            .pointerInput(level) {
                awaitEachGesture {
                    fun cellAt(at: Offset): Int {
                        val x = (at.x / size.width * level.size).toInt().coerceIn(0, level.size - 1)
                        val y = (at.y / size.height * level.size).toInt().coerceIn(0, level.size - 1)
                        return y * level.size + x
                    }
                    val down = awaitFirstDown()
                    down.consume()
                    press(cellAt(down.position))
                    try {
                        while (true) {
                            // Only the first finger draws.
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.changedToUp()) break
                            change.historical.forEach { move(cellAt(it.position)) }
                            move(cellAt(change.position))
                            change.consume()
                        }
                    } finally {
                        release()
                    }
                }
            },
    ) { drawBoard(state, theme, letters, measurer) }
}

private fun DrawScope.drawBoard(state: GameUiState, theme: GameTheme, letters: Boolean, measurer: TextMeasurer) {
    val level = state.level
    val cell = size.width / level.size
    val corner = CornerRadius(cell * .22f)
    fun center(index: Int) = Offset((index % level.size + .5f) * cell, (index / level.size + .5f) * cell)

    drawRoundRect(theme.board, cornerRadius = corner)

    // Finished flows light up their cells.
    state.board.paths.forEachIndexed { i, path ->
        val color = theme.palette[level.flows[i].color]
        val alpha = if (i in state.connected) .24f else .1f
        path.forEach { drawRect(color.copy(alpha = alpha), center(it) - Offset(cell / 2, cell / 2), Size(cell, cell)) }
    }
    for (i in 1 until level.size) {
        drawLine(theme.grid, Offset(i * cell, 0f), Offset(i * cell, size.height), cell * .025f)
        drawLine(theme.grid, Offset(0f, i * cell), Offset(size.width, i * cell), cell * .025f)
    }
    drawRoundRect(lerp(theme.grid, Color.White, .45f), cornerRadius = corner, style = Stroke(cell * .06f))

    level.arrows.forEach { drawArrow(center(it.cell), it.dir, cell, Color.White.copy(alpha = .28f)) }

    state.board.paths.forEachIndexed { i, path ->
        if (path.size > 1) drawFlow(path.map(::center), theme.palette[level.flows[i].color], cell, theme.glow)
    }

    // Arrows stay visible on top of the flow that uses them.
    level.arrows.forEach { arrow ->
        if (state.board.paths.any { arrow.cell in it }) {
            drawArrow(center(arrow.cell), arrow.dir, cell * .62f, Color.White.copy(alpha = .9f))
        }
    }
    level.locks.forEach { lock ->
        if (lock.cell !in state.board.openLocks) {
            val left = (lock.opensAt - state.connected.size).coerceAtLeast(1)
            drawLock(center(lock.cell), cell, left, measurer)
        }
    }
    if (level.mixer != Level.NO_CELL) drawMixer(state, center(level.mixer), theme, cell)

    level.flows.forEachIndexed { i, flow ->
        val color = theme.palette[flow.color]
        val dots = if (flow.end == level.mixer) listOf(flow.start) else listOf(flow.start, flow.end)
        dots.forEach { dot ->
            drawDot(center(dot), color, cell, active = state.activeFlow == i, glow = theme.glow)
            if (letters) drawLabel('A' + flow.color, center(dot), color, cell, measurer)
        }
    }
}

private fun DrawScope.drawFlow(points: List<Offset>, color: Color, cell: Float, glow: Float) {
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    fun stroke(width: Float) = Stroke(cell * width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (glow > 0) {
        drawPath(path, color.copy(alpha = glow * .35f), style = stroke(.72f))
        drawPath(path, color.copy(alpha = glow * .5f), style = stroke(.56f))
    }
    drawPath(path, lerp(color, Color.Black, .3f), style = stroke(.42f))
    drawPath(path, color, style = stroke(.36f))
    drawPath(path, lerp(color, Color.White, .4f), style = stroke(.13f))
}

private fun DrawScope.drawDot(at: Offset, color: Color, cell: Float, active: Boolean, glow: Float) {
    val r = cell * .35f
    if (active) drawCircle(color.copy(alpha = .35f), r * 1.4f, at)
    if (glow > 0) drawCircle(color.copy(alpha = glow * .4f), r * 1.3f, at)
    drawCircle(lerp(color, Color.Black, .4f), r, at)
    drawCircle(
        Brush.radialGradient(
            0f to lerp(color, Color.White, .45f),
            .6f to color,
            1f to lerp(color, Color.Black, .18f),
            center = at - Offset(r * .25f, r * .3f),
            radius = r * 1.25f,
        ),
        r * .93f,
        at,
    )
    drawCircle(Color.White.copy(alpha = .75f), r * .17f, at - Offset(r * .38f, r * .42f))
}

private fun DrawScope.drawLabel(letter: Char, at: Offset, color: Color, cell: Float, measurer: TextMeasurer) {
    val isLight = color.red * .3f + color.green * .59f + color.blue * .11f > .55f
    drawText(letter.toString(), at, if (isLight) Ink else Color.White, cell * .42f, measurer)
}

private fun DrawScope.drawText(text: String, at: Offset, color: Color, height: Float, measurer: TextMeasurer) {
    val style = TextStyle(color, height.toSp(), FontWeight.Bold, fontFamily = Fredoka)
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = at - Offset(layout.size.width / 2f, layout.size.height / 2f))
}

private fun DrawScope.drawArrow(at: Offset, dir: Dir, scale: Float, color: Color) {
    val angle = when (dir) {
        Dir.RIGHT -> 0f
        Dir.DOWN -> 90f
        Dir.LEFT -> 180f
        Dir.UP -> 270f
    }
    rotate(angle, at) {
        val path = Path().apply {
            moveTo(at.x - scale * .26f, at.y)
            lineTo(at.x + scale * .24f, at.y)
            moveTo(at.x + scale * .06f, at.y - scale * .2f)
            lineTo(at.x + scale * .26f, at.y)
            lineTo(at.x + scale * .06f, at.y + scale * .2f)
        }
        drawPath(path, color, style = Stroke(scale * .11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawLock(at: Offset, cell: Float, flowsLeft: Int, measurer: TextMeasurer) {
    val side = cell * .86f
    val corner = CornerRadius(cell * .16f)
    drawRoundRect(Color(0xFF6A3FA8), at - Offset(side / 2, side / 2), Size(side, side), corner)
    drawRoundRect(
        Color(0xFFCDBBFF),
        at - Offset(side / 2, side / 2),
        Size(side, side),
        corner,
        style = Stroke(cell * .04f),
    )
    val body = Size(cell * .5f, cell * .38f)
    val shackle = cell * .15f
    drawArc(
        Color(0xFFFFE7A0),
        180f,
        180f,
        false,
        Offset(at.x - shackle, at.y - cell * .3f),
        Size(shackle * 2, shackle * 2.2f),
        style = Stroke(cell * .07f),
    )
    drawRoundRect(Gold, Offset(at.x - body.width / 2, at.y - cell * .13f), body, CornerRadius(cell * .07f))
    drawText(flowsLeft.toString(), Offset(at.x, at.y + cell * .06f), Ink, cell * .3f, measurer)
}

/** A ring in both colors that fills with the blend once both flows arrive. */
private fun DrawScope.drawMixer(state: GameUiState, at: Offset, theme: GameTheme, cell: Float) {
    val level = state.level
    val mixing = level.flows.indices.filter { level.flows[it].end == level.mixer }
    val colors = mixing.map { level.flows[it].color }
    val r = cell * .34f
    val box = Size(r * 2, r * 2)
    val done = mixing.all { it in state.connected }
    val blend = mixedColor(colors[0], colors[1])
    drawCircle(if (done) blend else Ink, r * 1.05f, at)
    if (done) drawCircle(lerp(blend, Color.White, .5f), r * .4f, at - Offset(r * .2f, r * .25f), alpha = .6f)
    val stroke = Stroke(cell * .11f)
    drawArc(theme.palette[colors[0]], 90f, 180f, false, at - Offset(r, r), box, style = stroke)
    drawArc(theme.palette[colors[1]], 270f, 180f, false, at - Offset(r, r), box, style = stroke)
    if (!done) drawCircle(blend, r * .38f, at)
}
