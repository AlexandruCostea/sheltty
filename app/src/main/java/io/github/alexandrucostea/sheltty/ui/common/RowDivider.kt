package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = LauncherTheme.shape.border,
        color = LauncherTheme.palette.border
    )
}
