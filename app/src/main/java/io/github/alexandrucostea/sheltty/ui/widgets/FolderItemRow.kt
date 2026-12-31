package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.state.widgets.FolderItem
import io.github.alexandrucostea.sheltty.state.widgets.FolderItemKind
import io.github.alexandrucostea.sheltty.ui.common.AppShortcutCount
import io.github.alexandrucostea.sheltty.ui.common.LabelAndDetail
import io.github.alexandrucostea.sheltty.ui.common.OpenGlyph
import io.github.alexandrucostea.sheltty.ui.common.ReorderableRow
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.clickOrHold
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun FolderItemRow(
    items: List<FolderItem>,
    index: Int,
    reordering: Boolean,
    onOpenApp: (String) -> Unit,
    onHoldApp: (String) -> Unit,
    onOpenShortcut: (String) -> Unit,
    onSwapItems: (String, String) -> Unit
) {
    val item = items[index]
    val clickModifier = if (item.kind == FolderItemKind.App) {
        Modifier.clickOrHold(onClick = { onOpenApp(item.id) }, onHold = { onHoldApp(item.id) })
    } else {
        Modifier.clickable(role = Role.Button) { onOpenShortcut(item.id) }
    }
    ReorderableRow(
        label = item.label,
        reordering = reordering,
        canMoveUp = index > 0,
        canMoveDown = index < items.lastIndex,
        onMoveUp = { onSwapItems(item.id, items[index - 1].id) },
        onMoveDown = { onSwapItems(item.id, items[index + 1].id) }
    ) { rowModifier ->
        TouchRow(modifier = rowModifier.then(clickModifier), gap = LauncherTheme.spacing.md) {
            OpenGlyph(style = LauncherTheme.type.bodyBold)
            LabelAndDetail(label = item.label, detail = item.secondaryLabel)
            if (item.shortcutCount > 0) AppShortcutCount(item.shortcutCount)
        }
    }
}
