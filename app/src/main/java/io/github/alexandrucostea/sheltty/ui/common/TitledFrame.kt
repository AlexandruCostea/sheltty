package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

val LocalNameFieldListener = staticCompositionLocalOf<(isOpen: Boolean) -> Unit> { {} }

@Composable
fun TitledFrame(
    title: String,
    tag: String? = null,
    tagColor: Color = LauncherTheme.palette.muted,
    contentPadding: Dp = LauncherTheme.spacing.md,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    onRename: ((changedTitle: String) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val density = LocalDensity.current
    val halfTab = with(density) { type.label.lineHeight.toDp() } / 2
    var editing by remember { mutableStateOf(false) }
    var fieldHeight by remember { mutableStateOf(LauncherDimens.touchTarget) }
    val extraHeightForField = if (editing) (fieldHeight - halfTab * 2).coerceAtLeast(0.dp) else 0.dp
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = halfTab)
                .frame()
                .padding(
                    start = contentPadding,
                    end = contentPadding,
                    top = halfTab + contentPadding - spacing.xs + extraHeightForField,
                    bottom = contentPadding
                ),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = verticalArrangement,
            content = content
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (editing) 0.dp else spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onRename != null && editing) {
                TitleField(
                    title = title,
                    onFinishEdit = { name ->
                        editing = false
                        if (name != null) onRename(name)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .onSizeChanged { fieldHeight = with(density) { it.height.toDp() } }
                )
            } else {
                TitleTab(
                    title = title,
                    onEdit = if (onRename != null) {
                        { editing = true }
                    } else {
                        null
                    }
                )
            }
            if (tag != null && !editing) FrameTag(tag, tagColor)
        }
    }
}

@Composable
private fun FrameTag(text: String, color: Color) {
    Text(
        text = text,
        style = LauncherTheme.type.label,
        color = color,
        maxLines = 1,
        modifier = Modifier
            .background(LauncherTheme.palette.background)
            .padding(horizontal = LauncherTheme.spacing.sm)
    )
}
