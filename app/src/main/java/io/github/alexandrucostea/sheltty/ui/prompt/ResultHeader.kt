package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.ui.common.SEPARATOR
import io.github.alexandrucostea.sheltty.ui.common.SectionLabel
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun ResultHeader(text: String) {
    val spacing = LauncherTheme.spacing
    SectionLabel(
        text = text,
        modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs)
    )
}

@Composable
internal fun sectionTitleOrNull(
    @StringRes title: Int,
    entries: List<MatchedEntry>,
    commandCount: Int
): String? {
    val appCount = entries.count { it.kind == SearchEntryKind.APP }
    val counts = nonZeroCountsText(appCount, entries.size - appCount, commandCount) ?: return null
    return stringResource(title) + SEPARATOR + counts
}

@Composable
internal fun nonZeroCountsText(appCount: Int, shortcutCount: Int, commandCount: Int): String? {
    val parts = buildList {
        if (appCount > 0) {
            add(pluralStringResource(R.plurals.search_apps_count, appCount, appCount))
        }
        if (shortcutCount > 0) {
            add(
                pluralStringResource(
                    R.plurals.search_shortcuts_count,
                    shortcutCount,
                    shortcutCount
                )
            )
        }
        if (commandCount > 0) {
            add(pluralStringResource(R.plurals.search_commands_count, commandCount, commandCount))
        }
    }
    return parts.joinToString(SEPARATOR).ifEmpty { null }
}
