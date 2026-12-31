package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorRow
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.MoveButtons
import io.github.alexandrucostea.sheltty.ui.common.RemoveButton
import io.github.alexandrucostea.sheltty.ui.common.SEPARATOR
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.nameAndNote
import io.github.alexandrucostea.sheltty.ui.common.selectableFrame
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun WidgetEditorCard(
    row: WidgetEditorRow,
    actions: WidgetEditorActions,
    selected: Boolean,
    onSelect: () -> Unit,
    onMoved: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoved: () -> Unit
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val focusManager = LocalFocusManager.current
    val title = widgetTitleText(row.title)
    val summary = editorCardSummary(row)
    val selectedNote = if (selected) SEPARATOR + stringResource(R.string.edit_selected) else ""
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectableFrame(selected)
            .padding(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        // Clearing the focus first saves a title being edited while its index still holds.
        TouchRow {
            Text(
                text = nameAndNote(title, SEPARATOR + summary + selectedNote),
                style = LauncherTheme.type.body,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = LauncherDimens.touchTarget)
                    .clickable(
                        onClickLabel = stringResource(R.string.edit_select_action),
                        role = Role.Button,
                        onClick = onSelect
                    )
                    .padding(vertical = spacing.sm)
            )
            MoveButtons(
                label = title,
                canMoveUp = row.canMoveUp,
                canMoveDown = row.canMoveDown,
                onMoveUp = {
                    focusManager.clearFocus()
                    actions.onMoveUp(row.index)
                    onMoved(row.index, row.index - 1)
                },
                onMoveDown = {
                    focusManager.clearFocus()
                    actions.onMoveDown(row.index)
                    onMoved(row.index, row.index + 1)
                },
                color = palette.foreground
            )
            RemoveButton(
                description = stringResource(R.string.remove_description, title),
                onClick = {
                    focusManager.clearFocus()
                    if (actions.onRemove(row.index)) onRemoved()
                }
            )
        }
        if (selected) {
            WidgetOptions(row = row, actions = actions)
        }
    }
}

@Composable
private fun editorCardSummary(row: WidgetEditorRow): String = when {
    row.isStats -> {
        val count = row.widget.shownStats.distinct().size
        pluralStringResource(R.plurals.edit_summary_stats_lines, count, count)
    }
    row.isApp -> stringResource(R.string.widget_tag_app)
    row.isFolder -> {
        val count = row.widget.folderAppAndShortcutIds.distinct().size
        val itemsText = pluralStringResource(R.plurals.item_count, count, count)
        val rowsText = stringResource(R.string.edit_summary_rows, row.widget.rows.toInt())
        itemsText + SEPARATOR + rowsText
    }
    else -> stringResource(R.string.edit_summary_rows, row.widget.rows.toInt())
}
