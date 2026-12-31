package io.github.alexandrucostea.sheltty.data.themes

import java.io.IOException

internal val THEME_DISPLAY_ORDER = listOf(
    "gruvbox",
    "everforest",
    "kanagawa-dragon",
    "espresso",
    "matte-black",
    "rose-pine"
)

fun sortForDisplay(names: Set<String>): List<String> {
    val ordered = THEME_DISPLAY_ORDER.filter { it in names }
    return ordered + (names - ordered.toSet()).sorted()
}

interface ThemeSource {
    @Throws(IOException::class)
    suspend fun listBundledNames(): List<String>

    @Throws(IOException::class)
    suspend fun readTheme(name: String): String
}
