package io.github.tester947.colorflow.ui

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.tester947.colorflow.R

@OptIn(ExperimentalTextApi::class)
val Fredoka = FontFamily(
    listOf(FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(
            R.font.fredoka,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)

val Ink = Color(0xFF2B1B6B)
val Purple = Color(0xFF5B34C8)
val DeepPurple = Color(0xFF3B1F96)
val Lavender = Color(0xFFEDE7FF)
val Gold = Color(0xFFFFC928)
val PlayGreen = Color(0xFF3FBF2E)
val Orange = Color(0xFFFF8A1F)
val SkyBlue = Color(0xFF2389EB)
val Coral = Color(0xFFF0476A)

// Indexes 0, 1 and 3 have to stay red, blue and yellow, because color mix levels rely on them.
private val basePalette = listOf(
    Color(0xFFFF3B3F), // red
    Color(0xFF1E8BFF), // blue
    Color(0xFF1FC235), // green
    Color(0xFFFFD21F), // yellow
    Color(0xFFFF4FC3), // pink
    Color(0xFF22DDEE), // cyan
    Color(0xFFFF8418), // orange
    Color(0xFF9A4DFF), // violet
    Color(0xFFF4F4FA), // white
    Color(0xFFB26A35), // brown
    Color(0xFF8D99AE), // gray
    Color(0xFFB9F23C), // lime
    Color(0xFF0E8F84), // teal
)

/** A look for the whole game: scenery, board and flow colors. */
enum class GameTheme(
    @param:StringRes val title: Int,
    val board: Color,
    val grid: Color,
    val glow: Float,
    private val tint: Color,
    private val tintAmount: Float,
) {
    CLASSIC(R.string.theme_classic, Color(0xF0171243), Color(0xFF3D3A8C), 0f, Color.White, 0f),
    NEON(R.string.theme_neon, Color(0xF0080414), Color(0xFF3A1B6E), .55f, Color.White, .12f),
    NATURE(R.string.theme_nature, Color(0xF0122A1C), Color(0xFF2F5F3F), 0f, Color(0xFFFFF3C4), .08f),
    SPACE(R.string.theme_space, Color(0xF0070B26), Color(0xFF27306B), .3f, Color(0xFFCFE0FF), .1f),
    OCEAN(R.string.theme_ocean, Color(0xF0052B45), Color(0xFF136083), .12f, Color(0xFFD6FFF8), .06f);

    val palette: List<Color> = basePalette.map { lerp(it, tint, tintAmount) }

    companion object {
        fun of(name: String): GameTheme = entries.firstOrNull { it.name == name } ?: CLASSIC
    }
}

/** What two flow colors make in a mixer cell. */
fun mixedColor(first: Int, second: Int): Color = when (setOf(first, second)) {
    setOf(0, 1) -> Color(0xFF9A4DFF)
    setOf(0, 3) -> Color(0xFFFF8418)
    else -> Color(0xFF1FC235)
}

@Composable
fun ColorFlowTheme(content: @Composable () -> Unit) {
    val base = Typography()
    fun TextStyle.fredoka() = copy(fontFamily = Fredoka)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            onPrimary = Ink,
            surface = DeepPurple,
            onSurface = Color.White,
            background = Ink,
            onBackground = Color.White,
        ),
        typography = Typography(
            bodyLarge = base.bodyLarge.fredoka(),
            bodyMedium = base.bodyMedium.fredoka(),
            labelLarge = base.labelLarge.fredoka(),
            titleLarge = base.titleLarge.fredoka(),
            headlineSmall = base.headlineSmall.fredoka(),
        ),
        content = content,
    )
}
