package io.github.tester947.colorflow.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.tester947.colorflow.data.DailyResult
import io.github.tester947.colorflow.data.GameDao
import io.github.tester947.colorflow.data.LevelResult
import io.github.tester947.colorflow.data.LevelSource
import io.github.tester947.colorflow.data.Player
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlayerUiState(
    val player: Player = Player(),
    val levels: Map<Int, LevelResult> = emptyMap(),
    val dailies: Map<Long, DailyResult> = emptyMap(),
    val loaded: Boolean = false,
) {
    /** The next level to play. Finishing the last one leaves it selected. */
    val currentLevel: Int get() = ((levels.keys.maxOrNull() ?: 0) + 1).coerceAtMost(LevelSource.LEVEL_COUNT)
    val totalStars: Int get() = levels.values.sumOf { it.stars }

    fun isUnlocked(level: Int): Boolean = level <= currentLevel

    /** Days in a row up to today. Today only counts once it is done. */
    fun streak(today: Long): Int {
        var day = if (today in dailies) today else today - 1
        var count = 0
        while (day in dailies) {
            count++
            day--
        }
        return count
    }
}

/** Progress and settings, shared by every screen outside a level. */
class PlayerViewModel(private val dao: GameDao) : ViewModel() {
    val state: StateFlow<PlayerUiState> =
        combine(dao.player(), dao.levelResults(), dao.dailyResults()) { player, levels, dailies ->
            PlayerUiState(
                player = player ?: Player(),
                levels = levels.associateBy { it.level },
                dailies = dailies.associateBy { it.epochDay },
                loaded = true,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, PlayerUiState())

    fun update(change: (Player) -> Player) {
        viewModelScope.launch { dao.updatePlayer(change) }
    }

    fun resetProgress() {
        viewModelScope.launch { dao.resetProgress() }
    }
}
