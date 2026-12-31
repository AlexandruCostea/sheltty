package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.selectedBackground
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun ResultRow(
    selected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    TouchRow(
        modifier = Modifier
            .selectedBackground(selected)
            .then(modifier)
            .padding(horizontal = spacing.sm, vertical = spacing.xs)
    ) {
        Text(
            text = if (selected) ">" else " ",
            style = LauncherTheme.type.bodyBold,
            color = palette.accent
        )
        content()
    }
}
