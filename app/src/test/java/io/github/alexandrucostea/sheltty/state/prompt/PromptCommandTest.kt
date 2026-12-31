package io.github.alexandrucostea.sheltty.state.prompt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PromptCommandTest {
    @Test
    fun everyCommandIsFoundByItsName() {
        for (command in PromptCommand.entries) {
            assertEquals(command, PromptCommand.findByName(command.commandName))
        }
        assertNull(PromptCommand.findByName("nope"))
    }
}
