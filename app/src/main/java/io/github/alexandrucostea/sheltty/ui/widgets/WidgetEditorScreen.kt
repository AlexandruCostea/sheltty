package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.widgets.NO_SELECTION
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorUiState
import io.github.alexandrucostea.sheltty.state.widgets.selectionAfterMove
import io.github.alexandrucostea.sheltty.state.widgets.selectionAfterRemove
import io.github.alexandrucostea.sheltty.state.widgets.selectionAfterToggle
import io.github.alexandrucostea.sheltty.ui.common.DoneButton
import io.github.alexandrucostea.sheltty.ui.common.EmptyBelowHeader
import io.github.alexandrucostea.sheltty.ui.common.ErrorLine
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.ScrollingColumn
import io.github.alexandrucostea.sheltty.ui.common.SectionLabel
import io.github.alexandrucostea.sheltty.ui.common.footerButtonWidth
import io.github.alexandrucostea.sheltty.ui.common.userMessageText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun WidgetEditorScreen(
    uiState: WidgetEditorUiState,
    actions: WidgetEditorActions,
    previews: WidgetPreviews,
    chrome: ScreenChrome,
    onDone: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var selected by rememberSaveable { mutableIntStateOf(NO_SELECTION) }
    if (uiState.pickerOpen) {
        WidgetPicker(
            uiState = uiState,
            previews = previews,
            chrome = chrome,
            onQueryChange = actions.onQueryChange,
            onAddBuiltIn = actions.onAddBuiltIn,
            onAddApp = actions.onAddApp,
            onCancel = actions.onClosePicker
        )
        return
    }
    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.widgets_title),
        subtitle = {
            MutedText(
                pluralStringResource(R.plurals.edit_subtitle, uiState.rows.size, uiState.rows.size)
            )
        },
        footer = {
            FrameButton(
                text = stringResource(R.string.add_button),
                description = stringResource(R.string.edit_add_action),
                onClick = {
                    focusManager.clearFocus()
                    actions.onOpenPicker()
                },
                modifier = footerButtonWidth()
            )
            DoneButton {
                focusManager.clearFocus()
                onDone()
            }
        }
    ) {
        if (uiState.rows.isEmpty()) {
            EmptyBelowHeader(stringResource(R.string.no_widgets)) {
                Column(verticalArrangement = Arrangement.spacedBy(LauncherTheme.spacing.sm)) {
                    OrderHeader(uiState.error)
                }
            }
            return@ScreenFrame
        }
        ScrollingColumn(
            verticalArrangement = Arrangement.spacedBy(LauncherTheme.spacing.sm)
        ) {
            OrderHeader(uiState.error)
            uiState.rows.forEach { row ->
                WidgetEditorCard(
                    row = row,
                    actions = actions,
                    selected = selected == row.index,
                    onSelect = {
                        focusManager.clearFocus()
                        selected = selectionAfterToggle(selected, row.index)
                    },
                    onMoved = { fromIndex, toIndex ->
                        selected = selectionAfterMove(selected, fromIndex, toIndex)
                    },
                    onRemoved = {
                        selected = selectionAfterRemove(selected, row.index)
                    }
                )
            }
        }
    }
}

@Composable
private fun OrderHeader(error: UserMessage?) {
    SectionLabel(stringResource(R.string.edit_order_label))
    if (error != null) ErrorLine(userMessageText(error))
}
