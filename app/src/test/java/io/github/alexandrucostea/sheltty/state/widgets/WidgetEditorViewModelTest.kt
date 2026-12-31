package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutSnapshot
import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetStep
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeKind
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.widgets.WidgetTitle
import io.github.alexandrucostea.sheltty.testutil.BROKEN_AT_LINE_3
import io.github.alexandrucostea.sheltty.testutil.DEFAULT_STATS_KEYS
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.WidgetEnv
import io.github.alexandrucostea.sheltty.testutil.app
import io.github.alexandrucostea.sheltty.testutil.provider
import io.github.alexandrucostea.sheltty.testutil.shortcut
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetEditorViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private val builtInNames = mapOf(
        WidgetKind.STATS to "system info",
        WidgetKind.LIST to "list",
        WidgetKind.SCREEN_TIME to "screen time",
        WidgetKind.FOLDER to "folder"
    )

    private val file = """
        [[widget]]
        type = "stats"

        [[widget]]
        type = "list"

        [[widget]]
        type = "app"
        provider = "p.cal/p.cal.W"
        key = "k1"

        [[widget]]
        type = "screen-time"
    """.trimIndent() + "\n"

    private class Setup(val env: WidgetEnv, val vm: WidgetEditorViewModel) {
        lateinit var screen: Job
    }

    private suspend fun TestScope.setup(text: String? = file): Setup {
        val env = WidgetEnv(this, tempFolder, mainRule.dispatcher)
        env.configSource.userConfig = text
        env.configRepository.loadKeepingLastGood()
        env.bindings.bind("k1", 7)
        env.host.held += 7
        val vm = WidgetEditorViewModel(
            env.configRepository,
            env.widgetCatalogRepository,
            env.removeWidget,
            env.addFlow,
            env.screenTimeRepository,
            env.appsRepository,
            env.shortcutsRepository,
            env.noticeBus,
            builtInDisplayName = builtInNames::getValue
        )
        val setup = Setup(env, vm)
        setup.screen = backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        return setup
    }

    private fun Setup.kinds() = vm.uiState.value.rows.map { it.widget.kind }

    private fun TestScope.waitOutRemovePause() {
        advanceTimeBy(REMOVE_PAUSE_MS)
        runCurrent()
    }

    @Test
    fun listsWidgetsWithTitlesAndMovability() = runTest(mainRule.dispatcher) {
        val s = setup()
        val rows = s.vm.uiState.value.rows
        assertEquals(
            listOf(
                WidgetTitle.KindName(WidgetKind.STATS),
                WidgetTitle.KindName(WidgetKind.LIST),
                WidgetTitle.Text("p.cal/p.cal.W"),
                WidgetTitle.KindName(WidgetKind.SCREEN_TIME)
            ),
            rows.map { it.title }
        )
        assertEquals(listOf(false, true, true, true), rows.map { it.canMoveUp })
        assertEquals(listOf(true, true, true, false), rows.map { it.canMoveDown })
        assertEquals(4, s.vm.uiState.value.builtIns.size)
        assertTrue(WidgetKind.STATS in s.vm.uiState.value.builtIns)
        assertEquals(listOf(true, false, false, false), rows.map { it.isStats })
        assertEquals(listOf(false, false, true, false), rows.map { it.isApp })
    }

    @Test
    fun appWidgetsNameTheAppThatDrawsThem() = runTest(mainRule.dispatcher) {
        val s = setup()
        // The file changes each time, so the state is new and the rows are built again.
        s.env.catalogSource.entries = listOf(
            provider("p.cal/p.cal.W", appLabel = "Calendar", reconfigurable = true)
        )
        s.env.configSource.userConfig = file + "# one\n"
        s.env.configRepository.loadKeepingLastGood()
        runCurrent()
        assertEquals(
            listOf(null, null, "Calendar", null),
            s.vm.uiState.value.rows.map { it.providerAppLabel }
        )
        assertEquals(
            listOf(false, false, true, false),
            s.vm.uiState.value.rows.map { it.canReconfigure }
        )

        s.env.catalogSource.entries = listOf(
            provider("p.cal/p.cal.W", appLabel = "Calendar", reconfigurable = false)
        )
        s.env.configSource.userConfig = file + "# non-reconfig\n"
        s.env.configRepository.loadKeepingLastGood()
        runCurrent()
        assertFalse(s.vm.uiState.value.rows[2].canReconfigure)

        s.env.catalogSource.entries = emptyList()
        s.env.configSource.userConfig = file + "# two\n"
        s.env.configRepository.loadKeepingLastGood()
        runCurrent()
        assertEquals("p.cal", s.vm.uiState.value.rows[2].providerAppLabel)
        assertFalse(s.vm.uiState.value.rows[2].canReconfigure)

        s.env.catalogSource.entries = listOf(
            provider("p.pkg/p.pkg.W", appLabel = "Pkg", reconfigurable = true)
        )
        s.env.configSource.userConfig =
            "[[widget]]\ntype = \"app\"\nprovider = \"p.pkg\"\nkey = \"k2\"\n"
        s.env.configRepository.loadKeepingLastGood()
        runCurrent()
        assertEquals("Pkg", s.vm.uiState.value.rows[0].providerAppLabel)
        assertTrue(s.vm.uiState.value.rows[0].canReconfigure)

        s.env.configSource.writeError = "read-only"
        s.env.configSource.userConfig = "[[widget]]\ntype = \"app\"\nprovider = \"p.pkg\"\n"
        s.env.configRepository.loadKeepingLastGood()
        runCurrent()
        assertFalse(s.vm.uiState.value.rows[0].canReconfigure)
    }

    @Test
    fun theQueryNarrowsTheBuiltIns() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.openPicker()
        s.vm.setQuery(" FOL")
        runCurrent()
        assertEquals(
            listOf(WidgetKind.FOLDER),
            s.vm.uiState.value.builtIns
        )
    }

    @Test
    fun movesUpAndDownWithinBounds() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.moveUp(0)
        s.vm.moveUp(7)
        s.vm.moveDown(3)
        s.vm.moveDown(-1)
        runCurrent()
        assertEquals(
            listOf(WidgetKind.STATS, WidgetKind.LIST, WidgetKind.APP, WidgetKind.SCREEN_TIME),
            s.kinds()
        )

        s.vm.moveUp(3)
        runCurrent()
        assertEquals(
            listOf(WidgetKind.STATS, WidgetKind.LIST, WidgetKind.SCREEN_TIME, WidgetKind.APP),
            s.kinds()
        )
        s.vm.moveDown(0)
        runCurrent()
        assertEquals(
            listOf(WidgetKind.LIST, WidgetKind.STATS, WidgetKind.SCREEN_TIME, WidgetKind.APP),
            s.kinds()
        )
        assertNull(s.vm.uiState.value.error)
    }

    @Test
    fun statsWidgetIsAddedByDefaultCanBeDuplicatedCustomizedRenamedAndRemoved() =
        runTest(mainRule.dispatcher) {
            val s = setup(null)
            assertEquals(listOf(WidgetKind.STATS), s.kinds())
            assertEquals(DEFAULT_STATS_KEYS, s.vm.uiState.value.rows.single().widget.shownStats)

            s.vm.setTitle(0, "machine")
            s.vm.toggleStat(0, StatKey.UPTIME)
            s.vm.toggleStat(0, StatKey.KERNEL)
            runCurrent()
            assertEquals(WidgetTitle.Text("machine"), s.vm.uiState.value.rows.single().title)
            assertFalse(StatKey.UPTIME in s.vm.uiState.value.rows.single().widget.shownStats)
            assertEquals(StatKey.KERNEL, s.vm.uiState.value.rows.single().widget.shownStats.last())
            assertNull(s.vm.uiState.value.error)

            s.vm.addBuiltInWidget(WidgetKind.STATS)
            s.vm.addBuiltInWidget(WidgetKind.LIST)
            runCurrent()
            assertEquals(listOf(WidgetKind.STATS, WidgetKind.STATS, WidgetKind.LIST), s.kinds())
            assertEquals(DEFAULT_STATS_KEYS, s.vm.uiState.value.rows[1].widget.shownStats)

            s.vm.toggleStat(2, StatKey.OS)
            s.vm.toggleStat(9, StatKey.OS)
            runCurrent()
            assertTrue(s.vm.uiState.value.rows[2].widget.shownStats.isEmpty())

            s.vm.tryRemove(2)
            waitOutRemovePause()
            s.vm.tryRemove(1)
            waitOutRemovePause()
            s.vm.tryRemove(0)
            runCurrent()
            assertTrue(s.kinds().isEmpty())
            assertNull(s.vm.uiState.value.error)
        }

    @Test
    fun removingAnAppOrListWidgetFreesItsResource() = runTest(mainRule.dispatcher) {
        val s = setup()
        val listKey = s.vm.uiState.value.rows[1].widget.savedDataKey!!
        s.env.listFiles.files[listKey] = "buy stamps\n"

        s.vm.tryRemove(2)
        runCurrent()
        assertEquals(listOf(WidgetKind.STATS, WidgetKind.LIST, WidgetKind.SCREEN_TIME), s.kinds())
        assertEquals(listOf(7), s.env.host.deleted)
        assertNull(s.env.bindings.appWidgetIdFor("k1"))

        waitOutRemovePause()
        s.vm.tryRemove(1)
        runCurrent()
        assertEquals(listOf(WidgetKind.STATS, WidgetKind.SCREEN_TIME), s.kinds())
        assertEquals(listOf(7), s.env.host.deleted)
        assertEquals(listOf(listKey), s.env.listFiles.deleted)
        assertNull(s.env.listFiles.files[listKey])
    }

    @Test
    fun removingWithoutAKeyOrBindingAndBadIndexesAreSafe() = runTest(mainRule.dispatcher) {
        val s = setup("[[widget]]\ntype = \"app\"\nprovider = \"p\"\n")
        s.vm.tryRemove(0)
        runCurrent()
        assertTrue(s.kinds().isEmpty())
        assertTrue(s.env.host.deleted.isEmpty())

        s.vm.addBuiltInWidget(WidgetKind.LIST)
        runCurrent()
        val listKey = s.vm.uiState.value.rows.single().widget.savedDataKey!!
        s.env.listFiles.files[listKey] = "milk\n"
        waitOutRemovePause()
        s.vm.tryRemove(0)
        runCurrent()
        assertEquals(listOf(listKey), s.env.listFiles.deleted)

        val written = s.env.configSource.userConfig
        waitOutRemovePause()
        s.vm.tryRemove(5)
        runCurrent()
        assertNull(s.vm.uiState.value.error)
        assertEquals(written, s.env.configSource.userConfig)
    }

    @Test
    fun removingTheLastWidgetTwiceQuicklyReportsNothing() = runTest(mainRule.dispatcher) {
        val s = setup("[[widget]]\ntype = \"stats\"\n")
        assertTrue(s.vm.tryRemove(0))
        assertFalse(s.vm.tryRemove(0))
        runCurrent()
        assertTrue(s.kinds().isEmpty())
        assertNull(s.vm.uiState.value.error)
    }

    @Test
    fun twoRemovesInARowRemoveOnlyOneWidget() = runTest(mainRule.dispatcher) {
        val s = setup()
        assertTrue(s.vm.tryRemove(1))
        assertFalse(s.vm.tryRemove(1))
        runCurrent()
        assertEquals(listOf(WidgetKind.STATS, WidgetKind.APP, WidgetKind.SCREEN_TIME), s.kinds())
        assertTrue(s.env.host.deleted.isEmpty())
    }

    @Test
    fun aRemoveIsIgnoredUntilThePauseAfterTheLastOneIsOver() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.tryRemove(0)
        runCurrent()
        advanceTimeBy(REMOVE_PAUSE_MS - 1)
        runCurrent()
        assertFalse(s.vm.tryRemove(0))
        runCurrent()
        assertEquals(listOf(WidgetKind.LIST, WidgetKind.APP, WidgetKind.SCREEN_TIME), s.kinds())

        advanceTimeBy(1)
        runCurrent()
        assertTrue(s.vm.tryRemove(0))
        runCurrent()
        assertEquals(listOf(WidgetKind.APP, WidgetKind.SCREEN_TIME), s.kinds())
    }

    @Test
    fun removingWorksAgainAfterAFailedWrite() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.env.configSource.writeError = "disk full"
        s.vm.tryRemove(0)
        runCurrent()
        assertEquals(4, s.kinds().size)

        s.env.configSource.writeError = null
        waitOutRemovePause()
        assertTrue(s.vm.tryRemove(0))
        runCurrent()
        assertEquals(listOf(WidgetKind.LIST, WidgetKind.APP, WidgetKind.SCREEN_TIME), s.kinds())
        assertNull(s.vm.uiState.value.error)
    }

    @Test
    fun otherEditsRightAfterARemoveAreNotDelayed() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.tryRemove(0)
        s.vm.moveDown(0)
        s.vm.setTitle(0, "calendar")
        runCurrent()
        assertEquals(listOf(WidgetKind.APP, WidgetKind.LIST, WidgetKind.SCREEN_TIME), s.kinds())
        assertEquals(WidgetTitle.Text("calendar"), s.vm.uiState.value.rows[0].title)
    }

    @Test
    fun aTitleSetJustBeforeARemoveGoesWithTheRemovedWidget() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.setTitle(1, "chores")
        s.vm.tryRemove(1)
        runCurrent()
        assertEquals(listOf(WidgetKind.STATS, WidgetKind.APP, WidgetKind.SCREEN_TIME), s.kinds())
        assertEquals(listOf(null, null, null), s.vm.uiState.value.rows.map { it.widget.title })
    }

    @Test
    fun aTitleSetJustBeforeAMoveStaysWithItsWidget() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.setTitle(1, "chores")
        s.vm.moveUp(1)
        runCurrent()
        assertEquals(WidgetKind.LIST, s.kinds()[0])
        assertEquals(
            listOf("chores", null, null, null),
            s.vm.uiState.value.rows.map { it.widget.title }
        )

        s.vm.setTitle(0, "errands")
        s.vm.moveDown(0)
        runCurrent()
        assertEquals(WidgetKind.LIST, s.kinds()[1])
        assertEquals(
            listOf(null, "errands", null, null),
            s.vm.uiState.value.rows.map { it.widget.title }
        )
    }

    @Test
    fun optionsAreClampedAndOnlyApplyToTheirKinds() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.setRows(0, 9)
        s.vm.setRows(1, 99)
        s.vm.setRows(2, 5)
        s.vm.setRows(3, 9)
        s.vm.setTitle(1, "  chores ")
        s.vm.setRows(9, 2)
        runCurrent()
        val rows = s.vm.uiState.value.rows
        assertEquals(3u, rows[0].widget.rows)
        assertEquals(12u, rows[1].widget.rows)
        assertEquals(5u, rows[2].widget.rows)
        assertEquals(9u, rows[3].widget.rows)
        assertEquals(WidgetTitle.Text("chores"), rows[1].title)

        s.vm.setRows(1, 0)
        s.vm.setTitle(1, " ")
        s.vm.setRows(3, 0)
        runCurrent()
        val after = s.vm.uiState.value.rows
        assertEquals(1u, after[1].widget.rows)
        assertEquals(WidgetTitle.KindName(WidgetKind.LIST), after[1].title)
        assertEquals(1u, after[3].widget.rows)
    }

    @Test
    fun anUnchangedTitleWritesNothing() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.env.configSource.writeError = "disk full"
        s.vm.setTitle(1, "  ")
        runCurrent()
        assertNull(s.vm.uiState.value.error)
        s.vm.setTitle(1, "chores")
        runCurrent()
        assertNull((s.vm.uiState.value.error as UserMessage.ConfigProblem).line)
    }

    @Test
    fun theCatalogIsSearchedOnlyWhileThePickerIsOpen() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.env.catalogSource.entries = listOf(
            provider("p.cal/p.cal.W", appLabel = "Calendar", label = "Month"),
            provider("p.wx/p.wx.W", appLabel = "Weather", label = "Now")
        )
        runCurrent()
        assertTrue(s.vm.uiState.value.groups.isEmpty())

        s.vm.openPicker()
        runCurrent()
        assertTrue(s.vm.uiState.value.pickerOpen)
        assertEquals(listOf("Calendar", "Weather"), s.vm.uiState.value.groups.map { it.appLabel })

        s.vm.setQuery("weath")
        runCurrent()
        assertEquals("weath", s.vm.uiState.value.query)
        assertEquals(listOf("Weather"), s.vm.uiState.value.groups.map { it.appLabel })

        s.vm.closePicker()
        runCurrent()
        assertFalse(s.vm.uiState.value.pickerOpen)
        assertTrue(s.vm.uiState.value.groups.isEmpty())

        s.vm.openPicker()
        runCurrent()
        assertEquals("", s.vm.uiState.value.query)
    }

    @Test
    fun builtInsAreAddedAndAccessIsFlagged() = runTest(mainRule.dispatcher) {
        val s = setup(null)
        s.env.usage.access = false
        s.vm.openPicker()
        s.vm.addBuiltInWidget(WidgetKind.LIST)
        runCurrent()
        assertEquals(0, s.env.usage.settingsOpened)
        assertFalse(s.vm.uiState.value.pickerOpen)

        s.vm.addBuiltInWidget(WidgetKind.SCREEN_TIME)
        runCurrent()
        assertEquals(1, s.env.usage.settingsOpened)
        s.vm.addBuiltInWidget(WidgetKind.FOLDER)
        s.vm.addBuiltInWidget(WidgetKind.FOLDER)
        runCurrent()
        assertEquals(
            listOf(
                WidgetKind.STATS,
                WidgetKind.LIST,
                WidgetKind.SCREEN_TIME,
                WidgetKind.FOLDER,
                WidgetKind.FOLDER
            ),
            s.kinds()
        )

        s.env.usage.access = true
        s.vm.addBuiltInWidget(WidgetKind.SCREEN_TIME)
        runCurrent()
        assertEquals(1, s.env.usage.settingsOpened)
        assertEquals(6, s.kinds().size)
    }

    @Test
    fun folderWidgetsExposeUnifiedChoicesToggleItemsAndDeriveTitles() =
        runTest(mainRule.dispatcher) {
            val mail = app("Mail")
            val maps = app("Maps")
            val alpha = shortcut("alpha", pkg = "com.alpha", appLabel = "Alpha")
            val instaCam = shortcut(
                label = "Camera",
                shortcutId = "cam",
                pkg = "com.instagram.android",
                appLabel = "Instagram",
                pinned = false
            )
            val disabledOther = shortcut("other", pkg = "com.other", appLabel = "Other")
            val s = setup(null)
            s.env.appSource.apps.value = listOf(maps, mail)
            s.env.shortcutSource.mutableSnapshots.value = ShortcutSnapshot(
                hasHostPermission = true,
                shortcuts = listOf(alpha, instaCam, disabledOther)
            )
            s.env.enabledShortcuts.enable(instaCam.id)
            s.env.enabledShortcuts.enable(alpha.id)
            runCurrent()

            assertEquals(
                listOf(
                    FolderItem(alpha.id, "alpha", "Alpha", FolderItemKind.AppShortcut),
                    FolderItem(instaCam.id, "Camera", "Instagram", FolderItemKind.AppShortcut),
                    FolderItem(mail.id, "Mail", null, FolderItemKind.App),
                    FolderItem(maps.id, "Maps", null, FolderItemKind.App)
                ),
                s.vm.uiState.value.folderChoices
            )
            assertEquals(1, s.env.appSource.apps.subscriptionCount.value)
            assertEquals(1, s.env.shortcutSource.updateSubscriptions)

            s.vm.addBuiltInWidget(WidgetKind.LIST)
            s.vm.addBuiltInWidget(WidgetKind.LIST)
            s.vm.addBuiltInWidget(WidgetKind.FOLDER)
            runCurrent()
            assertEquals(
                listOf(false, false, false, true),
                s.vm.uiState.value.rows.map { it.isFolder }
            )
            assertEquals(
                WidgetTitle.KindName(WidgetKind.FOLDER),
                s.vm.uiState.value.rows[3].defaultTitle
            )

            s.vm.setRows(2, 6)
            s.vm.setRows(3, 6)
            runCurrent()
            assertEquals(6u, s.vm.uiState.value.rows[2].widget.rows)
            assertEquals(6u, s.vm.uiState.value.rows[3].widget.rows)

            s.vm.toggleFolderItem(1, mail.id)
            s.vm.toggleFolderItem(9, mail.id)
            s.vm.toggleFolderItem(3, mail.id)
            s.vm.toggleFolderItem(3, instaCam.id)
            s.vm.toggleFolderItem(3, alpha.id)
            runCurrent()
            assertTrue(s.vm.uiState.value.rows[1].widget.folderAppAndShortcutIds.isEmpty())
            assertEquals(
                listOf(mail.id, instaCam.id, alpha.id),
                s.vm.uiState.value.rows[3].widget.folderAppAndShortcutIds
            )
            assertEquals(WidgetTitle.Text("Mail, Camera +1"), s.vm.uiState.value.rows[3].title)
            assertEquals(
                WidgetTitle.Text("Mail, Camera +1"),
                s.vm.uiState.value.rows[3].defaultTitle
            )

            s.vm.swapItems(1, mail.id, instaCam.id)
            s.vm.swapItems(9, mail.id, instaCam.id)
            s.vm.swapItems(3, mail.id, "missing/id#0")
            s.vm.swapItems(3, "missing/id#0", mail.id)
            s.vm.swapItems(3, mail.id, mail.id)
            s.vm.swapItems(3, mail.id, instaCam.id)
            runCurrent()
            assertEquals(
                listOf(instaCam.id, mail.id, alpha.id),
                s.vm.uiState.value.rows[3].widget.folderAppAndShortcutIds
            )
            assertEquals(WidgetTitle.Text("Camera, Mail +1"), s.vm.uiState.value.rows[3].title)

            s.vm.setTitle(3, "Work")
            s.vm.toggleFolderItem(3, mail.id)
            runCurrent()
            assertEquals(
                listOf(instaCam.id, alpha.id),
                s.vm.uiState.value.rows[3].widget.folderAppAndShortcutIds
            )
            assertEquals(WidgetTitle.Text("Work"), s.vm.uiState.value.rows[3].title)
            assertEquals(WidgetTitle.Text("Camera, alpha"), s.vm.uiState.value.rows[3].defaultTitle)

            s.env.configSource.userConfig =
                "[[widget]]\ntype = \"folder\"\nitems = [\"${mail.id}\", \"${mail.id}\"]\n"
            s.env.configRepository.loadKeepingLastGood()
            runCurrent()
            assertEquals(WidgetKind.FOLDER, s.vm.uiState.value.rows[0].widget.kind)
            assertEquals(WidgetTitle.Text("Mail"), s.vm.uiState.value.rows[0].defaultTitle)
            s.vm.toggleFolderItem(0, mail.id)
            runCurrent()
            assertTrue(s.vm.uiState.value.rows[0].widget.folderAppAndShortcutIds.isEmpty())
        }

    @Test
    fun aFailedAddShowsTheErrorAndAsksForNoAccess() = runTest(mainRule.dispatcher) {
        val s = setup(null)
        s.env.usage.access = false
        s.env.configSource.writeError = "disk full"
        s.vm.addBuiltInWidget(WidgetKind.SCREEN_TIME)
        runCurrent()
        assertEquals(0, s.env.usage.settingsOpened)
        assertEquals(
            UserMessage.ConfigProblem(line = null, reason = "disk full"),
            s.vm.uiState.value.error
        )
    }

    @Test
    fun accessSettingsOpenAfterTheAddAndAFailureIsANotice() = runTest(mainRule.dispatcher) {
        val s = setup(null)
        val notices = mutableListOf<Notice>()
        backgroundScope.launch { s.env.noticeBus.events.collect { notices += it } }
        s.env.usage.access = false
        s.vm.addBuiltInWidget(WidgetKind.SCREEN_TIME)
        runCurrent()
        assertEquals(1, s.env.usage.settingsOpened)
        assertNull(s.vm.uiState.value.error)
        assertTrue(notices.isEmpty())

        s.env.usage.settingsOpens = false
        s.vm.addBuiltInWidget(WidgetKind.SCREEN_TIME)
        runCurrent()
        assertNull(s.vm.uiState.value.error)
        assertEquals(
            listOf(Notice(UserMessage.CouldNotOpenSettings, NoticeKind.ERROR)),
            notices
        )
    }

    @Test
    fun theErrorCanBeCleared() = runTest(mainRule.dispatcher) {
        val s = setup(null)
        s.env.configSource.writeError = "disk full"
        s.vm.addBuiltInWidget(WidgetKind.LIST)
        runCurrent()
        s.vm.clearError()
        runCurrent()
        assertNull(s.vm.uiState.value.error)
    }

    @Test
    fun appWidgetsGoThroughTheAddFlow() = runTest(mainRule.dispatcher) {
        val s = setup(null)
        s.env.host.allowBind = false
        s.vm.openPicker()
        s.vm.addAppWidget("p.cal/p.cal.W")
        runCurrent()
        assertFalse(s.vm.uiState.value.pickerOpen)
        assertEquals(
            AddWidgetStep.NeedsBindPermission(100, "p.cal/p.cal.W", rebindKey = null),
            s.vm.addStep.value
        )

        s.env.host.configure = true
        s.vm.onBindResult(true)
        runCurrent()
        assertEquals(
            AddWidgetStep.NeedsConfigure(100, "p.cal/p.cal.W", rebindKey = null),
            s.vm.addStep.value
        )
        s.vm.onConfigureResult(true)
        runCurrent()
        assertTrue(s.vm.addStep.value is AddWidgetStep.Saved)
        assertEquals(listOf(WidgetKind.STATS, WidgetKind.APP), s.kinds())
        s.vm.dismissAddResult()
        assertEquals(AddWidgetStep.Idle, s.vm.addStep.value)
    }

    @Test
    fun rebindKeepsTheEntryAndIgnoresBlankKeys() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.env.bindings.unbind("k1")
        s.vm.bindImportedWidget(" ", "p.cal/p.cal.W")
        runCurrent()
        assertEquals(AddWidgetStep.Idle, s.vm.addStep.value)

        s.vm.bindImportedWidget("k1", "p.cal/p.cal.W")
        runCurrent()
        assertEquals(AddWidgetStep.Saved("k1"), s.vm.addStep.value)
        assertEquals(4, s.kinds().size)
        assertEquals(100, s.env.bindings.appWidgetIdFor("k1"))
    }

    @Test
    fun thePickerItsQueryAndTheAddStepSurviveTheScreenNotBeingCollected() =
        runTest(mainRule.dispatcher) {
            val s = setup(null)
            s.env.host.allowBind = false
            s.vm.addAppWidget("p.cal/p.cal.W")
            s.vm.openPicker()
            s.vm.setQuery("fol")
            runCurrent()
            val step = s.vm.addStep.value

            s.screen.cancel()
            runCurrent()
            backgroundScope.launch { s.vm.uiState.collect {} }
            runCurrent()

            assertTrue(s.vm.uiState.value.pickerOpen)
            assertEquals("fol", s.vm.uiState.value.query)
            assertEquals(listOf(WidgetKind.FOLDER), s.vm.uiState.value.builtIns)
            assertEquals(
                AddWidgetStep.NeedsBindPermission(100, "p.cal/p.cal.W", rebindKey = null),
                step
            )
            assertEquals(step, s.vm.addStep.value)
        }

    @Test
    fun aParseErrorNamesItsLine() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.env.configSource.userConfig = BROKEN_AT_LINE_3
        s.vm.addBuiltInWidget(WidgetKind.LIST)
        runCurrent()
        assertEquals(3, (s.vm.uiState.value.error as UserMessage.ConfigProblem).line)
    }

    @Test
    fun builtInsMatchLooselyAndAnEmptyQueryKeepsTheirOrder() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.openPicker()
        s.vm.setQuery("scrtm")
        runCurrent()
        assertEquals(listOf(WidgetKind.SCREEN_TIME), s.vm.uiState.value.builtIns)

        s.vm.setQuery("  ")
        runCurrent()
        assertEquals(BUILT_IN_WIDGET_KINDS, s.vm.uiState.value.builtIns)
    }
}
