package io.github.tester947.colorflow

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tester947.colorflow.core.Game
import io.github.tester947.colorflow.core.Level
import io.github.tester947.colorflow.data.DailyResult
import io.github.tester947.colorflow.data.LevelResult
import io.github.tester947.colorflow.ui.BoardView
import io.github.tester947.colorflow.ui.ColorFlowTheme
import io.github.tester947.colorflow.ui.DailyScreen
import io.github.tester947.colorflow.ui.GameActions
import io.github.tester947.colorflow.ui.GameScreen
import io.github.tester947.colorflow.ui.GameTheme
import io.github.tester947.colorflow.ui.GameUiState
import io.github.tester947.colorflow.ui.HomeScreen
import io.github.tester947.colorflow.ui.LevelMapScreen
import io.github.tester947.colorflow.ui.Logo
import io.github.tester947.colorflow.ui.Phase
import io.github.tester947.colorflow.ui.PlayerUiState
import io.github.tester947.colorflow.ui.Scenery
import io.github.tester947.colorflow.ui.ThemesScreen
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Builds the Play Store listing from the real screens and checks it against Play's limits. The
 * files land in `app/build/store-listing/en-US`.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class StoreListingTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val out = File(System.getProperty("store.dir")!!, "en-US")
    private val levels = testContainer().levels
    private val today = LocalDate.of(2026, 12, 23)

    private val progress = PlayerUiState(
        levels = (1..324).associateWith { LevelResult(it, if (it % 5 == 0) 2 else 3, 6) },
        dailies = (1..22).filter { it != 9 }.associate { day ->
            val key = today.withDayOfMonth(day).toEpochDay()
            key to DailyResult(key, 3, 8)
        },
        loaded = true,
    )

    @Test
    fun text() {
        val limits = mapOf(
            "title.txt" to 30,
            "short_description.txt" to 80,
            "full_description.txt" to 4000,
            "release_notes.txt" to 500,
        )
        out.mkdirs()
        limits.forEach { (name, limit) ->
            val source = File("../store/en-US", name)
            val text = source.readText().trim()
            assertTrue("$name has ${text.length} characters, limit $limit", text.length in 1..limit)
            source.copyTo(File(out, name), overwrite = true)
        }
    }

    @Test
    @Config(qualifiers = "w512dp-h512dp-mdpi")
    fun icon() = capture("icon.png", 512, 512) {
        Box(Modifier.fillMaxSize().background(colorResource(R.color.icon_background)), Alignment.Center) {
            // A launcher shows the middle 72dp of the 108dp adaptive canvas.
            Image(painterResource(R.drawable.ic_foreground), null, Modifier.requiredSize(768.dp))
        }
    }

    @Test
    @Config(qualifiers = "w1024dp-h500dp-mdpi")
    fun featureGraphic() = capture("feature_graphic.png", 1024, 500) {
        Scenery(GameTheme.CLASSIC)
        Row(Modifier.fillMaxSize(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            Logo(150.sp)
            BoardView(game(levels.level(3), drawn = 9), GameTheme.CLASSIC, false, {}, {}, {}, Modifier.size(390.dp))
        }
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phone1Game() = phone("1_game") { Play(325, GameTheme.CLASSIC, drawn = 5) }

    @Test
    @Config(qualifiers = PHONE)
    fun phone2Home() = phone("2_home") { Home() }

    @Test
    @Config(qualifiers = PHONE)
    fun phone3Levels() = phone("3_levels") { LevelMap() }

    @Test
    @Config(qualifiers = PHONE)
    fun phone4Mix() = phone("4_color_mix") { Play(426, GameTheme.SPACE, drawn = 6) }

    @Test
    @Config(qualifiers = PHONE)
    fun phone5Locks() = phone("5_locked_cells") { Play(309, GameTheme.OCEAN, drawn = 3) }

    @Test
    @Config(qualifiers = PHONE)
    fun phone6Win() = phone("6_complete") {
        val level = levels.level(25)
        Scenery(GameTheme.NATURE)
        val done = game(level, level.par).copy(phase = Phase.WON, stars = 3)
        GameScreen(done, GameTheme.NATURE, false, GameActions())
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phone7Daily() = phone("7_daily_challenge") {
        Scenery(GameTheme.CLASSIC)
        DailyScreen(progress, today, {}, {})
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phone8Themes() = phone("8_themes") {
        Scenery(GameTheme.NEON)
        ThemesScreen(GameTheme.NEON, {}, {})
    }

    @Test
    @Config(qualifiers = TABLET_7)
    fun smallTabletGame() = capture("tablet_7/1_game.png", 1080, 1920) { Play(325, GameTheme.CLASSIC, drawn = 5) }

    @Test
    @Config(qualifiers = TABLET_7)
    fun smallTabletLevels() = capture("tablet_7/2_levels.png", 1080, 1920) { LevelMap() }

    @Test
    @Config(qualifiers = TABLET_10)
    fun largeTabletGame() = capture("tablet_10/1_game.png", 1620, 2880) { Play(901, GameTheme.NEON, drawn = 7) }

    @Test
    @Config(qualifiers = TABLET_10)
    fun largeTabletHome() = capture("tablet_10/2_home.png", 1620, 2880) { Home() }

    @Composable
    private fun Play(number: Int, theme: GameTheme, drawn: Int) {
        Scenery(theme)
        GameScreen(game(levels.level(number), drawn), theme, false, GameActions())
    }

    @Composable
    private fun Home() {
        Scenery(GameTheme.CLASSIC)
        HomeScreen(progress, {}, {}, {}, {}, {})
    }

    @Composable
    private fun LevelMap() {
        Scenery(GameTheme.NATURE)
        LevelMapScreen(progress, {}, {})
    }

    private fun game(level: Level, drawn: Int): GameUiState {
        val game = Game(level)
        repeat(drawn) { game.hint() }
        return GameUiState(
            level = level,
            board = game.board,
            connected = level.flows.indices.filter(game::isConnected).toSet(),
            moves = game.moves,
            movesLeft = game.movesLeft,
            secondsLeft = level.timeLimitSeconds,
            hints = 3,
            canUndo = drawn > 0,
        )
    }

    private fun phone(name: String, content: @Composable () -> Unit) = capture("phone/$name.png", 1080, 1920, content)

    private fun capture(name: String, width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { ColorFlowTheme { Box(Modifier.fillMaxSize()) { content() } } }
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        assertEquals("$name width", width, image.width)
        assertEquals("$name height", height, image.height)
        val file = File(out, name).apply { parentFile!!.mkdirs() }
        // Play rejects screenshots and feature graphics that have an alpha channel.
        val opaque = image.copy(Bitmap.Config.ARGB_8888, true).apply { setHasAlpha(false) }
        file.outputStream().use { opaque.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue("$name is too large", file.length() < if (name == "icon.png") 1_048_576 else 8_388_608)
    }

    private companion object {
        const val PHONE = "w432dp-h768dp-400dpi"
        const val TABLET_7 = "w600dp-h1067dp-288dpi"
        const val TABLET_10 = "w810dp-h1440dp-320dpi"
    }
}
