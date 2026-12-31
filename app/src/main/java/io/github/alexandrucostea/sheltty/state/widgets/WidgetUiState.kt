package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.ListItem
import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.data.usage.LabeledScreenTimeDay
import io.github.alexandrucostea.sheltty.state.UserMessage

sealed interface AppWidgetBinding {
    data class Bound(val appWidgetId: Int) : AppWidgetBinding

    data object NeedsBind : AppWidgetBinding

    data object Uninstalled : AppWidgetBinding
}

sealed interface WidgetUiState {
    val index: Int
    val title: WidgetTitle

    data class Stats(
        override val index: Int,
        override val title: WidgetTitle,
        val stats: List<StatKey>
    ) : WidgetUiState

    data class ItemList(
        override val index: Int,
        override val title: WidgetTitle,
        val key: String,
        val rows: Int,
        val items: List<ListItem>,
        val error: UserMessage?
    ) : WidgetUiState {
        val doneCount: Int = items.count { it.done }
        val openCount: Int = items.size - doneCount

        // Open and done items only switch places among themselves.
        val canReorder: Boolean get() = openCount > 1 || doneCount > 1
    }

    data class ScreenTime(
        override val index: Int,
        override val title: WidgetTitle,
        val rows: Int,
        val today: LabeledScreenTimeDay?
    ) : WidgetUiState {
        val bars: List<AppUsageBar> = toAppUsageBars(today?.appsByDuration.orEmpty())
    }

    data class Folder(
        override val index: Int,
        override val title: WidgetTitle,
        val rows: Int,
        val items: List<FolderItem>
    ) : WidgetUiState {
        val canReorder: Boolean get() = items.size > 1
    }

    data class App(
        override val index: Int,
        override val title: WidgetTitle,
        val rows: Int,
        val key: String,
        val provider: String,
        val binding: AppWidgetBinding
    ) : WidgetUiState
}
