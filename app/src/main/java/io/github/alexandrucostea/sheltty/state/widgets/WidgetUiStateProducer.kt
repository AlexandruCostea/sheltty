package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.lists.ListSnapshot
import io.github.alexandrucostea.sheltty.data.lists.ListsRepository
import io.github.alexandrucostea.sheltty.data.shortcuts.AppShortcutIndex
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsState
import io.github.alexandrucostea.sheltty.data.usage.LabeledScreenTimeDay
import io.github.alexandrucostea.sheltty.data.usage.ScreenTimeRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.WidgetCatalogRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetHost
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProvider
import io.github.alexandrucostea.sheltty.data.widgets.findByComponentOrPackage
import io.github.alexandrucostea.sheltty.data.widgets.widgetKeysOfKind
import io.github.alexandrucostea.sheltty.state.toUserMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest

private data class ListsAppsAndShortcuts(
    val lists: Map<String, ListSnapshot>,
    val apps: List<AppInfo>,
    val shortcuts: ShortcutsState
)

private data class DeviceWidgetData(
    val screenTime: LabeledScreenTimeDay?,
    val installedProviders: List<WidgetProvider>,
    val hostedBindings: Map<String, Int>
)

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetUiStateProducer(
    private val listsRepository: ListsRepository,
    private val screenTimeRepository: ScreenTimeRepository,
    private val bindings: WidgetBindings,
    private val host: WidgetHost,
    private val widgetCatalogRepository: WidgetCatalogRepository
) {
    private val refreshes = MutableStateFlow(0)

    fun refreshAllWidgetData() {
        refreshes.value += 1
    }

    fun widgetStates(
        configs: Flow<List<WidgetConfig>>,
        apps: Flow<List<AppInfo>>,
        shortcuts: Flow<ShortcutsState>
    ): Flow<List<WidgetUiState>> {
        val screenTimeView =
            loadIfUsed(configs, WidgetKind.SCREEN_TIME, unused = null) {
                screenTimeRepository.readTodayIfAllowed()
            }
        val installedProviders =
            loadIfUsed(configs, WidgetKind.APP, unused = emptyList()) {
                widgetCatalogRepository.providers()
            }
        val deviceWidgetData = combine(
            screenTimeView,
            installedProviders,
            stillHostedBindings(),
            ::DeviceWidgetData
        )
        val sources = combine(
            loadedLists(configs),
            listsRepository.snapshots,
            apps,
            shortcuts
        ) { _, snapshots, appList, shortcutState ->
            ListsAppsAndShortcuts(snapshots, appList, shortcutState)
        }
        return combine(configs, sources, deviceWidgetData) { widgets, data, device ->
            widgets.mapIndexed { index, widget -> buildWidgetUiState(index, widget, data, device) }
        }
    }

    private fun loadedLists(configs: Flow<List<WidgetConfig>>) = combine(
        configs.map { it.widgetKeysOfKind(WidgetKind.LIST) }.distinctUntilChanged(),
        refreshes
    ) { keys, _ -> keys }
        .mapLatest { keys -> listsRepository.reloadLists(keys) }

    private fun <T> loadIfUsed(
        configs: Flow<List<WidgetConfig>>,
        kind: WidgetKind,
        unused: T,
        load: suspend () -> T
    ): Flow<T> = combine(
        configs.map { list -> list.any { it.kind == kind } }.distinctUntilChanged(),
        refreshes
    ) { used, _ -> used }
        .mapLatest { used -> if (used) load() else unused }

    // Android drops an id when its app is uninstalled. The stored link stays: rebinding
    // overwrites it.
    private fun stillHostedBindings() = combine(bindings.appWidgetIdsByKey, refreshes) { links, _ ->
        if (links.isEmpty()) {
            links
        } else {
            val hosted = host.hostedIds().toSet()
            links.filterValues { it in hosted }
        }
    }

    private fun buildWidgetUiState(
        index: Int,
        widget: WidgetConfig,
        data: ListsAppsAndShortcuts,
        device: DeviceWidgetData
    ): WidgetUiState {
        val rows = widget.rows.toInt()
        val title = widget.title?.let(WidgetTitle::Text) ?: WidgetTitle.KindName(widget.kind)
        return when (widget.kind) {
            WidgetKind.STATS -> WidgetUiState.Stats(index, title, widget.shownStats)
            WidgetKind.LIST -> {
                val key = widget.savedDataKey.orEmpty()
                val snapshot = data.lists[key] ?: ListSnapshot()
                val error = snapshot.error?.toUserMessage()
                WidgetUiState.ItemList(index, title, key, rows, snapshot.items, error)
            }
            WidgetKind.SCREEN_TIME -> WidgetUiState.ScreenTime(
                index,
                title,
                rows,
                device.screenTime
            )
            WidgetKind.FOLDER -> folderWidget(index, widget, rows, data.apps, data.shortcuts)
            WidgetKind.APP -> appWidget(index, widget, rows, device)
        }
    }

    private fun folderWidget(
        index: Int,
        widget: WidgetConfig,
        rows: Int,
        installedApps: List<AppInfo>,
        shortcuts: ShortcutsState
    ): WidgetUiState.Folder {
        val appsById = installedApps.associateBy { it.id }
        val shortcutsById = shortcuts.enabledAppShortcuts.associateBy { it.id }
        val appShortcuts = AppShortcutIndex(shortcuts.enabledAppShortcuts)
        val chosen = widget.folderAppAndShortcutIds.distinct().mapNotNull { id ->
            appsById[id]?.asFolderItem(shortcutCount = appShortcuts.shortcutsOfApp(id).size)
                ?: shortcutsById[id]?.asFolderItem()
        }
        val title = folderTitle(
            customTitle = widget.title,
            itemLabels = chosen.map { it.label },
            fallback = WidgetTitle.KindName(WidgetKind.FOLDER)
        )
        return WidgetUiState.Folder(index = index, title = title, rows = rows, items = chosen)
    }

    private fun appWidget(
        index: Int,
        widget: WidgetConfig,
        rows: Int,
        device: DeviceWidgetData
    ): WidgetUiState.App {
        val provider = widget.appWidgetProvider.orEmpty()
        val key = widget.savedDataKey.orEmpty()
        val entry = device.installedProviders.findByComponentOrPackage(provider)
        val appWidgetId = device.hostedBindings[key]
        val binding = when {
            entry == null -> AppWidgetBinding.Uninstalled
            appWidgetId == null -> AppWidgetBinding.NeedsBind
            else -> AppWidgetBinding.Bound(appWidgetId)
        }
        return WidgetUiState.App(
            index = index,
            title = WidgetTitle.Text(widget.title ?: entry?.label ?: provider),
            rows = rows,
            key = key,
            provider = provider,
            binding = binding
        )
    }
}
