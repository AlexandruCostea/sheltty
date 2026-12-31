package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = text,
    enabled: Boolean = true
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    ButtonBase(
        modifier = modifier,
        interaction = Modifier
            .clickable(
                enabled = enabled,
                onClickLabel = description,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        minWidth = Dp.Unspecified,
        background = if (enabled) palette.accent else palette.surface,
        borderColor = if (enabled) palette.accent else palette.border
    ) {
        Text(
            text = text,
            style = LauncherTheme.type.bodyBold,
            color = if (enabled) palette.onAccent else palette.muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun FrameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = text
) {
    val spacing = LauncherTheme.spacing
    ButtonBase(
        modifier = modifier,
        interaction = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = spacing.md, vertical = spacing.sm)
    ) {
        Text(text = text, style = LauncherTheme.type.body, color = LauncherTheme.palette.accent)
    }
}

@Composable
fun SquareButton(
    glyph: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    color: Color = LauncherTheme.palette.foreground
) {
    ButtonBase(
        modifier = Modifier,
        interaction = Modifier
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Text(
            text = glyph,
            style = LauncherTheme.type.body,
            color = if (enabled) color else LauncherTheme.palette.muted
        )
    }
}

@Composable
private fun ButtonBase(
    modifier: Modifier,
    interaction: Modifier,
    minWidth: Dp = LauncherDimens.touchTarget,
    background: Color = Color.Transparent,
    borderColor: Color = LauncherTheme.palette.border,
    label: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = minWidth, minHeight = LauncherDimens.touchTarget)
            .frame(background = background, borderColor = borderColor)
            .then(interaction),
        contentAlignment = Alignment.Center
    ) {
        label()
    }
}
