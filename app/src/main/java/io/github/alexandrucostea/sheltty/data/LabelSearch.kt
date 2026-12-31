package io.github.alexandrucostea.sheltty.data

import io.github.alexandrucostea.sheltty.core.SearchEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.core.searchAppsAndCommands

internal fun <T> rankByLabel(
    items: List<T>,
    query: String,
    id: (T) -> String,
    label: (T) -> String
): List<T> {
    if (query.isBlank()) return items
    val entries = items.map { SearchEntry(id(it), label(it), SearchEntryKind.APP, 0u, 0uL) }
    val byId = items.associateBy(id)
    return searchAppsAndCommands(
        entries,
        emptyList(),
        query,
        items.size.toUInt()
    ).entries.mapNotNull {
        byId[it.id]
    }
}
