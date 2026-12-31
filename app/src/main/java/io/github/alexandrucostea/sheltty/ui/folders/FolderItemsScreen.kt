package io.github.alexandrucostea.sheltty.ui.folders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.widgets.FolderItem
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.CheckRow
import io.github.alexandrucostea.sheltty.ui.common.DoneButton
import io.github.alexandrucostea.sheltty.ui.common.EmptyMessage
import io.github.alexandrucostea.sheltty.ui.common.ErrorLine
import io.github.alexandrucostea.sheltty.ui.common.LabelAndDetail
import io.github.alexandrucostea.sheltty.ui.common.LoadingLine
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.SearchField
import io.github.alexandrucostea.sheltty.ui.common.userMessageText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme
import io.github.alexandrucostea.sheltty.ui.widgets.widgetTitleText

@Composable
fun FolderItemsScreen(
    folder: WidgetUiState.Folder?,
    choices: List<FolderItem>,
    error: UserMessage?,
    chrome: ScreenChrome,
    onToggleItem: (String) -> Unit,
    onDone: () -> Unit
) {
    // Frozen at open: an unnamed folder is titled after its items, and a new title could move
    // the rows. The key reads it again once a folder that was still loading arrives.
    val title = folder?.let { widgetTitleText(it.title) }.orEmpty()
    val titleAtOpen = rememberSaveable(folder != null) { title }
    ScreenFrame(
        chrome = chrome,
        title = titleAtOpen.ifEmpty { stringResource(R.string.folder_screen_title_empty) },
        subtitle = {
            if (folder != null) {
                MutedText(stringResource(R.string.folder_items_picked, folder.items.size))
            }
        },
        footer = { DoneButton(onDone = onDone) }
    ) {
        if (error != null) ErrorLine(userMessageText(error))
        when {
            folder == null -> EmptyMessage(
                stringResource(R.string.folder_screen_empty),
                Modifier.weight(1f).fillMaxWidth()
            )
            choices.isEmpty() -> LoadingLine()
            else -> FolderChoiceList(folder, choices, onToggleItem)
        }
    }
}

@Composable
private fun ColumnScope.FolderChoiceList(
    folder: WidgetUiState.Folder,
    choices: List<FolderItem>,
    onToggleItem: (String) -> Unit
) {
    // Ordered by what was picked at open, so no row moves while ticking.
    val pickedAtOpen = rememberSaveable(folder.index) { ArrayList(folder.items.map { it.id }) }
    var filter by rememberSaveable(folder.index) { mutableStateOf("") }
    val picked = folder.items.map { it.id }.toSet()
    val order = pickedAtOpen.withIndex().associate { (position, id) -> id to position }
    val trimmed = filter.trim()
    // The choices arrive sorted by name, which a stable sort keeps for the rest.
    val visible = choices
        .filter {
            trimmed.isEmpty() ||
                it.label.contains(trimmed, ignoreCase = true) ||
                it.secondaryLabel.orEmpty().contains(trimmed, ignoreCase = true)
        }
        .sortedBy { order[it.id] ?: Int.MAX_VALUE }

    SearchField(
        query = filter,
        onQueryChange = { filter = it },
        hint = stringResource(R.string.folder_items_filter_hint),
        label = stringResource(R.string.folder_items_filter_label)
    )
    Spacer(Modifier.height(LauncherTheme.spacing.sm))
    if (visible.isEmpty()) {
        EmptyMessage(stringResource(R.string.no_matches), Modifier.weight(1f).fillMaxWidth())
        return
    }
    LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LauncherTheme.spacing.xs)
    ) {
        items(visible, key = { it.id }) { choice ->
            val checked = choice.id in picked
            CheckRow(checked = checked, role = Role.Checkbox, onToggle = {
                onToggleItem(choice.id)
            }) {
                LabelAndDetail(
                    label = choice.label,
                    detail = choice.secondaryLabel,
                    labelStyle = if (checked) {
                        LauncherTheme.type.bodyBold
                    } else {
                        LauncherTheme.type.body
                    }
                )
            }
        }
    }
}
