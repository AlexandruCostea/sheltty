package io.github.alexandrucostea.sheltty.state.settings

import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.testutil.BROKEN_AT_LINE_3
import io.github.alexandrucostea.sheltty.testutil.FakeAppSource
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.WidgetEnv
import io.github.alexandrucostea.sheltty.testutil.app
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
class SettingsViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private val mail = app("Mail")

    private class Setup(val env: WidgetEnv, val vm: SettingsViewModel)

    private suspend fun TestScope.setup(reloadConfig: Boolean = true): Setup {
        val env = WidgetEnv(this, tempFolder, mainRule.dispatcher)
        if (reloadConfig) env.configRepository.loadKeepingLastGood()
        val apps = env.appsRepositoryFor(
            FakeAppSource(listOf(mail, app("Maps"))),
            mainRule.dispatcher
        )
        val vm = SettingsViewModel(env.configRepository, apps)
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        return Setup(env, vm)
    }

    @Test
    fun showsTheCurrentOptions() = runTest(mainRule.dispatcher) {
        val state = setup().vm.uiState.value
        assertFalse(state.keepSystemBar)
        assertTrue(state.hiddenApps.isEmpty())
        assertNull(state.error)
    }

    @Test
    fun writesOptionsToTheConfigFile() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.vm.setKeepSystemBar(true)
        runCurrent()
        assertTrue(s.vm.uiState.value.keepSystemBar)
    }

    @Test
    fun aWriteFailureShowsTheErrorAndTheNextWriteClearsIt() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.env.configSource.writeError = "disk full"
        s.vm.setKeepSystemBar(true)
        runCurrent()
        assertEquals(
            UserMessage.ConfigProblem(line = null, reason = "disk full"),
            s.vm.uiState.value.error
        )
        s.env.configSource.writeError = null
        s.vm.setKeepSystemBar(false)
        runCurrent()
        assertNull(s.vm.uiState.value.error)
    }

    @Test
    fun hiddenAppsCanBeUnhidden() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.env.hiddenApps.hide(mail.id)
        runCurrent()
        assertEquals(listOf(mail), s.vm.uiState.value.hiddenApps)
        s.vm.unhide(mail.id)
        runCurrent()
        assertTrue(s.vm.uiState.value.hiddenApps.isEmpty())
    }

    @Test
    fun linksBecomeEffects() = runTest(mainRule.dispatcher) {
        val s = setup()
        val seen = mutableListOf<SettingsEffect>()
        backgroundScope.launch { s.vm.effects.collect { seen += it } }
        runCurrent()
        s.vm.openUsageAccess()
        s.vm.openDisplaySettings()
        s.vm.openDefaultHomeApp()
        runCurrent()
        assertEquals(SettingsEffect.entries, seen)
    }

    @Test
    fun aParseErrorNamesItsLine() = runTest(mainRule.dispatcher) {
        val s = setup()
        s.env.configSource.userConfig = BROKEN_AT_LINE_3
        s.vm.setKeepSystemBar(true)
        runCurrent()
        assertEquals(3, (s.vm.uiState.value.error as UserMessage.ConfigProblem).line)
    }
}
