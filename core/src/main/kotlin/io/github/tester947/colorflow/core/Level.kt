package io.github.tester947.colorflow.core

/** Rule set a level is played with. */
enum class Mode(val code: Char) {
    CLASSIC('C'),
    TIME('T'),
    MOVES('M'),
    LOCKED('L'),
    ONE_WAY('O'),
    MIX('X');

    companion object {
        fun of(code: Char): Mode = entries.first { it.code == code }
    }
}

enum class Band(val first: Int, val last: Int, val title: String) {
    BEGINNER(1, 100, "Beginner"),
    EASY(101, 300, "Easy+"),
    MEDIUM(301, 600, "Medium"),
    HARD(601, 800, "Hard"),
    EXPERT(801, 1000, "Expert");

    companion object {
        fun of(level: Int): Band = entries.first { level in it.first..it.last }
    }
}

enum class Dir(val dx: Int, val dy: Int, val code: Char) {
    UP(0, -1, 'U'),
    RIGHT(1, 0, 'R'),
    DOWN(0, 1, 'D'),
    LEFT(-1, 0, 'L');

    companion object {
        fun of(code: Char): Dir = entries.first { it.code == code }
    }
}

/**
 * One color on the board. [solution] is the cell path of the intended solution, and its first and
 * last cells are the two dots the player connects. In a color mix level the last cell of the two
 * mixing flows is the shared mixer cell.
 */
data class Flow(val color: Int, val solution: List<Int>) {
    val start: Int get() = solution.first()
    val end: Int get() = solution.last()
}

/** A cell that stays closed until [opensAt] flows are connected. */
data class Lock(val cell: Int, val opensAt: Int)

/** A cell that a flow may only leave in direction [dir]. */
data class Arrow(val cell: Int, val dir: Dir)

data class Level(
    val number: Int,
    val size: Int,
    val mode: Mode,
    val flows: List<Flow>,
    val timeLimitSeconds: Int = 0,
    val moveLimit: Int = 0,
    val locks: List<Lock> = emptyList(),
    val arrows: List<Arrow> = emptyList(),
    val mixer: Int = NO_CELL,
) {
    val cellCount: Int get() = size * size

    /** The fewest moves that can solve the board: one per flow. */
    val par: Int get() = flows.size

    val threeStarMoves: Int get() = par + par / 4
    val twoStarMoves: Int get() = par * 2

    fun neighbor(cell: Int, dir: Dir): Int {
        val x = cell % size + dir.dx
        val y = cell / size + dir.dy
        return if (x in 0 until size && y in 0 until size) y * size + x else NO_CELL
    }

    fun direction(from: Int, to: Int): Dir? = Dir.entries.firstOrNull { neighbor(from, it) == to }

    /** 3 stars at or near par, 2 for a tidy solve, 1 for any solve. */
    fun starsFor(moves: Int): Int = when {
        moves <= threeStarMoves -> 3
        moves <= twoStarMoves -> 2
        else -> 1
    }

    companion object {
        const val NO_CELL = -1
    }
}

/** The three supported color mixes, as palette indexes. */
object ColorMix {
    const val RED = 0
    const val BLUE = 1
    const val YELLOW = 3

    /** Pairs of flow colors that can share a mixer cell. */
    val pairs = listOf(RED to BLUE, RED to YELLOW, BLUE to YELLOW)
}
