package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.ItemsHeader
import io.github.alexandrucostea.sheltty.ui.common.ReorderToggleButton

@Composable
internal fun FolderHeader(
    widget: WidgetUiState.Folder,
    reordering: MutableState<Boolean>,
    onAdd: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    val count = widget.items.size
    ItemsHeader(
        summary = AnnotatedString(
            pluralStringResource(R.plurals.item_count, count, count),
            SpanStyle(fontWeight = FontWeight.Bold)
        )
    ) {
        if (widget.canReorder) ReorderToggleButton(reordering)
        FrameButton(
            text = stringResource(R.string.plus_glyph),
            description = stringResource(R.string.folder_header_add_description),
            onClick = onAdd
        )
        actions()
    }
}
