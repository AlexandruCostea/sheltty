package io.github.alexandrucostea.sheltty.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alexandrucostea.sheltty.core.ThemeStyle

@Immutable
data class LauncherSpacing(
    val gap: Dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp
)

fun ThemeStyle.toLauncherSpacing(): LauncherSpacing = LauncherSpacing(gap = gapDp.toInt().dp)
