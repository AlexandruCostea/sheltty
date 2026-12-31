package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.state.widgets.dealIntoColumns
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun WidgetArea(
    widgets: List<WidgetUiState>,
    columns: Int,
    stats: StatsWidgetData,
    hostedViews: HostedWidgetViews,
    actions: WidgetActions
) {
    val gap = LauncherTheme.spacing.gap
    if (columns <= 1) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            widgets.forEach { WidgetCard(it, stats, hostedViews, actions) }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Top
        ) {
            dealIntoColumns(widgets, columns).forEach { column ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    column.forEach { WidgetCard(it, stats, hostedViews, actions) }
                }
            }
        }
    }
}

@Composable
private fun WidgetCard(
    widget: WidgetUiState,
    stats: StatsWidgetData,
    hostedViews: HostedWidgetViews,
    actions: WidgetActions
) {
    when (widget) {
        is WidgetUiState.Stats -> StatsWidget(widget, stats, actions)
        is WidgetUiState.ItemList -> ListWidget(widget, actions)
        is WidgetUiState.ScreenTime -> ScreenTimeWidget(widget, actions)
        is WidgetUiState.Folder -> FolderWidget(widget, actions)
        is WidgetUiState.App -> AppWidgetFrame(widget, hostedViews, actions)
    }
}
