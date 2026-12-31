package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun OpenButton(description: String, onClick: () -> Unit) {
    SquareButton(
        glyph = stringResource(R.string.open_button_glyph),
        description = description,
        color = LauncherTheme.palette.accent,
        onClick = onClick
    )
}
