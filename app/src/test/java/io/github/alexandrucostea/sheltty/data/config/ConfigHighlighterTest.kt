package io.github.alexandrucostea.sheltty.data.config

import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigHighlighterTest {
    @Test
    fun highlightsLinesAndFlagsUnknownKeys() = runTest {
        val lines = ConfigHighlighter(UnconfinedTestDispatcher())
            .highlight("[status_bar]\nkeep_system_bar = false\nwat = 1\n")
        assertEquals(1u, lines.first().number)
        assertTrue(lines.first().spans.isNotEmpty())
        assertTrue(lines.single { it.number == 3u }.unknown)
    }
}
