package io.github.alexandrucostea.sheltty.state.prompt

import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.core.SearchResults
import io.github.alexandrucostea.sheltty.state.UserMessage

data class PromptState(
    val query: String = "",
    val mode: PromptMode = PromptMode.Home,
    val results: SearchResults = SearchResults(),
    val resultsQuery: String = "",
    val selectedIndex: Int = 0,
    val error: UserMessage? = null,
    val appActions: AppActions? = null,
    val showKeyboard: Boolean = true
) {
    val totalResults: Int
        get() = appActions?.rows?.size ?: (recentThenOtherEntries.size + results.commands.size)
    val appCount: Int get() = results.entries.count { it.kind == SearchEntryKind.APP }
    val shortcutCount: Int get() = results.entries.count { it.kind == SearchEntryKind.SHORTCUT }
    val commandCount: Int get() = results.commands.size

    private val recentThenOtherEntries: List<MatchedEntry>
        get() = results.recentEntries + results.entries

    fun selectedItem(): SearchItem? {
        if (appActions != null) return null
        val entries = recentThenOtherEntries
        return entries.getOrNull(selectedIndex)?.let(SearchItem::Entry)
            ?: results.commands.getOrNull(selectedIndex - entries.size)?.let(SearchItem::Command)
    }

    fun selectedAppRow(): AppActionRow? = appActions?.rows?.getOrNull(selectedIndex)

    fun moveSelection(delta: Int): PromptState {
        if (totalResults == 0) return this
        return copy(selectedIndex = (selectedIndex + delta).coerceIn(0, totalResults - 1))
    }

    fun withResults(next: SearchResults, forQuery: String): PromptState {
        val moved = copy(results = next, resultsQuery = forQuery)
        val total = moved.totalResults
        val clamped = if (total == 0) 0 else selectedIndex.coerceIn(0, total - 1)
        return moved.copy(selectedIndex = clamped)
    }

    // The caret is only tracked inside the focused field, so Backspace edits the end of the text.
    fun actionFor(key: PromptKey): PromptKeyAction = when {
        key == PromptKey.Backspace && query.isNotEmpty() ->
            PromptKeyAction.SetQuery(
                query.substring(0, query.offsetByCodePoints(query.length, -1))
            )
        mode != PromptMode.Search -> PromptKeyAction.Ignore
        else -> when (key) {
            PromptKey.Backspace -> PromptKeyAction.Ignore
            PromptKey.Up -> PromptKeyAction.MoveSelection(-1)
            PromptKey.Down -> PromptKeyAction.MoveSelection(1)
            PromptKey.Enter -> PromptKeyAction.Submit
            PromptKey.Escape -> PromptKeyAction.Close
        }
    }
}
