package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun EmptyMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = LauncherTheme.type.body,
            color = LauncherTheme.palette.muted,
            textAlign = TextAlign.Center
        )
    }
}
