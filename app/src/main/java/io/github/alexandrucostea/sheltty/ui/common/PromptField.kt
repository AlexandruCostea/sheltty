package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun PromptField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    glyph: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
    onFocusLost: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = LauncherDimens.touchTarget)
            .frame(background = palette.surface)
            .padding(start = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        if (glyph != null) {
            Text(text = glyph, style = type.body, color = palette.accent)
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(text = placeholder, style = type.body, color = palette.muted)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = type.body.copy(color = palette.foreground),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(onAny = { onImeAction() }),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (focusRequester != null) {
                            Modifier.focusRequester(focusRequester)
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = spacing.sm)
                    .onEnterKey(onImeAction)
                    .onFocusLost { onFocusLost?.invoke() }
                    .semantics { contentDescription = label }
            )
        }
        if (trailing != null) {
            // Inset by the border width, so the button doesn't cover the border.
            Box(modifier = Modifier.padding(LauncherTheme.shape.border)) { trailing() }
        }
    }
}
