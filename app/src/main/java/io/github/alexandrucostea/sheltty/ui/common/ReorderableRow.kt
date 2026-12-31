package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ReorderableRow(
    label: String,
    reordering: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    content: @Composable (rowModifier: Modifier) -> Unit
) {
    val spacing = LauncherTheme.spacing
    if (!reordering) {
        content(Modifier.fillMaxWidth())
        return
    }
    // The padding keeps the buttons of neighbouring rows apart.
    val rowModifier = Modifier.fillMaxWidth().padding(vertical = spacing.xs)
    val buttons: @Composable () -> Unit = {
        MoveButtons(label, canMoveUp, canMoveDown, onMoveUp, onMoveDown)
    }
    StackAtLargeFont(modifier = rowModifier) { stacked, rowWeight ->
        content(if (stacked) Modifier.fillMaxWidth() else rowWeight)
        if (stacked) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) { buttons() }
        } else {
            buttons()
        }
    }
}
