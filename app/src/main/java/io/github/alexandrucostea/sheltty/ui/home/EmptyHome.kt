package io.github.alexandrucostea.sheltty.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.common.EmptyMessage
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun EmptyHome() {
    val palette = LauncherTheme.palette
    val command = stringResource(R.string.widgets_title)
    val hint = stringResource(R.string.empty_home_hint, command)
    val styledHint = buildAnnotatedString {
        append(hint)
        val start = hint.indexOf(command)
        if (start >= 0) {
            addStyle(SpanStyle(color = palette.accent), start, start + command.length)
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EmptyMessage(stringResource(R.string.no_widgets))
        Text(
            text = styledHint,
            style = LauncherTheme.type.body.copy(lineBreak = LineBreak.Heading),
            color = palette.muted,
            textAlign = TextAlign.Center
        )
    }
}
