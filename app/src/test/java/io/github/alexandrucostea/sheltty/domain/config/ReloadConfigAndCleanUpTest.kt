package io.github.alexandrucostea.sheltty.domain.config

import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetStep
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.WidgetEnv
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class ReloadConfigAndCleanUpTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @get:Rule val tempFolder = TemporaryFolder()

    private val widgets = """
        [[widget]]
        type = "app"
        provider = "p"
        key = "keep"

        [[widget]]
        type = "list"
        key = "keep_list"

        [[widget]]
        type = "list"
    """.trimIndent()

    @Test
    fun cleanOrphansRunsOnlyForAGoodConfigAndSparesAnActiveFlow() = runTest(mainRule.dispatcher) {
        val env = WidgetEnv(this, tempFolder, mainRule.dispatcher)
        env.configSource.userConfig = widgets
        env.configRepository.loadKeepingLastGood()
        env.bindings.bind("keep", 1)
        env.bindings.bind("gone", 2)
        env.host.held += listOf(1, 2, 3)
        env.listFiles.files["keep_list"] = "- milk\n"
        env.listFiles.files["gone_list"] = "- old\n"

        env.configSource.userConfig = "[home\n"
        assertNotNull(env.reloadConfigAndCleanUp().error)
        assertTrue(env.host.deleted.isEmpty())
        assertTrue(env.listFiles.deleted.isEmpty())

        env.configSource.userConfig = widgets
        env.host.allowBind = false
        env.addFlow.startAddingOrRebinding("p/p.W")
        env.reloadConfigAndCleanUp()
        assertEquals(listOf(2, 3), env.host.deleted)
        assertNotNull(env.bindings.appWidgetIdFor("keep"))
        assertNull(env.bindings.appWidgetIdFor("gone"))
        assertEquals(listOf("gone_list"), env.listFiles.deleted)
        assertNotNull(env.listFiles.files["keep_list"])
        assertTrue(100 in env.host.held)
    }

    private fun TestScope.envWithWidgets() = WidgetEnv(this, tempFolder, mainRule.dispatcher)
        .also { it.configSource.userConfig = widgets }

    @Test
    fun aPinHoldingAnUnsavedIdSurvivesCleanup() = runTest(mainRule.dispatcher) {
        val env = envWithWidgets()
        val pin = env.newPinRequestFlow()
        val id = pin.allocateIdForPinRequest("p/p.W")!!

        env.reloadConfigAndCleanUp()

        assertEquals(emptyList<Int>(), env.host.deleted)
        pin.finishPinWithoutConfiguring(true)
        val saved = pin.step.value as AddWidgetStep.Saved
        assertEquals(id, env.bindings.appWidgetIdFor(saved.key))
    }

    @Test
    fun aPinThatStartsDuringCleanupKeepsItsId() = runTest(mainRule.dispatcher) {
        val env = envWithWidgets()
        val pin = env.newPinRequestFlow()
        env.configSource.duringNextRead = { pin.allocateIdForPinRequest("p/p.W") }

        env.reloadConfigAndCleanUp()

        assertEquals(AddWidgetStep.Allocated(100, "p/p.W", rebindKey = null), pin.step.value)
        assertEquals(emptyList<Int>(), env.host.deleted)
    }

    @Test
    fun aWidgetSavedAfterTheConfigWasReadKeepsItsBindingAndId() = runTest(mainRule.dispatcher) {
        val env = envWithWidgets()
        env.configSource.duringNextRead = {
            env.host.held += 7
            env.bindings.bind("late", 7)
        }

        env.reloadConfigAndCleanUp()

        assertEquals(7, env.bindings.appWidgetIdFor("late"))
        assertEquals(emptyList<Int>(), env.host.deleted)
    }

    @Test
    fun aNewWidgetWithTheKeyOfADroppedOneKeepsItsBinding() = runTest(mainRule.dispatcher) {
        val env = envWithWidgets()
        env.host.held += 2
        env.bindings.bind("gone", 2)
        env.configSource.duringNextRead = {
            env.host.held += 7
            env.bindings.bind("gone", 7)
        }

        env.reloadConfigAndCleanUp()

        assertEquals(7, env.bindings.appWidgetIdFor("gone"))
        assertEquals(listOf(2), env.host.deleted)
    }
}
