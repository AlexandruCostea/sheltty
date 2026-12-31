package io.github.alexandrucostea.sheltty.state.navigation

import io.github.alexandrucostea.sheltty.data.about.AboutDocument

// Changing a saved string loses the screen of a saved app.
object ScreenSavedStateCodec {
    private const val LIST_PREFIX = "list:"
    private const val FOLDER_PREFIX = "folder:"
    private const val FOLDER_ITEMS_PREFIX = "folder_items:"

    private const val ABOUT = "about"
    private const val ORIGIN_SEPARATOR = '|'

    fun encode(screen: Screen): String = when (screen) {
        Screen.Home -> "home"
        Screen.Crab -> "crab"
        Screen.Shortcuts -> "shortcuts"
        Screen.Widgets -> "widgets"
        Screen.Settings -> "settings"
        Screen.Config -> "config"
        Screen.Theme -> "theme"
        Screen.ScreenTime -> "screen_time"
        is Screen.Lists -> "$LIST_PREFIX${screen.key}"
        is Screen.About -> encodeAbout(screen)
        is Screen.Folders -> "$FOLDER_PREFIX${screen.widgetIndex}"
        is Screen.FolderItems ->
            "$FOLDER_ITEMS_PREFIX${screen.widgetIndex}:${screen.backReturnsToFolders}"
    }

    fun decodeOrHome(key: String?): Screen = when {
        key == "crab" -> Screen.Crab
        key == "shortcuts" -> Screen.Shortcuts
        key == "widgets" -> Screen.Widgets
        key == "settings" -> Screen.Settings
        key == "config" -> Screen.Config
        key == "theme" -> Screen.Theme
        key == "screen_time" -> Screen.ScreenTime
        key != null && isAbout(key) -> decodeAbout(key.removePrefix(ABOUT))
        key != null && key.startsWith(LIST_PREFIX) -> Screen.Lists(key.removePrefix(LIST_PREFIX))
        key != null && key.startsWith(FOLDER_PREFIX) ->
            key.removePrefix(FOLDER_PREFIX).toIntOrNull()?.let(Screen::Folders) ?: Screen.Home
        key != null && key.startsWith(FOLDER_ITEMS_PREFIX) ->
            decodeFolderItems(key.removePrefix(FOLDER_ITEMS_PREFIX))
        else -> Screen.Home
    }

    private fun encodeAbout(screen: Screen.About): String {
        val name = screen.document?.let { ":" + it.name.lowercase() }.orEmpty()
        val origin = if (screen.origin == AboutOrigin.HOME) {
            ""
        } else {
            "$ORIGIN_SEPARATOR${screen.origin.name.lowercase()}"
        }
        return ABOUT + name + origin
    }

    private fun isAbout(key: String): Boolean =
        key.substringBefore(ORIGIN_SEPARATOR).substringBefore(':') == ABOUT

    private fun decodeAbout(args: String): Screen {
        val name = args.substringBefore(ORIGIN_SEPARATOR).removePrefix(":")
        val origin = args.substringAfter(ORIGIN_SEPARATOR, "")
        return Screen.About(
            document = AboutDocument.entries.firstOrNull { it.name.equals(name, true) },
            origin = AboutOrigin.entries.firstOrNull { it.name.equals(origin, true) }
                ?: AboutOrigin.HOME
        )
    }

    private fun decodeFolderItems(args: String): Screen {
        val index = args.substringBefore(':').toIntOrNull()
        val backReturnsToFolders = args.substringAfter(':', "").toBooleanStrictOrNull()
        return if (index != null && backReturnsToFolders != null) {
            Screen.FolderItems(index, backReturnsToFolders)
        } else {
            Screen.Home
        }
    }
}
