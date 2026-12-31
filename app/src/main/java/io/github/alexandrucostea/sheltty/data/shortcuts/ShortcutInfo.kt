package io.github.alexandrucostea.sheltty.data.shortcuts

import io.github.alexandrucostea.sheltty.data.apps.parseId

data class ShortcutInfo(
    val id: String,
    val label: String,
    val packageName: String,
    val appLabel: String,
    val pinned: Boolean,
    val launchCount: Int = 0,
    val lastLaunchedMs: Long = 0
)

data class ShortcutAppGroup(val packageName: String, val appLabel: String, val actionCount: Int)

data class ShortcutId(val packageName: String, val shortcutId: String, val userSerial: Long) {
    override fun toString() = "$packageName/$shortcutId#$userSerial"

    companion object {
        fun parse(id: String): ShortcutId? = parseId(id, ::ShortcutId)
    }
}

data class ShortcutConfigActivity(
    val id: String,
    val label: String,
    val appLabel: String,
    val packageName: String
)
