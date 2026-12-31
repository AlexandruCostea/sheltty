package io.github.alexandrucostea.sheltty.ui.shortcuts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutAppGroup
import io.github.alexandrucostea.sheltty.ui.common.CancelButton
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.OpenGlyph
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.ShortcutPermissionWarning
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.footerButtonWidth
import io.github.alexandrucostea.sheltty.ui.common.nameAndNote
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun AppShortcutAppPicker(
    chrome: ScreenChrome,
    hasHostPermission: Boolean,
    query: String,
    apps: List<ShortcutAppGroup>,
    loading: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectApp: (ShortcutAppGroup) -> Unit,
    onCancel: () -> Unit
) {
    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.shortcuts_app_picker_title),
        subtitle = { MutedText(stringResource(R.string.shortcuts_app_picker_subtitle)) },
        footer = {
            CancelButton(
                onClick = onCancel,
                modifier = footerButtonWidth()
            )
        }
    ) {
        if (!hasHostPermission) {
            ShortcutPermissionWarning(Modifier.padding(bottom = LauncherTheme.spacing.sm))
        }
        PickerList(
            query = query,
            onQueryChange = onQueryChange,
            searchHint = stringResource(R.string.shortcuts_app_search_hint),
            emptyText = stringResource(
                if (query.isBlank()) {
                    R.string.shortcuts_app_picker_empty
                } else {
                    R.string.shortcuts_app_picker_no_matches
                }
            ),
            entries = apps,
            keyOf = { it.packageName },
            loading = loading
        ) { app ->
            AppPickerRow(app = app, onClick = { onSelectApp(app) })
        }
    }
}

@Composable
private fun AppPickerRow(app: ShortcutAppGroup, onClick: () -> Unit) {
    val type = LauncherTheme.type
    TouchRow(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = LauncherTheme.spacing.sm)
    ) {
        Text(
            text = nameAndNote(
                app.appLabel,
                stringResource(R.string.group_count, app.actionCount)
            ),
            style = type.body,
            color = LauncherTheme.palette.foreground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        OpenGlyph(color = LauncherTheme.palette.muted)
    }
}
