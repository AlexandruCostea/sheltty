package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import io.github.alexandrucostea.sheltty.theme.LauncherDimens

@Composable
fun ColorStrip(
    colors: List<Color>,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    gap: Dp = LauncherDimens.zero,
    corner: Dp = LauncherDimens.zero
) {
    val shape = RoundedCornerShape(corner)
    Row(
        modifier = modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        colors.forEach { color ->
            Box(modifier = Modifier.size(width = width, height = height).background(color, shape))
        }
    }
}
