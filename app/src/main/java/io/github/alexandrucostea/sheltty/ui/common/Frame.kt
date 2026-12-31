package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun Modifier.frame(
    background: Color = Color.Transparent,
    borderColor: Color = LauncherTheme.palette.border
): Modifier {
    val shape = RoundedCornerShape(LauncherTheme.shape.corner)
    return background(background, shape).border(LauncherTheme.shape.border, borderColor, shape)
}

@Composable
fun Modifier.selectedBackground(selected: Boolean): Modifier =
    if (selected) background(LauncherTheme.palette.selection) else this

@Composable
fun Modifier.selectableFrame(selected: Boolean): Modifier = if (selected) {
    frame(LauncherTheme.palette.selection, borderColor = LauncherTheme.palette.accent)
} else {
    frame()
}
