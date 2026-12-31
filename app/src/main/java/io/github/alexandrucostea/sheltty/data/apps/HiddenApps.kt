package io.github.alexandrucostea.sheltty.data.apps

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.alexandrucostea.sheltty.data.editSet
import io.github.alexandrucostea.sheltty.data.stringSet
import kotlinx.coroutines.flow.Flow

private val HIDDEN_APPS_KEY = stringSetPreferencesKey("hidden")

class HiddenApps(private val store: DataStore<Preferences>) {
    val ids: Flow<Set<String>> = store.stringSet(HIDDEN_APPS_KEY)

    suspend fun hide(id: String) = store.editSet(HIDDEN_APPS_KEY) { it + id }

    suspend fun unhide(id: String) = store.editSet(HIDDEN_APPS_KEY) { it - id }
}
