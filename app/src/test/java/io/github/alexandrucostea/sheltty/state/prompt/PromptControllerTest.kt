package io.github.alexandrucostea.sheltty.state.prompt

import androidx.lifecycle.SavedStateHandle
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.testutil.app
import io.github.alexandrucostea.sheltty.testutil.promptSearch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class PromptControllerTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private val mail = app("Mail")
    private val workMail = app("Mail", serial = 10)
    private val apps = listOf(mail, workMail)

    @Test
    fun holdingChangingAndClosingWriteTheSavedState() = runTest {
        val saved = SavedStateHandle()
        val controller = PromptController(saved, promptSearch(tempFolder))
        val states = controller.states(flowOf(apps), flowOf(emptyList()))

        controller.holdApp(workMail, apps)
        assertEquals("Mail@", saved[PromptController.KEY_QUERY])
        assertEquals("search", saved[PromptController.KEY_MODE])
        val held = states.first()
        assertEquals(workMail.id, held.appActions?.appId)
        assertFalse(held.showKeyboard)

        controller.append("x", apps)
        assertEquals("Mail@x", controller.query)
        controller.showError(UserMessage.Details("no"))
        assertEquals(UserMessage.Details("no"), states.first().error)

        controller.closeSearch()
        assertEquals("", controller.query)
        assertEquals(PromptMode.Home, controller.mode)
        val closed = states.first()
        assertNull(closed.error)
        assertNull(closed.appActions)
        assertTrue(closed.showKeyboard)

        controller.openSearch()
        assertEquals(PromptMode.Search, controller.mode)
    }

    @Test
    fun onlyResultsOfAnOlderQueryAreSearchedAgain() = runTest {
        val controller = PromptController(SavedStateHandle(), promptSearch(tempFolder))
        controller.changeQuery("mail", apps)
        val shown = controller.states(flowOf(apps), flowOf(emptyList())).first()

        assertSame(shown, controller.stateWithCurrentResults(shown, "mail", apps))
        controller.moveSelection(shown, 1)
        val fresh = controller.stateWithCurrentResults(shown, "Mail@", apps)
        assertEquals("Mail@", fresh.resultsQuery)
        assertEquals(mail.id, fresh.appActions?.appId)
        assertEquals(0, fresh.selectedIndex)
    }
}
