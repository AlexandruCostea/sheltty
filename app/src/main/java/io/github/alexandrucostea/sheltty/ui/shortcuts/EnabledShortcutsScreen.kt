package io.github.alexandrucostea.sheltty.ui.shortcuts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.state.shortcuts.ShortcutsUiState
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.EmptyBelowHeader
import io.github.alexandrucostea.sheltty.ui.common.ErrorLine
import io.github.alexandrucostea.sheltty.ui.common.LabelAndDetail
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.OpenGlyph
import io.github.alexandrucostea.sheltty.ui.common.PrimaryButton
import io.github.alexandrucostea.sheltty.ui.common.RemoveButton
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.SectionLabel
import io.github.alexandrucostea.sheltty.ui.common.ShortcutPermissionWarning
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.footerButtonWidth
import io.github.alexandrucostea.sheltty.ui.common.frame
import io.github.alexandrucostea.sheltty.ui.common.userMessageText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun EnabledShortcutsScreen(
    chrome: ScreenChrome,
    uiState: ShortcutsUiState,
    onOpen: (ShortcutInfo) -> Unit,
    onDisable: (ShortcutInfo) -> Unit,
    onAdd: () -> Unit
) {
    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.shortcuts_title),
        subtitle = { MutedText(stringResource(R.string.shortcuts_subtitle)) },
        footer = {
            PrimaryButton(
                text = stringResource(R.string.shortcuts_add_app_button),
                onClick = onAdd,
                modifier = footerButtonWidth()
            )
        }
    ) {
        if (uiState.enabledShortcuts.isEmpty()) {
            EmptyBelowHeader(stringResource(R.string.shortcuts_apps_none)) {
                ShortcutsHeader(uiState)
            }
            return@ScreenFrame
        }
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            item(key = "header") { ShortcutsHeader(uiState) }
            items(uiState.enabledShortcuts, key = { "app:${it.id}" }) { row ->
                EnabledShortcutRow(
                    row = row,
                    onOpen = { onOpen(row) },
                    onDisable = { onDisable(row) }
                )
                RowDivider()
            }
        }
    }
}

@Composable
private fun ShortcutsHeader(uiState: ShortcutsUiState) {
    val spacing = LauncherTheme.spacing
    Column {
        if (!uiState.hasHostPermission) {
            ShortcutPermissionWarning(Modifier.padding(bottom = spacing.sm))
        }
        if (uiState.error != null) {
            ErrorLine(userMessageText(uiState.error), Modifier.padding(bottom = spacing.sm))
        }
        SectionLabel(
            stringResource(R.string.shortcuts_section_apps, uiState.enabledShortcuts.size),
            Modifier.padding(vertical = spacing.xs)
        )
    }
}

@Composable
private fun EnabledShortcutRow(row: ShortcutInfo, onOpen: () -> Unit, onDisable: () -> Unit) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing

    TouchRow(modifier = Modifier.padding(vertical = spacing.xs)) {
        TouchRow(
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(vertical = spacing.xs),
            gap = spacing.md
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(
                        minWidth = LauncherDimens.glyphChip,
                        minHeight = LauncherDimens.glyphChip
                    )
                    .frame()
                    .padding(horizontal = spacing.xs, vertical = spacing.xs)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center
            ) {
                OpenGlyph(style = LauncherTheme.type.bodyBold)
            }
            LabelAndDetail(label = row.label, detail = row.appLabel, labelMaxLines = 2)
        }
        RemoveButton(
            description = stringResource(R.string.remove_description, row.label),
            onClick = onDisable
        )
    }
}
