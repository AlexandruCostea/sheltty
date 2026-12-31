package io.github.alexandrucostea.sheltty.ui.themes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.data.themes.ThemeEntry
import io.github.alexandrucostea.sheltty.state.themes.ThemePickerUiState
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.theme.LauncherPalette
import io.github.alexandrucostea.sheltty.theme.toLauncherPalette
import io.github.alexandrucostea.sheltty.ui.common.ColorStrip
import io.github.alexandrucostea.sheltty.ui.common.DoneButton
import io.github.alexandrucostea.sheltty.ui.common.ErrorLine
import io.github.alexandrucostea.sheltty.ui.common.LoadingLine
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.ScrollingColumn
import io.github.alexandrucostea.sheltty.ui.common.SingleLineText
import io.github.alexandrucostea.sheltty.ui.common.StackAtLargeFont
import io.github.alexandrucostea.sheltty.ui.common.frame
import io.github.alexandrucostea.sheltty.ui.common.selectedBackground
import io.github.alexandrucostea.sheltty.ui.common.userMessageText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ThemePickerScreen(
    uiState: ThemePickerUiState,
    chrome: ScreenChrome,
    onSelectTheme: (name: String) -> Unit,
    onDone: () -> Unit
) {
    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.theme_title),
        subtitle = { MutedText(stringResource(R.string.theme_subtitle)) },
        footer = { DoneButton(onDone = onDone) }
    ) {
        ScrollingColumn {
            if (uiState.error != null) {
                ErrorLine(
                    userMessageText(uiState.error),
                    Modifier.padding(bottom = LauncherTheme.spacing.sm)
                )
            }
            if (uiState.themes.isEmpty()) {
                LoadingLine()
            } else {
                for (entry in uiState.themes) {
                    ThemeSwatchRow(
                        entry = entry,
                        active = entry.name == uiState.activeName,
                        onSelect = { onSelectTheme(entry.name) }
                    )
                    RowDivider()
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchRow(entry: ThemeEntry, active: Boolean, onSelect: () -> Unit) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val swatchPalette = entry.theme.toLauncherPalette()
    val flavor = themeFlavorLabel(entry.name)
    val rowModifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = LauncherDimens.touchTarget)
        .selectedBackground(active)
        .selectable(selected = active, role = Role.RadioButton, onClick = onSelect)
        .padding(horizontal = spacing.sm, vertical = spacing.sm)
    val marker: @Composable () -> Unit = {
        Text(
            text = stringResource(
                if (active) R.string.active_marker else R.string.theme_inactive_marker
            ),
            style = type.bodyBold,
            color = palette.accent
        )
    }
    val nameAndFlavor: @Composable (Modifier) -> Unit = { modifier ->
        ThemeNameAndFlavor(
            name = entry.name,
            flavor = flavor,
            active = active,
            modifier = modifier
        )
    }
    StackAtLargeFont(modifier = rowModifier) { stacked, rowWeight ->
        if (stacked) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                marker()
                nameAndFlavor(rowWeight)
            }
        } else {
            marker()
            nameAndFlavor(rowWeight)
        }
        ThemeChipStrip(swatchPalette = swatchPalette)
    }
}

@Composable
private fun ThemeNameAndFlavor(
    name: String,
    flavor: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        SingleLineText(
            text = name,
            style = if (active) type.bodyBold else type.body,
            color = palette.foreground
        )
        SingleLineText(text = flavor, style = type.label, color = palette.muted)
    }
}

@Composable
private fun ThemeChipStrip(swatchPalette: LauncherPalette) {
    ColorStrip(
        colors = listOf(
            swatchPalette.surface,
            swatchPalette.foreground,
            swatchPalette.accent,
            swatchPalette.accent2,
            swatchPalette.good,
            swatchPalette.warning,
            swatchPalette.critical,
            swatchPalette.muted
        ),
        width = LauncherDimens.themeChipWidth,
        height = LauncherDimens.themeChipHeight,
        modifier = Modifier.frame()
    )
}

@Composable
private fun themeFlavorLabel(name: String): String = when (name) {
    "gruvbox" -> stringResource(R.string.theme_flavor_gruvbox)
    "everforest" -> stringResource(R.string.theme_flavor_everforest)
    "kanagawa-dragon" -> stringResource(R.string.theme_flavor_kanagawa)
    "espresso" -> stringResource(R.string.theme_flavor_espresso)
    "matte-black" -> stringResource(R.string.theme_flavor_matte_black)
    "rose-pine" -> stringResource(R.string.theme_flavor_rose_pine)
    else -> stringResource(R.string.theme_flavor_bundled)
}
