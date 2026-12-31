package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ErrorLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.error_line, text),
        style = LauncherTheme.type.body,
        color = LauncherTheme.palette.critical,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
