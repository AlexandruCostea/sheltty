package io.github.alexandrucostea.sheltty.state.home

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import io.github.alexandrucostea.sheltty.core.ConfigValue
import io.github.alexandrucostea.sheltty.core.CrabMood
import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.apps.HiddenApps
import io.github.alexandrucostea.sheltty.data.apps.LaunchHistory
import io.github.alexandrucostea.sheltty.data.commands.CommandParser
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.crab.CrabSpriteRepository
import io.github.alexandrucostea.sheltty.data.lists.ListsRepository
import io.github.alexandrucostea.sheltty.data.shortcuts.EnabledShortcuts
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutSnapshot
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsRepository
import io.github.alexandrucostea.sheltty.data.system.StatsRepository
import io.github.alexandrucostea.sheltty.data.system.StatusRepository
import io.github.alexandrucostea.sheltty.data.themes.ThemeRepository
import io.github.alexandrucostea.sheltty.data.usage.ScreenTimeRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.WidgetCatalogRepository
import io.github.alexandrucostea.sheltty.domain.config.ReloadConfigAndCleanUp
import io.github.alexandrucostea.sheltty.domain.widgets.UnsavedWidgetIds
import io.github.alexandrucostea.sheltty.state.NOTICE_DURATION_MS
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.NoticeKind
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.navigation.AboutOrigin
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.state.navigation.ScreenNavigator
import io.github.alexandrucostea.sheltty.state.navigation.ScreenSavedStateCodec
import io.github.alexandrucostea.sheltty.state.prompt.AppActionRow
import io.github.alexandrucostea.sheltty.state.prompt.PromptController
import io.github.alexandrucostea.sheltty.state.prompt.PromptKey
import io.github.alexandrucostea.sheltty.state.prompt.PromptMode
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiStateProducer
import io.github.alexandrucostea.sheltty.testutil.BROKEN_AT_LINE_3
import io.github.alexandrucostea.sheltty.testutil.FakeAppSource
import io.github.alexandrucostea.sheltty.testutil.FakeConfigSource
import io.github.alexandrucostea.sheltty.testutil.FakeCrabLayerSource
import io.github.alexandrucostea.sheltty.testutil.FakeDocumentSource
import io.github.alexandrucostea.sheltty.testutil.FakeListFileSource
import io.github.alexandrucostea.sheltty.testutil.FakeShortcutSource
import io.github.alexandrucostea.sheltty.testutil.FakeSystemSource
import io.github.alexandrucostea.sheltty.testutil.FakeThemeSource
import io.github.alexandrucostea.sheltty.testutil.FakeUsageSource
import io.github.alexandrucostea.sheltty.testutil.FakeWidgetHost
import io.github.alexandrucostea.sheltty.testutil.FakeWidgetProviderSource
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.app
import io.github.alexandrucostea.sheltty.testutil.bundledTheme
import io.github.alexandrucostea.sheltty.testutil.shortcut
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private val mail = app("Mail")
    private val maps = app("Maps")
    private val crabApp = app("Crabby")
    private val clock = Clock.fixed(Instant.parse("2026-12-17T12:00:00Z"), ZoneOffset.UTC)

    private data class Harness(
        val vm: HomeViewModel,
        val configSource: FakeConfigSource,
        val listFiles: FakeListFileSource,
        val appSource: FakeAppSource,
        val shortcutSource: FakeShortcutSource,
        val enabledShortcuts: EnabledShortcuts,
        val systemSource: FakeSystemSource,
        val noticeBus: NoticeBus,
        val savedState: SavedStateHandle,
        val configRepository: ConfigRepository,
        val widgetHost: FakeWidgetHost,
        val bindings: WidgetBindings,
        val usage: FakeUsageSource
    )

    private fun TestScope.harness(
        configSource: FakeConfigSource = FakeConfigSource(),
        themes: Map<String, String> = mapOf("gruvbox" to bundledTheme("gruvbox")),
        apps: List<io.github.alexandrucostea.sheltty.data.apps.AppInfo> = listOf(mail, maps),
        shortcuts: List<ShortcutInfo> = emptyList(),
        crabLayerSource: FakeCrabLayerSource = FakeCrabLayerSource(),
        savedState: SavedStateHandle = SavedStateHandle()
    ): Harness {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("vm_${System.nanoTime()}.preferences_pb").also { it.delete() }
        }
        val launches = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("vm_launches_${System.nanoTime()}.preferences_pb").also {
                it.delete()
            }
        }
        val appSource = FakeAppSource(apps)
        val shortcutSource = FakeShortcutSource(
            ShortcutSnapshot(
                hasHostPermission = true,
                shortcuts = shortcuts
            )
        )
        val noticeBus = NoticeBus()
        val systemSource = FakeSystemSource()
        val listFiles = FakeListFileSource()
        val documents = FakeDocumentSource()
        val dispatcher = mainRule.dispatcher
        val history = LaunchHistory(launches, clock)
        val configRepository = ConfigRepository(configSource, documents, dispatcher)
        val widgetHost = FakeWidgetHost(held = listOf(5, 6))
        val bindings = WidgetBindings(store)
        val catalog = FakeWidgetProviderSource()
        val usage = FakeUsageSource()
        val listsRepository = ListsRepository(listFiles, dispatcher)
        val widgetStateProducer =
            WidgetUiStateProducer(
                listsRepository,
                ScreenTimeRepository(usage, {
                    emptyMap()
                }, clock, "own", dispatcher),
                bindings,
                widgetHost,
                WidgetCatalogRepository(catalog, dispatcher)
            )
        val themeRepository = ThemeRepository(FakeThemeSource(themes), configRepository, dispatcher)
        val enabledShortcuts = EnabledShortcuts(store)
        val vm = HomeViewModel(
            configRepository = configRepository,
            themeRepository = themeRepository,
            appsRepository = AppsRepository(appSource, history, HiddenApps(store), dispatcher),
            shortcutsRepository = ShortcutsRepository(
                shortcutSource,
                enabledShortcuts,
                history,
                dispatcher
            ),
            listsRepository = listsRepository,
            statsRepository = StatsRepository(systemSource, clock, dispatcher),
            statusRepository = StatusRepository(systemSource, clock, dispatcher),
            crabSpriteRepository = CrabSpriteRepository(crabLayerSource, dispatcher),
            commandParser = CommandParser(dispatcher),
            savedStateHandle = savedState,
            noticeBus = noticeBus,
            widgetStateProducer = widgetStateProducer,
            reloadConfigAndCleanUp = ReloadConfigAndCleanUp(
                configRepository,
                bindings,
                widgetHost,
                listsRepository,
                UnsavedWidgetIds()
            )
        )
        return Harness(
            vm,
            configSource,
            listFiles,
            appSource,
            shortcutSource,
            enabledShortcuts,
            systemSource,
            noticeBus,
            savedState,
            configRepository,
            widgetHost,
            bindings,
            usage
        )
    }

    @Test
    fun combinesConfigThemeStatsStatusCrabAndCatalog() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        val state = h.vm.uiState.value
        assertEquals("gruvbox", state.theme?.name)
        assertNull(state.themeError)
        assertEquals("12:00", state.statusBar?.time)
        assertEquals("pixel 9", state.stats?.header)
        assertEquals(CrabMood.IDLE, state.stats?.crab?.mood)
        assertNotNull(state.sprite)
        assertEquals(12, state.crabCatalog.size)
        assertNotNull(state.crabCatalog[CrabState(CrabMood.ASLEEP, barnacles = true)])
        job.cancel()
    }

    @Test
    fun exposesThemeAndCrabErrorsWithoutBlockingState() = runTest(mainRule.dispatcher) {
        val badTheme = harness(themes = mapOf("gruvbox" to "broken ="))
        val job1 = backgroundScope.launch { badTheme.vm.uiState.collect {} }
        runCurrent()
        assertNull(badTheme.vm.uiState.value.theme)
        assertNotNull(badTheme.vm.uiState.value.themeError)
        job1.cancel()

        val missingBarnacles = harness(
            crabLayerSource = FakeCrabLayerSource(missing = setOf("crab/barnacles.txt"))
        )
        val job2 = backgroundScope.launch { missingBarnacles.vm.uiState.collect {} }
        runCurrent()
        assertEquals(6, missingBarnacles.vm.uiState.value.crabCatalog.size)
        job2.cancel()
    }

    @Test
    fun searchArrowKeysEnterEscBackAndLongPressActionsWork() = runTest(mainRule.dispatcher) {
        val h = harness(apps = listOf(mail, maps, crabApp))
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        assertFalse(h.vm.goBack())
        h.vm.openSearch()
        runCurrent()
        assertEquals(PromptMode.Search, h.vm.uiState.value.prompt.mode)
        val blank = h.vm.uiState.value.prompt
        assertTrue(blank.results.recentEntries.isEmpty())
        assertEquals(listOf("Crabby", "Mail", "Maps"), blank.results.entries.map { it.label })
        assertEquals(9, blank.commandCount)

        h.vm.changeQuery("zzzz")
        runCurrent()
        h.vm.submit()
        runCurrent()
        assertEquals(PromptMode.Search, h.vm.uiState.value.prompt.mode)
        h.vm.changeQuery("")

        h.vm.appendToPrompt("ma")
        runCurrent()
        assertEquals(
            listOf("Mail", "Maps"),
            h.vm.uiState.value.prompt.results.entries.map { it.label }
        )
        h.vm.moveSelection(1)
        runCurrent()
        assertEquals(1, h.vm.uiState.value.prompt.selectedIndex)
        h.vm.submit()
        runCurrent()
        assertEquals(listOf(maps.id), h.appSource.launched)
        assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)

        h.appSource.launchSucceeds = false
        h.vm.changeQuery("mail")
        runCurrent()
        h.vm.openSearchResult(h.vm.uiState.value.prompt.results.entries.single())
        runCurrent()
        assertEquals(UserMessage.CouldNotOpen("Mail"), h.vm.uiState.value.prompt.error)
        assertEquals(PromptMode.Search, h.vm.uiState.value.prompt.mode)

        h.vm.showAppActions(mail.id)
        runCurrent()
        h.vm.activateAppActionRow(AppActionRow.AppInfo)
        h.vm.activateAppActionRow(AppActionRow.Uninstall)
        h.vm.activateAppActionRow(AppActionRow.Hide)
        runCurrent()
        assertEquals(listOf(mail.id), h.appSource.infoShown)
        assertEquals(listOf(mail.id), h.appSource.uninstalled)
        h.vm.changeQuery("mail")
        runCurrent()
        assertTrue(h.vm.uiState.value.prompt.results.entries.isEmpty())

        h.vm.goBack()
        runCurrent()
        assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)
        job.cancel()
    }

    @Test
    fun commandsOpenCrabOrReportUnknownAndHomeIntentResetsEverything() =
        runTest(mainRule.dispatcher) {
            val h = harness(apps = listOf(mail, maps))
            val job = backgroundScope.launch { h.vm.uiState.collect {} }
            runCurrent()

            h.vm.changeQuery(":bogus")
            runCurrent()
            h.vm.submit()
            runCurrent()
            assertEquals(
                UserMessage.UnknownCommand("bogus"),
                h.vm.uiState.value.prompt.error
            )
            assertEquals(Screen.Home, h.vm.uiState.value.screen)

            h.vm.changeQuery(":crab")
            runCurrent()
            h.vm.submit()
            runCurrent()
            assertEquals(Screen.Crab, h.vm.uiState.value.screen)
            assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)

            assertTrue(h.vm.goBack())
            runCurrent()
            assertEquals(Screen.Home, h.vm.uiState.value.screen)

            h.vm.changeQuery("crab")
            runCurrent()
            assertEquals(
                listOf("crab"),
                h.vm.uiState.value.prompt.results.commands.map { it.nameWithoutColon }
            )
            h.vm.submit()
            runCurrent()
            assertEquals(Screen.Crab, h.vm.uiState.value.screen)

            h.vm.returnToTopOfHome()
            runCurrent()
            assertEquals(Screen.Home, h.vm.uiState.value.screen)
            assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)
            assertEquals(1, h.vm.uiState.value.scrollToTopRequests)

            h.vm.changeQuery(":cr")
            runCurrent()
            h.vm.submit()
            runCurrent()
            assertEquals(Screen.Crab, h.vm.uiState.value.screen)
            assertTrue(h.vm.goBack())
            runCurrent()

            h.vm.changeQuery("ma")
            runCurrent()
            h.vm.changeQuery("maps")
            h.vm.submit()
            runCurrent()
            assertEquals(listOf(maps.id), h.appSource.launched)

            h.vm.changeQuery("cr")
            runCurrent()
            h.vm.runMatchedCommand(h.vm.uiState.value.prompt.results.commands.single())
            runCurrent()
            assertEquals(Screen.Crab, h.vm.uiState.value.screen)
            job.cancel()
        }

    @Test
    fun shortcutsJoinSearchOpenThroughShortcutsRepoAndCommandOpensScreen() =
        runTest(mainRule.dispatcher) {
            val claude = shortcut("claude")
            val instaCam = shortcut(
                label = "Camera",
                shortcutId = "cam",
                pkg = "com.instagram.android",
                appLabel = "Instagram",
                pinned = false
            )
            val h = harness(
                apps = listOf(mail, app("Claude Chat")),
                shortcuts = listOf(claude, instaCam)
            )
            val job = backgroundScope.launch { h.vm.uiState.collect {} }
            h.enabledShortcuts.enable(claude.id)
            runCurrent()

            assertEquals(1, h.shortcutSource.updateSubscriptions)
            assertEquals("Chat", h.vm.uiState.value.shortcutAppLabels[claude.id])
            assertNull(h.vm.uiState.value.shortcutAppLabels[instaCam.id])
            h.vm.changeQuery("camera")
            runCurrent()
            assertTrue(h.vm.uiState.value.prompt.results.entries.isEmpty())

            h.enabledShortcuts.enable(instaCam.id)
            runCurrent()
            assertEquals("Instagram", h.vm.uiState.value.shortcutAppLabels[instaCam.id])
            assertEquals(
                listOf("Camera"),
                h.vm.uiState.value.prompt.results.entries.map { it.label }
            )
            h.vm.submit()
            runCurrent()
            assertEquals(listOf(instaCam.id), h.shortcutSource.opened)

            h.vm.changeQuery("claude")
            runCurrent()
            val prompt = h.vm.uiState.value.prompt
            assertEquals(1, prompt.appCount)
            assertEquals(1, prompt.shortcutCount)
            assertEquals(SearchEntryKind.SHORTCUT, prompt.results.entries.first().kind)

            h.vm.submit()
            runCurrent()
            assertEquals(listOf(instaCam.id, claude.id), h.shortcutSource.opened)
            assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)

            h.vm.changeQuery(":shortcuts")
            runCurrent()
            h.vm.submit()
            runCurrent()
            assertEquals(Screen.Shortcuts, h.vm.uiState.value.screen)
            assertTrue(h.vm.goBack())
            runCurrent()
            assertEquals(Screen.Home, h.vm.uiState.value.screen)

            h.noticeBus.post(Notice(UserMessage.Pinned("claude")))
            runCurrent()
            assertEquals(Notice(UserMessage.Pinned("claude")), h.vm.uiState.value.notice)
            advanceTimeBy(NOTICE_DURATION_MS)
            runCurrent()
            assertNull(h.vm.uiState.value.notice)
            job.cancel()
        }

    @Test
    fun survivesProcessDeathViaSavedStateHandleAndStopsTickingWhenUnsubscribed() =
        runTest(mainRule.dispatcher) {
            val saved = SavedStateHandle()
            val first = harness(savedState = saved)
            val job1 = backgroundScope.launch { first.vm.uiState.collect {} }
            runCurrent()
            first.vm.changeQuery("ma")
            runCurrent()
            assertEquals("ma", saved[PromptController.KEY_QUERY])
            assertEquals("search", saved[PromptController.KEY_MODE])
            job1.cancel()

            val restored = harness(savedState = saved)
            val job2 = backgroundScope.launch { restored.vm.uiState.collect {} }
            runCurrent()
            assertEquals("ma", restored.vm.uiState.value.prompt.query)
            assertEquals(PromptMode.Search, restored.vm.uiState.value.prompt.mode)
            assertEquals(
                listOf("Mail", "Maps"),
                restored.vm.uiState.value.prompt.results.entries.map { it.label }
            )

            job2.cancel()
            restored.systemSource.uptime = 7_200_000L
            advanceTimeBy(10_000)
            val resubscribed = mutableListOf<HomeUiState>()
            val job3 = backgroundScope.launch {
                restored.vm.uiState.collect { resubscribed += it }
            }
            runCurrent()
            assertTrue(resubscribed.all { it.statusBar != null && it.stats != null })
            val uptimeLine = restored.vm.uiState.value.stats?.linesByKey?.get(StatKey.UPTIME)
            assertEquals("2h 0m", uptimeLine?.value)
            job3.cancel()
        }

    private fun TestScope.submitLine(h: Harness, line: String) {
        h.vm.changeQuery(line)
        runCurrent()
        h.vm.submit()
        runCurrent()
    }

    private val listsAndFolderConfig = """
        [[widget]]
        type = "list"
        title = "work"
        key = "l1"

        [[widget]]
        type = "list"
        key = "l2"

        [[widget]]
        type = "folder"
        title = "comms"
        items = ["com.Mail/com.Mail.Main#0", "com.Maps/com.Maps.Main#0"]
    """.trimIndent() + "\n"

    @Test
    fun widgetTapsToggleSwapClearListItemsAndOpenShortcuts() = runTest(mainRule.dispatcher) {
        val claude = shortcut("claude")
        val h = harness(
            configSource = FakeConfigSource(userConfig = listsAndFolderConfig),
            shortcuts = listOf(claude)
        )
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()
        h.listFiles.files["l2"] = "- milk\n- bread\n"
        h.vm.refreshWidgets()
        runCurrent()

        h.vm.swapListItems("l2", 1u, 2u)
        runCurrent()
        assertEquals("- bread\n- milk\n", h.listFiles.files.getValue("l2"))

        h.vm.toggleListItem("l2", 1u)
        runCurrent()
        assertTrue(h.listFiles.files.getValue("l2").startsWith("x "))
        h.vm.clearDoneItems("l2")
        runCurrent()
        assertEquals("- milk\n", h.listFiles.files.getValue("l2"))

        h.listFiles.writeError = "disk full"
        h.vm.clearDoneItems("l2")
        h.vm.toggleListItem("l2", 1u)
        h.vm.swapListItems("l2", 1u, 9u)
        runCurrent()
        assertNotNull(h.vm.uiState.value.prompt.error)

        h.enabledShortcuts.enable(claude.id)
        runCurrent()
        h.vm.openShortcut(claude.id)
        runCurrent()
        assertEquals(listOf(claude.id), h.shortcutSource.opened)
        h.shortcutSource.openSucceeds = false
        h.vm.openShortcut(claude.id)
        runCurrent()
        assertEquals(
            UserMessage.CouldNotOpen(claude.label),
            h.vm.uiState.value.notice?.message
        )
        assertEquals(NoticeKind.ERROR, h.vm.uiState.value.notice?.kind)
        h.vm.openShortcut("gone/x#0")
        runCurrent()
        assertEquals(
            UserMessage.CouldNotOpen("gone/x#0"),
            h.vm.uiState.value.notice?.message
        )

        h.vm.openWidgetApp(mail.id)
        runCurrent()
        assertEquals(listOf(mail.id), h.appSource.launched)
        h.appSource.launchSucceeds = false
        h.vm.openWidgetApp(mail.id)
        runCurrent()
        assertEquals(
            UserMessage.CouldNotOpen("Mail"),
            h.vm.uiState.value.notice?.message
        )
        assertEquals(NoticeKind.ERROR, h.vm.uiState.value.notice?.kind)
        h.vm.openWidgetApp("gone/App#0")
        runCurrent()
        assertEquals(
            UserMessage.CouldNotOpen("gone/App#0"),
            h.vm.uiState.value.notice?.message
        )
        job.cancel()
    }

    @Test
    fun reloadRereadsConfigAndListsAndReportsErrors() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        h.configSource.userConfig = "[status_bar]\nkeep_system_bar = true\n"
        submitLine(h, ":reload")
        assertEquals(UserMessage.ConfigReloaded, h.vm.uiState.value.notice?.message)
        assertEquals(true, h.vm.uiState.value.config?.statusBar?.keepSystemBar)

        h.configSource.userConfig = BROKEN_AT_LINE_3
        submitLine(h, ":reload")
        assertEquals(
            3,
            (h.vm.uiState.value.prompt.error as UserMessage.ConfigProblem).line
        )

        h.configSource.ioError = "disk busy"
        submitLine(h, ":reload")
        assertEquals(
            UserMessage.ConfigProblem(line = null, reason = "disk busy"),
            h.vm.uiState.value.prompt.error
        )

        h.vm.refreshWidgets()
        runCurrent()
        job.cancel()
    }

    @Test
    fun failedAppInfoAndUninstallShowCouldNotOpenNotices() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()
        h.vm.showAppActions(mail.id)
        runCurrent()

        h.appSource.infoSucceeds = false
        h.vm.activateAppActionRow(AppActionRow.AppInfo)
        runCurrent()
        assertEquals(
            UserMessage.CouldNotOpen("Mail"),
            h.vm.uiState.value.notice?.message
        )

        h.appSource.launchSucceeds = false
        h.vm.openWidgetApp("unknown/id#0")
        runCurrent()
        assertEquals(
            UserMessage.CouldNotOpen("unknown/id#0"),
            h.vm.uiState.value.notice?.message
        )

        h.appSource.uninstallSucceeds = false
        h.vm.activateAppActionRow(AppActionRow.Uninstall)
        runCurrent()
        assertEquals(
            UserMessage.CouldNotOpen("Mail"),
            h.vm.uiState.value.notice?.message
        )
        job.cancel()
    }

    @Test
    fun hardwareKeysEditAndDriveThePrompt() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        assertFalse(h.vm.pressPromptKey(PromptKey.Backspace))
        h.vm.appendToPrompt("mai")
        runCurrent()
        assertTrue(h.vm.pressPromptKey(PromptKey.Backspace))
        runCurrent()
        assertEquals("ma", h.vm.uiState.value.prompt.query)
        assertTrue(h.vm.pressPromptKey(PromptKey.Down))
        runCurrent()
        assertEquals(1, h.vm.uiState.value.prompt.selectedIndex)
        assertTrue(h.vm.pressPromptKey(PromptKey.Enter))
        runCurrent()
        assertEquals(listOf(maps.id), h.appSource.launched)

        h.vm.appendToPrompt("x")
        runCurrent()
        assertEquals("x", h.vm.uiState.value.prompt.query)
        assertTrue(h.vm.pressPromptKey(PromptKey.Escape))
        runCurrent()
        assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)
        job.cancel()
    }

    private val widgetsFile = "[[widget]]\ntype = \"list\"\n\n" +
        "[[widget]]\ntype = \"app\"\nprovider = \"p.cal/p.cal.W\"\nkey = \"k1\"\n"

    @Test
    fun widgetsFollowTheConfigAndRefreshOnHomeShow() = runTest(mainRule.dispatcher) {
        val defaults = harness()
        val defaultJob = backgroundScope.launch { defaults.vm.uiState.collect {} }
        runCurrent()
        assertEquals(1, defaults.vm.uiState.value.widgets.size)
        assertTrue(defaults.vm.uiState.value.widgets[0] is WidgetUiState.Stats)
        defaultJob.cancel()

        val h = harness(
            configSource = FakeConfigSource(userConfig = widgetsFile)
        )
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()
        assertEquals(2, h.appSource.apps.subscriptionCount.value)
        assertTrue(h.vm.uiState.value.widgets[0] is WidgetUiState.ItemList)
        val app = h.vm.uiState.value.widgets[1] as WidgetUiState.App
        assertEquals("k1", app.key)

        h.vm.refreshWidgets()
        runCurrent()
        assertEquals(2, h.vm.uiState.value.widgets.size)
        job.cancel()
    }

    @Test
    fun reloadCommandCleansOrphansOnlyAfterAGoodReload() = runTest(mainRule.dispatcher) {
        val h = harness(
            configSource = FakeConfigSource(userConfig = widgetsFile)
        )
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()
        h.bindings.bind("k1", 5)
        h.bindings.bind("old", 6)
        h.widgetHost.deleted.clear()

        h.configSource.userConfig = "[home\n"
        submitLine(h, ":reload")
        assertEquals(6, h.bindings.appWidgetIdFor("old"))
        assertTrue(h.widgetHost.deleted.isEmpty())

        h.configSource.userConfig = widgetsFile
        submitLine(h, ":reload")
        assertNull(h.bindings.appWidgetIdFor("old"))
        assertEquals(5, h.bindings.appWidgetIdFor("k1"))
        job.cancel()
    }

    @Test
    fun startDeletesIdsTheHostHoldsWithoutABinding() = runTest(mainRule.dispatcher) {
        val h = harness(
            configSource = FakeConfigSource(userConfig = widgetsFile)
        )
        runCurrent()
        assertEquals(listOf(5, 6), h.widgetHost.deleted)
    }

    @Test
    fun theNewScreenCommandsOpenTheirScreens() = runTest(mainRule.dispatcher) {
        val h = harness(
            configSource = FakeConfigSource(userConfig = listsAndFolderConfig)
        )
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        for ((line, screen) in listOf(
            ":widgets" to Screen.Widgets,
            ":settings" to Screen.Settings,
            ":config" to Screen.Config,
            ":theme" to Screen.Theme
        )) {
            h.vm.changeQuery(line)
            runCurrent()
            h.vm.submit()
            runCurrent()
            assertEquals(screen, h.vm.uiState.value.screen)
            assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)
            assertTrue(h.vm.goBack())
            runCurrent()
        }

        submitLine(h, ":config export")
        assertEquals(
            UserMessage.UnknownCommand("config export"),
            h.vm.uiState.value.prompt.error
        )
        assertEquals(Screen.Home, h.vm.uiState.value.screen)
        job.cancel()
    }

    @Test
    fun fullScreenListAndFolderViewsOpenSwitchPagesAndMutatePerWidget() =
        runTest(mainRule.dispatcher) {
            val h = harness(
                configSource = FakeConfigSource(userConfig = listsAndFolderConfig)
            )
            val job = backgroundScope.launch { h.vm.uiState.collect {} }
            runCurrent()

            h.vm.selectListPage("l2")
            h.vm.selectFolderPage(2)
            runCurrent()
            assertEquals(Screen.Home, h.vm.uiState.value.screen)

            h.vm.openList("l1")
            runCurrent()
            assertEquals(Screen.Lists("l1"), h.vm.uiState.value.screen)
            assertFalse(h.vm.uiState.value.focusListAddField)

            h.vm.openListWithAddFocused("l2")
            runCurrent()
            assertEquals(Screen.Lists("l2"), h.vm.uiState.value.screen)
            assertTrue(h.vm.uiState.value.focusListAddField)

            h.vm.consumeListAddFieldFocus()
            runCurrent()
            assertFalse(h.vm.uiState.value.focusListAddField)

            h.vm.selectListPage("l1")
            runCurrent()
            assertEquals(Screen.Lists("l1"), h.vm.uiState.value.screen)

            h.vm.addListItem("l2", "   ")
            runCurrent()
            assertTrue(h.listFiles.files.isEmpty())

            h.vm.addListItem("l1", "pay rent")
            h.vm.addListItem("l2", " 2 oat milk ")
            runCurrent()
            assertEquals(
                UserMessage.AddedToList(customTitle = null),
                h.vm.uiState.value.notice?.message
            )
            val lists = h.vm.uiState.value.widgets.filterIsInstance<WidgetUiState.ItemList>()
            assertEquals(listOf("pay rent"), lists[0].items.map { it.text })
            assertEquals(listOf("2 oat milk"), lists[1].items.map { it.text })

            h.listFiles.writeError = "disk full"
            h.vm.addListItem("l1", "another")
            runCurrent()
            assertEquals(UserMessage.Details("disk full"), h.vm.uiState.value.prompt.error)
            assertEquals(
                UserMessage.Details("disk full"),
                h.vm.uiState.value.widgets.filterIsInstance<WidgetUiState.ItemList>().first().error
            )

            h.vm.openFolder(2)
            runCurrent()
            assertEquals(Screen.Folders(2), h.vm.uiState.value.screen)
            h.vm.selectFolderPage(5)
            runCurrent()
            assertEquals(Screen.Folders(5), h.vm.uiState.value.screen)
            h.vm.showAppActions(mail.id)
            runCurrent()
            assertEquals(Screen.Home, h.vm.uiState.value.screen)
            assertEquals("Mail@", h.vm.uiState.value.prompt.query)
            assertTrue(h.vm.goBack())
            runCurrent()
            assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)
            job.cancel()
        }

    @Test
    fun screenTimeOpensRestoresFromItsKeyAndBackReturnsHome() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        h.vm.openScreenTime()
        runCurrent()
        assertEquals(Screen.ScreenTime, h.vm.uiState.value.screen)
        assertEquals("screen_time", h.savedState[ScreenNavigator.KEY_SCREEN])
        assertEquals(
            Screen.ScreenTime,
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.ScreenTime))
        )
        assertTrue(h.vm.goBack())
        runCurrent()
        assertEquals(Screen.Home, h.vm.uiState.value.screen)
        job.cancel()
    }

    @Test
    fun aboutOpensDocumentsAndBackReturnsToTheIndexThenHome() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        h.vm.openAboutDocument(AboutDocument.RUST)
        runCurrent()
        assertEquals(Screen.Home, h.vm.uiState.value.screen)

        h.vm.changeQuery(":about")
        h.vm.submit()
        runCurrent()
        val index = Screen.About(null, AboutOrigin.HOME)
        assertEquals(index, h.vm.uiState.value.screen)

        h.vm.openAboutDocument(AboutDocument.RUST)
        runCurrent()
        assertEquals("about:rust", h.savedState[ScreenNavigator.KEY_SCREEN])
        assertTrue(h.vm.goBack())
        runCurrent()
        assertEquals(index, h.vm.uiState.value.screen)
        assertTrue(h.vm.goBack())
        runCurrent()
        assertEquals(Screen.Home, h.vm.uiState.value.screen)
        job.cancel()
    }

    @Test
    fun aboutFromSettingsReturnsThroughTheIndexToSettings() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        h.vm.openAboutFromSettings()
        h.vm.openAboutDocument(AboutDocument.FONT)
        runCurrent()
        assertEquals("about:font|settings", h.savedState[ScreenNavigator.KEY_SCREEN])
        h.vm.goBack()
        runCurrent()
        assertEquals(Screen.About(null, AboutOrigin.SETTINGS), h.vm.uiState.value.screen)
        h.vm.goBack()
        runCurrent()
        assertEquals(Screen.Settings, h.vm.uiState.value.screen)
        job.cancel()
    }

    @Test
    fun privacyOpensThePolicyAndBackReturnsHome() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        h.vm.changeQuery(":privacy")
        h.vm.submit()
        runCurrent()
        assertEquals(
            Screen.About(AboutDocument.PRIVACY, AboutOrigin.DIRECT),
            h.vm.uiState.value.screen
        )
        assertTrue(h.vm.goBack())
        runCurrent()
        assertEquals(Screen.Home, h.vm.uiState.value.screen)
        job.cancel()
    }

    @Test
    fun folderItemsReturnToWhereTheyWereOpened() = runTest(mainRule.dispatcher) {
        val h = harness()
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        h.vm.openFolderItems(1)
        runCurrent()
        assertEquals(Screen.FolderItems(1, backReturnsToFolders = false), h.vm.uiState.value.screen)
        assertTrue(h.vm.goBack())
        runCurrent()
        assertEquals(Screen.Home, h.vm.uiState.value.screen)

        h.vm.openFolder(1)
        h.vm.openFolderItems(1)
        runCurrent()
        assertEquals(Screen.FolderItems(1, backReturnsToFolders = true), h.vm.uiState.value.screen)
        assertTrue(h.vm.goBack())
        runCurrent()
        assertEquals(Screen.Folders(1), h.vm.uiState.value.screen)

        h.vm.openFolderItems(1)
        h.vm.returnToTopOfHome()
        runCurrent()
        assertEquals(Screen.Home, h.vm.uiState.value.screen)
        job.cancel()
    }

    @Test
    fun themeFollowsTheConfig() = runTest(mainRule.dispatcher) {
        val h = harness(
            themes = mapOf(
                "gruvbox" to bundledTheme("gruvbox"),
                "everforest" to bundledTheme("everforest")
            )
        )
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()
        assertEquals("gruvbox", h.vm.uiState.value.theme?.name)
        assertEquals("whelk", h.vm.uiState.value.theme?.style?.shell)

        h.configRepository.setValueAtPath("theme.name", ConfigValue.Text("everforest"))
        runCurrent()
        assertEquals("everforest", h.vm.uiState.value.theme?.name)
        assertEquals("acorn", h.vm.uiState.value.theme?.style?.shell)
        job.cancel()
    }

    private val workMail = app("Mail", serial = 10)
    private val mailCompose = shortcut("Compose", pkg = "com.Mail", appLabel = "Mail")
    private val mailArchive = shortcut("archive", pkg = "com.Mail", appLabel = "Mail")
    private val workCompose = shortcut("Compose", pkg = "com.Mail", appLabel = "Mail", serial = 10)
    private val appShortcuts = listOf(mailCompose, mailArchive, workCompose)

    private suspend fun TestScope.appActionsHarness(): Harness {
        val h = harness(apps = listOf(mail, workMail, maps), shortcuts = appShortcuts)
        backgroundScope.launch { h.vm.uiState.collect {} }
        for (sc in appShortcuts) h.enabledShortcuts.enable(sc.id)
        runCurrent()
        return h
    }

    private fun HomeViewModel.rows(): List<AppActionRow> =
        uiState.value.prompt.appActions?.rows.orEmpty()

    @Test
    fun appsCountTheirEnabledShortcutsPerProfile() = runTest(mainRule.dispatcher) {
        val h = harness(apps = listOf(mail, workMail, maps), shortcuts = appShortcuts)
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()
        assertTrue(h.vm.uiState.value.shortcutCountByAppId.isEmpty())

        for (sc in appShortcuts) h.enabledShortcuts.enable(sc.id)
        runCurrent()
        assertEquals(
            mapOf(mail.id to 2, workMail.id to 1),
            h.vm.uiState.value.shortcutCountByAppId
        )
        job.cancel()
    }

    @Test
    fun holdingAnAppBindsAppActionsToItsIdWithoutTheKeyboard() = runTest(mainRule.dispatcher) {
        val h = appActionsHarness()

        h.vm.showAppActions("unknown/id#0")
        runCurrent()
        assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)
        assertTrue(h.vm.uiState.value.prompt.showKeyboard)

        h.vm.showAppActions(workMail.id)
        runCurrent()
        var prompt = h.vm.uiState.value.prompt
        assertEquals(PromptMode.Search, prompt.mode)
        assertEquals("Mail@", prompt.query)
        assertFalse(prompt.showKeyboard)
        val mode = prompt.appActions!!
        assertEquals(workMail.id, mode.appId)
        assertEquals("Mail", mode.appLabel)
        assertEquals("com.Mail", mode.packageName)
        assertFalse(mode.appHasNoEnabledShortcuts)
        assertEquals(
            listOf(
                AppActionRow.OpenApp,
                AppActionRow.Shortcut(workCompose.id, "Compose"),
                AppActionRow.MoreShortcuts,
                AppActionRow.AppInfo,
                AppActionRow.Uninstall,
                AppActionRow.Hide
            ),
            mode.rows
        )
        assertEquals(6, prompt.totalResults)
        assertTrue(prompt.results.entries.isEmpty())

        h.vm.changeQuery("mail@comp")
        runCurrent()
        assertEquals(workMail.id, h.vm.uiState.value.prompt.appActions?.appId)
        assertTrue(h.vm.uiState.value.prompt.showKeyboard)

        h.vm.changeQuery("Maps@")
        runCurrent()
        assertEquals(maps.id, h.vm.uiState.value.prompt.appActions?.appId)
        h.vm.changeQuery("Mail@")
        runCurrent()
        assertEquals(mail.id, h.vm.uiState.value.prompt.appActions?.appId)

        h.vm.showAppActions(workMail.id)
        h.vm.changeQuery("Mail")
        h.vm.changeQuery("Mail@")
        runCurrent()
        assertEquals(mail.id, h.vm.uiState.value.prompt.appActions?.appId)
        h.vm.showAppActions(workMail.id)
        h.vm.goBack()
        h.vm.changeQuery("Mail@")
        runCurrent()
        prompt = h.vm.uiState.value.prompt
        assertEquals(mail.id, prompt.appActions?.appId)
        assertTrue(prompt.showKeyboard)
    }

    @Test
    fun typedLabelAtMatchesIgnoringCaseTakingTheFirstAppAndSortsShortcuts() =
        runTest(mainRule.dispatcher) {
            val h = appActionsHarness()

            h.vm.changeQuery("mAIL@")
            runCurrent()
            val mode = h.vm.uiState.value.prompt.appActions!!
            assertEquals(mail.id, mode.appId)
            assertEquals(
                listOf(
                    AppActionRow.OpenApp,
                    AppActionRow.Shortcut(mailArchive.id, "archive"),
                    AppActionRow.Shortcut(mailCompose.id, "Compose"),
                    AppActionRow.MoreShortcuts,
                    AppActionRow.AppInfo,
                    AppActionRow.Uninstall,
                    AppActionRow.Hide
                ),
                mode.rows
            )

            h.vm.changeQuery("Mail@  ")
            runCurrent()
            assertEquals(AppActionRow.OpenApp, h.vm.rows().first())
        }

    @Test
    fun aNonBlankRestRanksTheShortcutsAndDropsTheDefaultRow() = runTest(mainRule.dispatcher) {
        val h = appActionsHarness()

        h.vm.changeQuery("Mail@comp")
        runCurrent()
        assertEquals(
            listOf(
                AppActionRow.Shortcut(mailCompose.id, "Compose"),
                AppActionRow.MoreShortcuts,
                AppActionRow.AppInfo,
                AppActionRow.Uninstall,
                AppActionRow.Hide
            ),
            h.vm.rows()
        )
        assertFalse(h.vm.uiState.value.prompt.appActions!!.appHasNoEnabledShortcuts)

        h.vm.changeQuery("Mail@zzz")
        runCurrent()
        assertEquals(
            listOf(
                AppActionRow.MoreShortcuts,
                AppActionRow.AppInfo,
                AppActionRow.Uninstall,
                AppActionRow.Hide
            ),
            h.vm.rows()
        )
        assertFalse(h.vm.uiState.value.prompt.appActions!!.appHasNoEnabledShortcuts)
    }

    @Test
    fun anAppWithoutShortcutsIsEmptyAndListsOnlyItselfAndTheActions() =
        runTest(mainRule.dispatcher) {
            val h = appActionsHarness()
            val expectedBlank = listOf(
                AppActionRow.OpenApp,
                AppActionRow.MoreShortcuts,
                AppActionRow.AppInfo,
                AppActionRow.Uninstall,
                AppActionRow.Hide
            )

            h.vm.changeQuery("Maps@")
            runCurrent()
            assertTrue(h.vm.uiState.value.prompt.appActions!!.appHasNoEnabledShortcuts)
            assertEquals(expectedBlank, h.vm.rows())

            h.vm.changeQuery("Maps@x")
            runCurrent()
            assertTrue(h.vm.uiState.value.prompt.appActions!!.appHasNoEnabledShortcuts)
            assertEquals(expectedBlank.drop(1), h.vm.rows())
        }

    @Test
    fun otherQueriesKeepPlainSearch() = runTest(mainRule.dispatcher) {
        val h = appActionsHarness()

        for (query in listOf("@Mail", "nope@x", "Mai@", "Mail", " @")) {
            h.vm.changeQuery(query)
            runCurrent()
            assertNull(query, h.vm.uiState.value.prompt.appActions)
        }
        h.vm.changeQuery("compose")
        runCurrent()
        assertEquals(
            listOf("Compose", "Compose"),
            h.vm.uiState.value.prompt.results.entries.map { it.label }
        )
    }

    @Test
    fun selectionStaysInsideTheAppActionRows() = runTest(mainRule.dispatcher) {
        val h = appActionsHarness()
        h.vm.changeQuery("Maps@")
        runCurrent()

        h.vm.moveSelection(-3)
        runCurrent()
        assertEquals(0, h.vm.uiState.value.prompt.selectedIndex)
        h.vm.moveSelection(99)
        runCurrent()
        assertEquals(4, h.vm.uiState.value.prompt.selectedIndex)
        assertEquals(AppActionRow.Hide, h.vm.uiState.value.prompt.selectedAppRow())

        h.vm.changeQuery("Maps@x")
        runCurrent()
        assertEquals(0, h.vm.uiState.value.prompt.selectedIndex)
        h.vm.moveSelection(99)
        runCurrent()
        assertEquals(3, h.vm.uiState.value.prompt.selectedIndex)
    }

    @Test
    fun enterOnDefaultAndShortcutRowsOpensThroughTheExistingPaths() = runTest(mainRule.dispatcher) {
        val h = appActionsHarness()

        h.vm.showAppActions(workMail.id)
        runCurrent()
        h.vm.submit()
        runCurrent()
        assertEquals(listOf(workMail.id), h.appSource.launched)
        assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)

        h.vm.showAppActions(workMail.id)
        runCurrent()
        h.vm.moveSelection(1)
        runCurrent()
        h.vm.submit()
        runCurrent()
        assertEquals(listOf(workCompose.id), h.shortcutSource.opened)
        assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)

        h.appSource.launchSucceeds = false
        h.vm.showAppActions(mail.id)
        runCurrent()
        h.vm.submit()
        runCurrent()
        assertEquals(UserMessage.CouldNotOpen("Mail"), h.vm.uiState.value.prompt.error)
        assertEquals(PromptMode.Search, h.vm.uiState.value.prompt.mode)
    }

    @Test
    fun submitBeforeResultsArriveStillUsesAppActions() = runTest(mainRule.dispatcher) {
        val h = appActionsHarness()

        h.vm.changeQuery("Mail@")
        h.vm.submit()
        runCurrent()
        assertEquals(listOf(mail.id), h.appSource.launched)

        h.vm.changeQuery("Maps")
        h.vm.submit()
        runCurrent()
        assertEquals(listOf(mail.id, maps.id), h.appSource.launched)
    }

    @Test
    fun otherShortcutsRowOpensTheShortcutsScreenAtThatApp() = runTest(mainRule.dispatcher) {
        val h = appActionsHarness()
        val effects = mutableListOf<HomeEffect>()
        backgroundScope.launch { h.vm.effects.collect { effects += it } }

        h.vm.showAppActions(workMail.id)
        runCurrent()
        h.vm.activateAppActionRow(AppActionRow.MoreShortcuts)
        runCurrent()
        assertEquals(listOf<HomeEffect>(HomeEffect.OpenAppShortcuts("com.Mail", "Mail")), effects)
        assertEquals(Screen.Shortcuts, h.vm.uiState.value.screen)
        assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)

        h.vm.activateAppActionRow(AppActionRow.MoreShortcuts)
        runCurrent()
        assertEquals(1, effects.size)
    }

    @Test
    fun appInfoUninstallAndHideRowsUseTheOldMenuPaths() = runTest(mainRule.dispatcher) {
        val h = appActionsHarness()

        h.vm.showAppActions(workMail.id)
        runCurrent()
        h.vm.activateAppActionRow(AppActionRow.AppInfo)
        h.vm.activateAppActionRow(AppActionRow.Uninstall)
        runCurrent()
        assertEquals(listOf(workMail.id), h.appSource.infoShown)
        assertEquals(listOf(workMail.id), h.appSource.uninstalled)
        assertEquals(PromptMode.Search, h.vm.uiState.value.prompt.mode)

        h.vm.activateAppActionRow(AppActionRow.Hide)
        runCurrent()
        assertEquals(PromptMode.Home, h.vm.uiState.value.prompt.mode)
        h.vm.changeQuery("Mail")
        runCurrent()
        assertEquals(listOf(mail.id), h.vm.uiState.value.prompt.results.entries.map { it.id })

        h.appSource.infoSucceeds = false
        h.vm.showAppActions(mail.id)
        runCurrent()
        h.vm.activateAppActionRow(AppActionRow.AppInfo)
        runCurrent()
        assertEquals(
            Notice(UserMessage.CouldNotOpen("Mail"), NoticeKind.ERROR),
            h.vm.uiState.value.notice
        )
    }
}
