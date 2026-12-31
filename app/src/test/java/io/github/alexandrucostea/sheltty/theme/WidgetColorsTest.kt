package io.github.alexandrucostea.sheltty.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetColorsTest {
    private val palette = LauncherPalette(
        background = Color(0xFF010101),
        surface = Color(0xFF020202),
        foreground = Color(0xFF030303),
        muted = Color(0xFF040404),
        dim = Color(0xFF050505),
        border = Color(0xFF060606),
        accent = Color(0xFF070707),
        onAccent = Color(0xFF080808),
        accent2 = Color(0xFF090909),
        selection = Color(0xFF0A0A0A),
        good = Color(0xFF0B0B0B),
        warning = Color(0xFF0C0C0C),
        critical = Color(0xFF0D0D0D)
    )

    private fun widgetColorFor(token: String): Color =
        Color(WidgetColors.colorsByResourceId(palette, mapOf(token to 1)).getValue(1))

    @Test
    fun neutralTonesGoFromTextToBackground() {
        val expected = mapOf(
            0 to palette.foreground, 200 to palette.foreground,
            300 to palette.muted, 400 to palette.muted,
            500 to palette.dim, 600 to palette.dim,
            700 to palette.border, 800 to palette.surface,
            900 to palette.background, 1000 to palette.background
        )
        for ((tone, color) in expected) {
            assertEquals(color, widgetColorFor("system_neutral1_$tone"))
            assertEquals(color, widgetColorFor("system_neutral2_$tone"))
        }
    }

    @Test
    fun accentFamiliesUseTheirRoleThenSelectionThenSurface() {
        val families = mapOf(
            "system_accent1" to palette.accent,
            "system_accent2" to palette.accent2,
            "system_accent3" to palette.good
        )
        for ((family, role) in families) {
            assertEquals(role, widgetColorFor("${family}_0"))
            assertEquals(role, widgetColorFor("${family}_600"))
            assertEquals(palette.selection, widgetColorFor("${family}_700"))
            assertEquals(palette.selection, widgetColorFor("${family}_800"))
            assertEquals(palette.surface, widgetColorFor("${family}_900"))
            assertEquals(palette.surface, widgetColorFor("${family}_1000"))
        }
    }

    @Test
    fun everyListedTokenHasAColor() {
        val ids = WidgetColors.tokenNames.withIndex().associate { (id, name) -> name to id }
        assertEquals(65, ids.size)
        assertEquals(ids.values.toSet(), WidgetColors.colorsByResourceId(palette, ids).keys)
    }

    @Test
    fun colorMapKeysByResourceIdAndSkipsUnknownIds() {
        val ids = mapOf("system_neutral1_900" to 11, "system_accent1_100" to 12, "unlisted" to 13)
        assertEquals(
            mapOf(11 to palette.background.toArgb(), 12 to palette.accent.toArgb()),
            WidgetColors.colorsByResourceId(palette, ids)
        )
    }
}
