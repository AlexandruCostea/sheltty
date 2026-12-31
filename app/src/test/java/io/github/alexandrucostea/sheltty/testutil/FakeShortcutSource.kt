package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutId
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutSnapshot
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart

class FakeShortcutSource(
    initial: ShortcutSnapshot = ShortcutSnapshot(
        hasHostPermission = true,
        shortcuts = emptyList()
    ),
    var configActivities: List<ShortcutConfigActivity> = emptyList()
) : ShortcutSource {
    val mutableSnapshots = MutableStateFlow(initial)
    var updateSubscriptions = 0
        private set
    override val snapshots: Flow<ShortcutSnapshot> = mutableSnapshots.onStart {
        updateSubscriptions +=
            1
    }
    val opened = mutableListOf<String>()
    val pinned = mutableListOf<String>()
    val unpinned = mutableListOf<String>()
    var openSucceeds = true

    override fun open(id: String): Boolean {
        opened += id
        return openSucceeds
    }

    override fun pin(id: String): Boolean {
        pinned += id
        return true
    }

    override fun unpin(id: String): Boolean {
        unpinned += id
        return true
    }

    override fun listConfigActivities(): List<ShortcutConfigActivity> = configActivities
}

fun shortcut(
    label: String,
    shortcutId: String = label,
    pkg: String = "com.example.chat",
    appLabel: String = "Chat",
    pinned: Boolean = true,
    serial: Long = 0
) = ShortcutInfo(
    id = ShortcutId(pkg, shortcutId, serial).toString(),
    label = label,
    packageName = pkg,
    appLabel = appLabel,
    pinned = pinned
)
