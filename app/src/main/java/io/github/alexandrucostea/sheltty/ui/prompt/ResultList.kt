package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.MatchedCommand
import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.state.prompt.AppActionRow
import io.github.alexandrucostea.sheltty.state.prompt.PromptState
import io.github.alexandrucostea.sheltty.ui.common.ShortcutPermissionWarning
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ResultList(
    prompt: PromptState,
    hasShortcutHostPermission: Boolean,
    shortcutAppLabels: Map<String, String>,
    shortcutCountByAppId: Map<String, Int>,
    onOpenEntry: (MatchedEntry) -> Unit,
    onRunCommand: (MatchedCommand) -> Unit,
    onHoldApp: (String) -> Unit,
    onRunAppAction: (AppActionRow) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val appActions = prompt.appActions
    // The layout follows the results, not the typed text, which runs ahead of them.
    val blank = prompt.resultsQuery.isBlank()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Bottom
    ) {
        if (!hasShortcutHostPermission) {
            ShortcutPermissionWarning(
                style = type.label,
                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs)
            )
        }
        if (appActions != null) {
            ResultHeader(stringResource(R.string.search_app_header, appActions.appLabel))
            AppActionList(
                actions = appActions,
                selectedIndex = prompt.selectedIndex,
                onRunAction = onRunAppAction
            )
            return@Column
        }
        if (!blank) {
            ResultHeader(
                nonZeroCountsText(prompt.appCount, prompt.shortcutCount, prompt.commandCount)
                    ?: stringResource(R.string.search_no_matches)
            )
        }
        ResultRows(
            prompt = prompt,
            blank = blank,
            shortcutAppLabels = shortcutAppLabels,
            shortcutCountByAppId = shortcutCountByAppId,
            onOpenEntry = onOpenEntry,
            onRunCommand = onRunCommand,
            onHoldApp = onHoldApp
        )
    }
}
