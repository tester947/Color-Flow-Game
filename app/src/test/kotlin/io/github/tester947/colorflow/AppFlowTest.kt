package io.github.tester947.colorflow

import android.app.Activity
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tester947.colorflow.core.Mode
import io.github.tester947.colorflow.data.Player
import io.github.tester947.colorflow.monetization.Ads
import io.github.tester947.colorflow.monetization.FakeAds
import io.github.tester947.colorflow.ui.ColorFlowRoot
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Walks through the real screens with a real database. Only ads and billing are faked. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, qualifiers = "w411dp-h891dp-420dpi")
class AppFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 23)
    private lateinit var app: AppContainer

    private fun launch(container: AppContainer = testContainer(), setup: suspend AppContainer.() -> Unit = {}) {
        app = container
        runBlocking { setup(container) }
        compose.setContent { ColorFlowRoot(container) { today } }
        compose.onNodeWithContentDescription("Play").performClick()
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        compose.waitUntil(10_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitForText(text: String) = waitFor(hasText(text))

    @Test
    fun `a new player can play and win the first two levels`() {
        launch()
        waitForText("Play level 1")
        compose.onNodeWithText("Play level 1").performClick()
        compose.onNodeWithTag("board").solve(app.levels.level(1))
        waitForText("Level 1\nComplete!")
        compose.onNodeWithText("Next").performClick()
        waitForText("Level 2")
        compose.onNodeWithTag("board").solve(app.levels.level(2))
        waitForText("Level 2\nComplete!")
        compose.onNodeWithContentDescription("Home").performClick()
        waitForText("Play level 3")
        waitForText("6 / 3000")
    }

    @Test
    fun `one level of each mode and the last level can be won by touch`() {
        val source = testContainer().levels
        val picks = Mode.entries.map { mode -> (1..1000).first { source.level(it).mode == mode } } + 1000
        launch { dao.recordLevel(999, 3, 12) }
        waitForText("Play level 1000")
        compose.onNodeWithText("Levels").performClick()
        picks.forEach { number ->
            compose.onNodeWithTag("map").performScrollToNode(hasContentDescription("Level $number"))
            compose.onNodeWithContentDescription("Level $number").performClick()
            compose.onNodeWithTag("board").solve(app.levels.level(number))
            waitForText("Level $number\nComplete!")
            if (number == 1000) {
                compose.onNodeWithText("Next").performClick()
            } else {
                compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            }
            compose.waitForIdle()
        }
        compose.onNodeWithTag("map").assertIsDisplayed()
    }

    @Test
    fun `locked levels do not open`() {
        launch()
        compose.onNodeWithText("Levels").performClick()
        compose.onNodeWithTag("map").performScrollToNode(hasContentDescription("Level 5, locked"))
        compose.onNodeWithContentDescription("Level 5, locked").assertIsNotEnabled()
        compose.onNodeWithText("Expert 801–1000").performScrollTo().performClick()
        waitFor(hasContentDescription("Level 802, locked"))
        compose.onNodeWithContentDescription("Level 802, locked").assertIsDisplayed()
    }

    @Test
    fun `undo restart and hint work from their buttons`() {
        launch()
        waitForText("Play level 1")
        compose.onNodeWithText("Play level 1").performClick()
        val level = app.levels.level(1)
        compose.onNodeWithContentDescription("Undo").assertIsNotEnabled()
        compose.onNodeWithTag("board").drag(level, level.flows[0].solution)
        waitForText("Moves: 1")
        waitForConnected(1)
        compose.onNodeWithContentDescription("Undo").performClick()
        waitForConnected(0)
        compose.onNodeWithContentDescription("Hint").performClick()
        waitForConnected(1)
        waitForText("2")
        compose.onNodeWithContentDescription("Watch an ad for a hint").performClick()
        waitForText("3")
        compose.onNodeWithContentDescription("Restart").performClick()
        waitForText("Moves: 0")
        waitForConnected(0)
    }

    private fun waitForConnected(count: Int) {
        val flows = app.levels.level(1).flows.size
        waitFor(hasContentDescription("Puzzle board, 5 by 5. $count of $flows flows connected."))
    }

    @Test
    fun `finishing the daily challenge fills in the calendar`() {
        launch()
        compose.onNodeWithText("Daily Challenge").performClick()
        waitForText("0-day streak")
        compose.onNodeWithText("Play today").performScrollTo().performClick()
        compose.onNodeWithTag("board").solve(app.levels.daily(today.toEpochDay()))
        waitForText("Daily Challenge\nComplete!")
        compose.onNodeWithText("Done").performClick()
        waitForText("1-day streak")
        compose.onNodeWithContentDescription("23, done").assertIsDisplayed()
        compose.onNodeWithText("24").assertIsNotEnabled()
    }

    @Test
    fun `theme and settings are remembered`() {
        launch()
        compose.onNodeWithText("Themes").performScrollTo().performClick()
        compose.onNodeWithText("Ocean").performClick()
        waitFor(hasText("Ocean") and isSelected())
        assertEquals("OCEAN", runBlocking { app.dao.currentPlayer() }?.theme)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Settings").performScrollTo().performClick()
        compose.onNodeWithText("Sound").performClick()
        compose.waitUntil(10_000) { runBlocking { app.dao.currentPlayer()?.sound } == false }
    }

    @Test
    fun `resetting progress asks first`() {
        launch { dao.recordLevel(1, 3, 5) }
        waitForText("Play level 2")
        compose.onNodeWithText("Settings").performScrollTo().performClick()
        compose.onNodeWithText("Reset progress").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertTrue(runBlocking { app.dao.levelResult(1) } != null)
        compose.onNodeWithText("Reset progress").performScrollTo().performClick()
        compose.onNodeWithText("Reset").performClick()
        compose.waitUntil(10_000) { runBlocking { app.dao.levelResult(1) } == null }
    }

    @Test
    fun `an unavailable ad gives no reward`() {
        val noAds = object : Ads by FakeAds() {
            override fun showRewarded(activity: Activity, onResult: (Boolean) -> Unit) = onResult(false)
        }
        launch(testContainer(noAds))
        waitForText("Play level 1")
        compose.onNodeWithText("Play level 1").performClick()
        compose.onNodeWithContentDescription("Watch an ad for a hint").performClick()
        compose.waitForIdle()
        assertEquals(Player.STARTING_HINTS, runBlocking { app.dao.currentPlayer() ?: Player() }.hints)
    }

    @Test
    fun `pro hides the ad button and shows as active`() {
        launch(testContainer(price = "$2.99")) { dao.updatePlayer { it.copy(pro = true) } }
        compose.onNodeWithText("Settings").performScrollTo().performClick()
        waitForText("Active. Thank you!")
        compose.onNodeWithText("$2.99").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Play level 1").performClick()
        waitForText("∞")
        compose.onNodeWithContentDescription("Watch an ad for a hint").assertDoesNotExist()
    }
}
