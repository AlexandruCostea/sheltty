package io.github.alexandrucostea.sheltty.state.shortcuts

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.alexandrucostea.sheltty.data.apps.LaunchHistory
import io.github.alexandrucostea.sheltty.data.shortcuts.EnabledShortcuts
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutAppGroup
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutSnapshot
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsRepository
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.testutil.FakeShortcutSource
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.shortcut
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
class ShortcutsViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private val clock = Clock.fixed(Instant.ofEpochMilli(1_000), ZoneOffset.UTC)

    private class Harness(val vm: ShortcutsViewModel, val noticeBus: NoticeBus)

    private fun TestScope.harness(source: FakeShortcutSource): Harness {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("scvm_${System.nanoTime()}.preferences_pb").also { it.delete() }
        }
        val launches = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("scvm_launches_${System.nanoTime()}.preferences_pb").also {
                it.delete()
            }
        }
        val noticeBus = NoticeBus()
        val shortcutsRepository = ShortcutsRepository(
            source = source,
            enabled = EnabledShortcuts(store),
            history = LaunchHistory(launches, clock),
            dispatcher = mainRule.dispatcher
        )
        return Harness(ShortcutsViewModel(shortcutsRepository, noticeBus), noticeBus)
    }

    @Test
    fun startsWithNoEnabledAppShortcutsAndTheHostPermission() = runTest(mainRule.dispatcher) {
        val source = FakeShortcutSource(
            initial = ShortcutSnapshot(
                hasHostPermission = true,
                shortcuts = listOf(shortcut("claude"), shortcut("htop", pinned = false))
            )
        )
        val h = harness(source)
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        val state = h.vm.uiState.value
        assertTrue(state.hasHostPermission)
        assertTrue(state.enabledShortcuts.isEmpty())
        assertFalse(state.pickerOpen)
        job.cancel()
    }

    @Test
    fun twoStepAppPickerSearchesAppsListsActionsEnablesAndDisables() =
        runTest(mainRule.dispatcher) {
            val instaCam = shortcut(
                label = "Camera",
                shortcutId = "cam",
                pkg = "com.instagram.android",
                appLabel = "Instagram",
                pinned = false
            )
            val instaPost = shortcut(
                label = "New Post",
                shortcutId = "post",
                pkg = "com.instagram.android",
                appLabel = "Instagram",
                pinned = false
            )
            val waChats = (1..7).map { i ->
                shortcut(
                    label = "Group $i",
                    shortcutId = "g$i",
                    pkg = "com.whatsapp",
                    appLabel = "WhatsApp",
                    pinned = false
                )
            }
            val blankLabel = shortcut(
                label = "Action",
                shortcutId = "act",
                pkg = "com.blank",
                appLabel = "",
                pinned = false
            )
            val settingsCreator = ShortcutConfigActivity(
                "com.android.settings/SettingsShortcut#0",
                "Settings shortcut",
                "Settings",
                "com.android.settings"
            )
            val waCreator = ShortcutConfigActivity(
                "com.whatsapp/ChatShortcut#0",
                "Chat shortcut",
                "WhatsApp",
                "com.whatsapp"
            )
            val blankCreator = ShortcutConfigActivity(
                "com.blankcfg/Create#0",
                "Make",
                "",
                "com.blankcfg"
            )
            val source = FakeShortcutSource(
                initial = ShortcutSnapshot(
                    hasHostPermission = true,
                    shortcuts = listOf(instaPost, instaCam, blankLabel) + waChats
                ),
                configActivities = listOf(settingsCreator, waCreator, blankCreator)
            )
            val h = harness(source)
            val notices = mutableListOf<Notice>()
            val job1 = backgroundScope.launch { h.vm.uiState.collect {} }
            val job2 = backgroundScope.launch { h.noticeBus.events.collect { notices += it } }
            runCurrent()

            h.vm.openAppPicker()
            runCurrent()
            assertEquals(ShortcutPicker.AppList, h.vm.uiState.value.picker)
            assertFalse(h.vm.uiState.value.pickerLoading)
            assertEquals(
                listOf(
                    ShortcutAppGroup("com.blank", "com.blank", 1),
                    ShortcutAppGroup("com.blankcfg", "com.blankcfg", 1),
                    ShortcutAppGroup("com.instagram.android", "Instagram", 2),
                    ShortcutAppGroup("com.android.settings", "Settings", 1),
                    ShortcutAppGroup("com.whatsapp", "WhatsApp", 8)
                ),
                h.vm.uiState.value.appGroups
            )

            h.vm.setAppSearchQuery("whats")
            runCurrent()
            assertEquals(listOf("WhatsApp"), h.vm.uiState.value.appGroups.map { it.appLabel })

            h.vm.selectApp(h.vm.uiState.value.appGroups.single())
            runCurrent()
            assertEquals(
                ShortcutPicker.AppActions("com.whatsapp", "WhatsApp"),
                h.vm.uiState.value.picker
            )
            assertTrue(h.vm.uiState.value.hasManyAppActions)
            assertEquals(8, h.vm.uiState.value.appActions.size)
            val creator = h.vm.uiState.value.appActions.last() as AppActionOption.Creator
            assertEquals("cfg:${waCreator.id}", creator.key)
            assertEquals("Chat shortcut", creator.label)

            h.vm.setActionSearchQuery("group 3")
            runCurrent()
            val filteredAction = h.vm.uiState.value.appActions.single() as AppActionOption.Published
            assertEquals("Group 3", filteredAction.label)
            assertEquals("sc:${waChats[2].id}", filteredAction.key)
            assertFalse(filteredAction.enabled)
            assertTrue(h.vm.uiState.value.hasManyAppActions)

            h.vm.navigateBackInPicker()
            runCurrent()
            assertEquals(ShortcutPicker.AppList, h.vm.uiState.value.picker)
            assertEquals("whats", h.vm.uiState.value.appSearchQuery)

            h.vm.selectApp(h.vm.uiState.value.appGroups.single())
            runCurrent()
            val group3 = h.vm.uiState.value.appActions
                .filterIsInstance<AppActionOption.Published>()
                .first { it.label == "Group 3" }
            h.vm.enableAppShortcut(group3)
            runCurrent()

            assertEquals(ShortcutPicker.Closed, h.vm.uiState.value.picker)
            assertEquals(listOf(Notice(UserMessage.ShortcutEnabled("Group 3"))), notices)
            assertEquals(
                listOf(waChats[2]),
                h.vm.uiState.value.enabledShortcuts
            )

            h.vm.openAppPicker()
            runCurrent()
            h.vm.selectApp(ShortcutAppGroup("com.whatsapp", "WhatsApp", 8))
            runCurrent()
            val alreadyEnabled = h.vm.uiState.value.appActions
                .filterIsInstance<AppActionOption.Published>()
                .first { it.label == "Group 3" }
            assertTrue(alreadyEnabled.enabled)
            h.vm.enableAppShortcut(alreadyEnabled)
            runCurrent()
            assertEquals(1, notices.size)
            h.vm.closePicker()
            runCurrent()

            val appRow = h.vm.uiState.value.enabledShortcuts.single()
            source.openSucceeds = false
            h.vm.openAppShortcut(appRow)
            runCurrent()
            assertEquals(UserMessage.CouldNotOpen("Group 3"), h.vm.uiState.value.error)

            source.openSucceeds = true
            h.vm.openAppShortcut(appRow)
            runCurrent()
            assertNull(h.vm.uiState.value.error)

            h.vm.disableAppShortcut(appRow)
            runCurrent()
            assertTrue(h.vm.uiState.value.enabledShortcuts.isEmpty())

            h.vm.navigateBackInPicker()
            runCurrent()
            assertEquals(ShortcutPicker.Closed, h.vm.uiState.value.picker)

            job1.cancel()
            job2.cancel()
        }

    @Test
    fun pickerAndConfigFailureActionsWork() = runTest(mainRule.dispatcher) {
        val source = FakeShortcutSource(
            initial = ShortcutSnapshot(
                hasHostPermission = false,
                shortcuts = listOf(shortcut("claude"))
            )
        )
        val h = harness(source)
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        assertFalse(h.vm.uiState.value.hasHostPermission)

        h.vm.openAppPicker()
        h.vm.openAppPicker()
        runCurrent()
        h.vm.navigateBackInPicker()
        runCurrent()
        assertFalse(h.vm.uiState.value.pickerOpen)

        h.vm.openAppPicker()
        h.vm.reportConfigLaunchFailure("Camera shortcut")
        runCurrent()
        assertFalse(h.vm.uiState.value.pickerOpen)
        assertEquals(
            UserMessage.CouldNotOpen("Camera shortcut"),
            h.vm.uiState.value.error
        )

        job.cancel()
    }

    @Test
    fun openAppActionsOpensTheActionsPickerAndBackClosesIt() = runTest(mainRule.dispatcher) {
        val waGroup = shortcut(
            label = "Family",
            shortcutId = "grp1",
            pkg = "com.whatsapp",
            appLabel = "WhatsApp",
            pinned = false
        )
        val waCreator = ShortcutConfigActivity(
            "com.whatsapp/ChatShortcut#0",
            "Chat shortcut",
            "WhatsApp",
            "com.whatsapp"
        )
        val source = FakeShortcutSource(
            initial = ShortcutSnapshot(hasHostPermission = true, shortcuts = listOf(waGroup)),
            configActivities = listOf(waCreator)
        )
        val h = harness(source)
        val job = backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        h.vm.openAppActions("com.whatsapp", "WhatsApp")
        runCurrent()
        val state = h.vm.uiState.value
        assertEquals(ShortcutPicker.AppActions("com.whatsapp", "WhatsApp"), state.picker)
        assertFalse(state.pickerLoading)
        assertEquals(
            listOf("sc:${waGroup.id}", "cfg:${waCreator.id}"),
            state.appActions.map { it.key }
        )
        assertFalse(state.hasManyAppActions)

        h.vm.navigateBackInPicker()
        runCurrent()
        assertEquals(ShortcutPicker.Closed, h.vm.uiState.value.picker)

        h.vm.openAppActions("com.whatsapp", "WhatsApp")
        h.vm.openAppPicker()
        runCurrent()
        h.vm.selectApp(ShortcutAppGroup("com.whatsapp", "WhatsApp", 2))
        h.vm.navigateBackInPicker()
        runCurrent()
        assertEquals(ShortcutPicker.AppList, h.vm.uiState.value.picker)
        assertTrue(h.vm.uiState.value.appActions.isEmpty())

        h.vm.openAppActions("com.whatsapp", "WhatsApp")
        h.vm.openAppActions("com.whatsapp", "WhatsApp")
        h.vm.closePicker()
        h.vm.openAppActions("com.whatsapp", "WhatsApp")
        h.vm.closePicker()
        runCurrent()
        assertFalse(h.vm.uiState.value.pickerOpen)
        job.cancel()
    }

    @Test
    fun thePickerSurvivesTheScreenNotBeingCollected() = runTest(mainRule.dispatcher) {
        val chats = shortcut(
            label = "Family",
            shortcutId = "grp1",
            pkg = "com.whatsapp",
            appLabel = "WhatsApp",
            pinned = false
        )
        val h = harness(
            FakeShortcutSource(
                initial = ShortcutSnapshot(hasHostPermission = true, shortcuts = listOf(chats))
            )
        )
        val screen = backgroundScope.launch { h.vm.uiState.collect {} }
        h.vm.openAppActions("com.whatsapp", "WhatsApp")
        h.vm.setActionSearchQuery("fam")
        runCurrent()
        val shown = h.vm.uiState.value

        screen.cancel()
        runCurrent()
        backgroundScope.launch { h.vm.uiState.collect {} }
        runCurrent()

        assertEquals(shown, h.vm.uiState.value)
        assertEquals("fam", h.vm.uiState.value.actionSearchQuery)
        h.vm.navigateBackInPicker()
        runCurrent()
        assertFalse(h.vm.uiState.value.pickerOpen)
    }

    @Test
    fun appActionsMatchLooselyAndKeepTheirType() = runTest(mainRule.dispatcher) {
        val compose = shortcut("Compose message", pkg = "com.mail", appLabel = "Mail")
        val archive = shortcut("Archive", pkg = "com.mail", appLabel = "Mail")
        val feed = shortcut("Feed", pkg = "com.zoo", appLabel = "Zoo")
        // The same raw id as a shortcut, which must not merge the two.
        val creator = ShortcutConfigActivity(compose.id, "Compose label", "Mail", "com.mail")
        val source = FakeShortcutSource(
            initial = ShortcutSnapshot(
                hasHostPermission = true,
                shortcuts = listOf(compose, archive, feed)
            ),
            configActivities = listOf(creator)
        )
        val h = harness(source)
        val seen = mutableListOf<ShortcutsUiState>()
        val job = backgroundScope.launch { h.vm.uiState.collect { seen += it } }
        h.vm.openAppActions("com.mail", "Mail")
        runCurrent()
        assertEquals(
            listOf("Archive", "Compose message", "Compose label"),
            h.vm.uiState.value.appActions.map { it.label }
        )

        h.vm.setActionSearchQuery("cmps")
        runCurrent()
        val found = h.vm.uiState.value.appActions
        assertEquals(setOf("sc:${compose.id}", "cfg:${compose.id}"), found.map { it.key }.toSet())
        assertEquals(1, found.filterIsInstance<AppActionOption.Creator>().size)
        assertEquals(1, found.filterIsInstance<AppActionOption.Published>().size)

        h.vm.setActionSearchQuery("zzzz")
        runCurrent()
        assertTrue(h.vm.uiState.value.appActions.isEmpty())

        seen.clear()
        h.vm.openAppActions("com.zoo", "Zoo")
        // Typed before the new app's matches arrive, so the ones at hand are still Mail's.
        h.vm.setActionSearchQuery("fee")
        runCurrent()
        val zoo = ShortcutPicker.AppActions("com.zoo", "Zoo")
        assertEquals(
            setOf(listOf("Feed")),
            seen.filter { it.picker == zoo }
                .map { state -> state.appActions.map { it.label } }
                .toSet()
        )
        assertEquals(listOf("Feed"), h.vm.uiState.value.appActions.map { it.label })
        job.cancel()
    }
}
