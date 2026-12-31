package io.github.alexandrucostea.sheltty.data.apps

import kotlinx.coroutines.flow.Flow

interface AppSource {
    val apps: Flow<List<AppInfo>>

    fun launch(id: String): Boolean

    fun showInfo(id: String): Boolean

    fun uninstall(id: String): Boolean
}
