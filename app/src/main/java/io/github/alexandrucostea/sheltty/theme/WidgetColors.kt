package io.github.alexandrucostea.sheltty.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

object WidgetColors {
    private val TONES = listOf(0, 10, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000)

    private val NEUTRAL_FAMILIES = listOf("system_neutral1", "system_neutral2")
    private val FAMILIES =
        NEUTRAL_FAMILIES + listOf("system_accent1", "system_accent2", "system_accent3")

    // Names, not resource ids, so that this stays free of Android.
    val tokenNames: List<String> = FAMILIES.flatMap { family -> TONES.map { "${family}_$it" } }

    fun colorsByResourceId(
        palette: LauncherPalette,
        resourceIdsByToken: Map<String, Int>
    ): Map<Int, Int> = buildMap {
        for (family in FAMILIES) {
            for (tone in TONES) {
                val id = resourceIdsByToken["${family}_$tone"] ?: continue
                put(id, colorFor(family, tone, palette).toArgb())
            }
        }
    }

    private fun colorFor(family: String, tone: Int, palette: LauncherPalette): Color =
        when (family) {
            in NEUTRAL_FAMILIES -> neutralShade(tone, palette)
            "system_accent1" -> accentShade(tone, palette.accent, palette)
            "system_accent2" -> accentShade(tone, palette.accent2, palette)
            else -> accentShade(tone, palette.good, palette)
        }

    // Light tones are text on a dark terminal, dark tones are its surfaces.
    private fun neutralShade(tone: Int, palette: LauncherPalette): Color = when {
        tone <= 200 -> palette.foreground
        tone <= 400 -> palette.muted
        tone <= 600 -> palette.dim
        tone == 700 -> palette.border
        tone == 800 -> palette.surface
        else -> palette.background
    }

    private fun accentShade(tone: Int, role: Color, palette: LauncherPalette): Color = when {
        tone <= 600 -> role
        tone <= 800 -> palette.selection
        else -> palette.surface
    }
}
