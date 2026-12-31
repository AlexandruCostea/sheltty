package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.alexandrucostea.sheltty.R

@Composable
fun LoadingLine(modifier: Modifier = Modifier) {
    MutedText(
        text = stringResource(R.string.loading),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
