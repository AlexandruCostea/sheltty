package io.github.alexandrucostea.sheltty.platform

import io.github.alexandrucostea.sheltty.state.home.HomeViewModel
import io.github.alexandrucostea.sheltty.state.usage.ScreenTimeViewModel
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorViewModel
import io.github.alexandrucostea.sheltty.ui.prompt.PromptActions
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetActions

internal fun widgetActionsOf(
    homeViewModel: HomeViewModel,
    widgetEditorViewModel: WidgetEditorViewModel,
    screenTimeViewModel: ScreenTimeViewModel
) = WidgetActions(
    onToggleItem = homeViewModel::toggleListItem,
    onSwapListItems = homeViewModel::swapListItems,
    onAddListItem = homeViewModel::openListWithAddFocused,
    onClearDone = homeViewModel::clearDoneItems,
    onOpenList = homeViewModel::openList,
    onOpenFolder = homeViewModel::openFolder,
    onOpenFolderItems = homeViewModel::openFolderItems,
    onRename = widgetEditorViewModel::setTitle,
    onSwapFolderItems = widgetEditorViewModel::swapItems,
    onOpenShortcut = homeViewModel::openShortcut,
    onHoldApp = homeViewModel::showAppActions,
    onOpenApp = homeViewModel::openWidgetApp,
    onOpenScreenTime = {
        screenTimeViewModel.resetToLoading()
        homeViewModel.openScreenTime()
    },
    onAllowAccess = {
        if (screenTimeViewModel.openAccessSettingsOrNotify()) {
            widgetEditorViewModel.clearError()
        }
    },
    onBind = widgetEditorViewModel::bindImportedWidget,
    onRemove = widgetEditorViewModel::tryRemove
)

internal fun promptActionsOf(homeViewModel: HomeViewModel) = PromptActions(
    onOpenSearch = homeViewModel::openSearch,
    onQueryChange = homeViewModel::changeQuery,
    onMoveSelection = homeViewModel::moveSelection,
    onSubmit = homeViewModel::submit,
    onEscape = { homeViewModel.goBack() },
    onOpenEntry = homeViewModel::openSearchResult,
    onRunCommand = homeViewModel::runMatchedCommand,
    onRunAppAction = homeViewModel::activateAppActionRow
)
