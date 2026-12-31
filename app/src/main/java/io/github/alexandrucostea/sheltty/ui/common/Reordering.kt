package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun rememberReordering(canReorder: Boolean, vararg keys: Any?): MutableState<Boolean> {
    val reordering = rememberSaveable(*keys) { mutableStateOf(false) }
    LaunchedEffect(canReorder) { if (!canReorder) reordering.value = false }
    return reordering
}

@Composable
fun ReorderToggleButton(state: MutableState<Boolean>) {
    val palette = LauncherTheme.palette
    val reordering = state.value
    SquareButton(
        glyph = stringResource(
            if (reordering) R.string.reorder_done_glyph else R.string.reorder_glyph
        ),
        description = stringResource(
            if (reordering) R.string.reorder_done else R.string.reorder_start
        ),
        color = if (reordering) palette.good else palette.accent,
        onClick = { state.value = !reordering }
    )
}
