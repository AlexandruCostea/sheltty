package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.ItemsHeader
import io.github.alexandrucostea.sheltty.ui.common.ReorderToggleButton
import io.github.alexandrucostea.sheltty.ui.common.SEPARATOR
import io.github.alexandrucostea.sheltty.ui.common.WarningText
import io.github.alexandrucostea.sheltty.ui.common.nameAndNote
import io.github.alexandrucostea.sheltty.ui.common.userMessageText

@Composable
private fun listSummary(widget: WidgetUiState.ItemList): AnnotatedString = nameAndNote(
    name = stringResource(R.string.list_header_open, widget.openCount),
    noteWithSeparator = buildString {
        if (widget.doneCount > 0) {
            append(SEPARATOR)
            append(stringResource(R.string.list_header_done, widget.doneCount))
        }
    }
)

@Composable
internal fun ListHeader(
    widget: WidgetUiState.ItemList,
    reordering: MutableState<Boolean>,
    onClearDone: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    val clearDone: @Composable () -> Unit = {
        FrameButton(
            text = stringResource(R.string.list_header_clear_done, widget.doneCount),
            onClick = onClearDone
        )
    }
    ItemsHeader(
        summary = listSummary(widget),
        secondaryAction = clearDone.takeIf { widget.doneCount > 0 }
    ) {
        if (widget.canReorder) ReorderToggleButton(reordering)
        actions()
    }
    if (widget.error != null) {
        WarningText(stringResource(R.string.error_line, userMessageText(widget.error)))
    }
}
