package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.ui.common.AppShortcutCount
import io.github.alexandrucostea.sheltty.ui.common.LabelAndDetail
import io.github.alexandrucostea.sheltty.ui.common.clickOrHold
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun EntryResultRow(
    entry: MatchedEntry,
    shortcutCount: Int,
    onHold: () -> Unit,
    shortcutAppLabel: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LauncherTheme.palette
    val secondaryColor = if (selected) palette.foreground else palette.muted
    val clickModifier = if (entry.kind == SearchEntryKind.APP) {
        Modifier.clickOrHold(onClick, onHold)
    } else {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    }
    ResultRow(selected = selected, modifier = clickModifier) {
        LabelAndDetail(
            label = highlightMatches(
                text = entry.label,
                matchedCharIndices = entry.matchedCharIndices,
                baseColor = palette.foreground,
                matchColor = palette.accent
            ),
            detail = shortcutAppLabel,
            detailColor = secondaryColor,
            labelMaxLines = 2
        )
        if (shortcutCount > 0) AppShortcutCount(shortcutCount)
        if (selected) {
            Text(
                text = stringResource(R.string.search_enter_hint),
                style = LauncherTheme.type.label,
                color = secondaryColor,
                maxLines = 1
            )
        }
    }
}
