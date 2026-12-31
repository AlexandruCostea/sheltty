package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.prompt.PromptMode
import io.github.alexandrucostea.sheltty.state.prompt.PromptState
import io.github.alexandrucostea.sheltty.ui.common.ErrorLine
import io.github.alexandrucostea.sheltty.ui.common.NoticeLine
import io.github.alexandrucostea.sheltty.ui.common.userMessageText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun PromptBar(
    prompt: PromptState,
    notice: Notice?,
    onOpenSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onMoveSelection: (Int) -> Unit,
    onSubmit: () -> Unit,
    onEscape: () -> Unit,
    showBox: Boolean
) {
    val spacing = LauncherTheme.spacing
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val textMeasurer = rememberTextMeasurer()
    val promptText = rememberPromptTextSync(prompt.query, onQueryChange)

    LaunchedEffect(prompt.mode, prompt.showKeyboard) {
        if (prompt.mode == PromptMode.Search) {
            if (prompt.showKeyboard) {
                focusRequester.requestFocus()
                keyboardController?.show()
            } else {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        } else {
            promptText.forgetPendingQueries()
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (notice != null) {
            NoticeLine(notice, modifier = Modifier.padding(bottom = spacing.xs))
        }
        if (prompt.error != null) {
            ErrorLine(
                userMessageText(prompt.error),
                modifier = Modifier.padding(bottom = spacing.xs)
            )
        }
        if (!showBox) return@Column
        PromptBox(
            mode = prompt.mode,
            textFieldState = promptText.textFieldState,
            textMeasurer = textMeasurer,
            focusRequester = focusRequester,
            onOpenSearch = onOpenSearch,
            onMoveSelection = onMoveSelection,
            onSubmit = onSubmit,
            onEscape = onEscape
        )
    }
}
