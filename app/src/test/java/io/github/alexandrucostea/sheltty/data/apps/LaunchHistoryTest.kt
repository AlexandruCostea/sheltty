package io.github.alexandrucostea.sheltty.data.apps

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LaunchHistoryTest {
    @get:Rule val tempFolder = TemporaryFolder()

    @Test
    fun startsEmpty() = runTest {
        val history = history(this, 0)
        assertTrue(history.records.first().isEmpty())
    }

    @Test
    fun countsLaunchesAndKeepsTheLastTime() = runTest {
        val history = history(this, 1_000)
        history.recordLaunch("a")
        history.recordLaunch("a")
        history.recordLaunch("b")
        val records = history.records.first()
        assertEquals(LaunchRecord(2, 1_000), records["a"])
        assertEquals(LaunchRecord(1, 1_000), records["b"])
    }

    @Test
    fun aCountWithoutATimeGetsZero() = runTest {
        val store = newStore(backgroundScope)
        store.edit { it[intPreferencesKey("count/z")] = 3 }
        val history = LaunchHistory(store, Clock.systemUTC())
        assertEquals(LaunchRecord(3, 0L), history.records.first()["z"])
    }

    private fun newStore(scope: CoroutineScope) = PreferenceDataStoreFactory.create(scope = scope) {
        tempFolder.newFile("h${System.nanoTime()}.preferences_pb").also { it.delete() }
    }

    private fun history(scope: TestScope, nowMs: Long) = LaunchHistory(
        newStore(scope.backgroundScope),
        Clock.fixed(Instant.ofEpochMilli(nowMs), ZoneOffset.UTC)
    )
}
