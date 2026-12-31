package io.github.alexandrucostea.sheltty.ui.config

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.ConfigHighlightKind
import io.github.alexandrucostea.sheltty.state.config.ConfigLine
import io.github.alexandrucostea.sheltty.state.config.ConfigLineMark
import io.github.alexandrucostea.sheltty.theme.LauncherPalette
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun ConfigLineRow(line: ConfigLine, lineNumberWidth: Int) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val marked = line.mark != ConfigLineMark.NONE
    val failedToParse = line.mark == ConfigLineMark.PARSE_ERROR
    val markerColor = if (failedToParse) {
        palette.critical
    } else {
        palette.warning
    }
    val marker = when (line.mark) {
        ConfigLineMark.NONE -> " "
        ConfigLineMark.UNKNOWN_KEY -> stringResource(R.string.config_mark_unknown)
        ConfigLineMark.PARSE_ERROR -> stringResource(R.string.config_mark_error)
    }
    val markDescription = when (line.mark) {
        ConfigLineMark.NONE -> ""
        ConfigLineMark.UNKNOWN_KEY -> stringResource(R.string.config_line_unknown, line.number)
        ConfigLineMark.PARSE_ERROR -> stringResource(R.string.config_line_error, line.number)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (marked) Modifier.background(palette.selection) else Modifier)
            .semantics(mergeDescendants = true) {
                if (marked) contentDescription = "$markDescription: ${line.text}"
            }
    ) {
        Text(
            text = marker + line.number.toString().padStart(lineNumberWidth),
            style = type.label,
            color = if (marked) markerColor else palette.muted,
            modifier = Modifier.padding(end = spacing.sm)
        )
        Text(
            text = buildAnnotatedString {
                append(line.text.ifEmpty { " " })
                if (line.mark == ConfigLineMark.PARSE_ERROR) {
                    addStyle(SpanStyle(color = palette.critical), 0, length)
                } else {
                    line.ranges.forEach { range ->
                        addStyle(
                            highlightStyle(range.kind, palette),
                            range.startCharIndex,
                            range.endCharIndex
                        )
                    }
                }
            },
            style = type.label,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun highlightStyle(kind: ConfigHighlightKind, palette: LauncherPalette): SpanStyle =
    when (kind) {
        ConfigHighlightKind.TABLE -> SpanStyle(color = palette.accent, fontWeight = FontWeight.Bold)
        ConfigHighlightKind.KEY -> SpanStyle(color = palette.accent2)
        ConfigHighlightKind.TEXT -> SpanStyle(color = palette.good)
        ConfigHighlightKind.NUMBER -> SpanStyle(color = palette.warning)
        ConfigHighlightKind.COMMENT -> SpanStyle(color = palette.muted)
        ConfigHighlightKind.PUNCTUATION -> SpanStyle(color = palette.foreground)
    }
