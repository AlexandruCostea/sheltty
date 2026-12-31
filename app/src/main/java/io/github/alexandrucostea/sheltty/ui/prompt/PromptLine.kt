package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.common.SingleLineText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun PromptLine(content: @Composable RowScope.() -> Unit) {
    val spacing = LauncherTheme.spacing
    val inputSize = LauncherTheme.type.input.fontSize
    val caretHeight = with(LocalDensity.current) { inputSize.toDp() }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        content()
        Box(
            modifier = Modifier
                .size(width = spacing.sm, height = caretHeight)
                .background(
                    LauncherTheme.palette.accent,
                    RoundedCornerShape(LauncherTheme.shape.corner)
                )
                .clearAndSetSemantics {}
        )
    }
}

@Composable
internal fun PromptPlaceholder(modifier: Modifier = Modifier) {
    SingleLineText(
        text = stringResource(R.string.prompt_placeholder),
        style = LauncherTheme.type.input,
        color = LauncherTheme.palette.muted,
        modifier = modifier
    )
}
