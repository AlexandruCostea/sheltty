package io.github.alexandrucostea.sheltty.ui.config

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.config.ConfigLine
import io.github.alexandrucostea.sheltty.state.config.ConfigUiState
import io.github.alexandrucostea.sheltty.ui.common.CancelButton
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.PrimaryButton
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.WarningText
import io.github.alexandrucostea.sheltty.ui.common.frame
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ConfigScreen(
    uiState: ConfigUiState,
    chrome: ScreenChrome,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    onConfirmImport: () -> Unit,
    onDismissLoss: () -> Unit
) {
    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.config_title),
        subtitle = {
            ConfigStatusLines(uiState)
        },
        footer = {
            ConfigFooter(
                uiState = uiState,
                onExport = onExport,
                onImport = onImport,
                onDone = onDone,
                onCancel = onCancel
            )
        }
    ) {
        ConfigFileView(uiState.lines)
    }
    uiState.loss?.let { ImportLossDialog(it, onConfirmImport, onDismissLoss) }
}

@Composable
private fun ConfigStatusLines(uiState: ConfigUiState) {
    val palette = LauncherTheme.palette
    val type = LauncherTheme.type
    val error = uiState.error
    if (error != null) {
        Text(
            text = if (error.line != null) {
                stringResource(R.string.config_error_at, error.line, error.reason)
            } else {
                stringResource(R.string.error_line, error.reason)
            },
            style = type.body,
            color = palette.critical
        )
    }
    // A failed pick or write gives an error with no line, and the draft can still be applied.
    if (uiState.reading) {
        MutedText(stringResource(R.string.config_reading))
    } else if (error == null || (uiState.importing && error.line == null)) {
        val summary = if (uiState.importing) {
            R.plurals.config_not_applied
        } else {
            R.plurals.config_applied
        }
        Text(
            text = pluralStringResource(summary, uiState.lines.size, uiState.lines.size),
            style = type.body,
            color = if (uiState.importing) palette.warning else palette.good
        )
    }
    if (uiState.unknownKeys.isNotEmpty()) {
        val keys = uiState.unknownKeys.map {
            stringResource(R.string.config_unknown_item, it.path, it.line.toInt())
        }.joinToString(", ")
        WarningText(
            pluralStringResource(
                R.plurals.config_unknown,
                uiState.unknownKeys.size,
                uiState.unknownKeys.size,
                keys
            )
        )
    }
}

@Composable
private fun ColumnScope.ConfigFileView(lines: List<ConfigLine>) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val fileDescription = stringResource(R.string.config_file_description)
    val lineNumberWidth = lines.size.toString().length
    LazyColumn(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .frame(background = palette.surface)
            .padding(spacing.md)
            .semantics { contentDescription = fileDescription }
    ) {
        items(lines, key = { it.number }) { line -> ConfigLineRow(line, lineNumberWidth) }
    }
}

@Composable
private fun ConfigFooter(
    uiState: ConfigUiState,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    // Four buttons don't fit side by side at 360 dp. Each pair stays in its row even at a large
    // font, so `done` stays on screen in landscape.
    FooterRow {
        // Export writes the stored file, not the draft on screen.
        if (!uiState.importing) {
            FrameButton(
                text = stringResource(R.string.config_export),
                onClick = onExport,
                modifier = Modifier.weight(1f)
            )
        }
        FrameButton(
            text = stringResource(R.string.config_import),
            onClick = onImport,
            modifier = Modifier.weight(1f)
        )
    }
    FooterRow {
        CancelButton(
            onClick = onCancel,
            modifier = Modifier.weight(1f)
        )
        PrimaryButton(
            text = stringResource(R.string.screen_done),
            description = stringResource(
                if (uiState.importing) {
                    R.string.config_done_apply_action
                } else {
                    R.string.screen_done_action
                }
            ),
            enabled = uiState.canFinish,
            onClick = onDone,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FooterRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LauncherTheme.spacing.sm),
        content = content
    )
}
