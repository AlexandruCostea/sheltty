package io.github.alexandrucostea.sheltty.ui.home

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.alexandrucostea.sheltty.state.home.HomeLayout
import io.github.alexandrucostea.sheltty.state.home.HomeUiState
import io.github.alexandrucostea.sheltty.ui.widgets.HostedWidgetViews
import io.github.alexandrucostea.sheltty.ui.widgets.StatsWidgetData
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetActions
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetArea

// At least as tall as the screen, so swipe-up-to-search reaches HomeScreen even when
// everything fits.
@Composable
internal fun ScrollingWidgetArea(
    layout: HomeLayout,
    uiState: HomeUiState,
    scrollState: ScrollState,
    onOpenCrab: () -> Unit,
    hostedWidgetViews: HostedWidgetViews,
    widgetActions: WidgetActions
) {
    val statsData = StatsWidgetData(
        stats = uiState.stats,
        sprite = uiState.sprite,
        shell = uiState.theme?.style?.shell.orEmpty(),
        onOpenCrab = onOpenCrab
    )
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewport = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .heightIn(min = viewport)
        ) {
            if (uiState.widgets.isEmpty() && uiState.config != null) {
                Spacer(Modifier.weight(1f))
                EmptyHome()
                Spacer(Modifier.weight(1f))
            } else {
                WidgetArea(
                    widgets = uiState.widgets,
                    columns = layout.columns,
                    stats = statsData,
                    hostedViews = hostedWidgetViews,
                    actions = widgetActions
                )
            }
        }
    }
}
