package io.github.alexandrucostea.sheltty.ui.lists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.EmptyMessage
import io.github.alexandrucostea.sheltty.ui.common.PagedScreen
import io.github.alexandrucostea.sheltty.ui.common.PromptField
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.SquareButton
import io.github.alexandrucostea.sheltty.ui.common.rememberReordering
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme
import io.github.alexandrucostea.sheltty.ui.widgets.ListHeader
import io.github.alexandrucostea.sheltty.ui.widgets.ListRow
import io.github.alexandrucostea.sheltty.ui.widgets.widgetTitleText

@Composable
fun ListScreen(
    initialKey: String,
    lists: List<WidgetUiState.ItemList>,
    focusAdd: Boolean,
    chrome: ScreenChrome,
    onConsumeFocusAdd: () -> Unit,
    onSelectPage: (key: String) -> Unit,
    onToggleItem: (key: String, line: UInt) -> Unit,
    onSwapItems: (key: String, firstLine: UInt, secondLine: UInt) -> Unit,
    onAddItem: (key: String, text: String) -> Unit,
    onClearDone: (key: String) -> Unit,
    onDone: () -> Unit
) {
    PagedScreen(
        items = lists,
        selectedIndex = lists.indexOfFirst { it.key == initialKey },
        keyOf = { "${it.key}:${it.index}" },
        titleOf = { widgetTitleText(it.title) },
        countOf = { it.openCount },
        emptyTitle = stringResource(R.string.list_screen_title_empty),
        emptyText = stringResource(R.string.list_screen_empty),
        subtitle = stringResource(
            if (lists.size > 1) {
                R.string.list_screen_subtitle
            } else {
                R.string.list_screen_subtitle_single
            }
        ),
        chrome = chrome,
        onSelectPage = { onSelectPage(it.key) },
        onDone = onDone
    ) { widget, active ->
        ListPage(
            widget = widget,
            focusAdd = focusAdd && active,
            onConsumeFocusAdd = onConsumeFocusAdd,
            onToggleItem = { line -> onToggleItem(widget.key, line) },
            onSwapItems = { first, second -> onSwapItems(widget.key, first, second) },
            onAddItem = { text -> onAddItem(widget.key, text) },
            onClearDone = { onClearDone(widget.key) }
        )
    }
}

@Composable
private fun ListPage(
    widget: WidgetUiState.ItemList,
    focusAdd: Boolean,
    onConsumeFocusAdd: () -> Unit,
    onToggleItem: (UInt) -> Unit,
    onSwapItems: (UInt, UInt) -> Unit,
    onAddItem: (String) -> Unit,
    onClearDone: () -> Unit
) {
    val reordering = rememberReordering(widget.canReorder, widget.key, widget.index)

    val focusRequester = remember(widget.key, widget.index) { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(focusAdd) {
        if (focusAdd) {
            focusRequester.requestFocus()
            keyboardController?.show()
            onConsumeFocusAdd()
        }
    }
    var draft by rememberSaveable(widget.key, widget.index) { mutableStateOf("") }
    val submitDraft = {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            onAddItem(text)
            draft = ""
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ListHeader(widget, reordering, onClearDone)
        if (widget.items.isEmpty() && widget.error == null) {
            EmptyMessage(
                stringResource(R.string.list_empty),
                Modifier.weight(1f).fillMaxWidth()
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                itemsIndexed(widget.items, key = { _, item -> item.line.toInt() }) { index, _ ->
                    ListRow(
                        items = widget.items,
                        index = index,
                        reordering = reordering.value,
                        onToggleItem = onToggleItem,
                        onSwapItems = onSwapItems
                    )
                    RowDivider()
                }
            }
        }
        Spacer(Modifier.height(LauncherTheme.spacing.sm))
        ListAddField(
            draft = draft,
            onDraftChange = { draft = it },
            onSubmit = submitDraft,
            focusRequester = focusRequester
        )
    }
}

@Composable
private fun ListAddField(
    draft: String,
    onDraftChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester
) {
    val addHint = stringResource(R.string.list_add_item)
    PromptField(
        value = draft,
        onValueChange = onDraftChange,
        placeholder = addHint,
        label = addHint,
        imeAction = ImeAction.Done,
        onImeAction = onSubmit,
        focusRequester = focusRequester,
        trailing = {
            SquareButton(
                glyph = stringResource(R.string.plus_glyph),
                description = addHint,
                enabled = draft.isNotBlank(),
                color = LauncherTheme.palette.accent,
                onClick = onSubmit
            )
        }
    )
}
