package io.github.alexandrucostea.sheltty.data.widgets

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.github.alexandrucostea.sheltty.testutil.FakeWidgetHost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WidgetBindingsTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private fun bindings(scope: TestScope) = WidgetBindings(
        PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
            tempFolder.newFile("w${System.nanoTime()}.preferences_pb").also { it.delete() }
        }
    )

    @Test
    fun putsAndFindsAnIdByKey() = runTest {
        val bindings = bindings(this)
        assertNull(bindings.appWidgetIdFor("a"))
        bindings.bind("a", 7)
        bindings.bind("b", 8)
        assertEquals(7, bindings.appWidgetIdFor("a"))
        assertEquals(mapOf("a" to 7, "b" to 8), bindings.appWidgetIdsByKey.first())
    }

    @Test
    fun removeReturnsTheIdAndDropsTheBinding() = runTest {
        val bindings = bindings(this)
        bindings.bind("a", 7)
        assertEquals(7, bindings.unbind("a"))
        assertNull(bindings.appWidgetIdFor("a"))
        assertNull(bindings.unbind("a"))
    }

    @Test
    fun cleanOrphansDeletesUnboundIdsAndDropsBindingsWithoutAKey() = runTest {
        val bindings = bindings(this)
        bindings.bind("keep", 1)
        bindings.bind("gone", 2)
        val host = FakeWidgetHost(held = listOf(1, 2, 3))

        val deleted = bindings.deleteStaleBindingsAndOrphanIds(
            host,
            bindings.appWidgetIdsByKey.first(),
            setOf("keep")
        ) {
            emptySet()
        }

        assertEquals(listOf(2, 3), deleted)
        assertEquals(listOf(2, 3), host.deleted)
        assertEquals(listOf(1), host.hostedIds())
        assertEquals(mapOf("keep" to 1), bindings.appWidgetIdsByKey.first())
    }

    // Answers at once, so that a binding can be stored from inside one of the cleanup's reads.
    private class MemoryStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data = state

        override suspend fun updateData(
            transform: suspend (Preferences) -> Preferences
        ): Preferences = transform(state.value).also { state.value = it }
    }

    @Test
    fun cleanOrphansSparesIdsThatAppearOrAreSavedBetweenItsReads() = runTest {
        val bindings = WidgetBindings(MemoryStore())
        val host = FakeWidgetHost(held = listOf(1))
        val unsaved = mutableSetOf(1)
        // While the host is read, a flow is given id 2.
        val allocating = object : WidgetHost by host {
            override fun hostedIds(): List<Int> {
                host.held += 2
                unsaved += 2
                return host.hostedIds()
            }
        }

        val deleted = bindings.deleteStaleBindingsAndOrphanIds(allocating, emptyMap(), emptySet()) {
            // While the unsaved ids are read, the flow of id 1 stores its binding and releases it.
            runBlocking { bindings.bind("a", 1) }
            unsaved -= 1
            unsaved.toSet()
        }

        assertEquals(emptyList<Int>(), deleted)
    }
}
