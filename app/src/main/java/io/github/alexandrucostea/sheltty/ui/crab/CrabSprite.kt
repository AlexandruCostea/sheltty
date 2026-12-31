package io.github.alexandrucostea.sheltty.ui.crab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.theme.pixelColorOrNull
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme
import kotlin.math.roundToInt

@Composable
fun CrabSprite(sprite: Sprite, pixelSize: Dp, contentDescription: String?) {
    val palette = LauncherTheme.palette
    val overrides = LauncherTheme.crabColors
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier.clearAndSetSemantics {}
    }
    Canvas(
        modifier = Modifier
            .size(
                width = pixelSize * sprite.width.toInt(),
                height = pixelSize * sprite.height.toInt()
            )
            .then(semanticsModifier)
    ) {
        val columns = sprite.width.toInt()
        val rows = sprite.height.toInt()
        if (columns <= 0 || rows <= 0) return@Canvas
        val cellWidth = size.width / columns.toFloat()
        val cellHeight = size.height / rows.toFloat()
        for (i in sprite.pixels.indices) {
            val color = palette.pixelColorOrNull(sprite.pixels[i], overrides) ?: continue
            val x = i % columns
            val y = i / columns
            val left = (x * cellWidth).roundToInt().toFloat()
            val top = (y * cellHeight).roundToInt().toFloat()
            val right = ((x + 1) * cellWidth).roundToInt().toFloat()
            val bottom = ((y + 1) * cellHeight).roundToInt().toFloat()
            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(right - left, bottom - top)
            )
        }
    }
}
