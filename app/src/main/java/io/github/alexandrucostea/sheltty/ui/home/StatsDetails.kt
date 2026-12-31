package io.github.alexandrucostea.sheltty.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.alexandrucostea.sheltty.core.FormattedStats
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.theme.LauncherPalette
import io.github.alexandrucostea.sheltty.ui.common.ColorStrip
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.SingleLineText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun StatsDetails(stats: FormattedStats, modifier: Modifier = Modifier) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val labelColumnWidth = stats.lines.maxOfOrNull { it.label.length } ?: 0
    Column(modifier = modifier) {
        SingleLineText(text = stats.header, style = type.bodyBold, color = palette.accent2)
        Spacer(Modifier.height(spacing.xs))
        RowDivider()
        Spacer(Modifier.height(spacing.xs))
        for (line in stats.lines) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Text(
                    text = line.label.padEnd(labelColumnWidth),
                    style = type.label,
                    color = palette.accent2,
                    maxLines = 1
                )
                Text(
                    text = line.value,
                    style = type.label,
                    color = palette.foreground,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(spacing.sm))
        PaletteSwatches()
    }
}

@Composable
private fun PaletteSwatches() {
    val palette = LauncherTheme.palette
    ColorStrip(
        colors = palette.swatchColors(),
        width = LauncherDimens.swatchWidth,
        height = LauncherDimens.swatchHeight,
        gap = LauncherTheme.spacing.xs,
        corner = LauncherTheme.shape.corner
    )
}

internal fun LauncherPalette.swatchColors(): List<Color> = listOf(
    foreground,
    accent,
    accent2,
    good,
    warning,
    critical,
    muted,
    dim
)
