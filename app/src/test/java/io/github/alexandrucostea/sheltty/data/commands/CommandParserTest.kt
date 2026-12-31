package io.github.alexandrucostea.sheltty.data.commands

import io.github.alexandrucostea.sheltty.core.Command
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandParserTest {
    @Test
    fun parsesCommandLinesAndReturnsNullForPlainText() = runTest {
        val parser = CommandParser(StandardTestDispatcher(testScheduler))
        assertEquals(Command.Crab, parser.parse(":crab"))
        assertNull(parser.parse("mail"))
    }
}
