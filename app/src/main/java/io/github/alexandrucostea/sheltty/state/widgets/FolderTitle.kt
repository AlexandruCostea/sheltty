package io.github.alexandrucostea.sheltty.state.widgets

private const val FOLDER_TITLE_ITEMS = 2

fun folderTitle(
    customTitle: String?,
    itemLabels: List<String>,
    fallback: WidgetTitle
): WidgetTitle {
    if (!customTitle.isNullOrBlank()) return WidgetTitle.Text(customTitle.trim())
    if (itemLabels.isEmpty()) return fallback
    val head = itemLabels.take(FOLDER_TITLE_ITEMS).joinToString(", ")
    val extra = itemLabels.size - FOLDER_TITLE_ITEMS
    return WidgetTitle.Text(if (extra > 0) "$head +$extra" else head)
}
