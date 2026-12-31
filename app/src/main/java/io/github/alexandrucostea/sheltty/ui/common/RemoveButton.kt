package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun RemoveButton(description: String, onClick: () -> Unit) {
    SquareButton(
        glyph = stringResource(R.string.remove_glyph),
        description = description,
        color = LauncherTheme.palette.critical,
        onClick = onClick
    )
}
