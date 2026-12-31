package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun StackAtLargeFont(
    modifier: Modifier = Modifier,
    stacked: Boolean = isLargeFont(),
    rowSpacing: Dp = LauncherTheme.spacing.sm,
    content: @Composable (stacked: Boolean, rowWeight: Modifier) -> Unit
) {
    if (stacked) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(LauncherTheme.spacing.xs)
        ) {
            content(true, Modifier)
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            content(false, Modifier.weight(1f))
        }
    }
}
