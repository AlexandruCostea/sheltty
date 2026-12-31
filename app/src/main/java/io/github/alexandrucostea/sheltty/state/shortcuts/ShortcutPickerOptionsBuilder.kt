package io.github.alexandrucostea.sheltty.state.shortcuts

import io.github.alexandrucostea.sheltty.data.byLabel
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutAppGroup
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo

object ShortcutPickerOptionsBuilder {
    fun appGroups(
        available: List<ShortcutInfo>,
        configActivities: List<ShortcutConfigActivity>
    ): List<ShortcutAppGroup> {
        val shortcutsByPackage = available.groupBy { it.packageName }
        val configActivitiesByPackage = configActivities.groupBy { it.packageName }
        val packages = shortcutsByPackage.keys + configActivitiesByPackage.keys
        return packages.map { packageName ->
            val appShortcuts = shortcutsByPackage[packageName].orEmpty()
            val appConfigActivities = configActivitiesByPackage[packageName].orEmpty()
            val rawLabel = appShortcuts.firstOrNull()?.appLabel?.takeIf { it.isNotBlank() }
                ?: appConfigActivities.firstOrNull()?.appLabel?.takeIf { it.isNotBlank() }
                ?: packageName
            ShortcutAppGroup(
                packageName = packageName,
                appLabel = rawLabel,
                actionCount = appShortcuts.size + appConfigActivities.size
            )
        }.sortedWith(byLabel { it.appLabel })
    }

    fun appActions(
        packageName: String,
        available: List<ShortcutInfo>,
        enabledIds: Set<String>,
        configActivities: List<ShortcutConfigActivity>
    ): List<AppActionOption> {
        val published = available
            .filter { it.packageName == packageName }
            .sortedWith(byLabel { it.label })
            .map { shortcut ->
                AppActionOption.Published(
                    id = shortcut.id,
                    label = shortcut.label,
                    enabled = shortcut.id in enabledIds
                )
            }
        val creators = configActivities
            .filter { it.packageName == packageName }
            .sortedWith(byLabel { it.label })
            .map { AppActionOption.Creator(it) }
        return published + creators
    }
}
