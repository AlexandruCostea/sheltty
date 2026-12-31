package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.input.ImeAction
import io.github.alexandrucostea.sheltty.ui.common.onEnterKey
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun PromptInput(
    textFieldState: TextFieldState,
    textMeasurer: TextMeasurer,
    focusRequester: FocusRequester,
    onMoveSelection: (Int) -> Unit,
    onSubmit: () -> Unit,
    onEscape: () -> Unit
) {
    val palette = LauncherTheme.palette
    val type = LauncherTheme.type
    val density = LocalDensity.current
    BasicTextField(
        state = textFieldState,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = type.input.copy(color = palette.foreground),
        // The block caret below stands in for the thin one, empty text or not.
        cursorBrush = SolidColor(Color.Transparent),
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Go,
            autoCorrectEnabled = false
        ),
        onKeyboardAction = { onSubmit() },
        decorator = { innerTextField ->
            val query = textFieldState.text.toString()
            // The field is at least ten characters wide, which would pin the caret;
            // capping its box at the text's width makes the caret follow the text.
            val widthCap = if (query.isEmpty()) {
                Modifier
            } else {
                val width = textMeasurer.measure(
                    text = query,
                    style = type.input,
                    softWrap = false,
                    maxLines = 1
                ).size.width
                Modifier.widthIn(max = with(density) { width.toDp() })
            }
            PromptLine {
                Box(modifier = Modifier.weight(1f, fill = false).then(widthCap)) {
                    if (query.isEmpty()) PromptPlaceholder()
                    innerTextField()
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onEnterKey { onSubmit() }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> {
                        onMoveSelection(1)
                        true
                    }
                    Key.DirectionUp -> {
                        onMoveSelection(-1)
                        true
                    }
                    Key.Escape -> {
                        onEscape()
                        true
                    }
                    else -> false
                }
            }
    )
}
