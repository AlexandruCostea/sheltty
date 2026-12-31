package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun RowScope.LabelAndDetail(
    label: AnnotatedString,
    detail: String?,
    labelStyle: TextStyle = LauncherTheme.type.body,
    labelColor: Color = LauncherTheme.palette.foreground,
    detailColor: Color = LauncherTheme.palette.muted,
    labelMaxLines: Int = 1
) {
    val spacing = LauncherTheme.spacing
    val labelText: @Composable (Modifier) -> Unit = { modifier ->
        Text(
            text = label,
            style = labelStyle,
            color = labelColor,
            maxLines = labelMaxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
    }
    val detailText: @Composable (String, Modifier) -> Unit = { text, modifier ->
        SingleLineText(
            text = text,
            style = LauncherTheme.type.label,
            color = detailColor,
            modifier = modifier
        )
    }
    val shown = detail?.takeIf { it.isNotEmpty() }
    if (shown == null) {
        labelText(Modifier.weight(1f))
    } else if (isLargeFont()) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            labelText(Modifier)
            detailText(shown, Modifier)
        }
    } else {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val maxDetailWidth = maxWidth / 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                labelText(Modifier.weight(1f))
                detailText(shown, Modifier.widthIn(max = maxDetailWidth))
            }
        }
    }
}

@Composable
fun RowScope.LabelAndDetail(
    label: String,
    detail: String?,
    labelStyle: TextStyle = LauncherTheme.type.body,
    labelColor: Color = LauncherTheme.palette.foreground,
    detailColor: Color = LauncherTheme.palette.muted,
    labelMaxLines: Int = 1
) {
    LabelAndDetail(
        label = AnnotatedString(label),
        detail = detail,
        labelStyle = labelStyle,
        labelColor = labelColor,
        detailColor = detailColor,
        labelMaxLines = labelMaxLines
    )
}
