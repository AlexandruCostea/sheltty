package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextMeasurer
import io.github.alexandrucostea.sheltty.state.prompt.PromptMode
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.frame
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun PromptBox(
    mode: PromptMode,
    textFieldState: TextFieldState,
    textMeasurer: TextMeasurer,
    focusRequester: FocusRequester,
    onOpenSearch: () -> Unit,
    onMoveSelection: (Int) -> Unit,
    onSubmit: () -> Unit,
    onEscape: () -> Unit
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val keyboardController = LocalSoftwareKeyboardController.current
    val borderColor = if (mode == PromptMode.Search) palette.accent else palette.border
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = LauncherDimens.touchTarget)
            .frame(background = palette.surface, borderColor = borderColor)
            .clickable {
                if (mode == PromptMode.Home) {
                    onOpenSearch()
                } else {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
            }
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        contentAlignment = Alignment.CenterStart
    ) {
        if (mode == PromptMode.Home) {
            PromptLine { PromptPlaceholder(Modifier.weight(1f, fill = false)) }
        } else {
            PromptInput(
                textFieldState = textFieldState,
                textMeasurer = textMeasurer,
                focusRequester = focusRequester,
                onMoveSelection = onMoveSelection,
                onSubmit = onSubmit,
                onEscape = onEscape
            )
        }
    }
}
