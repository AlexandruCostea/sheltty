package io.github.alexandrucostea.sheltty.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.ThemeStyle

private val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_nerd_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_nerd_bold, FontWeight.Bold)
)

private const val LINE_HEIGHT_RATIO = 1.35f

private fun mono(size: TextUnit, weight: FontWeight) = TextStyle(
    fontFamily = JetBrainsMono,
    fontWeight = weight,
    fontSize = size,
    lineHeight = size * LINE_HEIGHT_RATIO
)

@Immutable
data class LauncherTypography(
    val label: TextStyle,
    val labelBold: TextStyle,
    val body: TextStyle,
    val bodyBold: TextStyle,
    val input: TextStyle,
    val inputBold: TextStyle,
    val header: TextStyle,
    val headerBold: TextStyle
)

fun ThemeStyle.toLauncherTypography(): LauncherTypography {
    val fontSize = this.fontSize.toInt()
    val label = (fontSize - 2).sp
    val body = fontSize.sp
    val input = (fontSize + 2).sp
    val header = (fontSize + 9).sp
    return LauncherTypography(
        label = mono(label, FontWeight.Normal),
        labelBold = mono(label, FontWeight.Bold),
        body = mono(body, FontWeight.Normal),
        bodyBold = mono(body, FontWeight.Bold),
        input = mono(input, FontWeight.Normal),
        inputBold = mono(input, FontWeight.Bold),
        header = mono(header, FontWeight.Normal),
        headerBold = mono(header, FontWeight.Bold)
    )
}
