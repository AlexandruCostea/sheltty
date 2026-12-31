package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun MoveButtons(
    label: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    color: Color = LauncherTheme.palette.accent
) {
    SquareButton(
        glyph = stringResource(R.string.move_up_glyph),
        description = stringResource(R.string.move_up_description, label),
        enabled = canMoveUp,
        color = color,
        onClick = onMoveUp
    )
    SquareButton(
        glyph = stringResource(R.string.move_down_glyph),
        description = stringResource(R.string.move_down_description, label),
        enabled = canMoveDown,
        color = color,
        onClick = onMoveDown
    )
}
