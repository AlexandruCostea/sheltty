package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.UserMessage

@Composable
fun userMessageText(message: UserMessage): String = when (message) {
    is UserMessage.CouldNotOpen -> stringResource(R.string.could_not_open, message.label)
    UserMessage.CouldNotOpenSettings -> stringResource(R.string.settings_open_failed)
    UserMessage.CouldNotOpenFilePicker -> stringResource(R.string.picker_open_failed)
    UserMessage.CouldNotOpenLink -> stringResource(R.string.about_source_failed)
    UserMessage.CouldNotOpenWidgetSetup -> stringResource(R.string.widget_reconfigure_failed)
    UserMessage.WidgetAdded -> stringResource(R.string.widget_add_saved)
    is UserMessage.CouldNotAddWidget -> stringResource(
        R.string.widget_add_failed,
        when {
            message.reason == null -> stringResource(R.string.widget_add_no_id)
            message.configLine != null ->
                stringResource(
                    R.string.config_error_line,
                    message.configLine,
                    message.reason
                )
            else -> message.reason
        }
    )
    is UserMessage.Pinned -> stringResource(R.string.pinned, message.label)
    is UserMessage.ShortcutEnabled -> stringResource(R.string.shortcut_enabled, message.label)
    is UserMessage.ThemeChanged -> stringResource(R.string.theme_changed, message.name)
    UserMessage.ConfigExported -> stringResource(R.string.config_exported)
    UserMessage.ConfigImported -> stringResource(R.string.config_imported)
    UserMessage.ConfigReloaded -> stringResource(R.string.config_reloaded)
    is UserMessage.ConfigProblem -> configProblemText(message.line, message.reason)
    is UserMessage.AddedToList -> stringResource(
        R.string.added_to_list,
        message.customTitle ?: stringResource(R.string.widget_name_list)
    )
    is UserMessage.UnknownCommand -> stringResource(R.string.unknown_command, message.name)
    UserMessage.CouldNotReadList -> stringResource(R.string.list_read_failed)
    UserMessage.CouldNotWriteList -> stringResource(R.string.list_write_failed)
    is UserMessage.UnknownTheme -> stringResource(R.string.theme_unknown, message.name)
    is UserMessage.CouldNotRead ->
        stringResource(R.string.could_not_read, message.reason.toString())
    is UserMessage.Details -> message.untranslatedText
}
