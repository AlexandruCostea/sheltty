package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.common.HintButton
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.TitledFrame
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun UnavailableFrame(
    title: String,
    problem: String,
    hint: String,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    val palette = LauncherTheme.palette
    TitledFrame(
        title = title,
        tag = stringResource(R.string.widget_tag_unavailable),
        tagColor = palette.warning
    ) {
        Text(
            text = stringResource(R.string.error_line, problem),
            style = LauncherTheme.type.bodyBold,
            color = palette.warning
        )
        MutedText(hint)
        if (action != null) HintButton(action, onAction)
    }
}
