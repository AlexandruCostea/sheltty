package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun RowScope.TitleTab(title: String, onEdit: (() -> Unit)?) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val rename = if (onEdit != null) {
        Modifier.clickable(
            onClickLabel = stringResource(R.string.widget_rename_label),
            role = Role.Button,
            onClick = onEdit
        )
    } else {
        Modifier
    }
    Row(
        modifier = Modifier
            .weight(1f, fill = false)
            // The screen's background, so the tab cuts the frame's border line.
            .background(palette.background)
            .then(rename)
            .padding(horizontal = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SingleLineText(
            text = title,
            style = type.label,
            color = palette.muted,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (onEdit != null) {
            Text(
                text = stringResource(R.string.widget_rename_glyph),
                style = type.label,
                color = palette.muted,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}
