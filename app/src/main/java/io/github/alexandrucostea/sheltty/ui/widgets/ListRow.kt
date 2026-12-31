package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.ListItem
import io.github.alexandrucostea.sheltty.ui.common.CheckRow
import io.github.alexandrucostea.sheltty.ui.common.ReorderableRow
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ListRow(
    items: List<ListItem>,
    index: Int,
    reordering: Boolean,
    onToggleItem: (UInt) -> Unit,
    onSwapItems: (UInt, UInt) -> Unit
) {
    val palette = LauncherTheme.palette
    val item = items[index]
    val previous = items.getOrNull(index - 1)?.takeIf { it.done == item.done }
    val next = items.getOrNull(index + 1)?.takeIf { it.done == item.done }
    val toggleLabel = stringResource(
        if (item.done) R.string.list_row_untick else R.string.list_row_tick
    )
    ReorderableRow(
        label = item.text,
        reordering = reordering,
        canMoveUp = previous != null,
        canMoveDown = next != null,
        onMoveUp = { previous?.let { onSwapItems(item.line, it.line) } },
        onMoveDown = { next?.let { onSwapItems(item.line, it.line) } }
    ) { rowModifier ->
        CheckRow(
            checked = item.done,
            role = Role.Checkbox,
            onToggle = { onToggleItem(item.line) },
            modifier = rowModifier,
            description = "${item.text}, $toggleLabel"
        ) {
            Text(
                text = item.text,
                style = LauncherTheme.type.body,
                color = if (item.done) palette.muted else palette.foreground,
                textDecoration = if (item.done) TextDecoration.LineThrough else null,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
