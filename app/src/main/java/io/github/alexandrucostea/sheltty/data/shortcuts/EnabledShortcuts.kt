package io.github.alexandrucostea.sheltty.data.shortcuts

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.alexandrucostea.sheltty.data.editSet
import io.github.alexandrucostea.sheltty.data.stringSet
import kotlinx.coroutines.flow.Flow

private val ENABLED_SHORTCUTS_KEY = stringSetPreferencesKey("enabled_app_shortcuts")

class EnabledShortcuts(private val store: DataStore<Preferences>) {
    val ids: Flow<Set<String>> = store.stringSet(ENABLED_SHORTCUTS_KEY)

    suspend fun enable(id: String) = store.editSet(ENABLED_SHORTCUTS_KEY) { it + id }

    suspend fun disable(id: String) = store.editSet(ENABLED_SHORTCUTS_KEY) { it - id }
}
