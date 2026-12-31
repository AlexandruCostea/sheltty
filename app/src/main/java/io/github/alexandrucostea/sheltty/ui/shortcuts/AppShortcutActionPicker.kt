package io.github.alexandrucostea.sheltty.ui.shortcuts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.state.shortcuts.AppActionOption
import io.github.alexandrucostea.sheltty.ui.common.CancelButton
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.LabelAndDetail
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.footerButtonWidth
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun AppShortcutActionPicker(
    chrome: ScreenChrome,
    appLabel: String,
    query: String,
    showSearch: Boolean,
    actions: List<AppActionOption>,
    onQueryChange: (String) -> Unit,
    onEnable: (AppActionOption.Published) -> Unit,
    onLaunchCreator: (ShortcutConfigActivity) -> Unit,
    onBack: () -> Unit,
    onCancel: () -> Unit
) {
    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.shortcuts_action_picker_title, appLabel),
        subtitle = { MutedText(stringResource(R.string.shortcuts_action_picker_subtitle)) },
        footer = {
            FrameButton(
                text = stringResource(R.string.shortcuts_picker_back),
                onClick = onBack,
                modifier = footerButtonWidth()
            )
            CancelButton(
                onClick = onCancel,
                modifier = footerButtonWidth()
            )
        }
    ) {
        PickerList(
            query = query,
            onQueryChange = onQueryChange,
            searchHint = stringResource(R.string.shortcuts_action_search_hint),
            emptyText = stringResource(
                if (query.isBlank()) {
                    R.string.shortcuts_action_picker_empty
                } else {
                    R.string.no_matches
                }
            ),
            entries = actions,
            keyOf = { it.key },
            showSearch = showSearch
        ) { action ->
            AppActionOptionRow(
                action = action,
                onEnable = onEnable,
                onLaunchCreator = onLaunchCreator
            )
        }
    }
}

@Composable
private fun AppActionOptionRow(
    action: AppActionOption,
    onEnable: (AppActionOption.Published) -> Unit,
    onLaunchCreator: (ShortcutConfigActivity) -> Unit
) {
    val palette = LauncherTheme.palette
    val enabled = action is AppActionOption.Published && action.enabled
    val badgeText = when (action) {
        is AppActionOption.Published ->
            if (action.enabled) stringResource(R.string.shortcuts_action_enabled) else null
        is AppActionOption.Creator -> stringResource(R.string.shortcuts_action_create)
    }
    val clickModifier = if (enabled) {
        Modifier
    } else {
        Modifier.clickable(role = Role.Button) {
            when (action) {
                is AppActionOption.Published -> onEnable(action)
                is AppActionOption.Creator -> onLaunchCreator(action.activity)
            }
        }
    }
    TouchRow(modifier = clickModifier.padding(vertical = LauncherTheme.spacing.sm)) {
        LabelAndDetail(
            label = action.label,
            detail = badgeText,
            labelColor = if (enabled) palette.muted else palette.foreground,
            detailColor = when (action) {
                is AppActionOption.Published -> palette.good
                is AppActionOption.Creator -> palette.accent
            },
            labelMaxLines = 2
        )
    }
}
