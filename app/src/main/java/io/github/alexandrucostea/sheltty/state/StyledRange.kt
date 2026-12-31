package io.github.alexandrucostea.sheltty.state

data class StyledRange<K>(val kind: K, val startCharIndex: Int, val endCharIndex: Int)

internal fun <K> String.styledRange(
    kind: K,
    startCodePoint: UInt,
    endCodePoint: UInt
): StyledRange<K>? {
    val from = charIndexOfCodePoint(startCodePoint.toInt())
    val to = charIndexOfCodePoint(endCodePoint.toInt())
    return if (from < to) StyledRange(kind, from, to) else null
}

private fun String.charIndexOfCodePoint(codePoints: Int): Int =
    offsetByCodePoints(0, codePoints.coerceIn(0, codePointCount(0, length)))
