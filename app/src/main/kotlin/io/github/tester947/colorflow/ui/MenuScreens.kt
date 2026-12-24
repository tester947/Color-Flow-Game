package io.github.tester947.colorflow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tester947.colorflow.BuildConfig
import io.github.tester947.colorflow.R
import io.github.tester947.colorflow.data.LevelSource
import io.github.tester947.colorflow.data.Player
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun SplashScreen(onPlay: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Logo(84.sp)
        Spacer(Modifier.height(20.dp))
        OutlinedText(stringResource(R.string.tagline), 22.sp)
        Spacer(Modifier.height(48.dp))
        RoundButton(Icons.Play, stringResource(R.string.play), onPlay, size = 104.dp, color = Orange)
    }
}

@Composable
fun HomeScreen(
    state: PlayerUiState,
    onPlay: () -> Unit,
    onLevels: () -> Unit,
    onDaily: () -> Unit,
    onThemes: () -> Unit,
    onSettings: () -> Unit,
    banner: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp).widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            Logo(72.sp)
            InfoPill(
                stringResource(R.string.total_stars, state.totalStars, LevelSource.LEVEL_COUNT * 3),
                Modifier.padding(vertical = 8.dp),
                Icons.Star,
            )
            val wide = Modifier.fillMaxWidth()
            GlossyButton(stringResource(R.string.play_level, state.currentLevel), PlayGreen, onPlay, wide, Icons.Play)
            GlossyButton(stringResource(R.string.levels), Orange, onLevels, wide, Icons.Grid)
            GlossyButton(stringResource(R.string.daily_challenge), Color(0xFF8A3FE0), onDaily, wide, Icons.Calendar)
            GlossyButton(stringResource(R.string.themes), SkyBlue, onThemes, wide, Icons.Palette)
            GlossyButton(stringResource(R.string.settings), Coral, onSettings, wide, Icons.Settings)
        }
        banner()
    }
}

@Composable
fun DailyScreen(state: PlayerUiState, today: LocalDate, onBack: () -> Unit, onPlay: (Long) -> Unit) {
    var monthsBack by rememberSaveable { mutableLongStateOf(0L) }
    val month = YearMonth.from(today).minusMonths(monthsBack)
    val locale = LocalLocale.current.platformLocale
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(stringResource(R.string.daily_challenge), onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            InfoPill(stringResource(R.string.streak, state.streak(today.toEpochDay())), icon = Icons.Crown)
            Panel(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    MonthButton("‹", R.string.previous_month, true) { monthsBack++ }
                    val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
                    OutlinedText("$name ${month.year}", 22.sp)
                    MonthButton("›", R.string.next_month, monthsBack > 0) { monthsBack-- }
                }
                MonthGrid(month, today, locale, state.dailies.keys, onPlay)
            }
            GlossyButton(
                stringResource(if (today.toEpochDay() in state.dailies) R.string.replay_today else R.string.play_today),
                PlayGreen,
                { onPlay(today.toEpochDay()) },
                Modifier.fillMaxWidth(),
                Icons.Play,
            )
        }
    }
}

@Composable
private fun MonthButton(symbol: String, label: Int, enabled: Boolean, onClick: () -> Unit) {
    val description = stringResource(label)
    TextButton(onClick, Modifier.semantics { contentDescription = description }, enabled) {
        Text(symbol, color = Color.White.copy(alpha = if (enabled) 1f else .3f), fontSize = 30.sp)
    }
}

@Composable
private fun MonthGrid(month: YearMonth, today: LocalDate, locale: Locale, done: Set<Long>, onPlay: (Long) -> Unit) {
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    Row(Modifier.fillMaxWidth()) {
        repeat(7) {
            Text(
                firstDay.plus(it.toLong()).getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                Modifier.weight(1f),
                Lavender,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
    }
    val weeks = (lead + month.lengthOfMonth() + 6) / 7
    for (week in 0 until weeks) {
        Row(Modifier.fillMaxWidth()) {
            for (column in 0 until 7) {
                val day = week * 7 + column - lead + 1
                Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp)) {
                    if (day in 1..month.lengthOfMonth()) {
                        val date = month.atDay(day)
                        DayCell(date, date == today, !date.isAfter(today), date.toEpochDay() in done, onPlay)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, isToday: Boolean, isOpen: Boolean, isDone: Boolean, onPlay: (Long) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val doneText = stringResource(R.string.day_done, date.dayOfMonth.toString())
    Box(
        Modifier
            .fillMaxSize()
            .clip(shape)
            .background(
                when {
                    isDone -> PlayGreen
                    isOpen -> Color(0xFF7C5BE6)
                    else -> Color.White.copy(alpha = .08f)
                },
            )
            .then(if (isToday) Modifier.border(3.dp, Gold, shape) else Modifier)
            .clickable(enabled = isOpen, role = Role.Button) { onPlay(date.toEpochDay()) }
            .then(if (isDone) Modifier.semantics { contentDescription = doneText } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (isDone) {
            Icon(Icons.Check, null, Modifier.fillMaxSize(.7f), tint = Color.White)
        } else {
            Text(
                date.dayOfMonth.toString(),
                color = Color.White.copy(alpha = if (isOpen) 1f else .4f),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun ThemesScreen(selected: GameTheme, onBack: () -> Unit, onSelect: (GameTheme) -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(stringResource(R.string.themes), onBack)
        LazyVerticalGrid(
            GridCells.Adaptive(150.dp),
            Modifier.widthIn(max = 720.dp).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(GameTheme.entries) { theme ->
                ThemeCard(theme, theme == selected) { onSelect(theme) }
            }
        }
    }
}

@Composable
private fun ThemeCard(theme: GameTheme, isSelected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .aspectRatio(.82f)
            .shadow(8.dp, shape)
            .clip(shape)
            .border(if (isSelected) 5.dp else 2.5.dp, if (isSelected) Gold else Color.White, shape)
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick),
    ) {
        Scenery(theme)
        Row(
            Modifier.align(Alignment.Center).clip(RoundedCornerShape(14.dp)).background(theme.board).padding(10.dp),
            Arrangement.spacedBy(6.dp),
        ) {
            theme.palette.take(4).forEach { Box(Modifier.size(20.dp).clip(CircleShape).background(it)) }
        }
        OutlinedText(stringResource(theme.title), 20.sp, Modifier.align(Alignment.BottomCenter).padding(12.dp))
        if (isSelected) {
            Icon(
                Icons.Check,
                null,
                Modifier.align(Alignment.TopEnd).padding(12.dp).size(30.dp).clip(CircleShape).background(PlayGreen).padding(4.dp),
                tint = Color.White,
            )
        }
    }
}

data class SettingsActions(
    val back: () -> Unit = {},
    val update: ((Player) -> Player) -> Unit = {},
    val buyPro: () -> Unit = {},
    val restore: () -> Unit = {},
    val privacyPolicy: () -> Unit = {},
    val adChoices: () -> Unit = {},
    val reset: () -> Unit = {},
)

@Composable
fun SettingsScreen(player: Player, proPrice: String?, showAdChoices: Boolean, actions: SettingsActions) {
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader(stringResource(R.string.settings), actions.back)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp).widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Panel(Modifier.fillMaxWidth()) {
                Toggle(stringResource(R.string.sound), player.sound) { on -> actions.update { it.copy(sound = on) } }
                HorizontalDivider(color = Color.White.copy(alpha = .15f))
                Toggle(stringResource(R.string.vibration), player.haptics) { on -> actions.update { it.copy(haptics = on) } }
                HorizontalDivider(color = Color.White.copy(alpha = .15f))
                Toggle(stringResource(R.string.color_letters), player.letters, stringResource(R.string.color_letters_info)) { on ->
                    actions.update { it.copy(letters = on) }
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Crown, null, Modifier.size(32.dp), tint = Gold)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(stringResource(R.string.pro_title), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            stringResource(if (player.pro) R.string.pro_owned else R.string.pro_info),
                            color = Lavender,
                        )
                    }
                }
                if (!player.pro) {
                    Spacer(Modifier.height(12.dp))
                    GlossyButton(
                        proPrice ?: stringResource(R.string.pro_unavailable),
                        PlayGreen,
                        actions.buyPro,
                        Modifier.fillMaxWidth(),
                        enabled = proPrice != null,
                    )
                    LinkRow(stringResource(R.string.restore_purchase), actions.restore)
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                LinkRow(stringResource(R.string.privacy_policy), actions.privacyPolicy)
                if (showAdChoices) LinkRow(stringResource(R.string.ad_choices), actions.adChoices)
                LinkRow(stringResource(R.string.reset_progress)) { confirmReset = true }
            }
            InfoPill(stringResource(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_progress)) },
            text = { Text(stringResource(R.string.reset_question)) },
            confirmButton = {
                TextButton({
                    confirmReset = false
                    actions.reset()
                }) { Text(stringResource(R.string.reset), color = Color(0xFFFF8FA3)) }
            },
            dismissButton = { TextButton({ confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun Toggle(title: String, checked: Boolean, info: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            if (info != null) Text(info, fontSize = 14.sp, color = Lavender)
        }
        Switch(
            checked,
            null,
            colors = SwitchDefaults.colors(checkedTrackColor = PlayGreen, checkedThumbColor = Color.White),
        )
    }
}

@Composable
private fun LinkRow(title: String, onClick: () -> Unit) {
    Text(
        title,
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp),
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
}
