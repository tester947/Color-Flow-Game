package io.github.tester947.colorflow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tester947.colorflow.R
import io.github.tester947.colorflow.core.Band
import io.github.tester947.colorflow.data.LevelSource
import kotlin.math.sin
import kotlinx.coroutines.launch

private val ROW = 104.dp

private val bandColors = mapOf(
    Band.BEGINNER to Color(0xFF2E9E46),
    Band.EASY to Color(0xFF5E9A1F),
    Band.MEDIUM to Color(0xFFE0762A),
    Band.HARD to Color(0xFFE0407F),
    Band.EXPERT to Color(0xFF5B45D8),
)

/** Where a level sits across the map, from -1 to 1. The trail winds without repeating exactly. */
private fun sway(level: Int): Float = sin(level * .9f) * .75f + sin(level * .37f) * .25f

/** A trail that climbs from level 1 at the bottom to the castle above level 1000. */
@Composable
fun LevelMapScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onLevel: (Int) -> Unit,
    banner: @Composable () -> Unit = {},
) {
    // Starts a little below the current level, so the way ahead is in view.
    val list = rememberLazyListState((state.currentLevel - 3).coerceAtLeast(0))
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(stringResource(R.string.levels), onBack) {
            InfoPill(state.totalStars.toString(), icon = Icons.Star)
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            Arrangement.spacedBy(8.dp),
        ) {
            Band.entries.forEach { band ->
                Text(
                    "${band.title} ${band.first}–${band.last}",
                    Modifier
                        .clip(Pill)
                        .background(bandColors.getValue(band))
                        .border(1.5.dp, Color.White.copy(alpha = .7f), Pill)
                        .clickable(role = Role.Button) { scope.launch { list.scrollToItem(band.first - 1) } }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        LazyColumn(
            Modifier.weight(1f).widthIn(max = 520.dp).fillMaxWidth().testTag("map"),
            state = list,
            contentPadding = PaddingValues(vertical = 12.dp),
            reverseLayout = true,
        ) {
            items(LevelSource.LEVEL_COUNT, key = { it + 1 }) { index ->
                MapRow(index + 1, state, onLevel)
            }
            item(key = "castle") { Canvas(Modifier.fillMaxWidth().height(200.dp)) { castle() } }
        }
        banner()
    }
}

@Composable
private fun MapRow(level: Int, state: PlayerUiState, onLevel: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(ROW), contentAlignment = Alignment.Center) {
        val reach = maxWidth / 2 - 56.dp
        Canvas(Modifier.fillMaxSize()) {
            // Each row draws its half of the trail to both neighbors, so the rows join up.
            fun x(of: Int) = size.width / 2 + sway(of) * reach.toPx()
            val here = Offset(x(level), size.height / 2)
            // Half way to the neighbor, plus a sliver of overlap to hide the seam.
            fun towards(of: Int, dy: Float) = here + Offset(x(of) - here.x, dy) * .505f
            val up = towards(level + 1, -size.height)
            val down = towards(level - 1, size.height)
            val trail = Path().apply {
                if (level > 1) {
                    moveTo(down.x, down.y)
                    lineTo(here.x, here.y)
                } else {
                    moveTo(here.x, here.y)
                }
                lineTo(up.x, up.y)
            }
            drawPath(trail, Color(0xFF8A6034), style = Stroke(22.dp.toPx(), join = StrokeJoin.Round))
            drawPath(trail, Color(0xFFF0D394), style = Stroke(16.dp.toPx(), join = StrokeJoin.Round))
        }
        MapNode(level, state, Modifier.offset(x = reach * sway(level)), onLevel)
    }
}

@Composable
private fun MapNode(level: Int, state: PlayerUiState, modifier: Modifier, onLevel: (Int) -> Unit) {
    val unlocked = state.isUnlocked(level)
    val current = level == state.currentLevel
    val color = when {
        !unlocked -> Color(0xFF6A6694)
        current -> Orange
        else -> bandColors.getValue(Band.of(level))
    }
    val label = stringResource(if (unlocked) R.string.level_number else R.string.level_locked, level)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .shadow(6.dp, CircleShape)
                .size(if (current) 68.dp else 60.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(lerp(color, Color.White, .35f), color)))
                .border(4.dp, if (current) Gold else Color.White, CircleShape)
                .clickable(enabled = unlocked, role = Role.Button) { onLevel(level) }
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            if (unlocked) {
                OutlinedText(level.toString(), if (level < 1000) 21.sp else 18.sp)
            } else {
                Icon(Icons.Lock, null, Modifier.size(28.dp), tint = Color.White)
            }
        }
        if (unlocked) {
            Stars(state.levels[level]?.stars ?: 0, 20.dp, Modifier.offset(y = (-6).dp))
        } else {
            OutlinedText(level.toString(), 15.sp)
        }
    }
}

private fun DrawScope.castle() {
    val u = size.height / 100
    val x = size.width / 2
    val stone = Color(0xFFF3D9B8)
    val shade = Color(0xFFCFA67A)
    val roof = Color(0xFFE0533D)
    fun tower(center: Float, width: Float, height: Float) {
        drawRect(
            Brush.horizontalGradient(listOf(stone, shade), center - width / 2, center + width / 2),
            Offset(center - width / 2, size.height - height),
            Size(width, height),
        )
        val top = Path().apply {
            moveTo(center - width * .68f, size.height - height)
            lineTo(center, size.height - height - width * 1.25f)
            lineTo(center + width * .68f, size.height - height)
            close()
        }
        drawPath(top, roof)
        drawCircle(Ink, width * .14f, Offset(center, size.height - height + width * .5f))
    }
    tower(x - 34 * u, 16 * u, 44 * u)
    tower(x + 34 * u, 16 * u, 44 * u)
    drawRect(stone, Offset(x - 32 * u, size.height - 34 * u), Size(64 * u, 34 * u))
    tower(x - 14 * u, 15 * u, 54 * u)
    tower(x + 14 * u, 15 * u, 54 * u)
    tower(x, 18 * u, 68 * u)
    drawRoundRect(
        Color(0xFF7A4A24),
        Offset(x - 7 * u, size.height - 20 * u),
        Size(14 * u, 20 * u),
        CornerRadius(5 * u),
    )
}
