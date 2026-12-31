package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.OpenButton
import io.github.alexandrucostea.sheltty.ui.common.rememberReordering

@Composable
fun ListWidget(widget: WidgetUiState.ItemList, actions: WidgetActions) {
    val reordering = rememberReordering(widget.canReorder, widget.index, widget.key)

    WidgetFrame(widget, actions) {
        ListHeader(widget, reordering, onClearDone = { actions.onClearDone(widget.key) }) {
            FrameButton(
                text = stringResource(R.string.plus_glyph),
                description = stringResource(R.string.list_add_item),
                onClick = { actions.onAddListItem(widget.key) }
            )
            OpenButton(
                description = stringResource(R.string.widget_list_open_description),
                onClick = { actions.onOpenList(widget.key) }
            )
        }
        if (widget.items.isEmpty()) {
            if (widget.error == null) MutedText(stringResource(R.string.list_empty))
        } else {
            val state = rememberPageState(widget.items, widget.rows, widget.index, widget.key)
            for (index in state.page.startIndex until state.page.endIndex) {
                ListRow(
                    items = widget.items,
                    index = index,
                    reordering = reordering.value,
                    onToggleItem = { actions.onToggleItem(widget.key, it) },
                    onSwapItems = { first, second ->
                        actions.onSwapListItems(widget.key, first, second)
                    }
                )
            }
            WidgetPager(state)
        }
    }
}
