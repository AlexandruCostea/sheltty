package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R

@Composable
fun CancelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = stringResource(R.string.screen_cancel)
) {
    FrameButton(
        text = stringResource(R.string.screen_cancel),
        description = description,
        onClick = onClick,
        modifier = modifier
    )
}
