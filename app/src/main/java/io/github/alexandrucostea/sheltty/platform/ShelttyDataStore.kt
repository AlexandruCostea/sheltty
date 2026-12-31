package io.github.alexandrucostea.sheltty.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

val Context.shelttyDataStore: DataStore<Preferences> by preferencesDataStore(name = "sheltty")

// A file of its own, so cloud backup can leave it out.
val Context.launchHistoryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "launch_history"
)
