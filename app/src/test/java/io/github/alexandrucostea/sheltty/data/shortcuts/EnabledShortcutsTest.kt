package io.github.alexandrucostea.sheltty.data.shortcuts

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EnabledShortcutsTest {
    @get:Rule val tempFolder = TemporaryFolder()

    @Test
    fun startsEmptyAndPersistsEnableAndDisable() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("enabled_${System.nanoTime()}.preferences_pb").also { it.delete() }
        }
        val enabled = EnabledShortcuts(store)
        assertTrue(enabled.ids.first().isEmpty())

        enabled.enable("com.instagram.android/camera#0")
        enabled.enable("com.whatsapp/group1#0")
        assertEquals(
            setOf("com.instagram.android/camera#0", "com.whatsapp/group1#0"),
            enabled.ids.first()
        )

        enabled.disable("com.instagram.android/camera#0")
        assertEquals(setOf("com.whatsapp/group1#0"), enabled.ids.first())

        enabled.disable("com.whatsapp/group1#0")
        assertTrue(enabled.ids.first().isEmpty())
    }
}
