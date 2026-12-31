package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.R

fun Modifier.onRightClick(onClick: () -> Unit): Modifier = pointerInput(onClick) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                event.changes.forEach { it.consume() }
                onClick()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.clickOrHold(onClick: () -> Unit, onHold: () -> Unit): Modifier = combinedClickable(
    role = Role.Button,
    onClick = onClick,
    onLongClickLabel = stringResource(R.string.click_or_hold_label),
    onLongClick = onHold
).onRightClick(onHold)
