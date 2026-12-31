package io.github.alexandrucostea.sheltty.ui.folders

import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.state.home.HomeUiState
import io.github.alexandrucostea.sheltty.state.home.HomeViewModel
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetActions

@Composable
fun FolderRoute(
    screen: Screen.Folders,
    uiState: HomeUiState,
    viewModel: HomeViewModel,
    widgetActions: WidgetActions,
    chrome: ScreenChrome,
    onDone: () -> Unit
) {
    FolderScreen(
        initialWidgetIndex = screen.widgetIndex,
        folders = uiState.widgets.filterIsInstance<WidgetUiState.Folder>(),
        chrome = chrome,
        onSelectPage = viewModel::selectFolderPage,
        onOpenApp = widgetActions.onOpenApp,
        onHoldApp = widgetActions.onHoldApp,
        onOpenShortcut = widgetActions.onOpenShortcut,
        onSwapItems = widgetActions.onSwapFolderItems,
        onAddItems = widgetActions.onOpenFolderItems,
        onDone = onDone
    )
}
