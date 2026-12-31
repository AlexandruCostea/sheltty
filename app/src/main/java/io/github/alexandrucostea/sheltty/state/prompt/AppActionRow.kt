package io.github.alexandrucostea.sheltty.state.prompt

sealed interface AppActionRow {
    data object OpenApp : AppActionRow

    data class Shortcut(val id: String, val label: String) : AppActionRow

    data object MoreShortcuts : AppActionRow

    data object AppInfo : AppActionRow

    data object Uninstall : AppActionRow

    data object Hide : AppActionRow
}
