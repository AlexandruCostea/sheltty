package io.github.alexandrucostea.sheltty.state.navigation

import io.github.alexandrucostea.sheltty.data.about.AboutDocument

enum class AboutOrigin { HOME, SETTINGS, DIRECT }

sealed interface Screen {
    data object Home : Screen
    data object Crab : Screen
    data object Shortcuts : Screen
    data object Widgets : Screen
    data object Settings : Screen
    data object Config : Screen
    data object Theme : Screen
    data object ScreenTime : Screen
    data class Lists(val key: String) : Screen

    data class About(val document: AboutDocument?, val origin: AboutOrigin) : Screen
    data class Folders(val widgetIndex: Int) : Screen

    data class FolderItems(val widgetIndex: Int, val backReturnsToFolders: Boolean) : Screen
}
