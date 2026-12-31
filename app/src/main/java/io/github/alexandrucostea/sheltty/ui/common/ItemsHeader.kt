package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ItemsHeader(
    summary: AnnotatedString,
    secondaryAction: (@Composable () -> Unit)? = null,
    summaryNote: (@Composable () -> Unit)? = null,
    actions: @Composable () -> Unit
) {
    val spacing = LauncherTheme.spacing
    val style = LauncherTheme.type.body
    val stack = isLargeFont()
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(bottom = spacing.lg)) {
        val inlineSecondaryAction = maxWidth >= LauncherDimens.statsColumnWidth
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            if (stack) {
                Column {
                    Text(text = summary, style = style)
                    summaryNote?.invoke()
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    secondaryAction?.invoke()
                    actions()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = spacing.xs)) {
                        Text(text = summary, style = style)
                        summaryNote?.invoke()
                    }
                    if (inlineSecondaryAction) secondaryAction?.invoke()
                    actions()
                }
                if (!inlineSecondaryAction) secondaryAction?.invoke()
            }
        }
    }
}
