package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R

@Composable
fun FlowRowScope.footerButtonWidth(): Modifier =
    if (isLargeFont()) Modifier.fillMaxWidth() else Modifier.weight(1f)

@Composable
fun FlowRowScope.DoneButton(
    description: String = stringResource(R.string.screen_done_action),
    onDone: () -> Unit
) {
    PrimaryButton(
        text = stringResource(R.string.screen_done),
        description = description,
        onClick = onDone,
        modifier = footerButtonWidth()
    )
}
