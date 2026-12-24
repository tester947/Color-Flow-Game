package io.github.tester947.colorflow.core

/** Everything about a board that undo restores. Paths are indexed like [Level.flows]. */
data class Board(val paths: List<List<Int>>, val openLocks: Set<Int>)

/**
 * The rules of the game for one attempt at a level. It has no Android dependencies and is not
 * thread safe. A gesture is [press], any number of [moveTo] calls and then [release].
 */
class Game(val level: Level) {
    private val starts = HashMap<Int, Int>()
    private val arrowAt = level.arrows.associate { it.cell to it.dir }
    private val lockAt = level.locks.associateBy { it.cell }
    private val history = ArrayDeque<Board>()

    /** Board at the start of the gesture. Flows cut by the finger come back if it retreats. */
    private var base: Board
    private var lastMovedFlow = NONE

    var board: Board
        private set
    var activeFlow: Int = NONE
        private set
    var moves: Int = 0
        private set
    var extraMoves: Int = 0
        private set

    init {
        level.flows.forEachIndexed { i, flow ->
            starts[flow.start] = i
            if (flow.end != level.mixer) starts[flow.end] = i
        }
        board = emptyBoard()
        base = board
    }

    val canUndo: Boolean get() = history.isNotEmpty()
    val movesLeft: Int get() = (level.moveLimit + extraMoves - moves).coerceAtLeast(0)
    val outOfMoves: Boolean get() = level.moveLimit > 0 && movesLeft == 0 && !isSolved
    val connectedCount: Int get() = level.flows.indices.count(::isConnected)
    val filledCount: Int get() = board.paths.flatMapTo(HashSet()) { it }.size
    val isSolved: Boolean
        get() = connectedCount == level.flows.size && filledCount == level.cellCount

    fun isConnected(flow: Int): Boolean = isConnected(flow, board.paths[flow])

    fun isLockClosed(cell: Int): Boolean = cell in lockAt && cell !in board.openLocks

    /** Starts a gesture. Returns false when nothing can be drawn from [cell]. */
    fun press(cell: Int): Boolean {
        if (activeFlow != NONE) release()
        base = board
        val dot = starts[cell]
        if (dot != null) {
            activeFlow = dot
            setActivePath(listOf(cell))
            return true
        }
        if (cell == level.mixer) return false
        val flow = board.paths.indexOfFirst { cell in it }
        if (flow == NONE) return false
        activeFlow = flow
        setActivePath(board.paths[flow].let { it.subList(0, it.indexOf(cell) + 1).toList() })
        return true
    }

    /**
     * Drags the finger to [target], which may be several cells away when the finger moves fast.
     * Returns true if the active flow changed.
     */
    fun moveTo(target: Int): Boolean {
        if (activeFlow == NONE) return false
        val before = board.paths[activeFlow]
        val size = level.size
        while (true) {
            val path = board.paths[activeFlow]
            val at = path.last()
            if (at == target) break
            val back = path.indexOf(target)
            if (back >= 0) {
                setActivePath(path.subList(0, back + 1).toList())
                break
            }
            val dx = target % size - at % size
            val dy = target / size - at / size
            val horizontal = if (dx > 0) Dir.RIGHT else Dir.LEFT
            val vertical = if (dy > 0) Dir.DOWN else Dir.UP
            val order = when {
                dx == 0 -> listOf(vertical)
                dy == 0 -> listOf(horizontal)
                kotlin.math.abs(dx) >= kotlin.math.abs(dy) -> listOf(horizontal, vertical)
                else -> listOf(vertical, horizontal)
            }
            if (order.none { step(level.neighbor(at, it)) }) break
        }
        return board.paths[activeFlow] != before
    }

    /** Ends the gesture and counts it as a move if it changed the board. */
    fun release(): Boolean {
        if (activeFlow == NONE) return false
        val flow = activeFlow
        activeFlow = NONE
        // A lone dot is the same as an empty flow.
        if (board.paths[flow].size == 1) board = board.withPath(flow, emptyList())
        if (board == base) return false
        commit(flow)
        return true
    }

    /** Restores the previous board. The moves already spent still count. */
    fun undo(): Boolean {
        activeFlow = NONE
        board = history.removeLastOrNull() ?: return false
        base = board
        lastMovedFlow = NONE
        return true
    }

    fun restart() {
        history.clear()
        activeFlow = NONE
        lastMovedFlow = NONE
        moves = 0
        extraMoves = 0
        board = emptyBoard()
        base = board
    }

    fun addExtraMoves(count: Int) {
        extraMoves += count
    }

    /** Draws one flow of the solution. Returns its index, or [NONE] if nothing is left to show. */
    fun hint(): Int {
        if (activeFlow != NONE) release()
        val flow = level.flows.indices.firstOrNull { i ->
            !matchesSolution(i) && level.flows[i].solution.none(::isLockClosed)
        } ?: return NONE
        base = board
        activeFlow = flow
        setActivePath(level.flows[flow].solution)
        activeFlow = NONE
        lastMovedFlow = NONE
        commit(flow)
        lastMovedFlow = NONE
        return flow
    }

    private fun commit(flow: Int) {
        history.addLast(base)
        if (flow != lastMovedFlow) moves++
        lastMovedFlow = flow
        val connected = connectedCount
        val opened = level.locks.filter { it.opensAt <= connected }.map { it.cell }
        board = board.copy(openLocks = board.openLocks + opened)
        base = board
    }

    private fun matchesSolution(flow: Int): Boolean {
        val path = board.paths[flow]
        val solution = level.flows[flow].solution
        return path == solution || path == solution.asReversed()
    }

    private fun isConnected(flow: Int, path: List<Int>): Boolean {
        if (path.size < 2) return false
        val (a, b) = level.flows[flow].let { it.start to it.end }
        return (path.first() == a && path.last() == b) || (path.first() == b && path.last() == a)
    }

    private fun step(next: Int): Boolean {
        val path = board.paths[activeFlow]
        val at = path.last()
        val back = path.indexOf(next)
        if (back >= 0) {
            // Only a direct retreat is allowed here, so a diagonal drag can't erase a loop.
            if (back != path.size - 2) return false
            setActivePath(path.dropLast(1))
            return true
        }
        if (isConnected(activeFlow, path) || isLockClosed(next)) return false
        val dir = level.direction(at, next) ?: return false
        arrowAt[at]?.let { if (it != dir) return false }
        arrowAt[next]?.let { if (level.neighbor(next, it) == at) return false }
        if (next == level.mixer) {
            if (level.flows[activeFlow].end != level.mixer) return false
        } else {
            val owner = starts[next]
            if (owner != null && owner != activeFlow) return false
        }
        setActivePath(path + next)
        return true
    }

    /** Applies the active path on top of [base], cutting every other flow it runs over. */
    private fun setActivePath(path: List<Int>) {
        val taken = path.toHashSet()
        if (level.mixer != Level.NO_CELL) taken.remove(level.mixer)
        board = base.copy(
            paths = base.paths.mapIndexed { i, other ->
                if (i == activeFlow) {
                    path
                } else {
                    val cut = other.indexOfFirst { it in taken }
                    when {
                        cut < 0 -> other
                        cut <= 1 -> emptyList()
                        else -> other.subList(0, cut).toList()
                    }
                }
            },
        )
    }

    private fun Board.withPath(flow: Int, path: List<Int>) =
        copy(paths = paths.mapIndexed { i, p -> if (i == flow) path else p })

    private fun emptyBoard() = Board(level.flows.map { emptyList() }, emptySet())

    companion object {
        const val NONE = -1
    }
}
