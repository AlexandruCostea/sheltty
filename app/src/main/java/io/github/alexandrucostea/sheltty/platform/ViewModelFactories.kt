package io.github.alexandrucostea.sheltty.platform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import io.github.alexandrucostea.sheltty.data.about.AboutRepository
import io.github.alexandrucostea.sheltty.data.commands.CommandParser
import io.github.alexandrucostea.sheltty.data.config.ConfigHighlighter
import io.github.alexandrucostea.sheltty.data.system.StatsRepository
import io.github.alexandrucostea.sheltty.data.system.StatusRepository
import io.github.alexandrucostea.sheltty.state.about.AboutViewModel
import io.github.alexandrucostea.sheltty.state.config.ConfigViewModel
import io.github.alexandrucostea.sheltty.state.home.HomeViewModel
import io.github.alexandrucostea.sheltty.state.settings.SettingsViewModel
import io.github.alexandrucostea.sheltty.state.shortcuts.ShortcutsViewModel
import io.github.alexandrucostea.sheltty.state.themes.ThemePickerViewModel
import io.github.alexandrucostea.sheltty.state.usage.ScreenTimeViewModel
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorViewModel

private fun <T : ViewModel> viewModelFactory(build: (CreationExtras) -> T) =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <V : ViewModel> create(modelClass: Class<V>, extras: CreationExtras): V =
            build(extras) as V
    }

internal fun AppContainer.homeViewModelFactory() = viewModelFactory { extras ->
    HomeViewModel(
        configRepository = configRepository,
        themeRepository = themeRepository,
        appsRepository = appsRepository,
        shortcutsRepository = shortcutsRepository,
        listsRepository = listsRepository,
        statsRepository = StatsRepository(systemSource, clock),
        statusRepository = StatusRepository(systemSource, clock),
        crabSpriteRepository = crabSpriteRepository,
        commandParser = CommandParser(),
        savedStateHandle = extras.createSavedStateHandle(),
        noticeBus = noticeBus,
        widgetStateProducer = widgetUiStateProducer,
        reloadConfigAndCleanUp = reloadConfigAndCleanUp
    )
}

internal fun AppContainer.shortcutsViewModelFactory() = viewModelFactory {
    ShortcutsViewModel(shortcutsRepository, noticeBus)
}

internal fun AppContainer.widgetEditorViewModelFactory() = viewModelFactory {
    WidgetEditorViewModel(
        configRepository = configRepository,
        widgetCatalogRepository = widgetCatalogRepository,
        removeWidget = removeWidget,
        addFlow = addWidgetFlow,
        screenTimeRepository = screenTimeRepository,
        appsRepository = appsRepository,
        shortcutsRepository = shortcutsRepository,
        noticeBus = noticeBus,
        builtInDisplayName = builtInWidgetName
    )
}

internal fun AppContainer.settingsViewModelFactory() = viewModelFactory {
    SettingsViewModel(configRepository, appsRepository)
}

internal fun AppContainer.themePickerViewModelFactory() = viewModelFactory {
    ThemePickerViewModel(
        themeRepository = themeRepository,
        configRepository = configRepository,
        noticeBus = noticeBus
    )
}

internal fun AppContainer.screenTimeViewModelFactory() = viewModelFactory {
    ScreenTimeViewModel(screenTimeRepository, noticeBus)
}

internal fun AppContainer.aboutViewModelFactory() = viewModelFactory {
    AboutViewModel(AboutRepository(assetReader))
}

internal fun AppContainer.configViewModelFactory() = viewModelFactory {
    ConfigViewModel(
        configRepository = configRepository,
        highlighter = ConfigHighlighter(),
        noticeBus = noticeBus,
        reloadConfigAndCleanUp = reloadConfigAndCleanUp,
        findImportLosses = findImportLosses
    )
}
