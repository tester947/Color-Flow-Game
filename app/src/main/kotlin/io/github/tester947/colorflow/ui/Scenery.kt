package io.github.tester947.colorflow.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Full screen background for a theme. It is painted once per size and then reused as a bitmap. */
@Composable
fun Scenery(theme: GameTheme, modifier: Modifier = Modifier) {
    Spacer(
        modifier.fillMaxSize().drawWithCache {
            val image = ImageBitmap(ceil(size.width).toInt().coerceAtLeast(1), ceil(size.height).toInt().coerceAtLeast(1))
            CanvasDrawScope().draw(this, layoutDirection, Canvas(image), size) { paint(theme) }
            onDrawBehind { drawImage(image) }
        },
    )
}

private fun DrawScope.paint(theme: GameTheme) = when (theme) {
    GameTheme.CLASSIC -> classic()
    GameTheme.NEON -> neon()
    GameTheme.NATURE -> nature()
    GameTheme.SPACE -> space()
    GameTheme.OCEAN -> ocean()
}

/** Length unit that keeps details in proportion on phones and tablets. */
private val DrawScope.unit get() = size.minDimension / 100f

private fun DrawScope.sky(colors: List<Color>) = drawRect(Brush.verticalGradient(colors))

/** Rolling ground from [top] (a share of the height) down to the bottom edge. */
private fun DrawScope.hills(top: Float, swell: Float, phase: Float, high: Color, low: Color, waves: Float = 1.3f) {
    val y = size.height * top
    val path = Path().apply {
        moveTo(0f, size.height)
        for (i in 0..60) {
            val t = i / 60f
            lineTo(size.width * t, y + sin(t * waves * 2 * PI.toFloat() + phase) * swell * unit)
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(high, low), y - swell * unit, size.height))
}

private fun DrawScope.tree(x: Float, y: Float, scale: Float, leaf: Color) {
    val u = unit * scale
    drawLine(Color(0xFF7A4A24), Offset(x, y), Offset(x, y - 11 * u), 2.6f * u, StrokeCap.Round)
    val dark = lerp(leaf, Color(0xFF0B3D1E), .35f)
    val light = lerp(leaf, Color.White, .22f)
    for ((dx, dy, r) in listOf(Triple(-5f, -13f, 5.5f), Triple(5f, -13f, 5.5f), Triple(0f, -18f, 7f))) {
        drawCircle(dark, r * u, Offset(x + dx * u, y + (dy + 1) * u))
        drawCircle(leaf, (r - .6f) * u, Offset(x + dx * u, y + dy * u))
        drawCircle(light, r * .4f * u, Offset(x + (dx - r * .3f) * u, y + (dy - r * .35f) * u))
    }
}

private fun DrawScope.cloud(x: Float, y: Float, scale: Float, alpha: Float) {
    val u = unit * scale
    // One merged shape, so the overlaps do not show through.
    val puffs = listOf(-7f to 4f, -2f to 6f, 4f to 5f, 9f to 3.4f).map { (dx, r) ->
        Path().apply { addOval(Rect(Offset(x + dx * u, y - r * .5f * u), r * u)) }
    }
    drawPath(puffs.reduce { a, b -> Path.combine(PathOperation.Union, a, b) }, Color.White.copy(alpha = alpha))
}

/** Leafy corners that frame the screen, as in the concept art. */
private fun DrawScope.canopy(leaf: Color) {
    val random = Random(4)
    repeat(26) { i ->
        val left = i % 2 == 0
        val dx = random.nextFloat() * 24 * unit
        val dy = random.nextFloat() * (26 * unit - dx) * .9f
        val at = Offset(if (left) dx else size.width - dx, dy)
        drawCircle(lerp(leaf, Color(0xFF06351A), random.nextFloat() * .6f), (4 + random.nextFloat() * 4) * unit, at)
    }
}

private fun DrawScope.classic() {
    sky(listOf(Color(0xFF3F7BE8), Color(0xFF6C86F2), Color(0xFFA9C4FF), Color(0xFF7C8BE8)))
    cloud(size.width * .2f, size.height * .2f, 1.2f, .5f)
    cloud(size.width * .78f, size.height * .28f, 1.5f, .4f)
    hills(.52f, 5f, 1f, Color(0xFF7FA6E8), Color(0xFF5E7FD0))
    waterfall(size.width * .2f, size.height * .5f, size.height * .72f)
    hills(.62f, 4f, 3.4f, Color(0xFF55B46A), Color(0xFF2F8A55))
    waterfall(size.width * .2f, size.height * .6f, size.height * .74f)
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF58C6F0), Color(0xFF2472C8)), size.height * .73f, size.height),
        Offset(0f, size.height * .73f),
    )
    val random = Random(2)
    repeat(14) {
        val y = size.height * (.75f + random.nextFloat() * .15f)
        val x = size.width * random.nextFloat()
        drawLine(Color.White.copy(alpha = .3f), Offset(x, y), Offset(x + 9 * unit, y), .7f * unit, StrokeCap.Round)
    }
    tree(size.width * .88f, size.height * .75f, 1.5f, Color(0xFF45B84A))
    tree(size.width * .68f, size.height * .72f, .9f, Color(0xFF6CC644))
    hills(.9f, 3f, 5f, Color(0xFF4FB848), Color(0xFF1F7038))
    canopy(Color(0xFF2E9E46))
}

private fun DrawScope.waterfall(x: Float, top: Float, bottom: Float) {
    val width = 9 * unit
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFFE9FBFF), Color(0xFF8ED8FA)), top, bottom),
        Offset(x - width / 2, top),
        Size(width, bottom - top),
    )
    for (i in -1..1) {
        val lane = x + i * 2.6f * unit
        drawLine(Color.White.copy(alpha = .8f), Offset(lane, top), Offset(lane, bottom), .7f * unit)
    }
}

private fun DrawScope.neon() {
    sky(listOf(Color(0xFF12062E), Color(0xFF2A0B5A), Color(0xFF5A1080), Color(0xFF1B0640)))
    val horizon = size.height * .62f
    val sun = Offset(size.width / 2, horizon)
    drawCircle(
        Brush.radialGradient(listOf(Color(0x99FF4FD8), Color.Transparent), sun, 55 * unit),
        55 * unit,
        sun,
    )
    drawCircle(
        Brush.verticalGradient(listOf(Color(0xFFFFD35A), Color(0xFFFF3FA4)), sun.y - 24 * unit, sun.y),
        24 * unit,
        sun,
    )
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFF2B0A57), Color(0xFF0D0324)), horizon, size.height),
        Offset(0f, horizon),
    )
    val line = Color(0xFF29E7FF).copy(alpha = .55f)
    for (i in -12..12) {
        drawLine(
            line,
            Offset(size.width / 2 + i * 5 * unit, horizon),
            Offset(size.width / 2 + i * 34 * unit, size.height),
            .35f * unit,
        )
    }
    var y = 0f
    var gap = 1.6f * unit
    while (horizon + y < size.height) {
        drawLine(line, Offset(0f, horizon + y), Offset(size.width, horizon + y), .35f * unit)
        y += gap
        gap *= 1.35f
    }
    stars(60, .5f)
}

private fun DrawScope.nature() {
    sky(listOf(Color(0xFF8ED6F7), Color(0xFFCDEFD8), Color(0xFFFFF2C9)))
    val sun = Offset(size.width * .78f, size.height * .16f)
    drawCircle(Brush.radialGradient(listOf(Color(0xCCFFF4B0), Color.Transparent), sun, 34 * unit), 34 * unit, sun)
    drawCircle(Color(0xFFFFE27A), 9 * unit, sun)
    cloud(size.width * .25f, size.height * .14f, 1.2f, .9f)
    hills(.42f, 6f, 0f, Color(0xFF9AD3A0), Color(0xFF6DB57F))
    hills(.54f, 5f, 2.4f, Color(0xFF6CC05F), Color(0xFF3F9150))
    for ((x, y, s) in listOf(Triple(.1f, .58f, 1f), Triple(.3f, .6f, .8f), Triple(.9f, .57f, 1.1f))) {
        tree(size.width * x, size.height * y, s, Color(0xFF58B04A))
    }
    hills(.68f, 4f, 4.2f, Color(0xFF4EAA47), Color(0xFF26753A))
    for ((x, y, s) in listOf(Triple(.05f, .78f, 1.9f), Triple(.95f, .76f, 1.8f), Triple(.7f, .73f, 1f))) {
        tree(size.width * x, size.height * y, s, Color(0xFF3D9E45))
    }
    hills(.88f, 3f, 1f, Color(0xFF2F8A3E), Color(0xFF14512A))
    val random = Random(8)
    repeat(30) {
        val at = Offset(size.width * random.nextFloat(), size.height * (.92f + random.nextFloat() * .07f))
        drawCircle(listOf(Color(0xFFFFE066), Color(0xFFFF8FC7), Color.White)[it % 3], .9f * unit, at)
    }
}

private fun DrawScope.stars(count: Int, below: Float = 1f) {
    val random = Random(11)
    repeat(count) {
        val at = Offset(size.width * random.nextFloat(), size.height * below * random.nextFloat())
        drawCircle(Color.White.copy(alpha = .3f + random.nextFloat() * .7f), (.15f + random.nextFloat() * .4f) * unit, at)
    }
}

private fun DrawScope.space() {
    sky(listOf(Color(0xFF0A0A2E), Color(0xFF24135C), Color(0xFF4A1E7A), Color(0xFF120A38)))
    for ((x, y, color) in listOf(
        Triple(.2f, .55f, Color(0x55E14BD0)),
        Triple(.85f, .4f, Color(0x554B7BFF)),
        Triple(.5f, .85f, Color(0x44FF7BC0)),
    )) {
        val at = Offset(size.width * x, size.height * y)
        drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), at, 60 * unit), 60 * unit, at)
    }
    stars(170)
    val moon = Offset(size.width * .8f, size.height * .13f)
    drawCircle(Brush.radialGradient(listOf(Color(0x66FFFFFF), Color.Transparent), moon, 20 * unit), 20 * unit, moon)
    drawCircle(Color(0xFFF1F3FF), 9 * unit, moon)
    for ((dx, dy, r) in listOf(Triple(-3f, -2f, 1.8f), Triple(3f, 2f, 2.3f), Triple(-1f, 4f, 1.2f))) {
        drawCircle(Color(0xFFCBD0EA), r * unit, moon + Offset(dx * unit, dy * unit))
    }
    val planet = Offset(size.width * .16f, size.height * .86f)
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFC27A), Color(0xFFD1496B)), planet - Offset(5 * unit, 5 * unit), 20 * unit),
        13 * unit,
        planet,
    )
    drawOval(
        Color(0xCCFFE1B0),
        planet - Offset(23 * unit, 4 * unit),
        Size(46 * unit, 8 * unit),
        style = Stroke(1.6f * unit),
    )
    drawCircle(Color(0xFF5CC8E8), 5 * unit, Offset(size.width * .9f, size.height * .78f))
}

private fun DrawScope.ocean() {
    sky(listOf(Color(0xFF5BE3EE), Color(0xFF1FA3D0), Color(0xFF0B5F9E), Color(0xFF06315F)))
    for (i in 0..4) {
        val x = size.width * (.05f + i * .22f)
        val ray = Path().apply {
            moveTo(x, 0f)
            lineTo(x + 8 * unit, 0f)
            lineTo(x + 30 * unit, size.height * .7f)
            lineTo(x + 6 * unit, size.height * .7f)
            close()
        }
        drawPath(ray, Brush.verticalGradient(listOf(Color(0x55FFFFFF), Color.Transparent), 0f, size.height * .7f))
    }
    hills(.84f, 3f, 2f, Color(0xFF1C6C98), Color(0xFF0D3C66))
    val random = Random(5)
    for (i in 0..10) {
        val x = size.width * (i / 10f)
        val tall = (14 + random.nextInt(16)) * unit
        val weed = Path().apply {
            moveTo(x, size.height)
            for (s in 1..20) lineTo(x + sin(s * .6f + i) * 1.8f * unit, size.height - tall * s / 20)
        }
        drawPath(weed, listOf(Color(0xFF2FAE72), Color(0xFF1E8A78))[i % 2], style = Stroke(1.8f * unit, cap = StrokeCap.Round))
    }
    coral(Offset(size.width * .14f, size.height * .97f), Color(0xFFFF7E67))
    coral(Offset(size.width * .84f, size.height * .98f), Color(0xFFFF9FD0))
    hills(.96f, 1.5f, 0f, Color(0xFFF1D79B), Color(0xFFC79A58))
    repeat(34) {
        val at = Offset(size.width * random.nextFloat(), size.height * random.nextFloat())
        val r = (.6f + random.nextFloat() * 1.6f) * unit
        drawCircle(Color.White.copy(alpha = .35f), r, at, style = Stroke(.3f * unit))
        drawCircle(Color.White.copy(alpha = .5f), r * .25f, at - Offset(r * .35f, r * .35f))
    }
}

private fun DrawScope.coral(base: Offset, color: Color) {
    fun branch(from: Offset, angle: Float, length: Float, depth: Int) {
        val to = from + Offset(sin(angle) * length, -cos(angle) * length)
        drawLine(color, from, to, (depth + 1) * .8f * unit, StrokeCap.Round)
        if (depth > 0) {
            branch(to, angle - .5f, length * .72f, depth - 1)
            branch(to, angle + .5f, length * .72f, depth - 1)
        }
    }
    branch(base, 0f, 8 * unit, 3)
}
