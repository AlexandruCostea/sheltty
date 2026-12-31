package io.github.alexandrucostea.sheltty.ui.shortcuts

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.alexandrucostea.sheltty.ui.common.EmptyMessage
import io.github.alexandrucostea.sheltty.ui.common.LoadingLine
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.SearchField
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun <T> ColumnScope.PickerList(
    query: String,
    onQueryChange: (String) -> Unit,
    searchHint: String,
    emptyText: String,
    entries: List<T>,
    keyOf: (T) -> Any,
    showSearch: Boolean = true,
    loading: Boolean = false,
    row: @Composable (T) -> Unit
) {
    if (showSearch) {
        SearchField(query, onQueryChange, hint = searchHint)
        Spacer(Modifier.height(LauncherTheme.spacing.sm))
    }
    val fill = Modifier.weight(1f).fillMaxWidth()
    when {
        loading -> LoadingLine(fill)
        entries.isEmpty() -> EmptyMessage(emptyText, fill)
        else -> LazyColumn(modifier = fill) {
            items(entries, key = keyOf) { entry ->
                row(entry)
                RowDivider()
            }
        }
    }
}
