package io.github.alexandrucostea.sheltty.testutil

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.apps.HiddenApps
import io.github.alexandrucostea.sheltty.data.apps.LaunchHistory
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.lists.ListsRepository
import io.github.alexandrucostea.sheltty.data.shortcuts.EnabledShortcuts
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutSnapshot
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsRepository
import io.github.alexandrucostea.sheltty.data.usage.ScreenTimeRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.WidgetCatalogRepository
import io.github.alexandrucostea.sheltty.domain.config.FindImportLosses
import io.github.alexandrucostea.sheltty.domain.config.ReloadConfigAndCleanUp
import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetFlow
import io.github.alexandrucostea.sheltty.domain.widgets.RemoveWidget
import io.github.alexandrucostea.sheltty.domain.widgets.UnsavedWidgetIds
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiStateProducer
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.TestScope
import org.junit.rules.TemporaryFolder

// In Rust's order.
val DEFAULT_STATS_KEYS = listOf(
    StatKey.OS,
    StatKey.UPTIME,
    StatKey.BATTERY,
    StatKey.MEMORY,
    StatKey.STORAGE,
    StatKey.APPS,
    StatKey.THEME
)

const val BROKEN_AT_LINE_3 = "[[widget]]\ntype = \"stats\"\nstats = [\"bogus\"]\n"

fun widgetConfig(
    kind: WidgetKind,
    title: String? = null,
    rows: UInt = 3u,
    appWidgetProvider: String? = null,
    savedDataKey: String? = null,
    folderAppAndShortcutIds: List<String> = emptyList(),
    shownStats: List<StatKey> = if (kind == WidgetKind.STATS) DEFAULT_STATS_KEYS else emptyList()
) = WidgetConfig(
    kind,
    title,
    rows,
    appWidgetProvider,
    savedDataKey,
    folderAppAndShortcutIds,
    shownStats
)

internal class WidgetEnv(
    scope: TestScope,
    folder: TemporaryFolder,
    dispatcher: CoroutineDispatcher
) {
    val clock: Clock = Clock.fixed(Instant.parse("2026-12-17T12:00:00Z"), ZoneOffset.UTC)
    val store = PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
        folder.newFile("env_${System.nanoTime()}.preferences_pb").also { it.delete() }
    }
    private val launches = PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
        folder.newFile("env_launches_${System.nanoTime()}.preferences_pb").also { it.delete() }
    }
    val configSource = FakeConfigSource()
    val documents = FakeDocumentSource()
    val listFiles = FakeListFileSource()
    val configRepository = ConfigRepository(configSource, documents, dispatcher)
    val listsRepository = ListsRepository(listFiles, dispatcher)
    val usage = FakeUsageSource()
    val noticeBus = NoticeBus()
    val screenTimeRepository = ScreenTimeRepository(
        usage,
        { mapOf("a" to "Alpha") },
        clock,
        "own",
        dispatcher
    )
    val bindings = WidgetBindings(store)
    val host = FakeWidgetHost()
    val catalogSource = FakeWidgetProviderSource()
    val widgetCatalogRepository = WidgetCatalogRepository(catalogSource, dispatcher)
    val unsavedIds = UnsavedWidgetIds()
    val addFlow = AddWidgetFlow(host, bindings, configRepository, unsavedIds)
    val history = LaunchHistory(launches, clock)
    val hiddenApps = HiddenApps(store)
    val appSource = FakeAppSource()
    val appsRepository = AppsRepository(appSource, history, hiddenApps, dispatcher)
    val shortcutSource = FakeShortcutSource(
        ShortcutSnapshot(
            hasHostPermission = true,
            shortcuts = emptyList()
        )
    )
    val enabledShortcuts = EnabledShortcuts(store)
    val shortcutsRepository =
        ShortcutsRepository(shortcutSource, enabledShortcuts, history, dispatcher)
    val widgetStateProducer = WidgetUiStateProducer(
        listsRepository,
        screenTimeRepository,
        bindings,
        host,
        widgetCatalogRepository
    )
    val reloadConfigAndCleanUp =
        ReloadConfigAndCleanUp(configRepository, bindings, host, listsRepository, unsavedIds)

    val removeWidget = RemoveWidget(configRepository, bindings, host, listsRepository)
    val findImportLosses = FindImportLosses(configRepository, listsRepository, bindings)

    fun newPinRequestFlow() = AddWidgetFlow(host, bindings, configRepository, unsavedIds)

    fun appsRepositoryFor(source: FakeAppSource, dispatcher: CoroutineDispatcher) =
        AppsRepository(source, history, hiddenApps, dispatcher)
}
