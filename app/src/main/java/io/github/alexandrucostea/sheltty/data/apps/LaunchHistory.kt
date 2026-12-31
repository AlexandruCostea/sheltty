package io.github.alexandrucostea.sheltty.data.apps

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import io.github.alexandrucostea.sheltty.data.valuesUnder
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class LaunchRecord(val count: Int = 0, val lastLaunchedMs: Long = 0)

fun Map<String, LaunchRecord>.recordOf(id: String): LaunchRecord = this[id] ?: LaunchRecord()

private const val COUNT_KEY_PREFIX = "count/"
private const val LAST_LAUNCHED_KEY_PREFIX = "last/"

class LaunchHistory(private val store: DataStore<Preferences>, private val clock: Clock) {
    val records: Flow<Map<String, LaunchRecord>> = store.data.map { preferences ->
        val counts = preferences.valuesUnder<Int>(COUNT_KEY_PREFIX)
        val times = preferences.valuesUnder<Long>(LAST_LAUNCHED_KEY_PREFIX)
        counts.mapValues { (id, count) -> LaunchRecord(count, times[id] ?: 0L) }
    }

    suspend fun recordLaunch(id: String) {
        store.edit { preferences ->
            val count = intPreferencesKey(COUNT_KEY_PREFIX + id)
            preferences[count] = (preferences[count] ?: 0) + 1
            preferences[longPreferencesKey(LAST_LAUNCHED_KEY_PREFIX + id)] = clock.millis()
        }
    }
}
