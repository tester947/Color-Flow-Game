package io.github.tester947.colorflow.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.tester947.colorflow.core.Board
import io.github.tester947.colorflow.core.Game
import io.github.tester947.colorflow.core.Level
import io.github.tester947.colorflow.data.GameDao
import io.github.tester947.colorflow.data.Player
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Phase { PLAYING, WON, OUT_OF_TIME, OUT_OF_MOVES }

enum class GameEffect { CONNECT, WIN, LOSE, NO_HINTS }

data class GameUiState(
    val level: Level,
    /** Set for a daily challenge, and null for a numbered level. */
    val epochDay: Long? = null,
    val board: Board,
    val activeFlow: Int = Game.NONE,
    val connected: Set<Int> = emptySet(),
    val moves: Int = 0,
    val movesLeft: Int = 0,
    val secondsLeft: Int = 0,
    val best: Int? = null,
    val hints: Int = 0,
    val unlimitedHints: Boolean = false,
    val canUndo: Boolean = false,
    val phase: Phase = Phase.PLAYING,
    val stars: Int = 0,
)

/** One attempt at one level. */
class GameViewModel(
    private val dao: GameDao,
    private val level: Level,
    private val epochDay: Long? = null,
) : ViewModel() {
    private val game = Game(level)
    private val effectChannel = Channel<GameEffect>(Channel.BUFFERED)
    private var timer: Job? = null
    private var started = false
    private var visible = true

    private val mutableState = MutableStateFlow(
        GameUiState(
            level = level,
            epochDay = epochDay,
            board = game.board,
            movesLeft = game.movesLeft,
            secondsLeft = level.timeLimitSeconds,
        ),
    )
    val state: StateFlow<GameUiState> = mutableState
    val effects = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val best = if (epochDay == null) {
                dao.levelResult(level.number)?.bestMoves
            } else {
                dao.dailyResult(epochDay)?.bestMoves
            }
            mutableState.update { it.copy(best = best) }
        }
        viewModelScope.launch {
            dao.player().collect { player ->
                mutableState.update {
                    it.copy(
                        hints = player?.hints ?: Player.STARTING_HINTS,
                        unlimitedHints = player?.pro == true,
                    )
                }
            }
        }
    }

    private val playing get() = state.value.phase == Phase.PLAYING

    fun press(cell: Int) {
        if (!playing) return
        startClock()
        if (game.press(cell)) publish()
    }

    fun moveTo(cell: Int) {
        if (!playing || game.activeFlow == Game.NONE) return
        val flow = game.activeFlow
        val wasConnected = game.isConnected(flow)
        if (!game.moveTo(cell)) return
        if (!wasConnected && game.isConnected(flow)) effectChannel.trySend(GameEffect.CONNECT)
        publish()
    }

    fun release() {
        if (!playing || game.activeFlow == Game.NONE) return
        game.release()
        settle()
    }

    fun undo() {
        if (playing && game.undo()) publish()
    }

    fun restart() {
        timer?.cancel()
        timer = null
        started = false
        game.restart()
        mutableState.update { it.copy(phase = Phase.PLAYING, stars = 0, secondsLeft = level.timeLimitSeconds) }
        publish()
    }

    fun hint() {
        if (!playing) return
        viewModelScope.launch {
            if (!dao.spendHint()) {
                effectChannel.trySend(GameEffect.NO_HINTS)
                return@launch
            }
            if (!playing) return@launch
            startClock()
            game.hint()
            effectChannel.trySend(GameEffect.CONNECT)
            settle()
        }
    }

    /** Reward for watching an ad from the hint button. */
    fun earnHint() {
        viewModelScope.launch { dao.updatePlayer { it.copy(hints = it.hints + 1) } }
    }

    /** Reward for watching an ad after losing: the attempt goes on from where it stopped. */
    fun continueAfterLoss() {
        when (state.value.phase) {
            Phase.OUT_OF_MOVES -> game.addExtraMoves(EXTRA_MOVES)
            Phase.OUT_OF_TIME -> mutableState.update { it.copy(secondsLeft = EXTRA_SECONDS) }
            else -> return
        }
        mutableState.update { it.copy(phase = Phase.PLAYING) }
        publish()
        runClock()
    }

    /** The clock stops while the app is in the background. */
    fun setVisible(isVisible: Boolean) {
        visible = isVisible
        if (isVisible) runClock() else timer?.cancel()
    }

    private fun startClock() {
        if (started) return
        started = true
        runClock()
    }

    private fun runClock() {
        if (level.timeLimitSeconds == 0 || !started || !visible || !playing) return
        timer?.cancel()
        timer = viewModelScope.launch {
            while (state.value.secondsLeft > 0) {
                delay(1000)
                mutableState.update { it.copy(secondsLeft = it.secondsLeft - 1) }
            }
            game.release()
            publish()
            if (game.isSolved) win() else lose(Phase.OUT_OF_TIME)
        }
    }

    private fun settle() {
        publish()
        if (game.isSolved) win() else if (game.outOfMoves) lose(Phase.OUT_OF_MOVES)
    }

    private fun win() {
        val moves = game.moves
        val stars = level.starsFor(moves)
        mutableState.update { it.copy(phase = Phase.WON, stars = stars, best = minOf(moves, it.best ?: moves)) }
        effectChannel.trySend(GameEffect.WIN)
        viewModelScope.launch {
            if (epochDay == null) {
                dao.recordLevel(level.number, stars, moves)
            } else {
                dao.recordDaily(epochDay, stars, moves)
            }
        }
        timer?.cancel()
    }

    private fun lose(phase: Phase) {
        mutableState.update { it.copy(phase = phase) }
        effectChannel.trySend(GameEffect.LOSE)
        timer?.cancel()
    }

    private fun publish() {
        mutableState.update { old ->
            old.copy(
                board = game.board,
                activeFlow = game.activeFlow,
                connected = level.flows.indices.filterTo(HashSet(), game::isConnected),
                moves = game.moves,
                movesLeft = game.movesLeft,
                canUndo = game.canUndo,
            )
        }
    }

    companion object {
        const val EXTRA_MOVES = 5
        const val EXTRA_SECONDS = 30
    }
}
