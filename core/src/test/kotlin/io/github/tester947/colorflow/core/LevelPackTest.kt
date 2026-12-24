package io.github.tester947.colorflow.core

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks every bundled level, so a level that can't be won can never ship. */
class LevelPackTest {
    private val dir = File(System.getProperty("levels.dir"))
    private val levels = read("levels.txt")
    private val dailies = read("daily.txt")

    private fun read(name: String) = File(dir, name).readLines().map(LevelCodec::decode)

    @Test
    fun `there are 1000 levels in order and a year of dailies`() {
        assertEquals((1..1000).toList(), levels.map { it.number })
        assertTrue(dailies.size >= 366)
    }

    @Test
    fun `board sizes follow the blueprint bands`() {
        val allowed = mapOf(
            Band.BEGINNER to 5..6,
            Band.EASY to 6..8,
            Band.MEDIUM to 8..10,
            Band.HARD to 10..12,
            Band.EXPERT to 12..12,
        )
        levels.forEach { assertTrue("level ${it.number}", it.size in allowed.getValue(Band.of(it.number))) }
        levels.zipWithNext { a, b -> assertTrue("level ${b.number} shrinks", b.size >= a.size) }
    }

    @Test
    fun `special rules arrive in stages and every expert level is special`() {
        assertTrue(levels.take(49).all { it.mode == Mode.CLASSIC })
        assertTrue(levels.filter { it.number > 800 }.none { it.mode == Mode.CLASSIC })
        Mode.entries.forEach { mode -> assertTrue("$mode", levels.count { it.mode == mode } >= 50) }
    }

    @Test
    fun `solutions fill the board with one color per flow`() {
        (levels + dailies).forEach { level ->
            val cells = level.flows.flatMap { it.solution }
            val shared = if (level.mode == Mode.MIX) 1 else 0
            assertEquals("level ${level.number}", level.cellCount + shared, cells.size)
            assertEquals("level ${level.number}", level.cellCount, cells.toSet().size)
            assertEquals("level ${level.number} colors", level.flows.size, level.flows.map { it.color }.toSet().size)
            assertTrue("level ${level.number} palette", level.flows.all { it.color in 0 until Solver.MAX_FLOWS })
        }
    }

    @Test
    fun `every board is different`() {
        val boards = (levels + dailies).map { l -> l.size to l.flows.map { setOf(it.start, it.end) }.toSet() }
        assertEquals(boards.size, boards.toSet().size)
    }

    @Test
    fun `every board has exactly one solution`() {
        val bad = (levels + dailies).parallelStream()
            .filter { Solver.countSolutions(it.size, wholeFlows(it)) != 1 }
            .map { it.number }
            .toList()
        assertEquals(emptyList<Int>(), bad)
    }

    @Test
    fun `every level can be won by hand with three stars`() {
        (levels + dailies).forEach { level ->
            val game = Game(level)
            // Flows behind locks go last, which is what the lock asks of the player.
            level.flows.sortedBy { f -> level.locks.any { it.cell in f.solution } }.forEach { flow ->
                assertTrue("level ${level.number}", game.press(flow.start))
                flow.solution.drop(1).forEach(game::moveTo)
                game.release()
            }
            assertTrue("level ${level.number} ${level.mode}", game.isSolved)
            assertEquals(level.par, game.moves)
            assertEquals(3, level.starsFor(game.moves))
            assertTrue(level.moveLimit == 0 || game.moves <= level.moveLimit)
        }
    }

    @Test
    fun `every level can be won with hints alone`() {
        (levels + dailies).forEach { level ->
            val game = Game(level)
            while (game.hint() != Game.NONE) Unit
            assertTrue("level ${level.number} ${level.mode}", game.isSolved)
        }
    }

    @Test
    fun `special levels carry their rule`() {
        (levels + dailies).forEach { level ->
            assertEquals(level.mode == Mode.TIME, level.timeLimitSeconds > 0)
            assertEquals(level.mode == Mode.MOVES, level.moveLimit > 0)
            assertEquals(level.mode == Mode.LOCKED, level.locks.isNotEmpty())
            assertEquals(level.mode == Mode.ONE_WAY, level.arrows.isNotEmpty())
            assertEquals(level.mode == Mode.MIX, level.mixer != Level.NO_CELL)
        }
    }

    @Test
    fun `encoding a level and reading it back changes nothing`() {
        (levels + dailies).forEach { assertEquals(it, LevelCodec.decode(LevelCodec.encode(it))) }
    }

    /** The mixing halves are one flow as far as uniqueness goes. */
    private fun wholeFlows(level: Level): List<Pair<Int, Int>> {
        val (halves, whole) = level.flows.partition { it.end == level.mixer }
        return whole.map { it.start to it.end } +
            if (halves.isEmpty()) emptyList() else listOf(halves[0].start to halves[1].start)
    }
}
