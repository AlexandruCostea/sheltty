package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorRow
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.PromptField
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.SectionLabel
import io.github.alexandrucostea.sheltty.ui.common.SquareButton
import io.github.alexandrucostea.sheltty.ui.common.SwitchRow
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun WidgetOptions(row: WidgetEditorRow, actions: WidgetEditorActions) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        RowDivider()
        if (row.providerAppLabel != null) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = palette.muted)) {
                        append(stringResource(R.string.edit_drawn_by))
                    }
                    append("  ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(row.providerAppLabel)
                    }
                },
                style = LauncherTheme.type.body
            )
            RowDivider()
        }
        var title by remember(row.index, row.widget.title) {
            mutableStateOf(row.widget.title.orEmpty())
        }
        PromptField(
            value = title,
            onValueChange = { title = it },
            placeholder = widgetTitleText(row.defaultTitle),
            label = stringResource(R.string.edit_title_label),
            glyph = stringResource(R.string.edit_title_label),
            onImeAction = { focusManager.clearFocus() },
            onFocusLost = { actions.onSetTitle(row.index, title) }
        )
        if (!row.isStats) {
            RowDivider()
            Stepper(
                label = stringResource(R.string.edit_rows_label),
                value = row.widget.rows.toInt(),
                onChangeValue = { actions.onSetRows(row.index, it) }
            )
        } else {
            RowDivider()
            StatsLinesSection(
                enabled = row.widget.shownStats.toSet(),
                onToggleStat = { key -> actions.onToggleStat(row.index, key) }
            )
        }
        val key = row.widget.savedDataKey
        if (row.canReconfigure && key != null) {
            FrameButton(
                text = stringResource(R.string.edit_reconfigure),
                onClick = { actions.onReconfigure(key) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(spacing.xs))
    }
}

@Composable
private fun StatsLinesSection(enabled: Set<StatKey>, onToggleStat: (StatKey) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LauncherTheme.spacing.xs)) {
        SectionLabel(stringResource(R.string.edit_stats_lines_label))
        StatKey.entries.forEach { statKey ->
            val isShown = statKey in enabled
            SwitchRow(
                label = statKey.name.lowercase(),
                on = isShown,
                onToggle = { onToggleStat(statKey) },
                labelStyle = if (isShown) LauncherTheme.type.bodyBold else LauncherTheme.type.body
            )
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, onChangeValue: (Int) -> Unit) {
    val type = LauncherTheme.type
    TouchRow {
        MutedText(label, Modifier.weight(1f))
        SquareButton(
            glyph = stringResource(R.string.edit_minus_glyph),
            description = stringResource(R.string.edit_fewer, label),
            onClick = { onChangeValue(value - 1) }
        )
        Text(
            text = value.toString(),
            style = type.bodyBold,
            modifier = Modifier.defaultMinSize(minWidth = LauncherDimens.touchTarget),
            textAlign = TextAlign.Center
        )
        SquareButton(
            glyph = stringResource(R.string.plus_glyph),
            description = stringResource(R.string.edit_more, label),
            onClick = { onChangeValue(value + 1) }
        )
    }
}
