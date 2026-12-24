package io.github.tester947.colorflow.gen

import io.github.tester947.colorflow.core.Level
import io.github.tester947.colorflow.core.LevelCodec
import io.github.tester947.colorflow.core.Mode
import java.io.File
import java.util.stream.IntStream
import kotlin.random.Random

private const val SEED = 947_2026L
private const val LEVELS = 1000
private const val DAILIES = 400

fun main(args: Array<String>) {
    val dir = File(args[0])
    val seen = HashSet<String>()

    val sizes = (1..LEVELS).map(LevelDesigner::sizeFor)
    val boards = uniqueBoards(sizes, SEED, seen)
    // Within each run of 20 same-size levels, start easy and build up.
    val ordered = boards.indices.groupBy { sizes[it] to it / 20 }.values
        .flatMap { chunk -> chunk.map(boards::get).sortedBy { it.difficulty } }
    write(File(dir, "levels.txt"), ordered) { LevelDesigner.modeFor(it) }

    val dailySizes = (0 until DAILIES).map { 7 + it % 3 }
    val modes = listOf(Mode.CLASSIC, Mode.TIME, Mode.CLASSIC, Mode.MIX, Mode.ONE_WAY, Mode.MOVES, Mode.LOCKED)
    write(File(dir, "daily.txt"), uniqueBoards(dailySizes, SEED + 1, seen)) { modes[it % modes.size] }
}

private fun write(file: File, boards: List<RawBoard>, modeFor: (Int) -> Mode) {
    val levels: List<Level> = boards.mapIndexed { i, board ->
        LevelDesigner.design(i + 1, board, modeFor(i + 1), Random(SEED * 31 + i))
    }
    file.writeText(levels.joinToString("\n", postfix = "\n", transform = LevelCodec::encode))
    println("${file.name}: ${levels.size} levels, ${file.length()} bytes")
}

/** Each slot has its own random stream, so the result does not depend on thread timing. */
private fun uniqueBoards(sizes: List<Int>, seed: Long, seen: MutableSet<String>): List<RawBoard> {
    val boards = arrayOfNulls<RawBoard>(sizes.size)
    var pending = sizes.indices.toList()
    var round = 0
    while (pending.isNotEmpty()) {
        val slots = pending.toIntArray()
        IntStream.of(*slots).parallel().forEach { i ->
            val random = Random(seed * 1_000_003 + i * 1009L + round)
            boards[i] = BoardGenerator.generate(sizes[i], LevelDesigner.flowCounts(sizes[i]), random)
        }
        pending = pending.filterNot { seen.add(boards[it]!!.fingerprint) }
        round++
    }
    return boards.map { it!! }
}
