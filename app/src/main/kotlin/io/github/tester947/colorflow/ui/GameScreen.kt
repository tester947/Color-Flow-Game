package io.github.tester947.colorflow.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import io.github.tester947.colorflow.R
import io.github.tester947.colorflow.core.Mode

/** What the player can do on the game screen. */
data class GameActions(
    val back: () -> Unit = {},
    val settings: () -> Unit = {},
    val press: (Int) -> Unit = {},
    val move: (Int) -> Unit = {},
    val release: () -> Unit = {},
    val undo: () -> Unit = {},
    val restart: () -> Unit = {},
    val hint: () -> Unit = {},
    val earnHint: () -> Unit = {},
    val next: () -> Unit = {},
    val home: () -> Unit = {},
    val continueAfterLoss: () -> Unit = {},
)

@Composable
fun GameScreen(state: GameUiState, theme: GameTheme, letters: Boolean, actions: GameActions) {
    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            val space = this
            val board: @Composable (Modifier) -> Unit = { modifier ->
                BoardView(state, theme, letters, actions.press, actions.move, actions.release, modifier)
            }
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        board(Modifier.size(min(space.maxHeight, space.maxWidth * .6f)))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(
                        Modifier.widthIn(max = 400.dp).weight(.8f).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GameHeader(state, actions)
                        Spacer(Modifier.height(20.dp))
                        GameControls(state, actions)
                    }
                }
            } else {
                // Leaves room for the header and controls on short screens.
                val side = min(maxWidth, maxHeight - 300.dp)
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    GameHeader(state, actions, Modifier.widthIn(max = 560.dp))
                    Spacer(Modifier.weight(1f))
                    board(Modifier.size(side))
                    Spacer(Modifier.weight(1f))
                    GameControls(state, actions)
                    Spacer(Modifier.weight(.6f))
                }
            }
        }
        AnimatedVisibility(state.phase != Phase.PLAYING, enter = fadeIn()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = .55f))
                    // Keeps touches away from the board underneath.
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .safeDrawingPadding(),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.animateEnterExit(enter = scaleIn(initialScale = .7f))) {
                    if (state.phase == Phase.WON) WinPanel(state, actions) else LossPanel(state, actions)
                }
            }
        }
    }
}

@Composable
private fun GameHeader(state: GameUiState, actions: GameActions, modifier: Modifier = Modifier) {
    val level = state.level
    val title = if (state.epochDay == null) {
        stringResource(R.string.level_number, level.number)
    } else {
        stringResource(R.string.daily_challenge)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth()) {
            RoundButton(Icons.Back, stringResource(R.string.back), actions.back, Modifier.align(Alignment.CenterStart), 48.dp)
            OutlinedText(title, 24.sp, Modifier.align(Alignment.Center))
            RoundButton(
                Icons.Settings,
                stringResource(R.string.settings),
                actions.settings,
                Modifier.align(Alignment.CenterEnd),
                48.dp,
            )
        }
        // The stars this attempt can still earn.
        Stars(level.starsFor(state.moves), 32.dp, Modifier.padding(vertical = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoPill(
                if (level.moveLimit > 0) {
                    stringResource(R.string.moves_left, state.movesLeft)
                } else {
                    stringResource(R.string.moves, state.moves)
                },
                color = if (level.moveLimit > 0 && state.movesLeft <= 2) Coral else Ink,
            )
            if (level.timeLimitSeconds > 0) {
                InfoPill(
                    stringResource(R.string.time_left, state.secondsLeft / 60, state.secondsLeft % 60),
                    icon = Icons.Timer,
                    color = if (state.secondsLeft <= 10) Coral else Ink,
                )
            } else {
                InfoPill(stringResource(R.string.best, state.best?.toString() ?: stringResource(R.string.no_best)))
            }
            InfoPill(stringResource(R.string.board_size, level.size), icon = Icons.Grid)
        }
        InfoPill(ruleFor(state), Modifier.padding(top = 8.dp), color = Purple)
    }
}

@Composable
private fun ruleFor(state: GameUiState): String = stringResource(
    when (state.level.mode) {
        Mode.CLASSIC -> if (state.epochDay == null && state.level.number == 1) R.string.rule_first else R.string.rule_classic
        Mode.TIME -> R.string.rule_time
        Mode.MOVES -> R.string.rule_moves
        Mode.LOCKED -> R.string.rule_locked
        Mode.ONE_WAY -> R.string.rule_one_way
        Mode.MIX -> R.string.rule_mix
    },
)

@Composable
private fun GameControls(state: GameUiState, actions: GameActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
        RoundButton(Icons.Undo, stringResource(R.string.undo), actions.undo, size = 60.dp, enabled = state.canUndo)
        RoundButton(Icons.Restart, stringResource(R.string.restart), actions.restart, size = 60.dp)
        RoundButton(
            Icons.Hint,
            stringResource(R.string.hint),
            actions.hint,
            size = 60.dp,
            badge = if (state.unlimitedHints) stringResource(R.string.unlimited) else state.hints.toString(),
        )
        if (!state.unlimitedHints) {
            RoundButton(
                Icons.Video,
                stringResource(R.string.get_hint),
                actions.earnHint,
                size = 60.dp,
                badge = stringResource(R.string.plus_one),
                badgeColor = PlayGreen,
            )
        }
    }
}

@Composable
private fun WinPanel(state: GameUiState, actions: GameActions) {
    Panel(Modifier.padding(24.dp).widthIn(max = 360.dp)) {
        Stars(state.stars, 72.dp, Modifier.padding(top = 18.dp), arched = true)
        OutlinedText(
            if (state.epochDay == null) {
                stringResource(R.string.level_complete, state.level.number)
            } else {
                stringResource(R.string.daily_complete)
            },
            32.sp,
            Modifier.padding(vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        InfoPill(stringResource(R.string.solved_in, state.moves))
        Spacer(Modifier.height(20.dp))
        GlossyButton(
            stringResource(if (state.epochDay == null) R.string.next else R.string.done),
            PlayGreen,
            actions.next,
            Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            RoundButton(Icons.Home, stringResource(R.string.home), actions.home, color = Coral)
            RoundButton(Icons.Restart, stringResource(R.string.restart), actions.restart, color = SkyBlue)
        }
    }
}

@Composable
private fun LossPanel(state: GameUiState, actions: GameActions) {
    val outOfTime = state.phase == Phase.OUT_OF_TIME
    Panel(Modifier.padding(24.dp).widthIn(max = 360.dp)) {
        OutlinedText(
            stringResource(if (outOfTime) R.string.out_of_time else R.string.out_of_moves),
            34.sp,
            Modifier.padding(vertical = 14.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        GlossyButton(
            if (outOfTime) {
                stringResource(R.string.extra_seconds, GameViewModel.EXTRA_SECONDS)
            } else {
                stringResource(R.string.extra_moves, GameViewModel.EXTRA_MOVES)
            },
            Orange,
            actions.continueAfterLoss,
            Modifier.fillMaxWidth(),
            icon = if (state.unlimitedHints) Icons.Crown else Icons.Video,
        )
        Spacer(Modifier.height(12.dp))
        GlossyButton(stringResource(R.string.try_again), PlayGreen, actions.restart, Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        RoundButton(Icons.Home, stringResource(R.string.home), actions.home, color = Coral)
    }
}
