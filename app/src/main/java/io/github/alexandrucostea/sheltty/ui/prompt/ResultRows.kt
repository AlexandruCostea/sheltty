package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.MatchedCommand
import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.state.prompt.PromptState
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun ResultRows(
    prompt: PromptState,
    blank: Boolean,
    shortcutAppLabels: Map<String, String>,
    shortcutCountByAppId: Map<String, Int>,
    onOpenEntry: (MatchedEntry) -> Unit,
    onRunCommand: (MatchedCommand) -> Unit,
    onHoldApp: (String) -> Unit
) {
    val spacing = LauncherTheme.spacing
    val recent = prompt.results.recentEntries
    val entries = prompt.results.entries
    val commands = prompt.results.commands
    val hasDivider = entries.isNotEmpty() && commands.isNotEmpty()

    // New results start at the top; one kept state would follow the old first row instead.
    val listState = remember(prompt.resultsQuery) { LazyListState() }
    val selected = prompt.selectedIndex
    LaunchedEffect(listState, selected) {
        val headers = when {
            !blank -> 0
            selected < recent.size -> 1
            else -> 2
        }
        val divider = if (hasDivider && selected >= recent.size + entries.size) 1 else 0
        // Index 0, not the row's own, so the header above the first row shows too.
        listState.scrollJustEnoughToShow(if (selected == 0) 0 else selected + headers + divider)
    }

    val entryRow: @Composable (Int, MatchedEntry) -> Unit = { index, entry ->
        val isApp = entry.kind == SearchEntryKind.APP
        EntryResultRow(
            entry = entry,
            shortcutCount = if (isApp) shortcutCountByAppId[entry.id] ?: 0 else 0,
            onHold = { onHoldApp(entry.id) },
            shortcutAppLabel = if (isApp) null else shortcutAppLabels[entry.id],
            selected = index == selected,
            onClick = { onOpenEntry(entry) }
        )
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
        if (blank) {
            item(key = "header:recent") {
                ResultHeader(
                    sectionTitleOrNull(R.string.search_recent_header, recent, commandCount = 0)
                        ?: stringResource(R.string.search_no_recents)
                )
            }
        }
        // A recent app is listed twice, so its two rows need different keys.
        itemsIndexed(recent, key = { _, entry -> "recent:${entry.id}" }) { index, entry ->
            entryRow(index, entry)
        }
        if (blank) {
            item(key = "header:all") {
                sectionTitleOrNull(R.string.search_all_header, entries, commands.size)
                    ?.let { ResultHeader(it) }
            }
        }
        itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
            entryRow(recent.size + index, entry)
        }
        if (hasDivider) {
            item(key = "divider") {
                RowDivider(Modifier.padding(vertical = spacing.xs))
            }
        }
        itemsIndexed(commands, key = { _, command ->
            "cmd:${command.nameWithoutColon}"
        }) { index, command ->
            CommandResultRow(
                command = command,
                selected = recent.size + entries.size + index == selected,
                onClick = { onRunCommand(command) }
            )
        }
    }
}

private suspend fun LazyListState.scrollJustEnoughToShow(index: Int) {
    val visible = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    if (visible != null &&
        visible.offset >= layoutInfo.viewportStartOffset &&
        visible.offset + visible.size <= layoutInfo.viewportEndOffset
    ) {
        return
    }
    val wasBelow = index > firstVisibleItemIndex
    scrollToItem(index)
    if (!wasBelow) return
    // scrollToItem only puts it at the top, and an item from below belongs at the bottom edge.
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    scrollBy((item.offset + item.size - layoutInfo.viewportEndOffset).toFloat())
}
