package io.github.tester947.colorflow.core

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverTest {
    @Test
    fun `counts known boards`() {
        assertEquals(1, Solver.countSolutions(3, listOf(0 to 2, 3 to 5, 6 to 8)))
        assertEquals(0, Solver.countSolutions(3, listOf(0 to 8, 2 to 6)))
        assertEquals(2, Solver.countSolutions(3, listOf(0 to 8)))
    }

    /** The frontier sweep has to agree with trying every path, on random small boards. */
    @Test
    fun `agrees with brute force`() {
        val random = Random(7)
        val seen = IntArray(3)
        repeat(4000) {
            val size = random.nextInt(3, 5)
            val dots = (0 until size * size).shuffled(random).chunked(2).take(random.nextInt(1, 5))
                .map { it[0] to it[1] }
            val expected = bruteForce(size, dots).coerceAtMost(2)
            seen[expected]++
            assertEquals("$size $dots", expected, Solver.countSolutions(size, dots))
        }
        assertTrue("${seen.toList()}", seen.all { it > 20 })
    }

    private fun bruteForce(size: Int, dots: List<Pair<Int, Int>>): Int {
        val used = BooleanArray(size * size)
        dots.forEach { (a, b) ->
            used[a] = true
            used[b] = true
        }
        var filled = dots.size * 2
        fun walk(flow: Int, at: Int): Int {
            var count = 0
            for (d in Dir.entries) {
                val x = at % size + d.dx
                val y = at / size + d.dy
                if (x !in 0 until size || y !in 0 until size) continue
                val next = y * size + x
                if (next == dots[flow].second) {
                    count += when {
                        flow < dots.lastIndex -> walk(flow + 1, dots[flow + 1].first)
                        filled == size * size -> 1
                        else -> 0
                    }
                } else if (!used[next]) {
                    used[next] = true
                    filled++
                    count += walk(flow, next)
                    filled--
                    used[next] = false
                }
            }
            return count
        }
        return walk(0, dots[0].first)
    }
}
