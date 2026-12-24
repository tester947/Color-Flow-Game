package io.github.tester947.colorflow.core

/**
 * One level per line, fields split by `|`:
 * `number|size|mode|time|moves|flows|locks|arrows|mixer`, where a flow is
 * `color:startCell:DIRECTIONS`.
 */
object LevelCodec {
    fun encode(level: Level): String = listOf(
        level.number,
        level.size,
        level.mode.code,
        level.timeLimitSeconds,
        level.moveLimit,
        level.flows.joinToString(",") { flow ->
            val steps = flow.solution.zipWithNext { a, b -> level.direction(a, b)!!.code }
            "${flow.color}:${flow.start}:${steps.joinToString("")}"
        },
        level.locks.joinToString(",") { "${it.cell}:${it.opensAt}" },
        level.arrows.joinToString(",") { "${it.cell}:${it.dir.code}" },
        level.mixer,
    ).joinToString("|")

    fun decode(line: String): Level {
        val f = line.split('|')
        require(f.size == 9) { "Bad level line: $line" }
        val shell = Level(f[0].toInt(), f[1].toInt(), Mode.of(f[2][0]), emptyList())
        return shell.copy(
            timeLimitSeconds = f[3].toInt(),
            moveLimit = f[4].toInt(),
            flows = f[5].items { parts ->
                val cells = mutableListOf(parts[1].toInt())
                for (c in parts[2]) {
                    val next = shell.neighbor(cells.last(), Dir.of(c))
                    require(next != Level.NO_CELL) { "Path leaves the board: $line" }
                    cells += next
                }
                Flow(parts[0].toInt(), cells)
            },
            locks = f[6].items { Lock(it[0].toInt(), it[1].toInt()) },
            arrows = f[7].items { Arrow(it[0].toInt(), Dir.of(it[1][0])) },
            mixer = f[8].toInt(),
        )
    }

    private fun <T> String.items(parse: (List<String>) -> T): List<T> =
        if (isEmpty()) emptyList() else split(',').map { parse(it.split(':')) }
}
