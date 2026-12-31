package io.github.alexandrucostea.sheltty.ui

import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.core.Theme
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.state.home.HomeUiState
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.ui.about.AboutRoute
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.config.ConfigRoute
import io.github.alexandrucostea.sheltty.ui.crab.CrabScreen
import io.github.alexandrucostea.sheltty.ui.folders.FolderItemsRoute
import io.github.alexandrucostea.sheltty.ui.folders.FolderRoute
import io.github.alexandrucostea.sheltty.ui.home.HomeScreen
import io.github.alexandrucostea.sheltty.ui.lists.ListRoute
import io.github.alexandrucostea.sheltty.ui.prompt.PromptActions
import io.github.alexandrucostea.sheltty.ui.settings.SettingsRoute
import io.github.alexandrucostea.sheltty.ui.shortcuts.ShortcutsRoute
import io.github.alexandrucostea.sheltty.ui.theme.ShelttyTheme
import io.github.alexandrucostea.sheltty.ui.themes.ThemePickerRoute
import io.github.alexandrucostea.sheltty.ui.usage.ScreenTimeRoute
import io.github.alexandrucostea.sheltty.ui.widgets.HostedWidgetViews
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetActions
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetEditorRoute
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetPreviews

@Composable
fun ShelttyApp(
    theme: Theme,
    uiState: HomeUiState,
    viewModels: ScreenViewModels,
    promptActions: PromptActions,
    widgetActions: WidgetActions,
    hostedWidgetViews: HostedWidgetViews,
    widgetPreviews: WidgetPreviews,
    onOpenCrab: () -> Unit,
    onSelectConfigActivity: (ShortcutConfigActivity) -> Unit,
    onReconfigureWidget: (key: String) -> Unit,
    onOpenSource: () -> Unit
) {
    ShelttyTheme(theme) {
        val chrome = ScreenChrome(uiState.statusBar, uiState.notice)
        val home = viewModels.home
        val onBack: () -> Unit = { home.goBack() }
        when (val screen = uiState.screen) {
            Screen.Home -> HomeScreen(
                uiState = uiState,
                promptActions = promptActions,
                onOpenCrab = onOpenCrab,
                hostedWidgetViews = hostedWidgetViews,
                widgetActions = widgetActions
            )
            Screen.Crab -> CrabScreen(uiState = uiState, chrome = chrome, onDone = onBack)
            Screen.Shortcuts -> ShortcutsRoute(
                viewModel = viewModels.shortcuts,
                chrome = chrome,
                onSelectConfigActivity = onSelectConfigActivity
            )
            Screen.Widgets -> WidgetEditorRoute(
                viewModel = viewModels.widgetEditor,
                previews = widgetPreviews,
                chrome = chrome,
                onReconfigure = onReconfigureWidget,
                onDone = onBack
            )
            Screen.Settings -> SettingsRoute(
                viewModel = viewModels.settings,
                chrome = chrome,
                onOpenAbout = home::openAboutFromSettings,
                onDone = onBack
            )
            Screen.Config -> ConfigRoute(viewModel = viewModels.config, chrome = chrome)
            Screen.Theme -> ThemePickerRoute(
                viewModel = viewModels.themePicker,
                chrome = chrome,
                onDone = onBack
            )
            Screen.ScreenTime -> ScreenTimeRoute(
                viewModel = viewModels.screenTime,
                chrome = chrome,
                onDone = onBack
            )
            is Screen.About -> AboutRoute(
                screen = screen,
                viewModel = viewModels.about,
                chrome = chrome,
                onOpenDocument = home::openAboutDocument,
                onOpenSource = onOpenSource,
                onBack = onBack
            )
            is Screen.Lists -> ListRoute(
                screen = screen,
                uiState = uiState,
                viewModel = home,
                widgetActions = widgetActions,
                chrome = chrome,
                onDone = onBack
            )
            is Screen.Folders -> FolderRoute(
                screen = screen,
                uiState = uiState,
                viewModel = home,
                widgetActions = widgetActions,
                chrome = chrome,
                onDone = onBack
            )
            is Screen.FolderItems -> FolderItemsRoute(
                screen = screen,
                uiState = uiState,
                widgetEditor = viewModels.widgetEditor,
                chrome = chrome,
                onDone = onBack
            )
        }
    }
}
