package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ThemedSelection(content: @Composable () -> Unit) {
    val colors = TextSelectionColors(
        handleColor = LauncherTheme.palette.accent,
        backgroundColor = LauncherTheme.palette.selection
    )
    CompositionLocalProvider(LocalTextSelectionColors provides colors, content = content)
}
