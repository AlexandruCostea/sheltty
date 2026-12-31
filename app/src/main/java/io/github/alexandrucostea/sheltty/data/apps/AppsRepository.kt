package io.github.alexandrucostea.sheltty.data.apps

import io.github.alexandrucostea.sheltty.core.SearchEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.core.SearchResults
import io.github.alexandrucostea.sheltty.core.searchAppsAndCommands
import io.github.alexandrucostea.sheltty.data.byLabel
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AppsRepository(
    private val source: AppSource,
    private val history: LaunchHistory,
    private val hidden: HiddenApps,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    val visibleApps: Flow<List<AppInfo>> = combine(source.apps, history.records, hidden.ids) {
            all,
            records,
            hiddenIds
        ->
        all.filter { it.id !in hiddenIds }
            .map { app ->
                val record = records.recordOf(app.id)
                app.copy(launchCount = record.count, lastLaunchedMs = record.lastLaunchedMs)
            }
            .sortedWith(byLabel { it.label })
    }.flowOn(dispatcher)

    val hiddenApps: Flow<List<AppInfo>> = combine(source.apps, hidden.ids) { all, hiddenIds ->
        all.filter { it.id in hiddenIds }.sortedWith(byLabel { it.label })
    }.flowOn(dispatcher)

    val installedAppCount: Flow<Int> = source.apps.map { it.size }

    suspend fun searchAppsShortcutsAndCommands(
        visibleApps: List<AppInfo>,
        query: String,
        commands: List<String>,
        maxEntries: Int,
        shortcuts: List<ShortcutInfo>
    ): SearchResults = withContext(dispatcher) {
        val entries = visibleApps.map {
            toSearchEntry(it.id, it.label, SearchEntryKind.APP, it.launchCount, it.lastLaunchedMs)
        } + shortcuts.map {
            toSearchEntry(
                it.id,
                it.label,
                SearchEntryKind.SHORTCUT,
                it.launchCount,
                it.lastLaunchedMs
            )
        }
        searchAppsAndCommands(entries, commands, query, maxEntries.toUInt())
    }

    private fun toSearchEntry(
        id: String,
        label: String,
        kind: SearchEntryKind,
        count: Int,
        lastLaunchedMs: Long
    ) = SearchEntry(
        id,
        label,
        kind,
        launchCount = count.toUInt(),
        lastLaunchedMs = lastLaunchedMs.toULong()
    )

    suspend fun launch(id: String): Boolean {
        if (!source.launch(id)) return false
        history.recordLaunch(id)
        return true
    }

    suspend fun hide(id: String) = hidden.hide(id)

    suspend fun unhide(id: String) = hidden.unhide(id)

    fun showAppInfo(id: String): Boolean = source.showInfo(id)

    fun uninstall(id: String): Boolean = source.uninstall(id)
}
