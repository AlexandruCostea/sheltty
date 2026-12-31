package io.github.alexandrucostea.sheltty.state

import io.github.alexandrucostea.sheltty.data.lists.ListError
import io.github.alexandrucostea.sheltty.data.themes.ThemeError
import org.junit.Assert.assertEquals
import org.junit.Test

class UserMessageTest {
    @Test
    fun dataErrorsBecomeMessages() {
        assertEquals(UserMessage.CouldNotReadList, ListError.CouldNotRead.toUserMessage())
        assertEquals(UserMessage.CouldNotWriteList, ListError.CouldNotWrite.toUserMessage())
        assertEquals(UserMessage.Details("busy"), ListError.Reason("busy").toUserMessage())
        assertEquals(UserMessage.UnknownTheme("x"), ThemeError.UnknownTheme("x").toUserMessage())
        assertEquals(UserMessage.Details(""), ThemeError.Reason("").toUserMessage())
        assertEquals(
            UserMessage.ConfigProblem(3, "bad"),
            ThemeError.Reason("bad", configLine = 3).toUserMessage()
        )
    }

    @Test
    fun systemScreenAndPinMessagesStayApart() {
        val messages = setOf(
            UserMessage.CouldNotOpenSettings,
            UserMessage.CouldNotOpenFilePicker,
            UserMessage.CouldNotOpenLink,
            UserMessage.CouldNotOpenWidgetSetup,
            UserMessage.WidgetAdded,
            UserMessage.CouldNotAddWidget(reason = null, configLine = null)
        )
        assertEquals(6, messages.size)
    }
}
