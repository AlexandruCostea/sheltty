package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun CheckRow(
    checked: Boolean,
    role: Role,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val palette = LauncherTheme.palette
    TouchRow(
        modifier = modifier
            .toggleable(value = checked, role = role, onValueChange = onToggle)
            .then(
                if (description != null) {
                    Modifier.semantics { contentDescription = description }
                } else {
                    Modifier
                }
            )
    ) {
        Text(
            text = stringResource(
                if (checked) {
                    R.string.check_row_checked_glyph
                } else {
                    R.string.check_row_unchecked_glyph
                }
            ),
            style = LauncherTheme.type.body,
            color = if (checked) palette.good else palette.muted,
            modifier = Modifier.clearAndSetSemantics {}
        )
        content()
    }
}
