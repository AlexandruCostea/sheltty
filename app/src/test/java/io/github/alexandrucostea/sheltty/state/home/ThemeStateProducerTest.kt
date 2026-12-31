package io.github.alexandrucostea.sheltty.state.home

import io.github.alexandrucostea.sheltty.core.ConfigValue
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.crab.CrabSpriteRepository
import io.github.alexandrucostea.sheltty.data.themes.ThemeRepository
import io.github.alexandrucostea.sheltty.testutil.FakeConfigSource
import io.github.alexandrucostea.sheltty.testutil.FakeCrabLayerSource
import io.github.alexandrucostea.sheltty.testutil.FakeDocumentSource
import io.github.alexandrucostea.sheltty.testutil.FakeThemeSource
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import io.github.alexandrucostea.sheltty.testutil.bundledTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeStateProducerTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @Test
    fun keepsTheLastThemeOnFailureAndReloadsSpritesOnlyForANewShell() =
        runTest(mainRule.dispatcher) {
            val configRepository = ConfigRepository(
                FakeConfigSource(),
                FakeDocumentSource(),
                mainRule.dispatcher
            )
            val themes = FakeThemeSource(
                mapOf(
                    "gruvbox" to bundledTheme("gruvbox"),
                    "twin" to bundledTheme("gruvbox"),
                    "broken" to "broken =",
                    "everforest" to bundledTheme("everforest")
                )
            )
            val layers = FakeCrabLayerSource()
            val producer = ThemeStateProducer(
                ThemeRepository(themes, configRepository, mainRule.dispatcher),
                CrabSpriteRepository(layers, mainRule.dispatcher)
            )
            backgroundScope.launch { producer.collectThemes() }
            configRepository.loadKeepingLastGood()
            runCurrent()
            assertEquals("whelk", producer.lastGoodTheme.value?.style?.shell)
            assertEquals(12, producer.crabCatalog.value.size)
            val readsForFirstShell = layers.reads.size

            configRepository.setValueAtPath("theme.name", ConfigValue.Text("broken"))
            runCurrent()
            assertEquals("whelk", producer.lastGoodTheme.value?.style?.shell)
            assertNotNull(producer.error.value)

            configRepository.setValueAtPath("theme.name", ConfigValue.Text("twin"))
            runCurrent()
            assertNull(producer.error.value)
            assertEquals(readsForFirstShell, layers.reads.size)

            configRepository.setValueAtPath("theme.name", ConfigValue.Text("everforest"))
            runCurrent()
            assertEquals("acorn", producer.lastGoodTheme.value?.style?.shell)
            assertEquals(12, producer.crabCatalog.value.size)
        }
}
