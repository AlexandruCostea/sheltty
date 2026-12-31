package io.github.alexandrucostea.sheltty.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.alexandrucostea.sheltty.core.Theme

@Immutable
data class LauncherPalette(
    val background: Color,
    val surface: Color,
    val foreground: Color,
    val muted: Color,
    val dim: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val accent2: Color,
    val selection: Color,
    val good: Color,
    val warning: Color,
    val critical: Color
)

private fun UInt.toOpaqueColor(): Color = Color(
    red = ((this shr 16) and 0xFFu).toInt(),
    green = ((this shr 8) and 0xFFu).toInt(),
    blue = (this and 0xFFu).toInt()
)

fun Theme.toLauncherPalette(): LauncherPalette = LauncherPalette(
    background = colors.background.toOpaqueColor(),
    surface = colors.surface.toOpaqueColor(),
    foreground = colors.foreground.toOpaqueColor(),
    muted = colors.muted.toOpaqueColor(),
    dim = colors.dim.toOpaqueColor(),
    border = colors.border.toOpaqueColor(),
    accent = colors.accent.toOpaqueColor(),
    onAccent = colors.onAccent.toOpaqueColor(),
    accent2 = colors.accent2.toOpaqueColor(),
    selection = colors.selection.toOpaqueColor(),
    good = colors.good.toOpaqueColor(),
    warning = colors.warning.toOpaqueColor(),
    critical = colors.critical.toOpaqueColor()
)
