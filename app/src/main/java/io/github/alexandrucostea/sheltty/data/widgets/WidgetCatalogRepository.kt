package io.github.alexandrucostea.sheltty.data.widgets

import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.rankByLabel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class WidgetProviderGroup(val appLabel: String, val providers: List<WidgetProvider>)

class WidgetCatalogRepository(
    private val source: WidgetProviderSource,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend fun providers(): List<WidgetProvider> = withContext(dispatcher) { source.providers() }

    suspend fun searchBuiltIns(
        kinds: List<WidgetKind>,
        query: String,
        name: (WidgetKind) -> String
    ): List<WidgetKind> = withContext(dispatcher) {
        rankByLabel(kinds, query, id = { it.name }, label = name)
    }

    suspend fun searchProvidersGroupedByApp(query: String): List<WidgetProviderGroup> =
        withContext(dispatcher) {
            val ranked = rankByLabel(
                source.providers(),
                query,
                id = { it.componentName },
                label = { "${it.appLabel} ${it.label}" }
            )
            ranked.groupBy { it.appLabel }.map { (app, list) -> WidgetProviderGroup(app, list) }
        }
}
