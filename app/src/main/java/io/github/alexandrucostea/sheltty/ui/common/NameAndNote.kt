package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun nameAndNote(name: String, noteWithSeparator: String): AnnotatedString {
    val muted = LauncherTheme.palette.muted
    return buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
        withStyle(SpanStyle(color = muted, fontWeight = FontWeight.Normal)) {
            append(noteWithSeparator)
        }
    }
}
