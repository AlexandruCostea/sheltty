package io.github.alexandrucostea.sheltty.data.shortcuts

import io.github.alexandrucostea.sheltty.data.apps.LaunchHistory
import io.github.alexandrucostea.sheltty.data.apps.recordOf
import io.github.alexandrucostea.sheltty.data.byLabel
import io.github.alexandrucostea.sheltty.data.rankByLabel
import io.github.alexandrucostea.sheltty.data.thenByLabel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

data class ShortcutsState(
    val hasHostPermission: Boolean = false,
    val enabledAppShortcuts: List<ShortcutInfo> = emptyList(),
    val availableAppShortcuts: List<ShortcutInfo> = emptyList()
)

class ShortcutsRepository(
    private val source: ShortcutSource,
    private val enabled: EnabledShortcuts,
    private val history: LaunchHistory,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    val state: Flow<ShortcutsState> = combine(
        source.snapshots,
        enabled.ids,
        history.records
    ) { snapshot, enabledIds, records ->
        val withLaunchHistory = snapshot.shortcuts
            .distinctBy { it.id }
            .map { shortcut ->
                val record = records.recordOf(shortcut.id)
                shortcut.copy(launchCount = record.count, lastLaunchedMs = record.lastLaunchedMs)
            }
        val availableShortcuts = withLaunchHistory.sortedWith(
            byLabel<ShortcutInfo> { it.appLabel }.thenByLabel { it.label }
        )
        val enabledShortcuts = availableShortcuts
            .filter { it.id in enabledIds }
            .sortedWith(
                byLabel<ShortcutInfo> { it.label }.thenByLabel { it.appLabel }
            )
        ShortcutsState(
            hasHostPermission = snapshot.hasHostPermission,
            enabledAppShortcuts = enabledShortcuts,
            availableAppShortcuts = availableShortcuts
        )
    }.flowOn(dispatcher)

    suspend fun open(id: String): Boolean {
        if (!withContext(dispatcher) { source.open(id) }) return false
        history.recordLaunch(id)
        return true
    }

    suspend fun enableAppShortcut(id: String) {
        enabled.enable(id)
        withContext(dispatcher) { source.pin(id) }
    }

    suspend fun disableAppShortcut(id: String, unpinIfPinned: Boolean) {
        enabled.disable(id)
        if (unpinIfPinned) {
            withContext(dispatcher) { source.unpin(id) }
        }
    }

    suspend fun loadShortcutConfigActivities(): List<ShortcutConfigActivity> =
        withContext(dispatcher) {
            source.listConfigActivities()
                .sortedWith(
                    byLabel<ShortcutConfigActivity> { it.appLabel }.thenByLabel { it.label }
                )
        }

    suspend fun <T> searchByLabel(
        items: List<T>,
        query: String,
        uniqueId: (T) -> String,
        label: (T) -> String
    ): List<T> = withContext(dispatcher) { rankByLabel(items, query, uniqueId, label) }

    suspend fun searchAppGroups(
        groups: List<ShortcutAppGroup>,
        query: String
    ): List<ShortcutAppGroup> = withContext(dispatcher) {
        rankByLabel(groups, query, { it.packageName }, { it.appLabel })
    }
}
