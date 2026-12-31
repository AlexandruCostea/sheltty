package io.github.alexandrucostea.sheltty.data.shortcuts

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.alexandrucostea.sheltty.data.apps.LaunchHistory
import io.github.alexandrucostea.sheltty.testutil.FakeShortcutSource
import io.github.alexandrucostea.sheltty.testutil.shortcut
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ShortcutsRepositoryTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private val clock = Clock.fixed(Instant.ofEpochMilli(9_000), ZoneOffset.UTC)

    private fun TestScope.repo(source: FakeShortcutSource): ShortcutsRepository {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("sc_${System.nanoTime()}.preferences_pb").also { it.delete() }
        }
        val launches = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("sc_launches_${System.nanoTime()}.preferences_pb").also {
                it.delete()
            }
        }
        return ShortcutsRepository(
            source = source,
            enabled = EnabledShortcuts(store),
            history = LaunchHistory(launches, clock),
            dispatcher = StandardTestDispatcher(testScheduler)
        )
    }

    @Test
    fun appShortcutsAreInactiveByDefaultUntilEnabled() = runTest {
        val claude = shortcut("claude", pinned = true)
        val agy = shortcut("agy", pinned = true)
        val htop = shortcut("htop", pinned = false)
        val instaCam = shortcut(
            label = "Camera",
            shortcutId = "cam",
            pkg = "com.instagram.android",
            appLabel = "Instagram",
            pinned = false
        )
        val waGroup = shortcut(
            label = "Family",
            shortcutId = "grp1",
            pkg = "com.whatsapp",
            appLabel = "WhatsApp",
            pinned = false
        )
        val waCam = shortcut(
            label = "Camera",
            shortcutId = "cam",
            pkg = "com.whatsapp",
            appLabel = "WhatsApp",
            pinned = false
        )
        val source = FakeShortcutSource(
            initial = ShortcutSnapshot(
                hasHostPermission = true,
                shortcuts = listOf(htop, claude, instaCam, waGroup, waCam, agy, claude)
            )
        )
        val repository = repo(source)

        val initial = repository.state.first()
        assertTrue(initial.hasHostPermission)
        assertTrue(initial.enabledAppShortcuts.isEmpty())
        assertEquals(
            listOf("agy", "claude", "htop", "Camera", "Camera", "Family"),
            initial.availableAppShortcuts.map { it.label }
        )

        repository.enableAppShortcut(waCam.id)
        repository.enableAppShortcut(instaCam.id)
        assertEquals(listOf(waCam.id, instaCam.id), source.pinned)

        val enabledState = repository.state.first()
        assertEquals(
            listOf(instaCam.id, waCam.id),
            enabledState.enabledAppShortcuts.map { it.id }
        )

        repository.disableAppShortcut(instaCam.id, unpinIfPinned = false)
        assertTrue(source.unpinned.isEmpty())
        repository.disableAppShortcut(waCam.id, unpinIfPinned = true)
        assertEquals(listOf(waCam.id), source.unpinned)
        assertTrue(repository.state.first().enabledAppShortcuts.isEmpty())
    }

    @Test
    fun loadsAllAppConfigActivitiesSortedAndSearchesAppsWithRust() = runTest {
        val notesB = ShortcutConfigActivity("com.notes/Zeta#0", "Zeta", "Notes", "com.notes")
        val notesA = ShortcutConfigActivity("com.notes/Alpha#0", "Alpha", "Notes", "com.notes")
        val settings = ShortcutConfigActivity(
            "com.android.settings/Shortcut#0",
            "Settings shortcut",
            "Settings",
            "com.android.settings"
        )
        val contactsMsg = ShortcutConfigActivity(
            "com.contacts/Msg#0",
            "Direct message",
            "Contacts",
            "com.contacts"
        )
        val contactsDial = ShortcutConfigActivity(
            "com.contacts/Dial#0",
            "Direct dial",
            "Contacts",
            "com.contacts"
        )
        val source = FakeShortcutSource(
            configActivities = listOf(notesB, settings, contactsMsg, notesA, contactsDial)
        )
        val repository = repo(source)

        assertEquals(
            listOf("Direct dial", "Direct message", "Alpha", "Zeta", "Settings shortcut"),
            repository.loadShortcutConfigActivities().map { it.label }
        )

        val groups = listOf(
            ShortcutAppGroup("com.contacts", "Contacts", 2),
            ShortcutAppGroup("com.instagram.android", "Instagram", 4),
            ShortcutAppGroup("com.whatsapp", "WhatsApp", 5)
        )
        assertEquals(groups, repository.searchAppGroups(groups, ""))
        assertTrue(repository.searchAppGroups(emptyList(), "whats").isEmpty())
        assertEquals(
            listOf("WhatsApp"),
            repository.searchAppGroups(groups, "whap").map { it.appLabel }
        )
    }

    @Test
    fun openRecordsHistoryOnlyOnSuccess() = runTest {
        val claude = shortcut("claude")
        val source = FakeShortcutSource(
            ShortcutSnapshot(
                hasHostPermission = true,
                shortcuts = listOf(claude)
            )
        )
        val repository = repo(source)

        source.openSucceeds = false
        assertFalse(repository.open(claude.id))
        assertEquals(0, repository.state.first().availableAppShortcuts.single().launchCount)

        source.openSucceeds = true
        assertTrue(repository.open(claude.id))
        val updated = repository.state.first().availableAppShortcuts.single()
        assertEquals(1, updated.launchCount)
        assertEquals(9_000L, updated.lastLaunchedMs)
    }
}
