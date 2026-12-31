package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import io.github.alexandrucostea.sheltty.ui.common.SentQueries

internal class PromptText(
    val textFieldState: TextFieldState,
    private val sentQueries: SentQueries
) {
    fun forgetPendingQueries() = sentQueries.clear()
}

@Composable
internal fun rememberPromptTextSync(query: String, onQueryChange: (String) -> Unit): PromptText {
    val textFieldState = rememberTextFieldState(query)
    val sentQueries = remember { SentQueries() }
    var lastAppliedText by remember { mutableStateOf(query) }
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(query) {
        if (!sentQueries.consumeReturned(query) && textFieldState.text.toString() != query) {
            lastAppliedText = query
            textFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { current ->
            if (current != lastAppliedText) {
                lastAppliedText = current
                sentQueries.add(current)
                latestOnQueryChange(current)
            }
        }
    }
    return remember(textFieldState) { PromptText(textFieldState, sentQueries) }
}
