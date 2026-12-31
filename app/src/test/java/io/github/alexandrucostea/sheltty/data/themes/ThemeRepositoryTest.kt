package io.github.alexandrucostea.sheltty.data.themes

import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.testutil.BROKEN_AT_LINE_3
import io.github.alexandrucostea.sheltty.testutil.FakeConfigSource
import io.github.alexandrucostea.sheltty.testutil.FakeDocumentSource
import io.github.alexandrucostea.sheltty.testutil.FakeThemeSource
import io.github.alexandrucostea.sheltty.testutil.bundledTheme
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeRepositoryTest {
    private class Harness(
        val files: FakeThemeSource,
        val configSource: FakeConfigSource,
        val configRepository: ConfigRepository,
        val themeRepository: ThemeRepository
    )

    private fun harness(
        bundled: Map<String, String> = THEME_DISPLAY_ORDER.associateWith { bundledTheme(it) },
        dispatcher: TestDispatcher
    ): Harness {
        val files = FakeThemeSource(bundled = bundled)
        val configSource = FakeConfigSource()
        val configRepository = ConfigRepository(configSource, FakeDocumentSource(), dispatcher)
        val themeRepository = ThemeRepository(files, configRepository, dispatcher)
        return Harness(files, configSource, configRepository, themeRepository)
    }

    @Test
    fun parsesEveryBundledThemeThroughRustAndCachesCatalog() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val h = harness(
            bundled =
            THEME_DISPLAY_ORDER.associateWith { bundledTheme(it) } + ("broken-b" to "bad ="),
            dispatcher = dispatcher
        )
        val catalog = h.themeRepository.bundledThemes.first()
        assertEquals(THEME_DISPLAY_ORDER, catalog.map { it.name })

        h.files.readError = IOException("gone")
        val cachedBundled = h.themeRepository.bundledThemes.first()
        assertEquals(THEME_DISPLAY_ORDER, cachedBundled.map { it.name })
        h.files.readError = null

        val gruvbox = h.themeRepository.loadTheme("gruvbox")
        assertTrue(gruvbox.toString(), gruvbox is ThemeResult.Success)
        assertEquals(14u, (gruvbox as ThemeResult.Success).theme.style.fontSize)
    }

    @Test
    fun badMissingAndUnreadableListingReturnSafeFallbacks() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val h =
            harness(
                bundled = mapOf("bad" to "not a theme =", "nameless" to ""),
                dispatcher = dispatcher
            )
        val bad = h.themeRepository.loadTheme("bad")
        assertTrue(bad is ThemeResult.Failure)
        assertTrue(((bad as ThemeResult.Failure).error as ThemeError.Reason).reason.isNotBlank())
        assertEquals(
            ThemeResult.Failure(ThemeError.Reason("missing name")),
            h.themeRepository.loadTheme("nameless")
        )
        assertEquals(
            ThemeResult.Failure(ThemeError.Reason("No theme file nope")),
            h.themeRepository.loadTheme("nope")
        )

        h.files.readError = IOException("unreadable asset")
        assertTrue(h.themeRepository.bundledThemes.first().isEmpty())
        h.files.readError = null

        h.files.listBundledError = IOException("no assets")
        assertTrue(h.themeRepository.bundledThemes.first().isEmpty())
        assertEquals(
            ThemeResult.Failure(ThemeError.UnknownTheme("gruvbox")),
            h.themeRepository.selectTheme("gruvbox")
        )
    }

    @Test
    fun switchValidatesWritesConfigAndDrivesCurrentFlow() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val h = harness(dispatcher = dispatcher)
        h.configRepository.loadKeepingLastGood()
        assertEquals(
            "gruvbox",
            (h.themeRepository.configuredTheme.first() as ThemeResult.Success).theme.name
        )

        val switched = h.themeRepository.selectTheme("everforest")
        assertTrue(switched is ThemeResult.Success)
        assertEquals("everforest", (switched as ThemeResult.Success).theme.name)
        assertEquals(
            "everforest",
            (h.themeRepository.configuredTheme.first() as ThemeResult.Success).theme.name
        )

        assertEquals(
            ThemeResult.Failure(ThemeError.UnknownTheme("missing")),
            h.themeRepository.selectTheme("missing")
        )

        h.files.bundled["corrupt"] = "not toml ="
        assertTrue(h.themeRepository.selectTheme("corrupt") is ThemeResult.Failure)

        h.configSource.ioError = "read-only"
        val writeFailed = h.themeRepository.selectTheme("gruvbox")
        assertEquals(ThemeResult.Failure(ThemeError.Reason("read-only")), writeFailed)

        h.configSource.ioError = null
        h.configSource.userConfig = BROKEN_AT_LINE_3
        val broken = h.themeRepository.selectTheme("gruvbox") as ThemeResult.Failure
        assertEquals(3, (broken.error as ThemeError.Reason).configLine)
    }
}
