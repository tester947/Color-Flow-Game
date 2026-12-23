package io.github.tester947.colorflow

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Plays the real app on a real Android system, with the real database and ads SDK. */
@RunWith(AndroidJUnit4::class)
class SmokeTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun winsTheFirstLevelAndKeepsProgressAfterRecreation() {
        val level = (compose.activity.application as ColorFlowApp).container.levels.level(1)
        compose.waitUntil(30_000) {
            compose.onAllNodes(hasContentDescription("Play")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Play").performClick()
        waitForText("Play level 1")
        compose.onNodeWithText("Play level 1").performClick()
        waitForText("Level 1")
        level.flows.forEach { flow ->
            compose.onNodeWithTag("board").performTouchInput {
                val cell = width.toFloat() / level.size
                fun at(index: Int) = Offset((index % level.size + .5f) * cell, (index / level.size + .5f) * cell)
                down(at(flow.start))
                flow.solution.drop(1).forEach { moveTo(at(it)) }
                up()
            }
        }
        waitForText("Level 1\nComplete!")
        compose.onNodeWithContentDescription("Home").performClick()
        waitForText("Play level 2")
        compose.activityRule.scenario.recreate()
        waitForText("Play level 2")
    }

    private fun waitForText(text: String) {
        compose.waitUntil(30_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }
}
