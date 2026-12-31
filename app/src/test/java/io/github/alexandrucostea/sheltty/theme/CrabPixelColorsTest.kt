package io.github.alexandrucostea.sheltty.theme

import io.github.alexandrucostea.sheltty.core.CrabPixelColor
import io.github.alexandrucostea.sheltty.core.CrabPixelKind
import io.github.alexandrucostea.sheltty.core.parseTheme
import io.github.alexandrucostea.sheltty.testutil.bundledTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CrabPixelColorsTest {
    private val palette = parseTheme(bundledTheme("gruvbox")).toLauncherPalette()

    @Test
    fun mapsEveryPixelRoleToItsSpecPaletteRole() {
        val expected = mapOf(
            CrabPixelKind.EMPTY to null,
            CrabPixelKind.SHELL to palette.accent,
            CrabPixelKind.SHELL_LINES to palette.dim,
            CrabPixelKind.HIGHLIGHT to palette.foreground,
            CrabPixelKind.CRAB to palette.critical,
            CrabPixelKind.CLAW to palette.warning,
            CrabPixelKind.EYES to palette.foreground,
            CrabPixelKind.PUPILS to palette.background,
            CrabPixelKind.SLEEP to palette.muted,
            CrabPixelKind.SWEAT to palette.foreground,
            CrabPixelKind.FOOD to palette.good,
            CrabPixelKind.BARNACLES to palette.muted
        )
        assertEquals(CrabPixelKind.entries.toSet(), expected.keys)
        for (role in CrabPixelKind.entries) {
            assertEquals("role $role", expected[role], palette.pixelColorOrNull(role, emptyMap()))
        }
    }

    @Test
    fun resolvesEveryPaletteRoleName() {
        val roleNames = mapOf(
            "background" to palette.background,
            "surface" to palette.surface,
            "foreground" to palette.foreground,
            "muted" to palette.muted,
            "dim" to palette.dim,
            "border" to palette.border,
            "accent" to palette.accent,
            "on_accent" to palette.onAccent,
            "accent2" to palette.accent2,
            "selection" to palette.selection,
            "good" to palette.good,
            "warning" to palette.warning,
            "critical" to palette.critical
        )
        for ((name, color) in roleNames) {
            assertEquals(name, color, palette.colorForRoleName(name))
        }
        assertNull(palette.colorForRoleName("bogus"))
    }

    @Test
    fun crabOverridesApplyToShellAndHighlightAndIgnoreUnknownEntries() {
        val espresso = parseTheme(bundledTheme("espresso"))
        val espressoPalette = espresso.toLauncherPalette()
        val overrides = espressoPalette.crabColorOverrides(espresso.crabColors)
        assertEquals(
            espressoPalette.foreground,
            espressoPalette.pixelColorOrNull(CrabPixelKind.SHELL, overrides)
        )
        assertEquals(
            espressoPalette.muted,
            espressoPalette.pixelColorOrNull(CrabPixelKind.HIGHLIGHT, overrides)
        )
        assertEquals(
            espressoPalette.critical,
            espressoPalette.pixelColorOrNull(CrabPixelKind.CRAB, overrides)
        )
        assertNull(espressoPalette.pixelColorOrNull(CrabPixelKind.EMPTY, overrides))

        val rosePine = parseTheme(bundledTheme("rose-pine"))
        val rosePalette = rosePine.toLauncherPalette()
        val roseOverrides = rosePalette.crabColorOverrides(rosePine.crabColors)
        assertEquals(
            rosePalette.warning,
            rosePalette.pixelColorOrNull(CrabPixelKind.SHELL, roseOverrides)
        )

        val filtered = palette.crabColorOverrides(
            listOf(
                CrabPixelColor(CrabPixelKind.HIGHLIGHT, "bogus"),
                CrabPixelColor(CrabPixelKind.SHELL, "good")
            )
        )
        assertEquals(mapOf(CrabPixelKind.SHELL to palette.good), filtered)
    }
}
