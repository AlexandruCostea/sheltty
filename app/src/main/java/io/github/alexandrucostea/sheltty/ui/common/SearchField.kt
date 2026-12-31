package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import io.github.alexandrucostea.sheltty.R

@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    label: String = hint
) {
    // A copy of its own, so typing never waits for the query to come back.
    var text by remember { mutableStateOf(query) }
    val sentQueries = remember { SentQueries() }
    LaunchedEffect(query) {
        if (!sentQueries.consumeReturned(query)) text = query
    }
    PromptField(
        value = text,
        onValueChange = {
            text = it
            sentQueries.add(it)
            onQueryChange(it)
        },
        placeholder = hint,
        label = label,
        glyph = stringResource(R.string.search_field_glyph),
        imeAction = ImeAction.Search
    )
}
