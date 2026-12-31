package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun OpenGlyph(
    style: TextStyle = LauncherTheme.type.body,
    color: Color = LauncherTheme.palette.accent
) {
    Text(
        text = stringResource(R.string.open_glyph),
        style = style,
        color = color,
        modifier = Modifier.clearAndSetSemantics {}
    )
}
