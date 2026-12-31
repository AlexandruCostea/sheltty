package io.github.alexandrucostea.sheltty.data.apps

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HiddenAppsTest {
    @get:Rule val tempFolder = TemporaryFolder()

    @Test
    fun hidingAddsAnAppOnceAndUnhidingRemovesOnlyThatApp() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("hidden.preferences_pb").also { it.delete() }
        }
        val hidden = HiddenApps(store)
        assertEquals(emptySet<String>(), hidden.ids.first())

        hidden.hide("a")
        hidden.hide("b")
        hidden.hide("a")
        assertEquals(setOf("a", "b"), hidden.ids.first())

        hidden.unhide("a")
        assertEquals(setOf("b"), hidden.ids.first())
    }
}
