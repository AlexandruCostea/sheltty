package io.github.alexandrucostea.sheltty.state.navigation

import androidx.lifecycle.SavedStateHandle
import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ScreenNavigator(private val savedStateHandle: SavedStateHandle) {
    val screens: Flow<Screen> = savedStateHandle
        .getStateFlow(KEY_SCREEN, ScreenSavedStateCodec.encode(Screen.Home))
        .map(ScreenSavedStateCodec::decodeOrHome)

    val currentScreen: Screen
        get() = ScreenSavedStateCodec.decodeOrHome(savedStateHandle[KEY_SCREEN])

    fun openScreen(screen: Screen) {
        savedStateHandle[KEY_SCREEN] = ScreenSavedStateCodec.encode(screen)
    }

    fun goBack(): Boolean {
        val screen = currentScreen
        if (screen == Screen.Home) return false
        openScreen(previousScreen(screen))
        return true
    }

    fun selectListPage(key: String) {
        if (currentScreen is Screen.Lists) openScreen(Screen.Lists(key))
    }

    fun selectFolderPage(widgetIndex: Int) {
        if (currentScreen is Screen.Folders) openScreen(Screen.Folders(widgetIndex))
    }

    fun openAboutDocument(document: AboutDocument) {
        val screen = currentScreen as? Screen.About ?: return
        openScreen(screen.copy(document = document))
    }

    private fun previousScreen(screen: Screen): Screen = when {
        screen is Screen.FolderItems && screen.backReturnsToFolders -> Screen.Folders(
            screen.widgetIndex
        )
        screen is Screen.About && screen.origin != AboutOrigin.DIRECT && screen.document != null ->
            screen.copy(document = null)
        screen is Screen.About && screen.origin == AboutOrigin.SETTINGS -> Screen.Settings
        else -> Screen.Home
    }

    companion object {
        const val KEY_SCREEN = "screen"
    }
}
