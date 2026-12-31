package io.github.alexandrucostea.sheltty.data.widgets

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import io.github.alexandrucostea.sheltty.data.valuesUnder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class WidgetBindings(private val store: DataStore<Preferences>) {
    val appWidgetIdsByKey: Flow<Map<String, Int>> = store.data.map { preferences ->
        preferences.valuesUnder<Int>(PREFIX)
    }

    suspend fun appWidgetIdFor(key: String): Int? = appWidgetIdsByKey.first()[key]

    suspend fun bind(key: String, id: Int) {
        store.edit { it[intPreferencesKey(PREFIX + key)] = id }
    }

    suspend fun unbind(key: String): Int? {
        val id = appWidgetIdFor(key)
        store.edit { it.remove(intPreferencesKey(PREFIX + key)) }
        return id
    }

    // Take [bindingsBeforeConfigRead] before the config is read, so a widget saved after the read
    // keeps its binding. [configuredKeys] must come from a config that parsed: the empty fallback of
    // a failed load would drop every binding.
    suspend fun deleteStaleBindingsAndOrphanIds(
        host: WidgetHost,
        bindingsBeforeConfigRead: Map<String, Int>,
        configuredKeys: Set<String>,
        unsavedIds: () -> Set<Int>
    ): List<Int> {
        store.edit { preferences ->
            bindingsBeforeConfigRead.filterKeys { it !in configuredKeys }.forEach { (key, id) ->
                val preference = intPreferencesKey(PREFIX + key)
                if (preferences[preference] == id) preferences.remove(preference)
            }
        }
        // In this order: a flow stores its binding before it releases the id, so an id saved
        // meanwhile is in one of the last two reads.
        val hosted = host.hostedIds()
        val unsaved = unsavedIds()
        val bound = appWidgetIdsByKey.first().values.toSet()
        val orphans = hosted.filterNot { it in unsaved || it in bound }
        orphans.forEach(host::deleteId)
        return orphans
    }

    private companion object {
        const val PREFIX = "widget/"
    }
}
