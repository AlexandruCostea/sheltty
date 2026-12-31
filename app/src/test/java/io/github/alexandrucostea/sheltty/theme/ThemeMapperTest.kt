package io.github.alexandrucostea.sheltty.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alexandrucostea.sheltty.core.Theme
import io.github.alexandrucostea.sheltty.core.ThemeColors
import io.github.alexandrucostea.sheltty.core.ThemeStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeMapperTest {
    private val gruvbox = Theme(
        name = "gruvbox",
        colors = ThemeColors(
            background = 0x282828u,
            surface = 0x1d2021u,
            foreground = 0xd4be98u,
            muted = 0xa89984u,
            dim = 0x5a524cu,
            border = 0x45403du,
            accent = 0xd8a657u,
            onAccent = 0x282828u,
            accent2 = 0x89b482u,
            selection = 0x3c3836u,
            good = 0xa9b665u,
            warning = 0xe78a4eu,
            critical = 0xea6962u
        ),
        style = ThemeStyle(
            borderDp = 1u,
            cornerDp = 0u,
            gapDp = 8u,
            fontSize = 14u,
            shell = "whelk"
        ),
        crabColors = emptyList()
    )

    @Test
    fun colorsAreOpaqueAndInChannelOrder() {
        val palette = gruvbox.toLauncherPalette()
        assertEquals(Color(0xFFd8a657), palette.accent)
        assertEquals(1f, palette.accent.alpha, 0f)
        assertEquals(0xd8 / 255f, palette.accent.red, 0.001f)
        assertEquals(0xa6 / 255f, palette.accent.green, 0.001f)
        assertEquals(0x57 / 255f, palette.accent.blue, 0.001f)
        assertEquals(Color(0xFF1d2021), palette.surface)
        assertEquals(1f, palette.critical.alpha, 0f)
    }

    @Test
    fun onAccentComesFromTheTheme() {
        assertEquals(Color(0xFF282828), gruvbox.toLauncherPalette().onAccent)
    }

    @Test
    fun styleBecomesDp() {
        val shape = gruvbox.style.toLauncherShape()
        assertEquals(1.dp, shape.border)
        assertEquals(0.dp, shape.corner)
        assertEquals(8.dp, gruvbox.style.toLauncherSpacing().gap)
    }

    @Test
    fun fontSizeDerivesTheFourTextSizes() {
        val type = gruvbox.style.toLauncherTypography()
        assertEquals(12.sp, type.label.fontSize)
        assertEquals(14.sp, type.body.fontSize)
        assertEquals(16.sp, type.input.fontSize)
        assertEquals(23.sp, type.header.fontSize)
        assertEquals(14.sp, type.bodyBold.fontSize)
        assertEquals((14 * 1.35f).sp, type.body.lineHeight)
    }

    @Test
    fun componentDimensMatchDesignContract() {
        assertEquals(0.dp, LauncherDimens.zero)
        assertEquals(48.dp, LauncherDimens.touchTarget)
        assertEquals(28.dp, LauncherDimens.statusBarHeight)
        assertEquals(400.dp, LauncherDimens.statsColumnWidth)
        assertEquals(7.dp, LauncherDimens.crabPixel)
        assertEquals(3.dp, LauncherDimens.crabPixelSmall)
        assertEquals(10.dp, LauncherDimens.crabPixelLarge)
    }
}
