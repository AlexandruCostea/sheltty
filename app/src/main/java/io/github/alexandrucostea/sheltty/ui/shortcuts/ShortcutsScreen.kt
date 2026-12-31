package io.github.alexandrucostea.sheltty.ui.shortcuts

import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.state.shortcuts.ShortcutPicker
import io.github.alexandrucostea.sheltty.state.shortcuts.ShortcutsUiState
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun ShortcutsScreen(chrome: ScreenChrome, uiState: ShortcutsUiState, actions: ShortcutsActions) {
    when (val picker = uiState.picker) {
        ShortcutPicker.AppList -> AppShortcutAppPicker(
            chrome = chrome,
            hasHostPermission = uiState.hasHostPermission,
            query = uiState.appSearchQuery,
            apps = uiState.appGroups,
            loading = uiState.pickerLoading,
            onQueryChange = actions.onAppSearchChange,
            onSelectApp = actions.onSelectApp,
            onCancel = actions.onClosePicker
        )
        is ShortcutPicker.AppActions -> AppShortcutActionPicker(
            chrome = chrome,
            appLabel = picker.appLabel,
            query = uiState.actionSearchQuery,
            showSearch = uiState.hasManyAppActions,
            actions = uiState.appActions,
            onQueryChange = actions.onActionSearchChange,
            onEnable = actions.onEnableAppShortcut,
            onLaunchCreator = actions.onSelectConfigActivity,
            onBack = actions.onBackInPicker,
            onCancel = actions.onClosePicker
        )
        ShortcutPicker.Closed -> EnabledShortcutsScreen(
            chrome = chrome,
            uiState = uiState,
            onOpen = actions.onOpenAppShortcut,
            onDisable = actions.onDisableAppShortcut,
            onAdd = actions.onOpenAppPicker
        )
    }
}
