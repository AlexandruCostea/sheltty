package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.ItemsHeader
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.OpenButton
import io.github.alexandrucostea.sheltty.ui.common.ScreenTimeChangeLine
import io.github.alexandrucostea.sheltty.ui.common.UsageAccessPrompt
import io.github.alexandrucostea.sheltty.ui.common.UsageBar
import io.github.alexandrucostea.sheltty.ui.common.totalAndUnlocksText

@Composable
fun ScreenTimeWidget(widget: WidgetUiState.ScreenTime, actions: WidgetActions) {
    val summary = widget.today
    if (summary == null) {
        WidgetFrame(widget, actions) {
            UsageAccessPrompt(actions.onAllowAccess)
        }
        return
    }
    val state = rememberPageState(widget.bars, widget.rows, widget.index)
    val openLabel = stringResource(R.string.widget_screen_time_open_description)
    WidgetFrame(widget, actions) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(
                onClickLabel = openLabel,
                role = Role.Button,
                onClick = actions.onOpenScreenTime
            )
        ) {
            ItemsHeader(
                summary = totalAndUnlocksText(summary.totalMs, summary.unlocks, isToday = true),
                summaryNote = {
                    summary.changeFromDayBeforeMs?.let { ScreenTimeChangeLine(it, isToday = true) }
                }
            ) {
                OpenButton(description = openLabel, onClick = actions.onOpenScreenTime)
            }
            if (summary.appsByDuration.isEmpty()) {
                MutedText(stringResource(R.string.screen_time_today_none))
            }
            state.page.items.forEach { UsageBar(it) }
        }
        WidgetPager(state)
    }
}
