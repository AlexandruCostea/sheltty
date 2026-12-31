package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsState
import io.github.alexandrucostea.sheltty.data.usage.UsageEvent
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.widgets.WidgetTitle
import io.github.alexandrucostea.sheltty.testutil.DEFAULT_STATS_KEYS
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.WidgetEnv
import io.github.alexandrucostea.sheltty.testutil.app
import io.github.alexandrucostea.sheltty.testutil.provider
import io.github.alexandrucostea.sheltty.testutil.shortcut
import io.github.alexandrucostea.sheltty.testutil.widgetConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetUiStateProducerTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private class Run(
        val env: WidgetEnv,
        val configs: MutableStateFlow<List<WidgetConfig>>,
        val apps: MutableStateFlow<List<AppInfo>>,
        val shortcuts: MutableStateFlow<ShortcutsState>,
        val latest: () -> List<WidgetUiState>
    )

    private fun TestScope.start(vararg widgets: WidgetConfig): Run {
        val env = WidgetEnv(this, tempFolder, mainRule.dispatcher)
        val configs = MutableStateFlow(widgets.toList())
        val apps = MutableStateFlow<List<AppInfo>>(emptyList())
        val shortcuts = MutableStateFlow(ShortcutsState(hasHostPermission = true))
        var latest = emptyList<WidgetUiState>()
        backgroundScope.launch {
            env.widgetStateProducer.widgetStates(configs, apps, shortcuts).collect { latest = it }
        }
        runCurrent()
        return Run(env, configs, apps, shortcuts) { latest }
    }

    @Test
    fun listWidgetsCarryTheirOwnIndependentItemsAndErrors() = runTest(mainRule.dispatcher) {
        val run = start(
            widgetConfig(WidgetKind.STATS),
            widgetConfig(WidgetKind.LIST, rows = 5u, savedDataKey = "l1"),
            widgetConfig(WidgetKind.LIST, title = "work", savedDataKey = "l2"),
            widgetConfig(WidgetKind.LIST, title = "buy", savedDataKey = "l3"),
            widgetConfig(WidgetKind.LIST)
        )
        run.env.listFiles.files["l1"] = "- call bank\nx done task\n"
        run.env.listFiles.files["l2"] = "- ship feature\n"
        run.env.listsRepository.reloadList("l1")
        run.env.listsRepository.reloadList("l2")
        run.env.listFiles.readError = "disk"
        run.env.listsRepository.reloadList("l3")
        runCurrent()

        val (stats, list1, list2, list3, unkeyed) = run.latest()
        stats as WidgetUiState.Stats
        list1 as WidgetUiState.ItemList
        list2 as WidgetUiState.ItemList
        list3 as WidgetUiState.ItemList
        unkeyed as WidgetUiState.ItemList
        assertEquals(0, stats.index)
        assertEquals(WidgetTitle.KindName(WidgetKind.STATS), stats.title)
        assertEquals(1, list1.index)
        assertEquals("l1", list1.key)
        assertEquals(WidgetTitle.KindName(WidgetKind.LIST), list1.title)
        assertEquals(5, list1.rows)
        assertEquals(listOf("call bank", "done task"), list1.items.map { it.text })
        assertEquals(1, list1.openCount)
        assertEquals(1, list1.doneCount)
        assertNull(list1.error)
        assertEquals("l2", list2.key)
        assertEquals(WidgetTitle.Text("work"), list2.title)
        assertEquals(listOf("ship feature"), list2.items.map { it.text })
        assertEquals(3, list3.index)
        assertEquals("l3", list3.key)
        assertEquals(WidgetTitle.Text("buy"), list3.title)
        assertEquals(UserMessage.Details("disk"), list3.error)
        assertEquals("", unkeyed.key)
        assertTrue(unkeyed.items.isEmpty())
    }

    @Test
    fun statsWidgetsAreRegularAndOptional() = runTest(mainRule.dispatcher) {
        val empty = start()
        assertTrue(empty.latest().isEmpty())

        val run = start(
            widgetConfig(WidgetKind.LIST),
            widgetConfig(
                WidgetKind.STATS,
                title = "machine",
                shownStats = listOf(StatKey.KERNEL, StatKey.UPTIME)
            ),
            widgetConfig(WidgetKind.STATS)
        )
        val widgets = run.latest()
        assertEquals(3, widgets.size)
        assertTrue(widgets[0] is WidgetUiState.ItemList)
        val firstStats = widgets[1] as WidgetUiState.Stats
        val secondStats = widgets[2] as WidgetUiState.Stats
        assertEquals(1, firstStats.index)
        assertEquals(WidgetTitle.Text("machine"), firstStats.title)
        assertEquals(listOf(StatKey.KERNEL, StatKey.UPTIME), firstStats.stats)
        assertEquals(2, secondStats.index)
        assertEquals(WidgetTitle.KindName(WidgetKind.STATS), secondStats.title)
        assertEquals(DEFAULT_STATS_KEYS, secondStats.stats)
    }

    @Test
    fun screenTimeNeedsAccessUntilItIsGrantedAndRefreshed() = runTest(mainRule.dispatcher) {
        val run = start(widgetConfig(WidgetKind.SCREEN_TIME, rows = 2u))
        run.env.usage.access = false
        run.env.screenTimeRepository.hasAccess()
        run.env.widgetStateProducer.refreshAllWidgetData()
        runCurrent()
        val denied = run.latest()[0] as WidgetUiState.ScreenTime
        assertEquals(WidgetTitle.KindName(WidgetKind.SCREEN_TIME), denied.title)
        assertEquals(2, denied.rows)
        assertNull(denied.today)

        val midnight = 1_797_465_600_000L
        run.env.usage.access = true
        run.env.usage.events = listOf(
            UsageEvent("a", UsageEventType.RESUMED, midnight + 1000),
            UsageEvent("a", UsageEventType.PAUSED, midnight + 61_000),
            UsageEvent("b", UsageEventType.RESUMED, midnight + 70_000),
            UsageEvent("b", UsageEventType.PAUSED, midnight + 100_000),
            UsageEvent("c", UsageEventType.RESUMED, midnight + 110_000),
            UsageEvent("c", UsageEventType.PAUSED, midnight + 130_000),
            UsageEvent("d", UsageEventType.RESUMED, midnight + 140_000),
            UsageEvent("d", UsageEventType.PAUSED, midnight + 150_000),
            UsageEvent("e", UsageEventType.RESUMED, midnight + 160_000),
            UsageEvent("e", UsageEventType.PAUSED, midnight + 165_000),
            UsageEvent("f", UsageEventType.RESUMED, midnight + 170_000),
            UsageEvent("f", UsageEventType.PAUSED, midnight + 172_000)
        )
        run.env.widgetStateProducer.refreshAllWidgetData()
        runCurrent()
        val granted = run.latest()[0] as WidgetUiState.ScreenTime
        assertNotNull(granted.today)
        assertEquals(127_000L, granted.today?.totalMs)
        assertEquals(listOf("Alpha", "b", "c", "d", "e", "f"), granted.bars.map { it.label })
        assertEquals(listOf(1, 1, 1, 1, 1, 1), granted.bars.map { it.visits })
    }

    @Test
    fun foldersMixAppsAndAppShortcutsInOrderAndDeriveTitles() = runTest(mainRule.dispatcher) {
        val mail = app("Mail")
        val maps = app("Maps")
        val claude = shortcut("claude", pkg = "com.claude", appLabel = "Claude")
        val mailCompose = shortcut("Compose", pkg = "com.Mail", appLabel = "Mail")
        val instaCam = shortcut(
            label = "Camera",
            shortcutId = "cam",
            pkg = "com.instagram.android",
            appLabel = "Instagram",
            pinned = false
        )
        val disabledOther = shortcut(
            label = "Hidden",
            shortcutId = "hid",
            pkg = "com.other",
            appLabel = "Other",
            pinned = false
        )
        val run = start(
            widgetConfig(WidgetKind.FOLDER),
            widgetConfig(
                WidgetKind.FOLDER,
                folderAppAndShortcutIds = listOf(
                    claude.id,
                    mail.id,
                    instaCam.id,
                    claude.id,
                    disabledOther.id,
                    "gone/item#0"
                )
            ),
            widgetConfig(
                WidgetKind.FOLDER,
                title = "work",
                rows = 5u,
                folderAppAndShortcutIds = listOf(maps.id, claude.id)
            )
        )
        run.apps.value = listOf(mail, maps)
        run.shortcuts.value = ShortcutsState(
            hasHostPermission = true,
            enabledAppShortcuts = listOf(claude, mailCompose, instaCam),
            availableAppShortcuts = listOf(claude, mailCompose, instaCam, disabledOther)
        )
        runCurrent()

        val folders = run.latest().map { it as WidgetUiState.Folder }
        assertEquals(WidgetTitle.KindName(WidgetKind.FOLDER), folders[0].title)
        assertEquals(3, folders[0].rows)
        assertTrue(folders[0].items.isEmpty())

        assertEquals(WidgetTitle.Text("claude, Mail +1"), folders[1].title)
        assertEquals(
            listOf(
                FolderItem(claude.id, "claude", "Claude", FolderItemKind.AppShortcut),
                FolderItem(mail.id, "Mail", null, FolderItemKind.App, shortcutCount = 1),
                FolderItem(instaCam.id, "Camera", "Instagram", FolderItemKind.AppShortcut)
            ),
            folders[1].items
        )

        assertEquals(WidgetTitle.Text("work"), folders[2].title)
        assertEquals(5, folders[2].rows)
        assertEquals(
            listOf(
                FolderItem(maps.id, "Maps", null, FolderItemKind.App),
                FolderItem(claude.id, "claude", "Claude", FolderItemKind.AppShortcut)
            ),
            folders[2].items
        )

        run.shortcuts.value = run.shortcuts.value.copy(enabledAppShortcuts = emptyList())
        runCurrent()
        val afterDisable = run.latest()[1] as WidgetUiState.Folder
        assertEquals(listOf("Mail"), afterDisable.items.map { it.label })
    }

    @Test
    fun appWidgetsAreBoundNeedBindOrUninstalled() = runTest(mainRule.dispatcher) {
        val run = start(
            widgetConfig(
                WidgetKind.APP,
                appWidgetProvider = "p.cal/p.cal.W",
                savedDataKey = "k1",
                rows = 4u
            ),
            widgetConfig(
                WidgetKind.APP,
                title = "mine",
                appWidgetProvider = "p.bare",
                savedDataKey = "k2"
            ),
            widgetConfig(
                WidgetKind.APP,
                appWidgetProvider = "p.gone/p.gone.W",
                savedDataKey = "k3"
            ),
            widgetConfig(
                WidgetKind.APP,
                appWidgetProvider = "p.cal/p.cal.Other",
                savedDataKey = "k4"
            ),
            widgetConfig(WidgetKind.APP, appWidgetProvider = "p.bare")
        )
        run.env.catalogSource.entries = listOf(
            provider("p.cal/p.cal.W", label = "Month"),
            provider("p.bare/p.bare.A", label = "Bare")
        )
        run.env.host.held += 42
        run.env.bindings.bind("k1", 42)
        run.env.widgetStateProducer.refreshAllWidgetData()
        runCurrent()

        val widgets = run.latest().map { it as WidgetUiState.App }
        assertEquals(AppWidgetBinding.Bound(42), widgets[0].binding)
        assertEquals(WidgetTitle.Text("Month"), widgets[0].title)
        assertEquals(4, widgets[0].rows)
        assertEquals("k1", widgets[0].key)
        assertEquals("p.cal/p.cal.W", widgets[0].provider)
        assertEquals(AppWidgetBinding.NeedsBind, widgets[1].binding)
        assertEquals(WidgetTitle.Text("mine"), widgets[1].title)
        assertEquals(AppWidgetBinding.Uninstalled, widgets[2].binding)
        assertEquals(WidgetTitle.Text("p.gone/p.gone.W"), widgets[2].title)
        assertEquals(AppWidgetBinding.Uninstalled, widgets[3].binding)
        assertEquals("", widgets[4].key)
    }

    @Test
    fun anAppWidgetWhoseIdTheHostLostNeedsBindingAgain() = runTest(mainRule.dispatcher) {
        val run = start(
            widgetConfig(WidgetKind.APP, appWidgetProvider = "p.cal/p.cal.W", savedDataKey = "k1"),
            widgetConfig(WidgetKind.APP, appWidgetProvider = "p.cal/p.cal.W", savedDataKey = "k2")
        )
        run.env.catalogSource.entries = listOf(provider("p.cal/p.cal.W"))
        run.env.host.held += 42
        run.env.bindings.bind("k1", 42)
        run.env.bindings.bind("k2", 43)
        run.env.widgetStateProducer.refreshAllWidgetData()
        runCurrent()
        fun bindings() = run.latest().map { (it as WidgetUiState.App).binding }
        assertEquals(
            listOf(AppWidgetBinding.Bound(42), AppWidgetBinding.NeedsBind),
            bindings()
        )
        // Rebinding overwrites the stored link, so it may stay.
        assertEquals(43, run.env.bindings.appWidgetIdFor("k2"))

        run.env.host.held -= 42
        run.env.widgetStateProducer.refreshAllWidgetData()
        runCurrent()
        assertEquals(List(2) { AppWidgetBinding.NeedsBind }, bindings())

        run.env.addFlow.startAddingOrRebinding("p.cal/p.cal.W", "k1")
        runCurrent()
        val id = run.env.bindings.appWidgetIdFor("k1")!!
        assertEquals(AppWidgetBinding.Bound(id), bindings()[0])
    }

    @Test
    fun theProviderListIsReadOnlyWhileAnAppWidgetIsConfigured() = runTest(mainRule.dispatcher) {
        val run = start(widgetConfig(WidgetKind.LIST))
        run.env.widgetStateProducer.refreshAllWidgetData()
        runCurrent()
        assertEquals(0, run.env.catalogSource.calls)

        run.configs.value =
            listOf(widgetConfig(WidgetKind.APP, appWidgetProvider = "p", savedDataKey = "k"))
        runCurrent()
        assertTrue(run.env.catalogSource.calls > 0)
    }

    @Test
    fun appItemsCarryTheirShortcutCountPerProfile() = runTest(mainRule.dispatcher) {
        val mail = app("Mail")
        val workMail = app("Mail", serial = 10)
        val maps = app("Maps")
        val run = start(
            widgetConfig(
                WidgetKind.FOLDER,
                folderAppAndShortcutIds = listOf(mail.id, workMail.id, maps.id)
            )
        )
        run.apps.value = listOf(mail, workMail, maps)
        run.shortcuts.value = ShortcutsState(
            hasHostPermission = true,
            enabledAppShortcuts = listOf(
                shortcut("Compose", pkg = "com.Mail", appLabel = "Mail"),
                shortcut("Search", pkg = "com.Mail", appLabel = "Mail"),
                shortcut("Compose", pkg = "com.Mail", appLabel = "Mail", serial = 10)
            )
        )
        runCurrent()

        val folder = run.latest().last() as WidgetUiState.Folder
        assertEquals(listOf(2, 1, 0), folder.items.map { it.shortcutCount })
    }
}
