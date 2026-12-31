package io.github.alexandrucostea.sheltty.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.settings.SettingsUiState
import io.github.alexandrucostea.sheltty.ui.common.DoneButton
import io.github.alexandrucostea.sheltty.ui.common.ErrorLine
import io.github.alexandrucostea.sheltty.ui.common.FrameButton
import io.github.alexandrucostea.sheltty.ui.common.LinkRow
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.ScrollingColumn
import io.github.alexandrucostea.sheltty.ui.common.SectionHeader
import io.github.alexandrucostea.sheltty.ui.common.SwitchRow
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.userMessageText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    chrome: ScreenChrome,
    onKeepSystemBarChange: (Boolean) -> Unit,
    onUnhideApp: (id: String) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenDefaultHomeApp: () -> Unit,
    onOpenAbout: () -> Unit,
    onDone: () -> Unit
) {
    val spacing = LauncherTheme.spacing
    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.settings_title),
        subtitle = { MutedText(stringResource(R.string.settings_subtitle)) },
        footer = { DoneButton(onDone = onDone) }
    ) {
        ScrollingColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            if (uiState.error != null) ErrorLine(userMessageText(uiState.error))

            SectionHeader(stringResource(R.string.settings_section_status))
            SwitchRow(
                label = stringResource(R.string.settings_keep_bar),
                on = uiState.keepSystemBar,
                onToggle = onKeepSystemBarChange
            )

            SectionHeader(stringResource(R.string.settings_section_hidden))
            if (uiState.hiddenApps.isEmpty()) {
                MutedText(stringResource(R.string.settings_hidden_none))
            }
            uiState.hiddenApps.forEach { app ->
                TouchRow {
                    Text(
                        text = app.label,
                        style = LauncherTheme.type.body,
                        modifier = Modifier.weight(1f)
                    )
                    FrameButton(
                        text = stringResource(R.string.settings_unhide),
                        description = stringResource(
                            R.string.settings_unhide_description,
                            app.label
                        ),
                        onClick = { onUnhideApp(app.id) }
                    )
                }
            }

            SectionHeader(stringResource(R.string.settings_section_links))
            SystemLinkRow(
                stringResource(R.string.settings_link_usage),
                onOpenUsageAccess
            )
            SystemLinkRow(
                stringResource(R.string.settings_link_display),
                onOpenDisplaySettings
            )
            SystemLinkRow(
                stringResource(R.string.settings_link_home),
                onOpenDefaultHomeApp
            )

            SectionHeader(stringResource(R.string.settings_section_about))
            LinkRow(stringResource(R.string.settings_link_about), onOpenAbout)
        }
    }
}

@Composable
private fun SystemLinkRow(label: String, onOpen: () -> Unit) {
    LinkRow(label, onOpen, stringResource(R.string.settings_link_description, label))
}
