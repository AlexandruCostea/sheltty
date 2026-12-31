package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun WarningText(text: String) {
    Text(
        text = text,
        style = LauncherTheme.type.body,
        color = LauncherTheme.palette.warning
    )
}
