package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.ui.common.HintButton
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.TitledFrame

@Composable
fun HintFrame(
    title: String,
    hint: String,
    button: String,
    onClick: () -> Unit,
    tag: String?,
    onRename: ((String) -> Unit)?
) {
    TitledFrame(title = title, tag = tag, onRename = onRename) {
        MutedText(hint)
        HintButton(button, onClick)
    }
}
