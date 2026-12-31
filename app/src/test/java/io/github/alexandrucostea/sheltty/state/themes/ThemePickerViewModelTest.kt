package io.github.alexandrucostea.sheltty.state.themes

import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.themes.THEME_DISPLAY_ORDER
import io.github.alexandrucostea.sheltty.data.themes.ThemeRepository
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.testutil.FakeConfigSource
import io.github.alexandrucostea.sheltty.testutil.FakeDocumentSource
import io.github.alexandrucostea.sheltty.testutil.FakeThemeSource
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.bundledTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThemePickerViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private class Harness(
        val files: FakeThemeSource,
        val configSource: FakeConfigSource,
        val configRepository: ConfigRepository,
        val notices: MutableList<Notice>,
        val vm: ThemePickerViewModel
    )

    private suspend fun TestScope.harness(reloadConfig: Boolean = true): Harness {
        val dispatcher = mainRule.dispatcher
        val files =
            FakeThemeSource(bundled = THEME_DISPLAY_ORDER.associateWith { bundledTheme(it) })
        val configSource = FakeConfigSource()
        val configRepository = ConfigRepository(configSource, FakeDocumentSource(), dispatcher)
        val themeRepository = ThemeRepository(files, configRepository, dispatcher)
        val noticeBus = NoticeBus()
        val notices = mutableListOf<Notice>()
        backgroundScope.launch { noticeBus.events.collect { notices += it } }
        val vm = ThemePickerViewModel(themeRepository, configRepository, noticeBus)
        backgroundScope.launch { vm.uiState.collect {} }
        if (reloadConfig) configRepository.loadKeepingLastGood()
        runCurrent()
        return Harness(files, configSource, configRepository, notices, vm)
    }

    @Test
    fun listsThemesSwitchesPalettesAndReportsErrors() = runTest(mainRule.dispatcher) {
        val h = harness()
        val initial = h.vm.uiState.value
        assertEquals(THEME_DISPLAY_ORDER, initial.themes.map { it.name })
        assertEquals("gruvbox", initial.activeName)

        h.vm.selectTheme("espresso")
        runCurrent()
        assertEquals("espresso", h.vm.uiState.value.activeName)
        assertEquals(Notice(UserMessage.ThemeChanged("espresso")), h.notices.last())
        assertNull(h.vm.uiState.value.error)

        h.vm.selectTheme("missing")
        runCurrent()
        assertEquals(UserMessage.UnknownTheme("missing"), h.vm.uiState.value.error)

        h.files.bundled["broken"] = "bad ="
        h.vm.selectTheme("broken")
        runCurrent()
        assertTrue((h.vm.uiState.value.error as UserMessage.Details).untranslatedText.isNotBlank())
    }

    @Test
    fun defaultsActiveNameBeforeConfigReload() = runTest(mainRule.dispatcher) {
        val h = harness(reloadConfig = false)
        assertEquals("", h.vm.uiState.value.activeName)
        h.configRepository.loadKeepingLastGood()
        runCurrent()
        assertEquals("gruvbox", h.vm.uiState.value.activeName)
    }
}
