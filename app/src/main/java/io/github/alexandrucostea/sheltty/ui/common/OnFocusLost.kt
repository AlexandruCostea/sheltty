package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged

@Composable
fun Modifier.onFocusLost(action: () -> Unit): Modifier {
    // onFocusChanged also reports the unfocused state on attach, which is not a loss.
    var hadFocus by remember { mutableStateOf(false) }
    return onFocusChanged {
        if (hadFocus && !it.isFocused) action()
        hadFocus = it.isFocused
    }
}
