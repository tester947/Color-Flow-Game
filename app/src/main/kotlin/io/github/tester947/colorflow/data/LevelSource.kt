package io.github.tester947.colorflow.data

import android.content.Context
import io.github.tester947.colorflow.core.Level
import io.github.tester947.colorflow.core.LevelCodec

/** Reads the level packs bundled with the app, so every level works offline. */
class LevelSource(private val context: Context) {
    private val levels by lazy { lines("levels.txt") }
    private val dailies by lazy { lines("daily.txt") }

    fun level(number: Int): Level = LevelCodec.decode(levels[number - 1])

    /** Everyone gets the same board on the same date. */
    fun daily(epochDay: Long): Level =
        LevelCodec.decode(dailies[Math.floorMod(epochDay, dailies.size.toLong()).toInt()])

    private fun lines(name: String): List<String> =
        context.assets.open(name).bufferedReader().useLines { it.toList() }

    companion object {
        const val LEVEL_COUNT = 1000
    }
}
