package io.github.alexandrucostea.sheltty.ui.prompt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.MatchedCommand
import io.github.alexandrucostea.sheltty.state.prompt.PromptCommand
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.SingleLineText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun CommandResultRow(command: MatchedCommand, selected: Boolean, onClick: () -> Unit) {
    val palette = LauncherTheme.palette
    val type = LauncherTheme.type
    val label = buildAnnotatedString {
        withStyle(SpanStyle(color = palette.accent2)) { append(":") }
        append(
            highlightMatches(
                text = command.nameWithoutColon,
                matchedCharIndices = command.matchedCharIndices,
                baseColor = palette.accent2,
                matchColor = palette.accent
            )
        )
    }
    ResultRow(
        selected = selected,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick)
    ) {
        Text(
            text = label,
            style = type.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        val description = PromptCommand.findByName(command.nameWithoutColon)?.let {
            descriptionOf(it)
        }
        val trailing = if (selected) stringResource(R.string.search_enter_hint) else description
        if (trailing != null) {
            SingleLineText(
                text = trailing,
                style = type.label,
                color = palette.muted,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = LauncherDimens.commandDescriptionMaxWidth)
            )
        }
    }
}

@Composable
private fun descriptionOf(command: PromptCommand): String = stringResource(
    when (command) {
        PromptCommand.Crab -> R.string.command_desc_crab
        PromptCommand.Shortcuts -> R.string.command_desc_shortcuts
        PromptCommand.Reload -> R.string.command_desc_reload
        PromptCommand.Theme -> R.string.command_desc_theme
        PromptCommand.Widgets -> R.string.command_desc_widgets
        PromptCommand.Settings -> R.string.command_desc_settings
        PromptCommand.Config -> R.string.command_desc_config
        PromptCommand.About -> R.string.command_desc_about
        PromptCommand.Privacy -> R.string.about_privacy
    }
)
