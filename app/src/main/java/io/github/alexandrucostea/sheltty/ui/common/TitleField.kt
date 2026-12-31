package io.github.alexandrucostea.sheltty.ui.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun TitleField(
    title: String,
    onFinishEdit: (changedName: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LauncherTheme.palette
    val titleAtOpen = remember { title }
    var value by remember {
        mutableStateOf(TextFieldValue(title, selection = TextRange(0, title.length)))
    }
    // Several of the triggers below can fire for one edit.
    var finished by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val finish by rememberUpdatedState { save: Boolean ->
        if (!finished) {
            finished = true
            val name = value.text.trim()
            onFinishEdit(name.takeIf { save && it != titleAtOpen })
        }
    }
    val description = stringResource(R.string.widget_name_label)

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }
    val listener = LocalNameFieldListener.current
    DisposableEffect(Unit) {
        listener(true)
        onDispose {
            finish(true)
            listener(false)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { finish(true) }
    BackHandler { finish(false) }

    ThemedSelection {
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            textStyle = LauncherTheme.type.input.copy(color = palette.foreground),
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onAny = { finish(true) }),
            singleLine = true,
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) { innerTextField() }
            },
            modifier = modifier
                .heightIn(min = LauncherDimens.touchTarget)
                .frame(background = palette.surface, borderColor = palette.accent)
                .padding(horizontal = LauncherTheme.spacing.md)
                .focusRequester(focusRequester)
                .onFocusLost { finish(true) }
                .onEnterKey { finish(true) }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || event.key != Key.Escape) {
                        return@onPreviewKeyEvent false
                    }
                    finish(false)
                    true
                }
                .semantics { contentDescription = description }
        )
    }
}
