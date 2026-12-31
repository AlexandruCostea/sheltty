package io.github.alexandrucostea.sheltty.ui

import io.github.alexandrucostea.sheltty.state.about.AboutViewModel
import io.github.alexandrucostea.sheltty.state.config.ConfigViewModel
import io.github.alexandrucostea.sheltty.state.home.HomeViewModel
import io.github.alexandrucostea.sheltty.state.settings.SettingsViewModel
import io.github.alexandrucostea.sheltty.state.shortcuts.ShortcutsViewModel
import io.github.alexandrucostea.sheltty.state.themes.ThemePickerViewModel
import io.github.alexandrucostea.sheltty.state.usage.ScreenTimeViewModel
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorViewModel

class ScreenViewModels(
    val home: HomeViewModel,
    val shortcuts: ShortcutsViewModel,
    val widgetEditor: WidgetEditorViewModel,
    val settings: SettingsViewModel,
    val config: ConfigViewModel,
    val themePicker: ThemePickerViewModel,
    val screenTime: ScreenTimeViewModel,
    val about: AboutViewModel
)
