package io.github.alexandrucostea.sheltty.ui.shortcuts

import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutAppGroup
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.state.shortcuts.AppActionOption

class ShortcutsActions(
    val onOpenAppShortcut: (ShortcutInfo) -> Unit,
    val onDisableAppShortcut: (ShortcutInfo) -> Unit,
    val onOpenAppPicker: () -> Unit,
    val onClosePicker: () -> Unit,
    val onBackInPicker: () -> Unit,
    val onAppSearchChange: (String) -> Unit,
    val onSelectApp: (ShortcutAppGroup) -> Unit,
    val onActionSearchChange: (String) -> Unit,
    val onEnableAppShortcut: (AppActionOption.Published) -> Unit,
    val onSelectConfigActivity: (ShortcutConfigActivity) -> Unit
)
