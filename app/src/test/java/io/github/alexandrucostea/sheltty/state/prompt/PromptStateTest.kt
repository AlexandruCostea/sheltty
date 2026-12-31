package io.github.alexandrucostea.sheltty.state.prompt

import io.github.alexandrucostea.sheltty.core.MatchedCommand
import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.core.SearchResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PromptStateTest {
    private val appA = MatchedEntry("a", "Alpha", SearchEntryKind.APP, listOf(0u))
    private val appB = MatchedEntry("b", "Beta", SearchEntryKind.SHORTCUT, listOf(0u))
    private val cmdCrab = MatchedCommand("crab", listOf(0u))

    @Test
    fun selectionMovesAcrossAppsThenCommandsAndClamps() {
        val state = PromptState(mode = PromptMode.Search)
            .withResults(
                SearchResults(entries = listOf(appA, appB), commands = listOf(cmdCrab)),
                forQuery = ""
            )
        assertEquals(3, state.totalResults)
        assertEquals(1, state.appCount)
        assertEquals(1, state.shortcutCount)
        assertEquals(1, state.commandCount)
        assertEquals(SearchItem.Entry(appA), state.selectedItem())

        val second = state.moveSelection(1)
        assertEquals(SearchItem.Entry(appB), second.selectedItem())

        val third = second.moveSelection(1)
        assertEquals(SearchItem.Command(cmdCrab), third.selectedItem())

        assertEquals(2, third.moveSelection(5).selectedIndex)
        assertEquals(0, state.moveSelection(-1).selectedIndex)
    }

    @Test
    fun selectionRunsThroughRecentsThenOtherEntriesThenCommands() {
        val blank = PromptState().withResults(
            SearchResults(listOf(appB), listOf(appA), listOf(cmdCrab)),
            forQuery = ""
        )
        assertEquals(SearchItem.Entry(appB), blank.selectedItem())
        assertEquals(SearchItem.Entry(appA), blank.moveSelection(1).selectedItem())
        assertEquals(SearchItem.Command(cmdCrab), blank.moveSelection(2).selectedItem())
    }

    @Test
    fun emptyResultsHaveNullSelectionAndIgnoreMoves() {
        val empty = PromptState(selectedIndex = 4).withResults(
            SearchResults(),
            forQuery = ""
        )
        assertEquals(0, empty.selectedIndex)
        assertNull(empty.selectedItem())
        assertEquals(empty, empty.moveSelection(1))
    }

    @Test
    fun roundTripsModeKeys() {
        assertEquals(PromptMode.Home, PromptMode.fromKey(PromptMode.keyOf(PromptMode.Home)))
        assertEquals(PromptMode.Search, PromptMode.fromKey(PromptMode.keyOf(PromptMode.Search)))
        assertEquals(PromptMode.Home, PromptMode.fromKey(null))
    }

    @Test
    fun backspaceDropsTheLastCodePointAndIgnoresEmptyText() {
        val typed = PromptState(query = "ab\uD83E\uDD80", mode = PromptMode.Search)
        assertEquals(PromptKeyAction.SetQuery("ab"), typed.actionFor(PromptKey.Backspace))
        assertEquals(PromptKeyAction.Ignore, PromptState().actionFor(PromptKey.Backspace))
        val empty = PromptState(mode = PromptMode.Search)
        assertEquals(PromptKeyAction.Ignore, empty.actionFor(PromptKey.Backspace))
    }

    @Test
    fun arrowsEnterAndEscapeOnlyActInSearch() {
        val search = PromptState(mode = PromptMode.Search)
        assertEquals(PromptKeyAction.MoveSelection(-1), search.actionFor(PromptKey.Up))
        assertEquals(PromptKeyAction.MoveSelection(1), search.actionFor(PromptKey.Down))
        assertEquals(PromptKeyAction.Submit, search.actionFor(PromptKey.Enter))
        assertEquals(PromptKeyAction.Close, search.actionFor(PromptKey.Escape))
        val home = PromptState()
        for (key in listOf(PromptKey.Up, PromptKey.Down, PromptKey.Enter, PromptKey.Escape)) {
            assertEquals(PromptKeyAction.Ignore, home.actionFor(key))
        }
    }

    @Test
    fun appActionRowsReplaceTheResultsForCountSelectionAndBounds() {
        val plain = PromptState()
        assertNull(plain.appActions)
        assertNull(plain.selectedAppRow())
        assertEquals(true, plain.showKeyboard)

        val mode = AppActions(
            appId = "com.Mail/com.Mail.Main#0",
            appLabel = "Mail",
            packageName = "com.Mail",
            appHasNoEnabledShortcuts = false,
            rows = listOf(
                AppActionRow.OpenApp,
                AppActionRow.Shortcut("id", "Compose"),
                AppActionRow.MoreShortcuts,
                AppActionRow.AppInfo,
                AppActionRow.Uninstall,
                AppActionRow.Hide
            )
        )
        val state = PromptState(
            mode = PromptMode.Search,
            appActions = mode,
            showKeyboard = false,
            selectedIndex = 9
        ).withResults(SearchResults(entries = listOf(appB, appB)), forQuery = "")
        assertEquals(false, state.showKeyboard)
        assertEquals(6, state.totalResults)
        assertEquals(5, state.selectedIndex)
        assertEquals(AppActionRow.Hide, state.selectedAppRow())
        assertNull(state.selectedItem())

        val top = state.moveSelection(-9)
        assertEquals(AppActionRow.OpenApp, top.selectedAppRow())
        assertEquals(AppActionRow.Shortcut("id", "Compose"), top.moveSelection(1).selectedAppRow())
        assertEquals(5, top.moveSelection(99).selectedIndex)
    }
}
