package io.github.tester947.colorflow

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.tester947.colorflow.core.Level
import io.github.tester947.colorflow.data.GameDatabase
import io.github.tester947.colorflow.data.LevelSource
import io.github.tester947.colorflow.monetization.Ads
import io.github.tester947.colorflow.monetization.FakeAds
import io.github.tester947.colorflow.monetization.FakeBilling

fun testContainer(ads: Ads = FakeAds(), price: String? = null): AppContainer {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val db = Room.inMemoryDatabaseBuilder(app, GameDatabase::class.java).allowMainThreadQueries().build()
    return AppContainer(db.dao(), LevelSource(app), ads, FakeBilling(price))
}

/** Drags a finger along the solution of each flow, locked flows last. */
fun SemanticsNodeInteraction.solve(level: Level) {
    level.flows.sortedBy { f -> level.locks.any { it.cell in f.solution } }.forEach { drag(level, it.solution) }
}

fun SemanticsNodeInteraction.drag(level: Level, cells: List<Int>) {
    performTouchInput {
        val cell = width.toFloat() / level.size
        fun at(index: Int) = Offset((index % level.size + .5f) * cell, (index / level.size + .5f) * cell)
        down(at(cells.first()))
        cells.drop(1).forEach { moveTo(at(it)) }
        up()
    }
}
