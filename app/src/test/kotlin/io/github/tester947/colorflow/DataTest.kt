package io.github.tester947.colorflow

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.tester947.colorflow.data.LevelSource
import io.github.tester947.colorflow.data.Player
import io.github.tester947.colorflow.monetization.InterstitialPacer
import io.github.tester947.colorflow.ui.PlayerUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class DataTest {
    private val container = testContainer()
    private val dao = container.dao

    @Test
    fun `the app can read every level and the daily for any date`() {
        (1..LevelSource.LEVEL_COUNT).forEach { assertEquals(it, container.levels.level(it).number) }
        assertEquals(container.levels.daily(20_000), container.levels.daily(20_000))
        assertNotEquals(container.levels.daily(20_000), container.levels.daily(20_001))
        container.levels.daily(-1)
    }

    @Test
    fun `a worse replay never lowers a result`() = runTest {
        dao.recordLevel(7, stars = 2, moves = 9)
        dao.recordLevel(7, stars = 3, moves = 5)
        dao.recordLevel(7, stars = 1, moves = 20)
        val result = dao.levelResult(7)!!
        assertEquals(3, result.stars)
        assertEquals(5, result.bestMoves)
    }

    @Test
    fun `hints run out for free players and never for pro players`() = runTest {
        repeat(Player.STARTING_HINTS) { assertTrue(dao.spendHint()) }
        assertFalse(dao.spendHint())
        dao.updatePlayer { it.copy(pro = true) }
        assertTrue(dao.spendHint())
        assertEquals(0, dao.currentPlayer()!!.hints)
    }

    @Test
    fun `resetting progress keeps settings and the purchase`() = runTest {
        dao.updatePlayer { it.copy(theme = "OCEAN", pro = true) }
        dao.recordLevel(1, 3, 5)
        dao.recordDaily(20_000, 3, 5)
        dao.resetProgress()
        assertTrue(dao.levelResults().first().isEmpty())
        assertNull(dao.dailyResult(20_000))
        assertEquals("OCEAN", dao.currentPlayer()!!.theme)
        assertTrue(dao.currentPlayer()!!.pro)
    }

    @Test
    fun `levels unlock one at a time`() = runTest {
        assertEquals(1, PlayerUiState().currentLevel)
        dao.recordLevel(1, 3, 5)
        val state = PlayerUiState(levels = dao.levelResults().first().associateBy { it.level })
        assertEquals(2, state.currentLevel)
        assertTrue(state.isUnlocked(2))
        assertFalse(state.isUnlocked(3))
        dao.recordLevel(1000, 3, 12)
        assertEquals(1000, PlayerUiState(levels = dao.levelResults().first().associateBy { it.level }).currentLevel)
    }

    @Test
    fun `a streak survives until the end of today`() = runTest {
        listOf(100L, 101L, 102L, 98L).forEach { dao.recordDaily(it, 3, 5) }
        val state = PlayerUiState(dailies = dao.dailyResults().first().associateBy { it.epochDay })
        assertEquals(3, state.streak(today = 102))
        assertEquals(3, state.streak(today = 103))
        assertEquals(0, state.streak(today = 104))
    }

    @Test
    fun `interstitials leave new players alone and stay rare`() {
        val pacer = InterstitialPacer(graceLevels = 5, every = 3)
        assertEquals(listOf(8, 11, 14), (1..15).filter { pacer.isDue() })
    }
}
