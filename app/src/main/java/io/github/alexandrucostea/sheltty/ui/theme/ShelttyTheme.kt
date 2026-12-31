package io.github.alexandrucostea.sheltty.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.alexandrucostea.sheltty.core.CrabPixelKind
import io.github.alexandrucostea.sheltty.core.Theme
import io.github.alexandrucostea.sheltty.theme.LauncherPalette
import io.github.alexandrucostea.sheltty.theme.LauncherShape
import io.github.alexandrucostea.sheltty.theme.LauncherSpacing
import io.github.alexandrucostea.sheltty.theme.LauncherTypography
import io.github.alexandrucostea.sheltty.theme.crabColorOverrides
import io.github.alexandrucostea.sheltty.theme.toColorScheme
import io.github.alexandrucostea.sheltty.theme.toLauncherPalette
import io.github.alexandrucostea.sheltty.theme.toLauncherShape
import io.github.alexandrucostea.sheltty.theme.toLauncherSpacing
import io.github.alexandrucostea.sheltty.theme.toLauncherTypography
import io.github.alexandrucostea.sheltty.theme.toTypography

private val LocalPalette =
    staticCompositionLocalOf<LauncherPalette> { error("No LauncherPalette provided.") }
private val LocalTypography =
    staticCompositionLocalOf<LauncherTypography> { error("No LauncherTypography provided.") }
private val LocalSpacing =
    staticCompositionLocalOf<LauncherSpacing> { error("No LauncherSpacing provided.") }
private val LocalShape =
    staticCompositionLocalOf<LauncherShape> { error("No LauncherShape provided.") }
private val LocalCrabColors = staticCompositionLocalOf<Map<CrabPixelKind, Color>> { emptyMap() }

object LauncherTheme {
    val palette: LauncherPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalPalette.current
    val type: LauncherTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalTypography.current
    val spacing: LauncherSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalSpacing.current
    val shape: LauncherShape
        @Composable
        @ReadOnlyComposable
        get() = LocalShape.current
    val crabColors: Map<CrabPixelKind, Color>
        @Composable
        @ReadOnlyComposable
        get() = LocalCrabColors.current
}

@Composable
fun ShelttyTheme(theme: Theme, content: @Composable () -> Unit) {
    val palette = remember(theme) { theme.toLauncherPalette() }
    val shape = remember(theme) { theme.style.toLauncherShape() }
    val spacing = remember(theme) { theme.style.toLauncherSpacing() }
    val type = remember(theme) { theme.style.toLauncherTypography() }
    val crabColors = remember(theme, palette) { palette.crabColorOverrides(theme.crabColors) }
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalTypography provides type,
        LocalSpacing provides spacing,
        LocalShape provides shape,
        LocalCrabColors provides crabColors
    ) {
        MaterialTheme(
            colorScheme = remember(palette) { palette.toColorScheme() },
            typography = remember(type) { type.toTypography() },
            content = {
                CompositionLocalProvider(
                    LocalContentColor provides palette.foreground,
                    content = content
                )
            }
        )
    }
}
