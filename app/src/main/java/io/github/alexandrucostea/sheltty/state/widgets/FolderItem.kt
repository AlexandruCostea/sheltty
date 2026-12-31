package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo

enum class FolderItemKind { App, AppShortcut }

data class FolderItem(
    val id: String,
    val label: String,
    val secondaryLabel: String? = null,
    val kind: FolderItemKind,
    val shortcutCount: Int = 0
)

internal fun AppInfo.asFolderItem(shortcutCount: Int = 0) =
    FolderItem(id, label, kind = FolderItemKind.App, shortcutCount = shortcutCount)

internal fun ShortcutInfo.asFolderItem() =
    FolderItem(id, label, secondaryLabel = appLabel, kind = FolderItemKind.AppShortcut)
