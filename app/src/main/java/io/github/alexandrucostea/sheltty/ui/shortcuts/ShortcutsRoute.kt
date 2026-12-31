package io.github.alexandrucostea.sheltty.ui.shortcuts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.state.shortcuts.ShortcutsViewModel
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun ShortcutsRoute(
    viewModel: ShortcutsViewModel,
    chrome: ScreenChrome,
    onSelectConfigActivity: (ShortcutConfigActivity) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onSelectConfigActivity) {
        ShortcutsActions(
            onOpenAppShortcut = viewModel::openAppShortcut,
            onDisableAppShortcut = viewModel::disableAppShortcut,
            onOpenAppPicker = viewModel::openAppPicker,
            onClosePicker = viewModel::closePicker,
            onBackInPicker = viewModel::navigateBackInPicker,
            onAppSearchChange = viewModel::setAppSearchQuery,
            onSelectApp = viewModel::selectApp,
            onActionSearchChange = viewModel::setActionSearchQuery,
            onEnableAppShortcut = viewModel::enableAppShortcut,
            onSelectConfigActivity = onSelectConfigActivity
        )
    }
    ShortcutsScreen(chrome = chrome, uiState = uiState, actions = actions)
}
