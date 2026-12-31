package io.github.alexandrucostea.sheltty.data.shortcuts

import io.github.alexandrucostea.sheltty.data.apps.AppId
import io.github.alexandrucostea.sheltty.data.apps.AppInfo

class AppShortcutIndex(shortcuts: List<ShortcutInfo>) {
    private val byApp: Map<Pair<String, Long>, List<ShortcutInfo>> = shortcuts
        .mapNotNull { shortcut ->
            ShortcutId.parse(shortcut.id)
                ?.let { (shortcut.packageName to it.userSerial) to shortcut }
        }
        .groupBy({ it.first }, { it.second })

    fun shortcutsOfApp(appId: String): List<ShortcutInfo> {
        val app = AppId.parse(appId) ?: return emptyList()
        return byApp[app.packageName to app.userSerial].orEmpty()
    }

    fun shortcutCountByAppId(apps: List<AppInfo>): Map<String, Int> = buildMap {
        for (app in apps) {
            val count = shortcutsOfApp(app.id).size
            if (count > 0) put(app.id, count)
        }
    }
}
