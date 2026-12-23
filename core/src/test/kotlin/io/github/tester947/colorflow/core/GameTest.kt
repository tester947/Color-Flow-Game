package io.github.tester947.colorflow.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameTest {
    // 0 1 2
    // 3 4 5
    // 6 7 8     The flows run 0-1-2, 3-4-5 and 6-7-8.
    private val level = Level(
        number = 1,
        size = 3,
        mode = Mode.CLASSIC,
        flows = listOf(Flow(0, listOf(0, 1, 2)), Flow(1, listOf(3, 4, 5)), Flow(2, listOf(6, 7, 8))),
    )

    private fun Game.draw(vararg cells: Int): Boolean {
        press(cells.first())
        cells.drop(1).forEach(::moveTo)
        return release()
    }

    @Test
    fun `connecting every flow and filling the board wins`() {
        val game = Game(level)
        game.draw(0, 1, 2)
        game.draw(5, 4, 3)
        assertFalse(game.isSolved)
        game.draw(6, 7, 8)
        assertTrue(game.isSolved)
        assertEquals(3, game.moves)
    }

    @Test
    fun `connecting every flow without filling the board does not win`() {
        val short = level.copy(flows = listOf(Flow(0, listOf(0, 1, 2)), Flow(1, listOf(3, 6, 7, 8, 5, 4))))
        val game = Game(short)
        game.draw(0, 1, 2)
        game.draw(3, 4)
        assertEquals(2, game.connectedCount)
        assertFalse(game.isSolved)
    }

    @Test
    fun `a flow cannot enter another color's dot`() {
        val game = Game(level)
        game.press(0)
        assertFalse(game.moveTo(3))
        assertEquals(listOf(0), game.board.paths[0])
    }

    @Test
    fun `crossing a flow cuts it and retreating restores it`() {
        val game = Game(level)
        game.draw(3, 4, 5)
        game.press(0)
        game.moveTo(1)
        game.moveTo(4)
        assertEquals(emptyList<Int>(), game.board.paths[1])
        game.moveTo(1)
        assertEquals(listOf(3, 4, 5), game.board.paths[1])
    }

    @Test
    fun `a fast drag fills in the cells it skipped`() {
        val game = Game(level)
        game.press(0)
        game.moveTo(2)
        assertEquals(listOf(0, 1, 2), game.board.paths[0])
    }

    @Test
    fun `a finished flow does not run past its dot`() {
        val wide = level.copy(flows = listOf(Flow(0, listOf(0, 1)), Flow(1, listOf(2, 5, 4, 3, 6, 7, 8))))
        val game = Game(wide)
        game.press(0)
        game.moveTo(1)
        assertFalse(game.moveTo(4))
    }

    @Test
    fun `pressing the middle of a flow continues from there`() {
        val game = Game(level)
        game.draw(3, 4, 5)
        game.press(4)
        assertEquals(listOf(3, 4), game.board.paths[1])
    }

    @Test
    fun `tapping a dot clears its flow`() {
        val game = Game(level)
        game.draw(0, 1, 2)
        assertTrue(game.draw(2))
        assertEquals(emptyList<Int>(), game.board.paths[0])
    }

    @Test
    fun `pressing an empty cell does nothing`() {
        val game = Game(level)
        assertFalse(game.press(4))
        assertFalse(game.release())
        assertEquals(0, game.moves)
    }

    @Test
    fun `reworking the same flow is still one move`() {
        val game = Game(level)
        game.draw(0, 1)
        game.draw(1, 2)
        assertEquals(1, game.moves)
        game.draw(3, 4)
        game.draw(0, 1)
        assertEquals(3, game.moves)
    }

    @Test
    fun `undo restores the board but not the move`() {
        val game = Game(level)
        game.draw(0, 1, 2)
        game.draw(3, 4, 5)
        assertTrue(game.undo())
        assertEquals(listOf(0, 1, 2), game.board.paths[0])
        assertEquals(emptyList<Int>(), game.board.paths[1])
        assertEquals(2, game.moves)
        assertTrue(game.undo())
        assertFalse(game.undo())
    }

    @Test
    fun `restart clears everything`() {
        val game = Game(level)
        game.draw(0, 1, 2)
        game.restart()
        assertEquals(0, game.moves)
        assertFalse(game.canUndo)
        assertEquals(0, game.filledCount)
    }

    @Test
    fun `running out of moves ends the attempt until more are added`() {
        val game = Game(level.copy(mode = Mode.MOVES, moveLimit = 2))
        game.draw(0, 1)
        assertFalse(game.outOfMoves)
        game.draw(3, 4)
        assertTrue(game.outOfMoves)
        game.addExtraMoves(5)
        assertFalse(game.outOfMoves)
        assertEquals(5, game.movesLeft)
    }

    @Test
    fun `winning on the last move is not a loss`() {
        val game = Game(level.copy(mode = Mode.MOVES, moveLimit = 3))
        game.draw(0, 1, 2)
        game.draw(3, 4, 5)
        game.draw(6, 7, 8)
        assertTrue(game.isSolved)
        assertFalse(game.outOfMoves)
    }

    @Test
    fun `a locked cell blocks until enough flows connect and then stays open`() {
        val game = Game(level.copy(mode = Mode.LOCKED, locks = listOf(Lock(7, 2))))
        game.press(6)
        assertFalse(game.moveTo(7))
        game.release()
        game.draw(0, 1, 2)
        assertTrue(game.isLockClosed(7))
        game.draw(3, 4, 5)
        assertFalse(game.isLockClosed(7))
        game.draw(3)
        assertFalse(game.isLockClosed(7))
        game.draw(6, 7, 8)
        assertTrue(game.isConnected(2))
    }

    @Test
    fun `a one-way cell can only be left along its arrow`() {
        val game = Game(level.copy(mode = Mode.ONE_WAY, arrows = listOf(Arrow(1, Dir.RIGHT))))
        game.press(2)
        assertFalse(game.moveTo(1))
        game.release()
        game.press(0)
        game.moveTo(1)
        assertFalse(game.moveTo(4))
        assertTrue(game.moveTo(2))
        assertTrue(game.isConnected(0))
    }

    @Test
    fun `two colors meet in a mixer cell`() {
        val mix = Level(
            number = 1,
            size = 3,
            mode = Mode.MIX,
            flows = listOf(
                Flow(0, listOf(0, 1, 2)),
                Flow(1, listOf(8, 5, 2)),
                Flow(2, listOf(3, 4, 7, 6)),
            ),
            mixer = 2,
        )
        val game = Game(mix)
        assertFalse(game.press(2))
        game.draw(0, 1, 2)
        game.draw(8, 5, 2)
        assertTrue(game.isConnected(0) && game.isConnected(1))
        game.press(3)
        game.moveTo(4)
        game.moveTo(1)
        assertFalse("other colors stay out of the mixer", game.moveTo(2))
        game.release()
        game.undo()
        game.draw(3, 4, 7, 6)
        assertTrue(game.isSolved)
    }

    @Test
    fun `a hint fixes one flow and counts as a move`() {
        val game = Game(level)
        game.draw(0, 1, 4)
        assertEquals(0, game.hint())
        assertEquals(listOf(0, 1, 2), game.board.paths[0])
        assertEquals(2, game.moves)
        assertEquals(1, game.hint())
        assertEquals(2, game.hint())
        assertTrue(game.isSolved)
        assertEquals(Game.NONE, game.hint())
    }

    @Test
    fun `fewer moves earn more stars`() {
        assertEquals(3, level.starsFor(3))
        assertEquals(2, level.starsFor(6))
        assertEquals(1, level.starsFor(7))
    }
}
