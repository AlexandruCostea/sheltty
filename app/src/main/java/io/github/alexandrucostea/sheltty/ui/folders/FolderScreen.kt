package io.github.alexandrucostea.sheltty.ui.folders

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.EmptyMessage
import io.github.alexandrucostea.sheltty.ui.common.PagedScreen
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.rememberReordering
import io.github.alexandrucostea.sheltty.ui.widgets.FolderHeader
import io.github.alexandrucostea.sheltty.ui.widgets.FolderItemRow
import io.github.alexandrucostea.sheltty.ui.widgets.widgetTitleText

@Composable
fun FolderScreen(
    initialWidgetIndex: Int,
    folders: List<WidgetUiState.Folder>,
    chrome: ScreenChrome,
    onSelectPage: (widgetIndex: Int) -> Unit,
    onOpenApp: (String) -> Unit,
    onHoldApp: (String) -> Unit,
    onOpenShortcut: (String) -> Unit,
    onSwapItems: (widgetIndex: Int, firstId: String, secondId: String) -> Unit,
    onAddItems: (widgetIndex: Int) -> Unit,
    onDone: () -> Unit
) {
    PagedScreen(
        items = folders,
        selectedIndex = folders.indexOfFirst { it.index == initialWidgetIndex },
        keyOf = { it.index },
        titleOf = { widgetTitleText(it.title) },
        countOf = { it.items.size },
        emptyTitle = stringResource(R.string.folder_screen_title_empty),
        emptyText = stringResource(R.string.folder_screen_empty),
        subtitle = stringResource(
            if (folders.size > 1) {
                R.string.folder_screen_subtitle
            } else {
                R.string.folder_screen_subtitle_single
            }
        ),
        chrome = chrome,
        onSelectPage = { onSelectPage(it.index) },
        onDone = onDone
    ) { widget, _ ->
        FolderPage(
            widget = widget,
            onOpenApp = onOpenApp,
            onHoldApp = onHoldApp,
            onOpenShortcut = onOpenShortcut,
            onSwapItems = { first, second -> onSwapItems(widget.index, first, second) },
            onAddItems = { onAddItems(widget.index) }
        )
    }
}

@Composable
private fun FolderPage(
    widget: WidgetUiState.Folder,
    onOpenApp: (String) -> Unit,
    onHoldApp: (String) -> Unit,
    onOpenShortcut: (String) -> Unit,
    onSwapItems: (String, String) -> Unit,
    onAddItems: () -> Unit
) {
    val reordering = rememberReordering(widget.canReorder, widget.index)

    Column(modifier = Modifier.fillMaxSize()) {
        FolderHeader(widget, reordering, onAddItems)
        if (widget.items.isEmpty()) {
            EmptyMessage(
                stringResource(R.string.folder_empty),
                Modifier.weight(1f).fillMaxWidth()
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                itemsIndexed(widget.items, key = { _, item -> item.id }) { index, _ ->
                    FolderItemRow(
                        items = widget.items,
                        index = index,
                        reordering = reordering.value,
                        onOpenApp = onOpenApp,
                        onHoldApp = onHoldApp,
                        onOpenShortcut = onOpenShortcut,
                        onSwapItems = onSwapItems
                    )
                    RowDivider()
                }
            }
        }
    }
}
