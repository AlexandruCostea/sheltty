package io.github.alexandrucostea.sheltty.data.shortcuts

import kotlinx.coroutines.flow.Flow

data class ShortcutSnapshot(val hasHostPermission: Boolean, val shortcuts: List<ShortcutInfo>)

interface ShortcutSource {
    val snapshots: Flow<ShortcutSnapshot>

    fun open(id: String): Boolean

    /** Pinning keeps a shortcut available after its app stops publishing it. */
    fun pin(id: String): Boolean

    fun unpin(id: String): Boolean

    fun listConfigActivities(): List<ShortcutConfigActivity>
}
