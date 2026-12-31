package io.github.alexandrucostea.sheltty.state.widgets

fun <T> dealIntoColumns(widgets: List<T>, n: Int): List<List<T>> {
    val count = n.coerceAtLeast(1)
    return List(count) { column -> widgets.filterIndexed { index, _ -> index % count == column } }
}
