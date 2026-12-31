package io.github.alexandrucostea.sheltty.state.prompt

import io.github.alexandrucostea.sheltty.testutil.app
import io.github.alexandrucostea.sheltty.testutil.promptSearch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PromptSearchTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private val mail = app("Mail")
    private val workMail = app("Mail", serial = 10)

    @Test
    fun theHeldAppWinsOnlyWhileItsLabelIsStillTyped() = runTest {
        val search = promptSearch(tempFolder)
        val apps = listOf(mail, workMail, app("Maps"))

        suspend fun appIdFor(query: String) =
            search.searchOrListAppActions(query, apps, emptyList(), workMail.id).appActions?.appId

        assertEquals(workMail.id, appIdFor("mAIL @"))
        assertEquals(apps[2].id, appIdFor("Maps@"))
        assertNull(appIdFor("Mai@"))
        assertNull(appIdFor("@Mail"))
    }

    @Test
    fun recentsAndSearchHaveTheirOwnLimits() = runTest {
        val search = promptSearch(tempFolder)
        val apps = (10..39).map { app("App$it").copy(lastLaunchedMs = it.toLong()) }

        val blank = search.searchOrListAppActions("", apps, emptyList(), null)
        assertEquals(8, blank.results.recentEntries.size)
        val typed = search.searchOrListAppActions("app", apps, emptyList(), null)
        assertEquals(20, typed.results.entries.size)
        assertTrue(typed.results.recentEntries.isEmpty())
    }
}
