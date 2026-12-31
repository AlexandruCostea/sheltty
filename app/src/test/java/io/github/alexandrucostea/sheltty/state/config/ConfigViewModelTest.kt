package io.github.alexandrucostea.sheltty.state.config

import io.github.alexandrucostea.sheltty.core.ConfigHighlightKind
import io.github.alexandrucostea.sheltty.core.ConfigHighlightSpan
import io.github.alexandrucostea.sheltty.data.config.ConfigHighlighter
import io.github.alexandrucostea.sheltty.domain.config.ImportLosses
import io.github.alexandrucostea.sheltty.domain.config.ListLoss
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.StyledRange
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.WidgetEnv
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
class ConfigViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private class Setup(
        val env: WidgetEnv,
        val vm: ConfigViewModel,
        val notices: List<UserMessage>
    ) {
        // Only a reload's clean-up asks the host for its ids.
        val cleanUpCount get() = env.host.hostedIdsReads
        val effects = mutableListOf<ConfigEffect>()
        lateinit var screen: Job

        fun pick(text: String) {
            env.documents.documents["content://in"] = text
            vm.onImportPicked("content://in")
        }
    }

    private suspend fun TestScope.setup(text: String?): Setup {
        val env = WidgetEnv(this, tempFolder, mainRule.dispatcher)
        env.configSource.userConfig = text
        env.configRepository.loadKeepingLastGood()
        val bus = NoticeBus()
        val notices = mutableListOf<UserMessage>()
        backgroundScope.launch { bus.events.collect { notices += it.message } }
        val vm = ConfigViewModel(
            env.configRepository,
            ConfigHighlighter(mainRule.dispatcher),
            bus,
            env.reloadConfigAndCleanUp,
            env.findImportLosses
        )
        val setup = Setup(env, vm, notices)
        setup.screen = backgroundScope.launch { vm.uiState.collect {} }
        backgroundScope.launch { vm.effects.collect { setup.effects += it } }
        runCurrent()
        return setup
    }

    @Test
    fun showsHighlightedLinesAndUnknownKeys() = runTest(mainRule.dispatcher) {
        val s = setup("[status_bar]\nkeep_system_bar = false\nwat = 1\n")
        val state = s.vm.uiState.value
        assertEquals("[status_bar]", state.lines.first().text)
        assertTrue(state.lines.first().spans.isNotEmpty())
        assertEquals(ConfigLineMark.UNKNOWN_KEY, state.lines.single { it.number == 3 }.mark)
        assertEquals("wat = 1", state.lines.single { it.number == 3 }.text)
        assertEquals(listOf(3u), state.unknownKeys.map { it.line })
        assertNull(state.error)
    }

    @Test
    fun aParseErrorShowsItsLineAndTheBadText() = runTest(mainRule.dispatcher) {
        val s = setup("[status_bar]\nkeep_system_bar = false\n")
        s.env.configSource.userConfig = "[status_bar]\nkeep_system_bar = maybe\n"
        s.env.configRepository.loadKeepingLastGood()
        runCurrent()
        val state = s.vm.uiState.value
        assertEquals(2, state.error?.line)
        assertEquals("keep_system_bar = maybe", state.lines.single { it.number == 2 }.text)
        assertEquals(ConfigLineMark.PARSE_ERROR, state.lines.single { it.number == 2 }.mark)
        assertEquals(ConfigLineMark.NONE, state.lines.single { it.number == 1 }.mark)
    }

    @Test
    fun unknownKeyLinesAreMarkedAndRangesAreUtf16() = runTest(mainRule.dispatcher) {
        val s = setup("[status_bar]\nkeep_system_bar = false\nwat = 1\n")
        val lines = s.vm.uiState.value.lines
        assertEquals(ConfigLineMark.UNKNOWN_KEY, lines.single { it.number == 3 }.mark)
        assertEquals(ConfigLineMark.NONE, lines.single { it.number == 2 }.mark)
        assertTrue(
            lines.single {
                it.number == 1
            }.ranges.all { it.startCharIndex < it.endCharIndex }
        )

        val crab = "\uD83E\uDD80 x"
        val line = ConfigLine(
            number = 1,
            text = crab,
            spans = listOf(
                ConfigHighlightSpan(0u, 1u, ConfigHighlightKind.TEXT),
                ConfigHighlightSpan(2u, 3u, ConfigHighlightKind.KEY),
                ConfigHighlightSpan(1u, 1u, ConfigHighlightKind.NUMBER),
                ConfigHighlightSpan(9u, 12u, ConfigHighlightKind.COMMENT)
            ),
            mark = ConfigLineMark.NONE
        )
        assertEquals(
            listOf(
                StyledRange(ConfigHighlightKind.TEXT, 0, 2),
                StyledRange(ConfigHighlightKind.KEY, 3, 4)
            ),
            line.ranges
        )
    }

    @Test
    fun linesBeyondTheTextGetEmptyText() = runTest(mainRule.dispatcher) {
        val s = setup("")
        assertTrue(s.vm.uiState.value.lines.all { it.text.isEmpty() })
    }

    @Test
    fun exportAndImportRequestThePickers() = runTest(mainRule.dispatcher) {
        val s = setup("")
        s.vm.requestExport()
        s.vm.requestImport()
        runCurrent()
        assertEquals(
            listOf(ConfigEffect.PICK_EXPORT_TARGET, ConfigEffect.PICK_IMPORT_SOURCE),
            s.effects
        )
    }

    @Test
    fun exportWritesTheFileOrShowsTheError() = runTest(mainRule.dispatcher) {
        val s = setup("[status_bar]\nkeep_system_bar = true\n")
        s.vm.onExportPicked("content://out")
        runCurrent()
        assertEquals(
            "[status_bar]\nkeep_system_bar = true\n",
            s.env.documents.documents["content://out"]
        )
        assertEquals(listOf(UserMessage.ConfigExported), s.notices)

        s.env.documents.writeError = "denied"
        s.vm.onExportPicked("content://out")
        runCurrent()
        assertEquals("denied", s.vm.uiState.value.error?.reason)
        assertEquals(1, s.notices.size)
    }

    private val stored = "[theme]\nname = \"everforest\"\n"
    private val incoming = "[theme]\nname = \"ristretto\"\n"

    private val widgets = """
        [[widget]]
        type = "list"
        title = "groceries"
        key = "aaa111"

        [[widget]]
        type = "list"
        key = "bbb222"

        [[widget]]
        type = "app"
        provider = "com.a"
        key = "ccc333"
    """.trimIndent()

    private suspend fun TestScope.setupWithData(): Setup {
        val s = setup(widgets)
        s.env.listFiles.files["aaa111"] = "- milk\n- eggs\n"
        s.env.listFiles.files["bbb222"] = "- call\n"
        s.env.bindings.bind("ccc333", 7)
        runCurrent()
        return s
    }

    private fun Setup.shownName() = vm.uiState.value.lines.single { it.number == 2 }.text

    @Test
    fun aPickedFileIsOnlyADraftUntilDone() = runTest(mainRule.dispatcher) {
        val s = setup(stored)
        assertFalse(s.vm.uiState.value.importing)
        assertTrue(s.vm.uiState.value.canFinish)
        val before = s.env.configRepository.state.value

        s.pick(incoming)
        runCurrent()
        assertTrue(s.vm.uiState.value.importing)
        assertEquals("name = \"ristretto\"", s.shownName())
        assertEquals(before, s.env.configRepository.state.value)
        assertEquals(stored, s.env.configSource.userConfig)

        s.vm.applyDraftOrClose()
        s.vm.applyDraftOrClose()
        runCurrent()
        assertEquals(incoming, s.env.configSource.userConfig)
        assertEquals("ristretto", s.env.configRepository.state.value?.config?.theme?.name)
        assertEquals(1, s.cleanUpCount)
        assertEquals(listOf(UserMessage.ConfigImported), s.notices)
        assertEquals(listOf(ConfigEffect.CLOSE), s.effects)
        assertFalse(s.vm.uiState.value.importing)
    }

    @Test
    fun anInvalidImportChangesNothingAndCannotBeFinished() = runTest(mainRule.dispatcher) {
        val s = setup(stored)
        val before = s.env.configRepository.state.value

        s.pick("[theme]\nname = 4\n")
        runCurrent()
        assertEquals(2, s.vm.uiState.value.error?.line)
        assertEquals(ConfigLineMark.PARSE_ERROR, s.vm.uiState.value.lines[1].mark)
        assertFalse(s.vm.uiState.value.canFinish)

        s.vm.applyDraftOrClose()
        runCurrent()
        assertEquals(before, s.env.configRepository.state.value)
        assertEquals(stored, s.env.configSource.userConfig)
        assertEquals(0, s.cleanUpCount)
        assertTrue(s.notices.isEmpty())
        assertTrue(s.effects.isEmpty())
    }

    @Test
    fun doneWithoutADraftClosesUnlessTheStoredFileIsInvalid() = runTest(mainRule.dispatcher) {
        val s = setup(stored)
        s.vm.applyDraftOrClose()
        runCurrent()
        assertEquals(listOf(ConfigEffect.CLOSE), s.effects)

        s.env.configSource.userConfig = "[theme]\nname = 4\n"
        s.env.configRepository.loadKeepingLastGood()
        runCurrent()
        assertFalse(s.vm.uiState.value.canFinish)
        s.vm.applyDraftOrClose()
        runCurrent()
        assertEquals(1, s.effects.size)
        assertEquals(0, s.cleanUpCount)
    }

    @Test
    fun anUnreadableFileKeepsWhatWasShownAndShowsTheError() = runTest(mainRule.dispatcher) {
        val s = setup(stored)
        s.vm.onImportPicked("content://missing")
        runCurrent()
        assertFalse(s.vm.uiState.value.importing)
        assertNotNull(s.vm.uiState.value.error)
        assertTrue(s.vm.uiState.value.canFinish)

        s.pick("[theme]\nname = 4\n")
        runCurrent()
        s.vm.onImportPicked("content://missing")
        runCurrent()
        assertTrue(s.vm.uiState.value.importing)
        assertNull(s.vm.uiState.value.error?.line)
        assertEquals(ConfigLineMark.PARSE_ERROR, s.vm.uiState.value.lines[1].mark)

        s.pick(incoming)
        runCurrent()
        assertNull(s.vm.uiState.value.error)
        assertTrue(s.vm.uiState.value.canFinish)
    }

    @Test
    fun aLossyImportAsksFirstAndImportApplies() = runTest(mainRule.dispatcher) {
        val s = setupWithData()
        s.pick(incoming)
        runCurrent()
        s.vm.applyDraftOrClose()
        runCurrent()
        val lost = listOf(
            ListLoss("groceries", 2),
            ListLoss(null, 1)
        )
        val loss = ImportLosses(lost, 1)
        assertEquals(loss, s.vm.uiState.value.loss)
        assertEquals(widgets, s.env.configSource.userConfig)

        s.vm.dismissLossWarning()
        runCurrent()
        assertNull(s.vm.uiState.value.loss)
        assertTrue(s.vm.uiState.value.importing)
        s.vm.confirmImport()
        runCurrent()
        assertEquals(0, s.cleanUpCount)

        s.vm.applyDraftOrClose()
        runCurrent()
        s.vm.confirmImport()
        s.vm.confirmImport()
        runCurrent()
        assertEquals(incoming, s.env.configSource.userConfig)
        assertEquals(1, s.cleanUpCount)
        assertEquals(listOf(ConfigEffect.CLOSE), s.effects)
        assertNull(s.vm.uiState.value.loss)
    }

    @Test
    fun keptKeysAreNotALoss() = runTest(mainRule.dispatcher) {
        val s = setupWithData()
        s.pick(widgets)
        runCurrent()
        s.vm.applyDraftOrClose()
        runCurrent()
        assertNull(s.vm.uiState.value.loss)
        assertEquals(1, s.cleanUpCount)
    }

    @Test
    fun aFailedWriteKeepsTheDraftAndShowsTheError() = runTest(mainRule.dispatcher) {
        val s = setup(stored)
        s.pick(incoming)
        runCurrent()
        s.env.configSource.writeError = "disk full"
        s.vm.applyDraftOrClose()
        runCurrent()
        assertEquals("disk full", s.vm.uiState.value.error?.reason)
        assertTrue(s.vm.uiState.value.importing)
        assertTrue(s.vm.uiState.value.canFinish)
        assertEquals(stored, s.env.configSource.userConfig)
        assertEquals(0, s.cleanUpCount)
        assertTrue(s.effects.isEmpty())
    }

    @Test
    fun cancelDropsTheDraftAndCloses() = runTest(mainRule.dispatcher) {
        val s = setup(stored)
        s.pick(incoming)
        runCurrent()
        s.vm.cancel()
        runCurrent()
        assertFalse(s.vm.uiState.value.importing)
        assertEquals("name = \"everforest\"", s.shownName())
        assertEquals(listOf(ConfigEffect.CLOSE), s.effects)
        assertEquals(stored, s.env.configSource.userConfig)
    }

    @Test
    fun discardDropsTheDraftThePopUpTheErrorAndARunningRead() = runTest(mainRule.dispatcher) {
        val s = setupWithData()
        s.pick(incoming)
        runCurrent()
        s.vm.applyDraftOrClose()
        runCurrent()
        s.vm.onImportPicked("content://missing")
        runCurrent()
        s.vm.discardImport()
        runCurrent()
        assertFalse(s.vm.uiState.value.importing)
        assertNull(s.vm.uiState.value.loss)
        assertNull(s.vm.uiState.value.error)

        s.pick(incoming)
        s.vm.discardImport()
        runCurrent()
        assertFalse(s.vm.uiState.value.importing)
        assertTrue(s.effects.isEmpty())
    }

    private fun Setup.hold(uri: String) =
        CompletableDeferred<Unit>().also { env.documents.readGates[uri] = it }

    @Test
    fun doneDuringAReadDoesNothing() = runTest(mainRule.dispatcher) {
        val s = setup(stored)
        val gate = s.hold("content://in")
        s.pick(incoming)
        runCurrent()
        assertTrue(s.vm.uiState.value.reading)
        assertFalse(s.vm.uiState.value.canFinish)
        s.vm.applyDraftOrClose()
        runCurrent()
        assertTrue(s.effects.isEmpty())

        gate.complete(Unit)
        runCurrent()
        assertFalse(s.vm.uiState.value.reading)
        assertTrue(s.vm.uiState.value.canFinish)
        assertTrue(s.vm.uiState.value.importing)
        assertEquals(stored, s.env.configSource.userConfig)
    }

    @Test
    fun aSecondReadClosesThePopUpAndKeepsTheOlderDraftFromBeingApplied() =
        runTest(mainRule.dispatcher) {
            val s = setupWithData()
            s.pick(incoming)
            runCurrent()
            s.vm.applyDraftOrClose()
            runCurrent()
            assertNotNull(s.vm.uiState.value.loss)

            s.hold("content://slow")
            s.vm.onImportPicked("content://slow")
            runCurrent()
            assertNull(s.vm.uiState.value.loss)
            assertTrue(s.vm.uiState.value.reading)
            s.vm.confirmImport()
            s.vm.applyDraftOrClose()
            runCurrent()
            assertNull(s.vm.uiState.value.loss)
            assertEquals(widgets, s.env.configSource.userConfig)
            assertEquals(0, s.cleanUpCount)
            assertTrue(s.effects.isEmpty())
        }

    @Test
    fun aFailedACancelledAndAReplacedReadEndReading() = runTest(mainRule.dispatcher) {
        val s = setup(stored)
        val missing = s.hold("content://missing")
        s.vm.onImportPicked("content://missing")
        runCurrent()
        missing.complete(Unit)
        runCurrent()
        assertFalse(s.vm.uiState.value.reading)
        assertTrue(s.vm.uiState.value.canFinish)

        s.hold("content://slow")
        s.vm.onImportPicked("content://slow")
        runCurrent()
        s.vm.discardImport()
        runCurrent()
        assertFalse(s.vm.uiState.value.reading)

        s.vm.onImportPicked("content://slow")
        runCurrent()
        val second = s.hold("content://in")
        s.pick(incoming)
        runCurrent()
        assertTrue(s.vm.uiState.value.reading)
        second.complete(Unit)
        runCurrent()
        assertFalse(s.vm.uiState.value.reading)
        assertTrue(s.vm.uiState.value.importing)
    }

    @Test
    fun aDraftSurvivesTheScreenNotBeingCollected() = runTest(mainRule.dispatcher) {
        val s = setup("[status_bar]\nkeep_system_bar = false\n")
        s.screen.cancel()
        runCurrent()

        s.pick("[status_bar]\nkeep_system_bar = true\n")
        runCurrent()
        repeat(2) {
            val screen = backgroundScope.launch { s.vm.uiState.collect {} }
            runCurrent()
            assertTrue(s.vm.uiState.value.importing)
            assertEquals("keep_system_bar = true", s.vm.uiState.value.lines[1].text)
            screen.cancel()
            runCurrent()
        }
    }
}
