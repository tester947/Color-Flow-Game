package io.github.tester947.colorflow.gen

import io.github.tester947.colorflow.core.Solver
import kotlin.random.Random

/** A filled board: every path is one flow, and together they cover each cell exactly once. */
class RawBoard(val size: Int, val paths: List<List<Int>>) {
    /** Bends make a board harder to read, and so do long flows. */
    val difficulty: Double
        get() {
            val bends = paths.sumOf { p -> p.windowed(3).count { (a, b, c) -> b - a != c - b } }
            return bends.toDouble() / (size * size) + 1.5 * size / paths.size
        }

    /** The same for every rotation, reflection and recoloring of a board. */
    val fingerprint: String
        get() = (0 until 8).minOf { symmetry ->
            paths.map { p ->
                val a = transform(p.first(), symmetry)
                val b = transform(p.last(), symmetry)
                minOf(a, b) to maxOf(a, b)
            }.sortedWith(compareBy({ it.first }, { it.second })).joinToString(";", "$size/")
        }

    fun turned(symmetry: Int) = RawBoard(size, paths.map { p -> p.map { transform(it, symmetry) } })

    private fun transform(cell: Int, symmetry: Int): Int {
        var x = cell % size
        var y = cell / size
        if (symmetry and 1 != 0) x = size - 1 - x
        if (symmetry and 2 != 0) y = size - 1 - y
        return if (symmetry and 4 != 0) x * size + y else y * size + x
    }
}

/**
 * Builds random boards that have exactly one solution.
 *
 * It cuts a snake over the whole grid into flows, then keeps handing end cells from one flow to a
 * neighboring one. That keeps the board full at every step, so the only thing left to check is
 * that no flow touches itself and that the solution is unique.
 */
object BoardGenerator {
    private const val MIN_LENGTH = 3

    fun generate(size: Int, flowCounts: IntRange, random: Random): RawBoard {
        while (true) {
            val board = attempt(size, flowCounts.random(random), random) ?: continue
            val dots = board.paths.map { it.first() to it.last() }
            if (Solver.countSolutions(size, dots, maxStates = 400_000) == 1) return board
        }
    }

    private fun attempt(size: Int, flows: Int, random: Random): RawBoard? {
        val cells = size * size
        val snake = (0 until cells).map { i ->
            val y = i / size
            if (y % 2 == 0) i else y * size + size - 1 - i % size
        }
        val paths = (0 until flows).map { i ->
            ArrayDeque(snake.subList(i * cells / flows, (i + 1) * cells / flows))
        }
        val owner = IntArray(cells)
        paths.forEachIndexed { i, p -> p.forEach { owner[it] = i } }

        repeat(cells * size * 40) {
            val taker = random.nextInt(flows)
            val atFront = random.nextBoolean()
            val end = if (atFront) paths[taker].first() else paths[taker].last()
            val cell = neighbors(end, size).random(random)
            val giver = owner[cell]
            if (giver == taker || paths[giver].size <= MIN_LENGTH) return@repeat
            if (paths[giver].first() != cell && paths[giver].last() != cell) return@repeat
            if (neighbors(cell, size).count { owner[it] == taker } != 1) return@repeat
            if (paths[giver].first() == cell) paths[giver].removeFirst() else paths[giver].removeLast()
            if (atFront) paths[taker].addFirst(cell) else paths[taker].addLast(cell)
            owner[cell] = taker
        }

        val touchesItself = (0 until cells).any { c ->
            val p = paths[owner[c]]
            val links = if (c == p.first() || c == p.last()) 1 else 2
            neighbors(c, size).count { owner[it] == owner[c] } != links
        }
        return if (touchesItself) null else RawBoard(size, paths.map { it.toList() }).turned(random.nextInt(8))
    }

    private fun neighbors(cell: Int, size: Int): List<Int> = buildList(4) {
        val x = cell % size
        if (cell >= size) add(cell - size)
        if (x < size - 1) add(cell + 1)
        if (cell < size * (size - 1)) add(cell + size)
        if (x > 0) add(cell - 1)
    }
}
