package io.github.alexandrucostea.sheltty.state.widgets

data class WidgetPage<T>(
    val items: List<T>,
    val startIndex: Int,
    val endIndex: Int,
    val total: Int,
    val pageSize: Int
) {
    val hasPages: Boolean get() = total > pageSize
    val canStepUp: Boolean get() = startIndex > 0
    val canStepDown: Boolean get() = endIndex < total

    fun lastPageOffset(): Int = (total - pageSize).coerceAtLeast(0)

    fun stepUpOffset(): Int = (startIndex - pageSize).coerceAtLeast(0)

    fun stepDownOffset(): Int = (startIndex + pageSize).coerceAtMost(lastPageOffset())
}

fun <T> clampedPageOf(items: List<T>, offset: Int, rows: Int): WidgetPage<T> {
    val size = rows.coerceAtLeast(1)
    val total = items.size
    val maxOffset = (total - size).coerceAtLeast(0)
    val start = offset.coerceIn(0, maxOffset)
    val end = (start + size).coerceAtMost(total)
    return WidgetPage(
        items = items.subList(start, end),
        startIndex = start,
        endIndex = end,
        total = total,
        pageSize = size
    )
}
