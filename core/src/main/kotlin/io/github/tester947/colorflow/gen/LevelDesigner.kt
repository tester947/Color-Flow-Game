package io.github.tester947.colorflow.gen

import io.github.tester947.colorflow.core.Arrow
import io.github.tester947.colorflow.core.ColorMix
import io.github.tester947.colorflow.core.Flow
import io.github.tester947.colorflow.core.Level
import io.github.tester947.colorflow.core.Lock
import io.github.tester947.colorflow.core.Mode
import kotlin.random.Random

/** Decides the size and rules of each level and turns a [RawBoard] into a playable [Level]. */
object LevelDesigner {
    fun sizeFor(level: Int): Int = when {
        level <= 50 -> 5
        level <= 160 -> 6
        level <= 230 -> 7
        level <= 400 -> 8
        level <= 500 -> 9
        level <= 660 -> 10
        level <= 730 -> 11
        else -> 12
    }

    fun flowCounts(size: Int): IntRange = when (size) {
        5 -> 4..5
        6 -> 5..6
        7 -> 6..7
        else -> size - 1..minOf(size + 1, 12)
    }

    /**
     * New rules arrive one at a time: move limits at 50, time at 110, locked cells at 210, one-way
     * cells at 310 and color mixing at 410. Every Expert level has a special rule.
     */
    fun modeFor(level: Int): Mode {
        val known = buildList {
            if (level >= 50) add(Mode.MOVES)
            if (level >= 110) add(Mode.TIME)
            if (level >= 210) add(Mode.LOCKED)
            if (level >= 310) add(Mode.ONE_WAY)
            if (level >= 410) add(Mode.MIX)
        }
        val every = when {
            level <= 100 -> 10
            level <= 300 -> 5
            level <= 600 -> 3
            level <= 800 -> 2
            else -> 1
        }
        if (known.isEmpty() || level % every != 0) return Mode.CLASSIC
        // The newest rule gets the first slot after it is introduced.
        return known[(known.size - 1 + (level - known.lastIntroducedAt()) / every) % known.size]
    }

    private fun List<Mode>.lastIntroducedAt(): Int = when (last()) {
        Mode.MOVES -> 50
        Mode.TIME -> 110
        Mode.LOCKED -> 210
        Mode.ONE_WAY -> 310
        else -> 410
    }

    fun design(number: Int, board: RawBoard, mode: Mode, random: Random): Level {
        val colors = (0 until maxOf(board.paths.size, 6)).shuffled(random).take(board.paths.size)
        val flows = board.paths.mapIndexed { i, p ->
            Flow(colors[i], if (random.nextBoolean()) p else p.asReversed())
        }
        val level = Level(number, board.size, mode, flows)
        return when (mode) {
            Mode.CLASSIC -> level
            Mode.TIME -> level.copy(timeLimitSeconds = roundUp(20 + level.cellCount * 5 / 4, 5))
            Mode.MOVES -> level.copy(moveLimit = level.par + maxOf(2, level.par / 2))
            Mode.LOCKED -> withLocks(level, random)
            Mode.ONE_WAY -> withArrows(level, random)
            Mode.MIX -> withMixer(level, random)
        }
    }

    /** Locks sit on at most a third of the flows, and the rest are always enough to open them. */
    private fun withLocks(level: Level, random: Random): Level {
        val count = if (level.size >= 10) 3 else 2
        val locked = level.flows.shuffled(random).sortedByDescending { it.solution.size }.take(count)
        val free = level.flows.size - count
        val locks = locked.mapIndexed { i, flow ->
            Lock(flow.solution.inner().random(random), (free - i).coerceAtLeast(2))
        }
        return level.copy(locks = locks)
    }

    private fun withArrows(level: Level, random: Random): Level {
        val count = level.size / 2
        val arrows = level.flows.shuffled(random).take(count).map { flow ->
            val i = random.nextInt(1, flow.solution.size - 1)
            Arrow(flow.solution[i], level.direction(flow.solution[i], flow.solution[i + 1])!!)
        }
        return level.copy(arrows = arrows)
    }

    /** Splits the longest flow in two at a mixer cell. The two halves get mixable colors. */
    private fun withMixer(level: Level, random: Random): Level {
        val whole = level.flows.maxBy { it.solution.size }
        val at = whole.solution.size / 2
        val (first, second) = ColorMix.pairs.random(random)
        val spare = (0 until maxOf(level.flows.size + 1, 6)).filter { it != first && it != second }
            .shuffled(random).iterator()
        val others = (level.flows - whole).map { it.copy(color = spare.next()) }
        val halves = listOf(
            Flow(first, whole.solution.subList(0, at + 1).toList()),
            Flow(second, whole.solution.subList(at, whole.solution.size).reversed()),
        )
        return level.copy(flows = others + halves, mixer = whole.solution[at])
    }

    private fun List<Int>.inner() = subList(1, size - 1)

    private fun roundUp(value: Int, step: Int) = (value + step - 1) / step * step
}
