package io.github.alexandrucostea.sheltty.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import io.github.alexandrucostea.sheltty.state.prompt.PromptMode
import io.github.alexandrucostea.sheltty.theme.LauncherDimens

@Composable
internal fun rememberSwipeUpToSearch(
    mode: PromptMode,
    openNameFields: IntState,
    onOpenSearch: () -> Unit
): Modifier {
    val swipeThresholdPx = with(LocalDensity.current) { LauncherDimens.touchTarget.toPx() }
    var touchActive by remember { mutableStateOf(false) }
    val swipeConnection = remember(mode, swipeThresholdPx, onOpenSearch) {
        object : NestedScrollConnection {
            private var upwardDrag = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (mode == PromptMode.Home &&
                    source == NestedScrollSource.UserInput &&
                    touchActive &&
                    openNameFields.intValue == 0
                ) {
                    if (available.y < 0f) {
                        upwardDrag += -available.y
                        if (upwardDrag >= swipeThresholdPx) {
                            upwardDrag = 0f
                            onOpenSearch()
                        }
                    } else if (available.y > 0f) {
                        upwardDrag = 0f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                upwardDrag = 0f
                return Velocity.Zero
            }
        }
    }

    return if (mode == PromptMode.Home) {
        Modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.firstOrNull()?.let { change ->
                            touchActive = change.type == PointerType.Touch
                        }
                    }
                }
            }
            .nestedScroll(swipeConnection)
    } else {
        Modifier
    }
}
