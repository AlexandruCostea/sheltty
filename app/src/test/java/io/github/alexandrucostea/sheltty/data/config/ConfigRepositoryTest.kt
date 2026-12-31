package io.github.alexandrucostea.sheltty.data.config

import io.github.alexandrucostea.sheltty.core.ConfigValue
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.testutil.FakeConfigSource
import io.github.alexandrucostea.sheltty.testutil.FakeDocumentSource
import io.github.alexandrucostea.sheltty.testutil.widgetConfig
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigRepositoryTest {
    private val docs = FakeDocumentSource()

    private fun repo(scope: TestScope, source: FakeConfigSource) =
        ConfigRepository(source, docs, StandardTestDispatcher(scope.testScheduler))

    @Test
    fun loadsBundledDefaultWhenUserFileIsMissing() = runTest {
        val repository = repo(this, FakeConfigSource())
        assertNull(repository.state.value)
        val state = repository.loadKeepingLastGood()
        assertNull(state.error)
        assertFalse(state.config.statusBar.keepSystemBar)
        assertEquals("gruvbox", state.config.theme.name)
        assertEquals(listOf(WidgetKind.STATS), state.config.widgets.map { it.kind })
        assertTrue(state.config.unknownKeys.isEmpty())
        assertEquals(state, repository.state.value)
    }

    @Test
    fun loadsUserFileAndPreservesUnknownKeys() = runTest {
        val source = FakeConfigSource(
            userConfig = """
                [status_bar]
                keep_system_bar = true
                future_flag = true
            """.trimIndent()
        )
        val state = repo(this, source).loadKeepingLastGood()
        assertNull(state.error)
        assertTrue(state.config.statusBar.keepSystemBar)
        assertEquals(1, state.config.unknownKeys.size)
        assertEquals("status_bar.future_flag", state.config.unknownKeys.single().path)
    }

    @Test
    fun fallsBackToDefaultsWhenFirstLoadHasParseError() = runTest {
        val source = FakeConfigSource(
            userConfig = """
                [status_bar]
                keep_system_bar = true
                [[widget]]
                type = "stats"
                stats = ["bogus"]
            """.trimIndent()
        )
        val state = repo(this, source).loadKeepingLastGood()
        assertFalse(state.config.statusBar.keepSystemBar)
        val error = state.error
        assertNotNull(error)
        assertEquals(5, error!!.line)
        assertTrue(error.reason.isNotEmpty())
    }

    @Test
    fun keepsLastGoodConfigOnParseErrorAndClearsErrorWhenFixed() = runTest {
        val source = FakeConfigSource(userConfig = "[theme]\nname = \"everforest\"\n")
        val repository = repo(this, source)
        assertEquals("everforest", repository.loadKeepingLastGood().config.theme.name)

        source.userConfig = "[status_bar]\nkeep_system_bar = \"maybe\"\n"
        val failed = repository.loadKeepingLastGood()
        assertEquals("everforest", failed.config.theme.name)
        assertEquals(2, failed.error?.line)

        source.userConfig = "[theme]\nname = \"ristretto\"\n"
        val recovered = repository.loadKeepingLastGood()
        assertNull(recovered.error)
        assertEquals("ristretto", recovered.config.theme.name)
    }

    @Test
    fun ioErrorKeepsLastGoodConfigAndDefaultsWhenNoneLoaded() = runTest {
        val source = FakeConfigSource(ioError = "disk busy")
        val repository = repo(this, source)
        val first = repository.loadKeepingLastGood()
        assertEquals("gruvbox", first.config.theme.name)
        assertNull(first.error?.line)
        assertEquals("disk busy", first.error?.reason)

        source.ioError = null
        source.userConfig = "[theme]\nname = \"everforest\"\n"
        assertEquals("everforest", repository.loadKeepingLastGood().config.theme.name)

        source.ioError = "unreadable"
        val second = repository.loadKeepingLastGood()
        assertEquals("everforest", second.config.theme.name)
        assertEquals("unreadable", second.error?.reason)
    }

    @Test
    fun editCallsWriteThroughTheSourceAndUpdateState() = runTest {
        val source = FakeConfigSource()
        val repository = repo(this, source)
        repository.addWidget(WidgetKind.LIST)
        repository.addWidget(WidgetKind.LIST)
        repository.moveWidget(2, 1)
        repository.updateWidget(1, widgetConfig(WidgetKind.LIST, rows = 5u))
        var state = repository.setValueAtPath("theme.name", ConfigValue.Text("everforest"))
        assertNull(state.error)
        assertEquals("everforest", state.config.theme.name)
        assertEquals(5u, state.config.widgets[1].rows)
        assertEquals(source.userConfig, state.rawText)
        assertEquals(state, repository.state.value)

        state = repository.removeWidget(1)
        assertEquals(
            listOf(WidgetKind.STATS, WidgetKind.LIST),
            state.config.widgets.map {
                it.kind
            }
        )

        state = repository.addWidget(WidgetKind.FOLDER)
        val ids = listOf("a/A#0", "b/B#0")
        state =
            repository.updateWidget(
                2,
                state.config.widgets.last().copy(folderAppAndShortcutIds = ids)
            )
        assertEquals(listOf("a/A#0", "b/B#0"), state.config.widgets.last().folderAppAndShortcutIds)
    }

    @Test
    fun rejectedEditKeepsTheFileAndLastGoodConfig() = runTest {
        val source = FakeConfigSource(userConfig = "[theme]\nname = \"everforest\"\n")
        val repository = repo(this, source)
        repository.loadKeepingLastGood()
        val before = source.userConfig

        val state = repository.removeWidget(4)
        assertNotNull(state.error)
        assertEquals("everforest", state.config.theme.name)
        assertEquals(before, source.userConfig)
        assertEquals(before, state.rawText)
    }

    @Test
    fun editIoFailuresLeaveTheOldFileInPlace() = runTest {
        val source = FakeConfigSource(userConfig = "[theme]\nname = \"everforest\"\n")
        val repository = repo(this, source)
        val before = source.userConfig

        source.ioError = "unreadable"
        assertEquals("unreadable", repository.addWidget(WidgetKind.LIST).error?.reason)

        source.ioError = null
        source.writeError = "disk full"
        val failed = repository.addWidget(WidgetKind.LIST)
        assertEquals("disk full", failed.error?.reason)
        assertEquals(before, source.userConfig)
        assertEquals(before, failed.rawText)
    }

    @Test
    fun exportWritesTheUserFileOrTheDefaultAndReportsFailures() = runTest {
        val source = FakeConfigSource(userConfig = "[theme]\nname = \"everforest\"\n")
        val repository = repo(this, source)
        assertNull(repository.exportTo("content://out"))
        assertEquals(source.userConfig, docs.documents["content://out"])

        source.userConfig = null
        assertNull(repository.exportTo("content://out"))
        assertEquals(source.defaultConfig, docs.documents["content://out"])

        docs.writeError = "read-only"
        assertEquals("read-only", repository.exportTo("content://out")?.reason)
    }

    @Test
    fun readImportParsesAndKeysTheFileWithoutTouchingAnything() = runTest {
        val source = FakeConfigSource(userConfig = "[theme]\nname = \"everforest\"\n")
        val repository = repo(this, source)
        val loaded = repository.loadKeepingLastGood()
        val before = source.userConfig

        docs.documents["content://good"] = appWidget
        val good = repository.previewImport("content://good")
        assertNull(good.error)
        assertNotNull(good.config.widgets.single().savedDataKey)
        assertTrue(good.rawText.contains("key = "))

        val bad = "[[widget]]\ntype = \"stats\"\nstats = [\"bogus\"]\n"
        docs.documents["content://bad"] = bad
        val invalid = repository.previewImport("content://bad")
        assertEquals(3, invalid.error?.line)
        assertEquals(bad, invalid.rawText)

        val missing = repository.previewImport("content://missing")
        assertNull(missing.error?.line)
        assertNotNull(missing.error)

        assertEquals(loaded, repository.state.value)
        assertEquals(before, source.userConfig)
    }

    @Test
    fun applyImportWritesTheTextAndKeepsEverythingOnFailure() = runTest {
        val source = FakeConfigSource(userConfig = "[theme]\nname = \"everforest\"\n")
        val repository = repo(this, source)
        repository.loadKeepingLastGood()

        val text = "[theme]\nname = \"ristretto\"\n"
        assertNull(repository.saveImportIfValid(text))
        assertEquals(text, source.userConfig)
        assertEquals("ristretto", repository.state.value?.config?.theme?.name)
        val applied = repository.state.value

        assertEquals(2, repository.saveImportIfValid("[theme]\nname = 4\n")?.line)
        source.writeError = "disk full"
        assertEquals("disk full", repository.saveImportIfValid("")?.reason)
        assertEquals(text, source.userConfig)
        assertEquals(applied, repository.state.value)
    }

    private val appWidget = "[[widget]]\ntype = \"app\" # cal\nprovider = \"com.a\"\n"

    @Test
    fun loadGivesHandWrittenAppWidgetsAKeyAndWritesTheFile() = runTest {
        val source = FakeConfigSource(userConfig = appWidget)
        val state = repo(this, source).loadKeepingLastGood()
        val key = state.config.widgets.single().savedDataKey
        assertEquals("com.a-1", key)
        assertEquals(state.rawText, source.userConfig)
        assertTrue(source.userConfig!!.contains("# cal"))
    }

    @Test
    fun loadLeavesKeyedConfigsAndTheBundledDefaultUntouched() = runTest {
        val keyed = appWidget + "key = \"abc123\"\n"
        val source = FakeConfigSource(userConfig = keyed)
        assertEquals(keyed, repo(this, source).loadKeepingLastGood().rawText)
        val bundled = FakeConfigSource()
        repo(this, bundled).loadKeepingLastGood()
        assertNull(bundled.userConfig)
    }

    @Test
    fun loadKeepsTheOldTextWhenTheKeyWriteFails() = runTest {
        val source = FakeConfigSource(userConfig = appWidget, writeError = "disk full")
        val state = repo(this, source).loadKeepingLastGood()
        assertNull(state.error)
        assertEquals(appWidget, state.rawText)
        assertNull(state.config.widgets.single().savedDataKey)
    }

    @Test
    fun loadReportsAParseErrorFromTheKeyPass() = runTest {
        val bad = "[[widget]]\ntype = \"app\"\n"
        val state = repo(this, FakeConfigSource(userConfig = bad)).loadKeepingLastGood()
        assertNotNull(state.error?.line)
        assertEquals(bad, state.rawText)
    }
}
