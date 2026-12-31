package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProvider
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorUiState
import io.github.alexandrucostea.sheltty.state.widgets.WidgetProviderFeature
import io.github.alexandrucostea.sheltty.state.widgets.features
import io.github.alexandrucostea.sheltty.ui.common.CancelButton
import io.github.alexandrucostea.sheltty.ui.common.EmptyMessage
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.SEPARATOR
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.SearchField
import io.github.alexandrucostea.sheltty.ui.common.SectionLabel
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.footerButtonWidth
import io.github.alexandrucostea.sheltty.ui.common.nameAndNote
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun WidgetPicker(
    uiState: WidgetEditorUiState,
    previews: WidgetPreviews,
    chrome: ScreenChrome,
    onQueryChange: (String) -> Unit,
    onAddBuiltIn: (WidgetKind) -> Unit,
    onAddApp: (provider: String) -> Unit,
    onCancel: () -> Unit
) {
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val found = uiState.groups.sumOf { it.providers.size }
    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.widgets_title_add),
        subtitle = { MutedText(pluralStringResource(R.plurals.picker_subtitle, found, found)) },
        footer = {
            CancelButton(
                description = stringResource(R.string.screen_back_to_list),
                onClick = onCancel,
                modifier = footerButtonWidth()
            )
        }
    ) {
        SearchField(
            query = uiState.query,
            onQueryChange = onQueryChange,
            hint = stringResource(R.string.picker_search_hint),
            label = stringResource(R.string.picker_search_label)
        )
        Spacer(Modifier.height(spacing.sm))
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (uiState.builtIns.isNotEmpty()) {
                item(key = "builtin_header") {
                    Text(
                        text = stringResource(R.string.picker_builtin_header),
                        style = type.bodyBold,
                        modifier = Modifier.padding(vertical = spacing.sm)
                    )
                }
                items(uiState.builtIns, key = { "builtin_" + it.name }) { kind ->
                    BuiltInRow(kind, onAdd = { onAddBuiltIn(kind) })
                    RowDivider()
                }
            }
            uiState.groups.forEach { group ->
                item(key = "group_" + group.appLabel) {
                    val count = stringResource(R.string.group_count, group.providers.size)
                    Text(
                        text = nameAndNote(group.appLabel, count),
                        style = type.bodyBold,
                        modifier = Modifier.padding(top = spacing.md, bottom = spacing.sm)
                    )
                }
                items(group.providers, key = { it.componentName }) { entry ->
                    ProviderRow(entry, previews, onAdd = { onAddApp(entry.componentName) })
                    RowDivider()
                }
            }
            if (uiState.builtIns.isEmpty() && uiState.groups.isEmpty()) {
                item(key = "empty") {
                    EmptyMessage(stringResource(R.string.no_matches), Modifier.fillParentMaxSize())
                }
            }
        }
        SectionLabel(
            stringResource(R.string.picker_note),
            Modifier.padding(top = spacing.sm)
        )
    }
}

@Composable
private fun BuiltInRow(kind: WidgetKind, onAdd: () -> Unit) {
    val note = when (kind) {
        WidgetKind.STATS -> R.string.picker_builtin_stats
        WidgetKind.SCREEN_TIME -> R.string.picker_builtin_usage
        WidgetKind.FOLDER -> R.string.picker_builtin_folder
        else -> R.string.picker_builtin_free
    }
    AddWidgetRow(
        name = stringResource(widgetKindNameResource(kind)),
        nameStyle = LauncherTheme.type.bodyBold,
        note = stringResource(note),
        onAdd = onAdd
    )
}

@Composable
private fun ProviderRow(entry: WidgetProvider, previews: WidgetPreviews, onAdd: () -> Unit) {
    val size = stringResource(R.string.picker_size, entry.defaultCols, entry.defaultRows)
    val features = entry.features().map {
        val word = if (it == WidgetProviderFeature.RESIZABLE) {
            R.string.picker_resizable
        } else {
            R.string.picker_has_setup
        }
        SEPARATOR + stringResource(word)
    }.joinToString("")
    AddWidgetRow(
        name = entry.label,
        nameStyle = LauncherTheme.type.body,
        note = size + features,
        onAdd = onAdd
    ) { WidgetPreview(entry, previews) }
}

@Composable
private fun AddWidgetRow(
    name: String,
    nameStyle: TextStyle,
    note: String,
    onAdd: () -> Unit,
    leading: @Composable () -> Unit = {}
) {
    TouchRow(modifier = Modifier.padding(vertical = LauncherTheme.spacing.sm)) {
        leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = nameStyle)
            SectionLabel(note)
        }
        FrameButton(
            text = stringResource(R.string.add_button),
            description = stringResource(R.string.picker_add_description, name),
            onClick = onAdd
        )
    }
}
