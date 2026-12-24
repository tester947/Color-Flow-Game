package io.github.tester947.colorflow

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tester947.colorflow.core.Flow
import io.github.tester947.colorflow.core.Level
import io.github.tester947.colorflow.core.Mode
import io.github.tester947.colorflow.data.Player
import io.github.tester947.colorflow.ui.GameViewModel
import io.github.tester947.colorflow.ui.Phase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class GameViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val dao = testContainer().dao
    private val classic = Level(
        number = 1,
        size = 3,
        mode = Mode.CLASSIC,
        flows = listOf(Flow(0, listOf(0, 1, 2)), Flow(1, listOf(3, 4, 5)), Flow(2, listOf(6, 7, 8))),
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun test(body: suspend TestScope.() -> Unit) = runTest(dispatcher, testBody = body)

    private fun GameViewModel.draw(vararg cells: Int) {
        press(cells.first())
        cells.drop(1).forEach(::moveTo)
        release()
    }

    private fun GameViewModel.solve() {
        draw(0, 1, 2)
        draw(3, 4, 5)
        draw(6, 7, 8)
    }

    /** Room answers on its own threads, so this waits in real time. */
    private fun TestScope.await(condition: () -> Boolean) {
        repeat(300) {
            runCurrent()
            if (condition()) return
            Thread.sleep(10)
        }
        throw AssertionError("Condition was never met")
    }

    @Test
    fun `winning saves the result`() = test {
        val game = GameViewModel(dao, classic)
        game.solve()
        assertEquals(Phase.WON, game.state.value.phase)
        assertEquals(3, game.state.value.stars)
        await { runBlocking { dao.levelResult(1) } != null }
        assertEquals(3, runBlocking { dao.levelResult(1) }!!.bestMoves)
    }

    @Test
    fun `a daily win is saved for its day and not as a level`() = test {
        val game = GameViewModel(dao, classic, epochDay = 20_000)
        game.solve()
        await { runBlocking { dao.dailyResult(20_000) } != null }
        assertEquals(null, runBlocking { dao.levelResult(1) })
    }

    @Test
    fun `the clock starts on the first touch and running out loses`() = test {
        val game = GameViewModel(dao, classic.copy(mode = Mode.TIME, timeLimitSeconds = 10))
        advanceTimeBy(60_000)
        assertEquals(10, game.state.value.secondsLeft)
        game.draw(0, 1, 2)
        advanceTimeBy(4_001)
        assertEquals(6, game.state.value.secondsLeft)
        advanceTimeBy(6_001)
        assertEquals(Phase.OUT_OF_TIME, game.state.value.phase)
    }

    @Test
    fun `the clock stops in the background`() = test {
        val game = GameViewModel(dao, classic.copy(mode = Mode.TIME, timeLimitSeconds = 10))
        game.draw(0, 1, 2)
        advanceTimeBy(2_001)
        game.setVisible(false)
        advanceTimeBy(60_000)
        assertEquals(8, game.state.value.secondsLeft)
        game.setVisible(true)
        advanceTimeBy(1_001)
        assertEquals(7, game.state.value.secondsLeft)
        game.setVisible(false)
    }

    @Test
    fun `winning stops the clock`() = test {
        val game = GameViewModel(dao, classic.copy(mode = Mode.TIME, timeLimitSeconds = 10))
        game.solve()
        advanceTimeBy(60_000)
        assertEquals(Phase.WON, game.state.value.phase)
    }

    @Test
    fun `extra time and extra moves continue the same attempt`() = test {
        val timed = GameViewModel(dao, classic.copy(mode = Mode.TIME, timeLimitSeconds = 5))
        timed.draw(0, 1, 2)
        advanceTimeBy(5_001)
        timed.continueAfterLoss()
        assertEquals(Phase.PLAYING, timed.state.value.phase)
        assertEquals(setOf(0), timed.state.value.connected)
        advanceTimeBy(1_001)
        assertEquals(GameViewModel.EXTRA_SECONDS - 1, timed.state.value.secondsLeft)
        timed.setVisible(false)

        val limited = GameViewModel(dao, classic.copy(mode = Mode.MOVES, moveLimit = 2))
        limited.draw(0, 1)
        limited.draw(3, 4)
        assertEquals(Phase.OUT_OF_MOVES, limited.state.value.phase)
        limited.draw(6, 7, 8)
        assertEquals(2, limited.state.value.moves)
        limited.continueAfterLoss()
        assertEquals(GameViewModel.EXTRA_MOVES, limited.state.value.movesLeft)
    }

    @Test
    fun `a hint costs one hint and an empty stock changes nothing`() = test {
        val game = GameViewModel(dao, classic)
        game.hint()
        await { game.state.value.connected.size == 1 }
        await { game.state.value.hints == Player.STARTING_HINTS - 1 }
        runBlocking { dao.updatePlayer { it.copy(hints = 0) } }
        await { game.state.value.hints == 0 }
        val board = game.state.value.board
        game.hint()
        repeat(20) {
            runCurrent()
            Thread.sleep(5)
        }
        assertEquals(board, game.state.value.board)
        game.earnHint()
        await { game.state.value.hints == 1 }
    }

    @Test
    fun `restart gives a clean board and a full clock`() = test {
        val game = GameViewModel(dao, classic.copy(mode = Mode.TIME, timeLimitSeconds = 10))
        game.draw(0, 1, 2)
        advanceTimeBy(3_001)
        game.restart()
        advanceTimeBy(20_000)
        assertEquals(10, game.state.value.secondsLeft)
        assertEquals(0, game.state.value.moves)
        assertEquals(Phase.PLAYING, game.state.value.phase)
    }
}
