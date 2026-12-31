package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.OpenButton
import io.github.alexandrucostea.sheltty.ui.common.rememberReordering

@Composable
fun FolderWidget(widget: WidgetUiState.Folder, actions: WidgetActions) {
    val reordering = rememberReordering(widget.canReorder, widget.index)
    val state = rememberPageState(widget.items, widget.rows, widget.index)

    WidgetFrame(widget, actions) {
        FolderHeader(widget, reordering, onAdd = { actions.onOpenFolderItems(widget.index) }) {
            OpenButton(
                description = stringResource(R.string.widget_folder_open_description),
                onClick = { actions.onOpenFolder(widget.index) }
            )
        }
        if (widget.items.isEmpty()) MutedText(stringResource(R.string.folder_empty))
        for (index in state.page.startIndex until state.page.endIndex) {
            FolderItemRow(
                items = widget.items,
                index = index,
                reordering = reordering.value,
                onOpenApp = actions.onOpenApp,
                onHoldApp = actions.onHoldApp,
                onOpenShortcut = actions.onOpenShortcut,
                onSwapItems = { first, second ->
                    actions.onSwapFolderItems(widget.index, first, second)
                }
            )
        }
        WidgetPager(state)
    }
}
