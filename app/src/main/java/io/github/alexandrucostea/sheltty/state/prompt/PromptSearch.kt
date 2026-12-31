package io.github.alexandrucostea.sheltty.state.prompt

import io.github.alexandrucostea.sheltty.core.SearchResults
import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.shortcuts.AppShortcutIndex
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo

private const val RECENTS_LIMIT = 8
private const val SEARCH_LIMIT = 20

data class SearchOutcome(
    val query: String,
    val results: SearchResults,
    val appActions: AppActions? = null
)

class PromptSearch(private val appsRepository: AppsRepository) {
    suspend fun searchOrListAppActions(
        query: String,
        apps: List<AppInfo>,
        shortcuts: List<ShortcutInfo>,
        heldAppId: String?
    ): SearchOutcome {
        val atSignIndex = query.indexOf('@')
        val app = if (atSignIndex > 0) {
            findAppByLabelPreferringHeld(query.substring(0, atSignIndex).trim(), apps, heldAppId)
        } else {
            null
        }
        if (app == null) {
            val results = appsRepository.searchAppsShortcutsAndCommands(
                visibleApps = apps,
                query = query,
                commands = PromptCommand.names,
                maxEntries = maxEntriesFor(query),
                shortcuts = shortcuts
            )
            return SearchOutcome(query, results)
        }
        return SearchOutcome(
            query,
            SearchResults(),
            appActionsFor(app, query.substring(atSignIndex + 1), shortcuts)
        )
    }

    private suspend fun appActionsFor(
        app: AppInfo,
        shortcutQuery: String,
        shortcuts: List<ShortcutInfo>
    ): AppActions {
        val appShortcuts = AppShortcutIndex(shortcuts).shortcutsOfApp(app.id)
        val matchingShortcuts = if (appShortcuts.isEmpty() || shortcutQuery.isBlank()) {
            emptyList()
        } else {
            appsRepository.searchAppsShortcutsAndCommands(
                visibleApps = emptyList(),
                query = shortcutQuery,
                commands = emptyList(),
                maxEntries = appShortcuts.size,
                shortcuts = appShortcuts
            ).entries
        }
        return AppActions(
            appId = app.id,
            appLabel = app.label,
            packageName = app.packageName,
            appHasNoEnabledShortcuts = appShortcuts.isEmpty(),
            rows = AppActionRowsBuilder.build(shortcutQuery, appShortcuts, matchingShortcuts)
        )
    }

    private fun findAppByLabelPreferringHeld(
        typedAppLabel: String,
        apps: List<AppInfo>,
        heldAppId: String?
    ): AppInfo? {
        val held = apps.firstOrNull { it.id == heldAppId }
        if (held != null && held.label.equals(typedAppLabel, ignoreCase = true)) return held
        return apps.firstOrNull { it.label.equals(typedAppLabel, ignoreCase = true) }
    }

    private fun maxEntriesFor(query: String): Int =
        if (query.isBlank()) RECENTS_LIMIT else SEARCH_LIMIT
}
