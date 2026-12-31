package io.github.alexandrucostea.sheltty.state.shortcuts

import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutAppGroup
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.state.UserMessage

sealed interface AppActionOption {
    val key: String
    val label: String

    data class Published(val id: String, override val label: String, val enabled: Boolean) :
        AppActionOption {
        override val key: String get() = "sc:$id"
    }

    data class Creator(val activity: ShortcutConfigActivity) : AppActionOption {
        override val key: String get() = "cfg:${activity.id}"
        override val label: String get() = activity.label
    }
}

sealed interface ShortcutPicker {
    data object Closed : ShortcutPicker

    data object AppList : ShortcutPicker

    data class AppActions(val packageName: String, val appLabel: String) : ShortcutPicker
}

data class ShortcutsUiState(
    val hasHostPermission: Boolean = true,
    val enabledShortcuts: List<ShortcutInfo> = emptyList(),
    val picker: ShortcutPicker = ShortcutPicker.Closed,
    val pickerLoading: Boolean = false,
    val appSearchQuery: String = "",
    val appGroups: List<ShortcutAppGroup> = emptyList(),
    val actionSearchQuery: String = "",
    val appActions: List<AppActionOption> = emptyList(),
    val hasManyAppActions: Boolean = false,
    val error: UserMessage? = null
) {
    val pickerOpen: Boolean get() = picker != ShortcutPicker.Closed
}
