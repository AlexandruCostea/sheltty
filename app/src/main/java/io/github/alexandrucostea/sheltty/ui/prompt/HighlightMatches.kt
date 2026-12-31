package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

// The indices count code points, as Rust does, not UTF-16 chars.
internal fun highlightMatches(
    text: String,
    matchedCharIndices: List<UInt>,
    baseColor: Color,
    matchColor: Color
): AnnotatedString = buildAnnotatedString {
    val matchedSet = matchedCharIndices.toHashSet()
    var utf16 = 0
    var scalar = 0
    while (utf16 < text.length) {
        val codePoint = text.codePointAt(utf16)
        val count = Character.charCount(codePoint)
        val chunk = text.substring(utf16, utf16 + count)
        if (scalar.toUInt() in matchedSet) {
            withStyle(SpanStyle(color = matchColor, fontWeight = FontWeight.Bold)) {
                append(chunk)
            }
        } else {
            withStyle(SpanStyle(color = baseColor)) { append(chunk) }
        }
        utf16 += count
        scalar += 1
    }
}
