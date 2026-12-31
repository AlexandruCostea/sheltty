package io.github.alexandrucostea.sheltty.ui.usage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.data.usage.LabeledScreenTimeDay
import io.github.alexandrucostea.sheltty.state.usage.ScreenTimeUiState
import io.github.alexandrucostea.sheltty.state.widgets.toAppUsageBars
import io.github.alexandrucostea.sheltty.ui.common.DoneButton
import io.github.alexandrucostea.sheltty.ui.common.EmptyMessage
import io.github.alexandrucostea.sheltty.ui.common.LoadingLine
import io.github.alexandrucostea.sheltty.ui.common.PagedScreen
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.ScreenTimeChangeLine
import io.github.alexandrucostea.sheltty.ui.common.UsageAccessPrompt
import io.github.alexandrucostea.sheltty.ui.common.UsageBar
import io.github.alexandrucostea.sheltty.ui.common.shortDateFormatter
import io.github.alexandrucostea.sheltty.ui.common.totalAndUnlocksText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme
import java.time.LocalDate

@Composable
fun ScreenTimeScreen(
    uiState: ScreenTimeUiState,
    chrome: ScreenChrome,
    onSelectDay: (LocalDate) -> Unit,
    onAllowAccess: () -> Unit,
    onDone: () -> Unit
) {
    val title = stringResource(R.string.screen_time_title)
    if (uiState !is ScreenTimeUiState.Days) {
        ScreenFrame(
            chrome = chrome,
            title = title,
            footer = { DoneButton(onDone = onDone) }
        ) {
            if (uiState == ScreenTimeUiState.NeedsAccess) {
                UsageAccessPrompt(onAllowAccess)
            } else {
                LoadingLine()
            }
        }
        return
    }

    val days = uiState.daysOldestFirst
    val today = days.last().date
    val todayTab = stringResource(R.string.screen_time_today)
    val yesterdayTab = stringResource(R.string.screen_time_yesterday)
    val dateFormat = shortDateFormatter()
    // A changed set of days restarts the pager, so an old page index never names a new day.
    key(days.map { it.date }) {
        PagedScreen(
            items = days,
            selectedIndex = days.indexOfFirst { it.date == uiState.selected },
            keyOf = { it.date.toEpochDay() },
            titleOf = {
                when (it.date) {
                    today -> todayTab
                    today.minusDays(1) -> yesterdayTab
                    else -> dateFormat.format(it.date)
                }
            },
            emptyTitle = title,
            emptyText = stringResource(R.string.screen_time_day_none),
            subtitle = stringResource(
                if (days.size > 1) {
                    R.string.screen_time_subtitle
                } else {
                    R.string.screen_time_subtitle_single
                }
            ),
            chrome = chrome,
            onSelectPage = { onSelectDay(it.date) },
            onDone = onDone
        ) { day, _ ->
            DayPage(day = day, isToday = day.date == today)
        }
    }
}

@Composable
private fun DayPage(day: LabeledScreenTimeDay, isToday: Boolean) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = LauncherTheme.spacing.lg)
        ) {
            Text(
                text = totalAndUnlocksText(day.totalMs, day.unlocks, isToday = isToday),
                style = LauncherTheme.type.body
            )
            day.changeFromDayBeforeMs?.let { change ->
                ScreenTimeChangeLine(change, isToday = isToday)
            }
        }
        if (day.appsByDuration.isEmpty()) {
            EmptyMessage(
                stringResource(
                    if (isToday) {
                        R.string.screen_time_today_none
                    } else {
                        R.string.screen_time_day_none
                    }
                ),
                Modifier.weight(1f).fillMaxWidth()
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(toAppUsageBars(day.appsByDuration)) { UsageBar(it) }
            }
        }
    }
}
