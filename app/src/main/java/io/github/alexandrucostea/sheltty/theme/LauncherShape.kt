package io.github.alexandrucostea.sheltty.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alexandrucostea.sheltty.core.ThemeStyle

@Immutable
data class LauncherShape(val border: Dp, val corner: Dp)

fun ThemeStyle.toLauncherShape(): LauncherShape = LauncherShape(
    border = borderDp.toInt().dp,
    corner = cornerDp.toInt().dp
)
