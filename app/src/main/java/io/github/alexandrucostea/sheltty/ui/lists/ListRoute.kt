package io.github.alexandrucostea.sheltty.ui.lists

import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.state.home.HomeUiState
import io.github.alexandrucostea.sheltty.state.home.HomeViewModel
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetActions

@Composable
fun ListRoute(
    screen: Screen.Lists,
    uiState: HomeUiState,
    viewModel: HomeViewModel,
    widgetActions: WidgetActions,
    chrome: ScreenChrome,
    onDone: () -> Unit
) {
    ListScreen(
        initialKey = screen.key,
        lists = uiState.widgets.filterIsInstance<WidgetUiState.ItemList>(),
        focusAdd = uiState.focusListAddField,
        chrome = chrome,
        onConsumeFocusAdd = viewModel::consumeListAddFieldFocus,
        onSelectPage = viewModel::selectListPage,
        onToggleItem = widgetActions.onToggleItem,
        onSwapItems = widgetActions.onSwapListItems,
        onAddItem = viewModel::addListItem,
        onClearDone = widgetActions.onClearDone,
        onDone = onDone
    )
}
