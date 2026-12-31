package io.github.alexandrucostea.sheltty.theme

import androidx.compose.ui.graphics.Color
import io.github.alexandrucostea.sheltty.core.CrabPixelColor
import io.github.alexandrucostea.sheltty.core.CrabPixelKind

fun LauncherPalette.colorForRoleName(name: String): Color? = when (name) {
    "background" -> background
    "surface" -> surface
    "foreground" -> foreground
    "muted" -> muted
    "dim" -> dim
    "border" -> border
    "accent" -> accent
    "on_accent" -> onAccent
    "accent2" -> accent2
    "selection" -> selection
    "good" -> good
    "warning" -> warning
    "critical" -> critical
    else -> null
}

fun LauncherPalette.crabColorOverrides(overrides: List<CrabPixelColor>): Map<CrabPixelKind, Color> =
    buildMap {
        for (entry in overrides) colorForRoleName(entry.colorRole)?.let { put(entry.pixel, it) }
    }

fun LauncherPalette.pixelColorOrNull(
    kind: CrabPixelKind,
    overrides: Map<CrabPixelKind, Color>
): Color? {
    if (kind == CrabPixelKind.EMPTY) return null
    return overrides[kind] ?: when (kind) {
        CrabPixelKind.SHELL -> accent
        CrabPixelKind.SHELL_LINES -> dim
        CrabPixelKind.HIGHLIGHT -> foreground
        CrabPixelKind.CRAB -> critical
        CrabPixelKind.CLAW -> warning
        CrabPixelKind.EYES -> foreground
        CrabPixelKind.PUPILS -> background
        CrabPixelKind.SLEEP -> muted
        CrabPixelKind.SWEAT -> foreground
        CrabPixelKind.FOOD -> good
        CrabPixelKind.BARNACLES -> muted
    }
}
