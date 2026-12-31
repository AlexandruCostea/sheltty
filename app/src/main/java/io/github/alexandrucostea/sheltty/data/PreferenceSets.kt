package io.github.alexandrucostea.sheltty.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal fun DataStore<Preferences>.stringSet(
    key: Preferences.Key<Set<String>>
): Flow<Set<String>> = data.map { it[key].orEmpty() }

internal suspend fun DataStore<Preferences>.editSet(
    key: Preferences.Key<Set<String>>,
    change: (Set<String>) -> Set<String>
) {
    edit { preferences -> preferences[key] = change(preferences[key].orEmpty()) }
}

internal inline fun <reified T> Preferences.valuesUnder(prefix: String): Map<String, T> = asMap()
    .entries
    .filter { it.key.name.startsWith(prefix) }
    .associate { it.key.name.removePrefix(prefix) to it.value as T }
