package io.github.tester947.colorflow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tester947.colorflow.R

val Pill = RoundedCornerShape(50)

/** Text with a thick dark outline, so it stays readable on any scenery. */
@Composable
fun OutlinedText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    outline: Color = Ink,
) {
    val style = TextStyle(
        fontFamily = Fredoka,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        lineHeight = fontSize * 1.1f,
        textAlign = TextAlign.Center,
    )
    val width = with(LocalDensity.current) { fontSize.toPx() * .2f }
    Box(modifier) {
        Text(
            text,
            style = style.copy(color = outline, drawStyle = Stroke(width, join = StrokeJoin.Round)),
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(text, style = style.copy(color = color))
    }
}

private val logoColors = listOf(
    Color(0xFFFF5CC8), Color(0xFFFF8A1F), Color(0xFFFFD21F), Color(0xFF3ED14B), Color(0xFF2FA8FF),
    Color(0xFF2FA8FF), Color(0xFF3ED14B), Color(0xFFFF8A1F), Color(0xFFFFD21F),
)

/** The game's name in flow colors. */
@Composable
fun Logo(fontSize: TextUnit, modifier: Modifier = Modifier) {
    val name = stringResource(R.string.app_name)
    val stroke = with(LocalDensity.current) { fontSize.toPx() }
    val base = TextStyle(
        fontFamily = Fredoka,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        lineHeight = fontSize * .92f,
        textAlign = TextAlign.Center,
    )
    val lines = name.replace(' ', '\n')
    val colored = buildAnnotatedString {
        var i = 0
        for (c in lines) {
            if (c == '\n') {
                append(c)
                continue
            }
            val color = logoColors[i++ % logoColors.size]
            withStyle(
                SpanStyle(
                    brush = Brush.verticalGradient(listOf(lerp(color, Color.White, .35f), color)),
                    shadow = Shadow(Color.Black.copy(alpha = .25f), blurRadius = stroke * .04f),
                ),
            ) { append(c) }
        }
    }
    Box(modifier.clearAndSetSemantics { contentDescription = name }, contentAlignment = Alignment.Center) {
        Text(lines, style = base.copy(color = Color.White, drawStyle = Stroke(stroke * .32f, join = StrokeJoin.Round)))
        Text(lines, style = base.copy(color = Ink, drawStyle = Stroke(stroke * .23f, join = StrokeJoin.Round)))
        Text(colored, style = base)
    }
}

/** Wide glossy button from the concept art. */
@Composable
fun GlossyButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .alpha(if (enabled) 1f else .5f)
            .shadow(6.dp, Pill)
            .clip(Pill)
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, .3f), color, lerp(color, Color.Black, .2f))))
            .border(2.5.dp, Color.White.copy(alpha = .75f), Pill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 54.dp)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(26.dp), tint = Color.White)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text,
            style = TextStyle(
                fontFamily = Fredoka,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                shadow = Shadow(Color.Black.copy(alpha = .45f), blurRadius = 5f),
            ),
        )
    }
}

/** Round purple button with an optional badge. */
@Composable
fun RoundButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    color: Color = Purple,
    enabled: Boolean = true,
    badge: String? = null,
    badgeColor: Color = Color(0xFFE5252F),
) {
    Box(modifier.alpha(if (enabled) 1f else .45f)) {
        Box(
            Modifier
                .shadow(5.dp, CircleShape)
                .size(size)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(lerp(color, Color.White, .22f), color, lerp(color, Color.Black, .25f))))
                .border(2.5.dp, Color(0xFFD9CCFF), CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(size * .56f), tint = Color.White)
        }
        if (badge != null) {
            Text(
                badge,
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(6.dp, (-6).dp)
                    .clip(Pill)
                    .background(badgeColor)
                    .defaultMinSize(24.dp)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                color = Color.White,
                fontFamily = Fredoka,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Small dark capsule for a number or a rule. */
@Composable
fun InfoPill(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Ink) {
    Row(
        modifier
            .clip(Pill)
            .background(color.copy(alpha = .85f))
            .border(1.5.dp, Color.White.copy(alpha = .35f), Pill)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = Color.White)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            color = Color.White,
            fontFamily = Fredoka,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun Stars(count: Int, size: Dp, modifier: Modifier = Modifier, arched: Boolean = false) {
    val description = stringResource(R.string.stars_description, count)
    Row(modifier.clearAndSetSemantics { contentDescription = description }) {
        repeat(3) { i ->
            val lift = if (arched && i == 1) -size * .25f else 0.dp
            Box(Modifier.offset(y = lift).size(size), contentAlignment = Alignment.Center) {
                Icon(Icons.Star, null, Modifier.size(size), tint = Ink)
                Icon(
                    Icons.Star,
                    null,
                    Modifier.size(size * .8f),
                    tint = if (i < count) Gold else Color(0xFF7B6BB5),
                )
            }
        }
    }
}

/** Title bar with a back button. */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Box(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        RoundButton(Icons.Back, stringResource(R.string.back), onBack, Modifier.align(Alignment.CenterStart), 48.dp)
        OutlinedText(title, 26.sp, Modifier.align(Alignment.Center).semantics { heading() })
        Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
    }
}

/** Raised card used for dialogs, settings and the calendar. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .shadow(10.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Purple, DeepPurple)))
            .border(3.dp, Color(0xFFCDBBFF), shape)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}
