package io.github.alexandrucostea.sheltty.theme

import androidx.compose.ui.graphics.Color
import io.github.alexandrucostea.sheltty.core.ThemeStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class MaterialMappingTest {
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
    private val type = ThemeStyle(
        borderDp = 1u,
        cornerDp = 0u,
        gapDp = 8u,
        fontSize = 14u,
        shell = "whelk"
    )
        .toLauncherTypography()

    @Test
    fun colorSchemeRolesComeFromThePalette() {
        val c = palette.toColorScheme()
        with(palette) {
            assertEquals(accent, c.primary)
            assertEquals(onAccent, c.onPrimary)
            assertEquals(selection, c.primaryContainer)
            assertEquals(foreground, c.onPrimaryContainer)
            assertEquals(accent, c.inversePrimary)
            assertEquals(accent2, c.secondary)
            assertEquals(onAccent, c.onSecondary)
            assertEquals(selection, c.secondaryContainer)
            assertEquals(foreground, c.onSecondaryContainer)
            assertEquals(good, c.tertiary)
            assertEquals(onAccent, c.onTertiary)
            assertEquals(selection, c.tertiaryContainer)
            assertEquals(foreground, c.onTertiaryContainer)
            assertEquals(background, c.background)
            assertEquals(foreground, c.onBackground)
            assertEquals(background, c.surface)
            assertEquals(foreground, c.onSurface)
            assertEquals(surface, c.surfaceVariant)
            assertEquals(muted, c.onSurfaceVariant)
            assertEquals(background, c.surfaceTint)
            assertEquals(foreground, c.inverseSurface)
            assertEquals(background, c.inverseOnSurface)
            assertEquals(critical, c.error)
            assertEquals(onAccent, c.onError)
            assertEquals(selection, c.errorContainer)
            assertEquals(critical, c.onErrorContainer)
            assertEquals(border, c.outline)
            assertEquals(dim, c.outlineVariant)
            assertEquals(surface, c.scrim)
            assertEquals(selection, c.surfaceBright)
            assertEquals(surface, c.surfaceDim)
            assertEquals(surface, c.surfaceContainer)
            assertEquals(selection, c.surfaceContainerHigh)
            assertEquals(selection, c.surfaceContainerHighest)
            assertEquals(surface, c.surfaceContainerLow)
            assertEquals(surface, c.surfaceContainerLowest)
        }
    }

    @Test
    fun typographyStylesComeFromTheLauncherType() {
        val t = type.toTypography()
        with(type) {
            assertEquals(header, t.displayLarge)
            assertEquals(header, t.displayMedium)
            assertEquals(header, t.displaySmall)
            assertEquals(header, t.headlineLarge)
            assertEquals(header, t.headlineMedium)
            assertEquals(header, t.headlineSmall)
            assertEquals(headerBold, t.titleLarge)
            assertEquals(bodyBold, t.titleMedium)
            assertEquals(bodyBold, t.titleSmall)
            assertEquals(input, t.bodyLarge)
            assertEquals(body, t.bodyMedium)
            assertEquals(label, t.bodySmall)
            assertEquals(body, t.labelLarge)
            assertEquals(label, t.labelMedium)
            assertEquals(label, t.labelSmall)
            assertEquals(headerBold, t.displayLargeEmphasized)
            assertEquals(headerBold, t.displayMediumEmphasized)
            assertEquals(headerBold, t.displaySmallEmphasized)
            assertEquals(headerBold, t.headlineLargeEmphasized)
            assertEquals(headerBold, t.headlineMediumEmphasized)
            assertEquals(headerBold, t.headlineSmallEmphasized)
            assertEquals(headerBold, t.titleLargeEmphasized)
            assertEquals(bodyBold, t.titleMediumEmphasized)
            assertEquals(bodyBold, t.titleSmallEmphasized)
            assertEquals(inputBold, t.bodyLargeEmphasized)
            assertEquals(bodyBold, t.bodyMediumEmphasized)
            assertEquals(labelBold, t.bodySmallEmphasized)
            assertEquals(bodyBold, t.labelLargeEmphasized)
            assertEquals(labelBold, t.labelMediumEmphasized)
            assertEquals(labelBold, t.labelSmallEmphasized)
        }
    }
}
