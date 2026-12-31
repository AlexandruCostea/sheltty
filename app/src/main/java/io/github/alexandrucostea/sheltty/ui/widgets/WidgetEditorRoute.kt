package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorViewModel
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun WidgetEditorRoute(
    viewModel: WidgetEditorViewModel,
    previews: WidgetPreviews,
    chrome: ScreenChrome,
    onReconfigure: (key: String) -> Unit,
    onDone: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onReconfigure) {
        WidgetEditorActions(
            onOpenPicker = viewModel::openPicker,
            onClosePicker = viewModel::closePicker,
            onQueryChange = viewModel::setQuery,
            onAddBuiltIn = viewModel::addBuiltInWidget,
            onAddApp = viewModel::addAppWidget,
            onMoveUp = viewModel::moveUp,
            onMoveDown = viewModel::moveDown,
            onRemove = viewModel::tryRemove,
            onSetTitle = viewModel::setTitle,
            onSetRows = viewModel::setRows,
            onToggleStat = viewModel::toggleStat,
            onReconfigure = onReconfigure
        )
    }
    WidgetEditorScreen(
        uiState = uiState,
        actions = actions,
        previews = previews,
        chrome = chrome,
        onDone = onDone
    )
}
