package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.data.system.HomeStats
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.home.StatsBlock

class StatsWidgetData(
    val stats: HomeStats?,
    val sprite: Sprite?,
    val shell: String,
    val onOpenCrab: () -> Unit
)

@Composable
fun StatsWidget(widget: WidgetUiState.Stats, data: StatsWidgetData, actions: WidgetActions) {
    WidgetFrame(widget, actions) {
        StatsBlock(
            stats = data.stats?.viewFor(widget.stats),
            sprite = data.sprite,
            crab = data.stats?.crab,
            shell = data.shell,
            onOpenCrab = data.onOpenCrab
        )
    }
}
