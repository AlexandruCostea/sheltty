package io.github.alexandrucostea.sheltty.state.prompt

import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.data.byLabel
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo

object AppActionRowsBuilder {
    fun build(
        shortcutQuery: String,
        ownShortcuts: List<ShortcutInfo>,
        matchingShortcuts: List<MatchedEntry>
    ): List<AppActionRow> = buildList {
        if (shortcutQuery.isBlank()) {
            add(AppActionRow.OpenApp)
            ownShortcuts.sortedWith(byLabel { it.label })
                .forEach { add(AppActionRow.Shortcut(it.id, it.label)) }
        } else {
            matchingShortcuts.forEach { add(AppActionRow.Shortcut(it.id, it.label)) }
        }
        add(AppActionRow.MoreShortcuts)
        add(AppActionRow.AppInfo)
        add(AppActionRow.Uninstall)
        add(AppActionRow.Hide)
    }
}
