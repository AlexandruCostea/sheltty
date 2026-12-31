package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.prompt.AppActionRow
import io.github.alexandrucostea.sheltty.state.prompt.AppActions
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun AppActionList(
    actions: AppActions,
    selectedIndex: Int,
    onRunAction: (AppActionRow) -> Unit
) {
    val spacing = LauncherTheme.spacing
    if (actions.appHasNoEnabledShortcuts) {
        ResultHeader(stringResource(R.string.search_app_empty, actions.appLabel))
    }
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        itemsIndexed(actions.rows) { index, row ->
            if (row == AppActionRow.MoreShortcuts || row == AppActionRow.AppInfo) {
                RowDivider(Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs))
            }
            AppActionRowItem(
                actions = actions,
                row = row,
                selected = index == selectedIndex,
                onClick = { onRunAction(row) }
            )
        }
    }
}

@Composable
private fun AppActionRowItem(
    actions: AppActions,
    row: AppActionRow,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LauncherTheme.palette
    val type = LauncherTheme.type
    val color = when {
        row == AppActionRow.Uninstall && !selected -> palette.critical
        row == AppActionRow.Hide && !selected -> palette.muted
        else -> palette.foreground
    }
    val isAppRow = row == AppActionRow.OpenApp
    val text = if (isAppRow) {
        actions.appLabel
    } else {
        appActionRowLabel(row, actions.appHasNoEnabledShortcuts)
    }
    ResultRow(
        selected = selected,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick)
    ) {
        Text(
            text = text,
            style = type.body,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = !isAppRow)
        )
        if (isAppRow) {
            val suffix = buildAnnotatedString {
                withStyle(SpanStyle(color = palette.accent, fontWeight = FontWeight.Bold)) {
                    append("*")
                }
                withStyle(SpanStyle(color = if (selected) palette.foreground else palette.muted)) {
                    append(" ")
                    append(stringResource(R.string.search_app_default_suffix))
                }
            }
            Text(text = suffix, style = type.body, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun appActionRowLabel(row: AppActionRow, appHasNoEnabledShortcuts: Boolean): String =
    when (row) {
        AppActionRow.OpenApp -> ""
        is AppActionRow.Shortcut -> row.label
        AppActionRow.MoreShortcuts -> stringResource(
            if (appHasNoEnabledShortcuts) R.string.search_app_add else R.string.search_app_other
        )
        AppActionRow.AppInfo -> stringResource(R.string.menu_app_info)
        AppActionRow.Uninstall -> stringResource(R.string.menu_uninstall)
        AppActionRow.Hide -> stringResource(R.string.menu_hide)
    }
