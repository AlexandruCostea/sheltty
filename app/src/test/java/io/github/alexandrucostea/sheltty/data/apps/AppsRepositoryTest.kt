package io.github.alexandrucostea.sheltty.data.apps

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.testutil.FakeAppSource
import io.github.alexandrucostea.sheltty.testutil.FakeClock
import io.github.alexandrucostea.sheltty.testutil.app
import io.github.alexandrucostea.sheltty.testutil.shortcut
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppsRepositoryTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private val mail = app("Mail")
    private val maps = app("maps")
    private val clock = Clock.fixed(Instant.ofEpochMilli(7_000), ZoneOffset.UTC)

    private fun repo(
        scope: TestScope,
        source: FakeAppSource,
        clock: Clock = this.clock
    ): AppsRepository {
        val store = PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            tempFolder.newFile("r.preferences_pb").also { it.delete() }
        }
        val launches = PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            tempFolder.newFile("r_launches.preferences_pb").also { it.delete() }
        }
        return AppsRepository(
            source,
            LaunchHistory(launches, clock),
            HiddenApps(store),
            StandardTestDispatcher(scope.testScheduler)
        )
    }

    private suspend fun AppsRepository.find(
        query: String,
        commands: List<String>,
        limit: Int,
        shortcuts: List<ShortcutInfo> = emptyList()
    ) = searchAppsShortcutsAndCommands(visibleApps.first(), query, commands, limit, shortcuts)

    @Test
    fun listsAppsSortedByLabelIgnoringCase() = runTest {
        val repository = repo(this, FakeAppSource(listOf(maps, app("Zed"), mail)))
        assertEquals(listOf("Mail", "maps", "Zed"), repository.visibleApps.first().map { it.label })
    }

    @Test
    fun launchRecordsHistoryAndOpensTheApp() = runTest {
        val source = FakeAppSource(listOf(mail))
        val repository = repo(this, source)
        assertTrue(repository.launch(mail.id))
        assertEquals(listOf(mail.id), source.launched)
        val listed = repository.visibleApps.first().single()
        assertEquals(1, listed.launchCount)
        assertEquals(7_000L, listed.lastLaunchedMs)
    }

    @Test
    fun failedLaunchDoesNotRecordHistory() = runTest {
        val source = FakeAppSource(listOf(mail)).apply { launchSucceeds = false }
        val repository = repo(this, source)
        assertFalse(repository.launch(mail.id))
        val listed = repository.visibleApps.first().single()
        assertEquals(0, listed.launchCount)
        assertEquals(0L, listed.lastLaunchedMs)
    }

    @Test
    fun hiddenAppsLeaveTheListAndSearchButStillCount() = runTest {
        val repository = repo(this, FakeAppSource(listOf(mail, maps)))
        repository.hide(mail.id)
        assertEquals(listOf("maps"), repository.visibleApps.first().map { it.label })
        assertEquals(2, repository.installedAppCount.first())
        val results = repository.find("mail", emptyList(), 8)
        assertEquals(emptyList<String>(), results.entries.map { it.label })
    }

    @Test
    fun hiddenAppsListsOnlyHiddenOnesAndUnhideBringsThemBack() = runTest {
        val repository = repo(this, FakeAppSource(listOf(mail, maps)))
        assertEquals(emptyList<String>(), repository.hiddenApps.first().map { it.label })
        repository.hide(mail.id)
        assertEquals(listOf("Mail"), repository.hiddenApps.first().map { it.label })
        repository.unhide(mail.id)
        assertEquals(emptyList<String>(), repository.hiddenApps.first().map { it.label })
        assertEquals(listOf("Mail", "maps"), repository.visibleApps.first().map { it.label })
    }

    @Test
    fun searchRanksAppsAndCommandsInOneCall() = runTest {
        val repository = repo(this, FakeAppSource(listOf(mail, maps)))
        val results = repository.find("ma", listOf("crab"), 8)
        assertEquals(setOf("Mail", "maps"), results.entries.map { it.label }.toSet())
        assertEquals(listOf(0u, 1u), results.entries.first().matchedCharIndices)
    }

    @Test
    fun launchingBreaksTiesInRanking() = runTest {
        val repository = repo(this, FakeAppSource(listOf(mail, maps)))
        assertEquals(
            listOf("Mail", "maps"),
            repository.find("ma", emptyList(), 8).entries.map { it.label }
        )
        repository.launch(maps.id)
        assertEquals(
            listOf("maps", "Mail"),
            repository.find("ma", emptyList(), 8).entries.map { it.label }
        )
    }

    @Test
    fun emptyQueryListsLimitedRecentsNewestFirstThenEveryAppAndCommand() = runTest {
        val notes = app("Notes")
        val tickClock = FakeClock(1_000, testScheduler)
        val repository = repo(this, FakeAppSource(listOf(mail, maps, notes)), tickClock)
        repository.launch(mail.id)
        advanceTimeBy(1_000)
        repository.launch(notes.id)
        advanceTimeBy(1_000)
        repository.launch(maps.id)
        val results = repository.find("", listOf("crab"), 2)
        assertEquals(listOf("maps", "Notes"), results.recentEntries.map { it.label })
        assertEquals(listOf("Mail", "maps", "Notes"), results.entries.map { it.label })
        assertEquals(listOf("crab"), results.commands.map { it.nameWithoutColon })
    }

    @Test
    fun forwardsInfoAndUninstall() = runTest {
        val source = FakeAppSource(listOf(mail))
        val repository = repo(this, source)
        assertTrue(repository.showAppInfo(mail.id))
        assertTrue(repository.uninstall(mail.id))
        assertEquals(listOf(mail.id), source.infoShown)
        assertEquals(listOf(mail.id), source.uninstalled)
    }

    @Test
    fun searchIncludesShortcutsAsShortcutEntries() = runTest {
        val claude = shortcut("claude").copy(launchCount = 2, lastLaunchedMs = 5_000L)
        val repository = repo(this, FakeAppSource(listOf(mail, app("Claude Chat"))))
        val results = repository.find("claude", emptyList(), 8, listOf(claude))
        assertEquals(listOf("claude", "Claude Chat"), results.entries.map { it.label })
        assertEquals(
            listOf(SearchEntryKind.SHORTCUT, SearchEntryKind.APP),
            results.entries.map {
                it.kind
            }
        )
    }
}
