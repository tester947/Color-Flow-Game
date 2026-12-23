package io.github.tester947.colorflow.core

/**
 * Counts the ways to connect every pair of dots while filling the whole board.
 *
 * It sweeps the grid cell by cell and keeps one state per distinct frontier, so the work depends
 * on the board width and not on the number of partial drawings. Each frontier edge holds four
 * bits: empty, a strand tied to a color, or one end of a strand that has met no dot yet. Those
 * loose strands nest like brackets, because flows never cross.
 */
object Solver {
    private const val EMPTY = 0
    private const val OPEN = 1
    private const val CLOSE = 2
    private const val FIRST_COLOR = 3
    const val MAX_FLOWS = 13

    /**
     * Returns 0, 1 or 2, where 2 means "two or more", or -1 if more than [maxStates] frontiers
     * were needed.
     */
    fun countSolutions(size: Int, dots: List<Pair<Int, Int>>, maxStates: Int = Int.MAX_VALUE): Int {
        require(dots.size <= MAX_FLOWS && size <= 15)
        val dotColor = IntArray(size * size)
        dots.forEachIndexed { i, (a, b) ->
            dotColor[a] = FIRST_COLOR + i
            dotColor[b] = FIRST_COLOR + i
        }
        var states = StateMap()
        states.add(0L, 1)
        for (cell in 0 until size * size) {
            val x = cell % size
            val next = StateMap()
            val canRight = x < size - 1
            val canDown = cell / size < size - 1
            states.forEach { state, count ->
                advance(state, x, size, dotColor[cell], canRight, canDown) { next.add(it, count) }
            }
            if (next.size > maxStates) return -1
            states = if (x == size - 1) next.shiftRow() else next
        }
        return states[0L]
    }

    // Slot x is the edge entering the current cell from the left, slot x + 1 the one from above.
    // Afterwards slot x is the edge going down and slot x + 1 the edge going right.
    private inline fun advance(
        state: Long,
        x: Int,
        size: Int,
        dot: Int,
        canRight: Boolean,
        canDown: Boolean,
        emit: (Long) -> Unit,
    ) {
        val left = get(state, x)
        val up = get(state, x + 1)
        val rest = set(set(state, x, EMPTY), x + 1, EMPTY)
        if (dot != 0) {
            if (left != EMPTY && up != EMPTY) return
            if (left == EMPTY && up == EMPTY) {
                if (canDown) emit(set(rest, x, dot))
                if (canRight) emit(set(rest, x + 1, dot))
                return
            }
            val slot = if (left != EMPTY) x else x + 1
            val label = left + up
            if (label >= FIRST_COLOR) {
                if (label == dot) emit(rest)
            } else {
                emit(set(rest, mate(state, slot, size), dot))
            }
            return
        }
        if (left == EMPTY && up == EMPTY) {
            if (canDown && canRight) emit(set(set(rest, x, OPEN), x + 1, CLOSE))
            return
        }
        if (left == EMPTY || up == EMPTY) {
            val label = left + up
            if (canDown) emit(set(rest, x, label))
            if (canRight) emit(set(rest, x + 1, label))
            return
        }
        when {
            left >= FIRST_COLOR && up >= FIRST_COLOR -> if (left == up) emit(rest)
            left >= FIRST_COLOR -> emit(set(rest, mate(state, x + 1, size), left))
            up >= FIRST_COLOR -> emit(set(rest, mate(state, x, size), up))
            left == OPEN && up == CLOSE -> Unit // Would close a loop.
            left == CLOSE && up == OPEN -> emit(rest)
            left == OPEN -> emit(set(rest, mate(state, x + 1, size), OPEN))
            else -> emit(set(rest, mate(state, x, size), CLOSE))
        }
    }

    private fun get(state: Long, slot: Int): Int = ((state ushr (slot * 4)) and 15L).toInt()

    private fun set(state: Long, slot: Int, label: Int): Long =
        (state and (15L shl (slot * 4)).inv()) or (label.toLong() shl (slot * 4))

    private fun mate(state: Long, slot: Int, size: Int): Int {
        val step = if (get(state, slot) == OPEN) 1 else -1
        var depth = 0
        var i = slot
        while (i in 0..size) {
            when (get(state, i)) {
                OPEN -> depth++
                CLOSE -> depth--
            }
            if (depth == 0) return i
            i += step
        }
        error("Unbalanced frontier")
    }

    /** Open addressing hash map from frontier to a solution count capped at two. */
    private class StateMap(capacity: Int = 64) {
        private var keys = LongArray(capacity)
        private var counts = ByteArray(capacity)
        var size = 0
            private set

        fun add(key: Long, count: Int) {
            if (size * 2 >= keys.size) grow()
            val i = find(key)
            if (counts[i].toInt() == 0) {
                keys[i] = key
                size++
            }
            counts[i] = minOf(2, counts[i] + count).toByte()
        }

        operator fun get(key: Long): Int = counts[find(key)].toInt()

        inline fun forEach(action: (Long, Int) -> Unit) {
            for (i in keys.indices) if (counts[i] > 0) action(keys[i], counts[i].toInt())
        }

        /** Moves to the next row, where the first cell has no edge from the left. */
        fun shiftRow(): StateMap {
            val shifted = StateMap(keys.size)
            forEach { key, count -> shifted.add(key shl 4, count) }
            return shifted
        }

        private fun find(key: Long): Int {
            val mask = keys.size - 1
            var h = key * -0x61c8864680b583ebL
            h = h xor (h ushr 32)
            var i = h.toInt() and mask
            while (counts[i] > 0 && keys[i] != key) i = (i + 1) and mask
            return i
        }

        private fun grow() {
            val oldKeys = keys
            val oldCounts = counts
            keys = LongArray(oldKeys.size * 2)
            counts = ByteArray(keys.size)
            for (i in oldKeys.indices) {
                if (oldCounts[i] > 0) {
                    val j = find(oldKeys[i])
                    keys[j] = oldKeys[i]
                    counts[j] = oldCounts[i]
                }
            }
        }
    }
}
