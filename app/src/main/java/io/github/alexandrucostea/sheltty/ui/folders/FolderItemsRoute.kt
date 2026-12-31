package io.github.alexandrucostea.sheltty.ui.folders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexandrucostea.sheltty.state.home.HomeUiState
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorViewModel
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun FolderItemsRoute(
    screen: Screen.FolderItems,
    uiState: HomeUiState,
    widgetEditor: WidgetEditorViewModel,
    chrome: ScreenChrome,
    onDone: () -> Unit
) {
    val editorState by widgetEditor.uiState.collectAsStateWithLifecycle()
    FolderItemsScreen(
        folder = uiState.widgets.filterIsInstance<WidgetUiState.Folder>()
            .firstOrNull { it.index == screen.widgetIndex },
        choices = editorState.folderChoices,
        error = editorState.error,
        chrome = chrome,
        onToggleItem = { itemId -> widgetEditor.toggleFolderItem(screen.widgetIndex, itemId) },
        onDone = onDone
    )
}
