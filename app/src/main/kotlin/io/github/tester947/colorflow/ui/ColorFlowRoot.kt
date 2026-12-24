package io.github.tester947.colorflow.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.tester947.colorflow.AppContainer
import io.github.tester947.colorflow.R
import io.github.tester947.colorflow.data.LevelSource
import io.github.tester947.colorflow.data.Player
import java.time.LocalDate

/**
 * Screens are plain route strings, so the back stack survives process death as is. A game route
 * is `level/12` or `daily/20446`.
 */
private object Route {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val MAP = "map"
    const val DAILY = "daily"
    const val THEMES = "themes"
    const val SETTINGS = "settings"
    fun level(number: Int) = "level/$number"
    fun daily(epochDay: Long) = "daily/$epochDay"
}

@Composable
fun ColorFlowRoot(container: AppContainer, today: () -> LocalDate = LocalDate::now) {
    val players: PlayerViewModel = viewModel(
        factory = viewModelFactory { initializer { PlayerViewModel(container.dao) } },
    )
    val state by players.state.collectAsStateWithLifecycle()
    val theme = GameTheme.of(state.player.theme)
    val context = LocalContext.current
    val activity = LocalActivity.current
    var stack by rememberSaveable { mutableStateOf(arrayListOf(Route.SPLASH)) }

    fun open(route: String) {
        stack = ArrayList(stack + route)
    }

    fun replace(route: String) {
        stack = ArrayList(stack.dropLast(1) + route)
    }

    fun back() {
        if (stack.size > 1) stack = ArrayList(stack.dropLast(1))
    }

    fun home() {
        stack = arrayListOf(Route.HOME)
    }

    val sounds = remember { Sounds(context.applicationContext) }
    DisposableEffect(Unit) { onDispose(sounds::release) }
    val banner: @Composable () -> Unit = { if (state.loaded && !state.player.pro) container.ads.Banner(Modifier) }

    ColorFlowTheme {
        BackHandler(stack.size > 1) { back() }
        Box(Modifier.fillMaxSize()) {
            Scenery(theme)
            when (val route = stack.last()) {
                Route.SPLASH -> SplashScreen { home() }
                Route.HOME -> HomeScreen(
                    state,
                    onPlay = { open(Route.level(state.currentLevel)) },
                    onLevels = { open(Route.MAP) },
                    onDaily = { open(Route.DAILY) },
                    onThemes = { open(Route.THEMES) },
                    onSettings = { open(Route.SETTINGS) },
                    banner = banner,
                )
                Route.MAP -> LevelMapScreen(state, ::back, { open(Route.level(it)) }, banner)
                Route.DAILY -> DailyScreen(state, today(), ::back) { open(Route.daily(it)) }
                Route.THEMES -> ThemesScreen(theme, ::back) { choice ->
                    players.update { it.copy(theme = choice.name) }
                }
                Route.SETTINGS -> {
                    val price by container.billing.price.collectAsStateWithLifecycle()
                    val adChoices by container.ads.privacyOptionsRequired.collectAsStateWithLifecycle()
                    SettingsScreen(
                        state.player,
                        price,
                        adChoices,
                        SettingsActions(
                            back = ::back,
                            update = players::update,
                            buyPro = { activity?.let(container.billing::buy) },
                            restore = container.billing::restore,
                            privacyPolicy = { context.openPrivacyPolicy() },
                            adChoices = { activity?.let(container.ads::showPrivacyOptions) },
                            reset = players::resetProgress,
                        ),
                    )
                }
                else -> GameRoute(
                    route = route,
                    container = container,
                    player = state.player,
                    theme = theme,
                    sounds = sounds,
                    activity = activity,
                    onBack = ::back,
                    onHome = ::home,
                    onSettings = { open(Route.SETTINGS) },
                    onNext = { number ->
                        if (number != null && number < LevelSource.LEVEL_COUNT) replace(Route.level(number + 1)) else back()
                    },
                )
            }
        }
    }
}

@Composable
private fun GameRoute(
    route: String,
    container: AppContainer,
    player: Player,
    theme: GameTheme,
    sounds: Sounds,
    activity: Activity?,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onSettings: () -> Unit,
    onNext: (Int?) -> Unit,
) {
    val (kind, id) = route.split('/')
    val epochDay = if (kind == Route.DAILY) id.toLong() else null
    val game: GameViewModel = viewModel(
        key = route,
        factory = viewModelFactory {
            initializer {
                val level = epochDay?.let(container.levels::daily) ?: container.levels.level(id.toInt())
                GameViewModel(container.dao, level, epochDay)
            }
        },
    )
    val state by game.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val noAd = stringResource(R.string.no_ad)
    val haptics = LocalHapticFeedback.current
    val settings by rememberUpdatedState(player)

    fun rewarded(onEarned: () -> Unit) {
        if (settings.pro) return onEarned()
        activity ?: return
        container.ads.showRewarded(activity) { earned ->
            if (earned) onEarned() else Toast.makeText(context, noAd, Toast.LENGTH_SHORT).show()
        }
    }

    // Leaving after a win is the only place an interstitial may appear.
    fun leave(then: () -> Unit) {
        val won = game.state.value.phase == Phase.WON
        // The view model outlives this screen, so a later visit has to start from a clean board.
        game.restart()
        if (won && activity != null && !settings.pro) container.ads.afterLevel(activity, then) else then()
    }

    LifecycleResumeEffect(game) {
        game.setVisible(true)
        onPauseOrDispose { game.setVisible(false) }
    }
    LaunchedEffect(game) {
        game.effects.collect { effect ->
            val sound = when (effect) {
                GameEffect.CONNECT -> Sounds.Effect.CONNECT
                GameEffect.WIN -> Sounds.Effect.WIN
                GameEffect.LOSE -> Sounds.Effect.LOSE
                GameEffect.NO_HINTS -> Sounds.Effect.TAP
            }
            if (settings.sound) sounds.play(sound)
            if (settings.haptics) {
                haptics.performHapticFeedback(
                    if (effect == GameEffect.WIN) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                )
            }
            if (effect == GameEffect.NO_HINTS) rewarded(game::earnHint)
        }
    }
    BackHandler { leave(onBack) }

    GameScreen(
        state,
        theme,
        player.letters,
        GameActions(
            back = { leave(onBack) },
            settings = onSettings,
            press = game::press,
            move = game::moveTo,
            release = game::release,
            undo = game::undo,
            restart = game::restart,
            hint = game::hint,
            earnHint = { rewarded(game::earnHint) },
            next = { leave { onNext(if (epochDay == null) id.toInt() else null) } },
            home = { leave(onHome) },
            continueAfterLoss = { rewarded(game::continueAfterLoss) },
        ),
    )
}

private fun Context.openPrivacyPolicy() {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, getString(R.string.privacy_url).toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
    }
}
