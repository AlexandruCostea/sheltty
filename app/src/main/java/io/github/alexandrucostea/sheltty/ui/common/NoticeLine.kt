package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeKind
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun NoticeLine(notice: Notice, modifier: Modifier = Modifier) {
    val message = userMessageText(notice.message)
    if (notice.kind == NoticeKind.ERROR) {
        ErrorLine(message, modifier)
    } else {
        Text(
            text = stringResource(R.string.notice_prefix_ok) + " " + message,
            style = LauncherTheme.type.body,
            color = LauncherTheme.palette.good,
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}
