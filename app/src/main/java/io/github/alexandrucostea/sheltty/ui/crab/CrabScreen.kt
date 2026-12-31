package io.github.alexandrucostea.sheltty.ui.crab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.CrabMood
import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.state.home.HomeUiState
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.DoneButton
import io.github.alexandrucostea.sheltty.ui.common.LoadingLine
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.RowDivider
import io.github.alexandrucostea.sheltty.ui.common.SEPARATOR
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.ScrollingColumn
import io.github.alexandrucostea.sheltty.ui.common.SectionLabel
import io.github.alexandrucostea.sheltty.ui.common.TitledFrame
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.nameAndNote
import io.github.alexandrucostea.sheltty.ui.common.selectedBackground
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun CrabScreen(uiState: HomeUiState, chrome: ScreenChrome, onDone: () -> Unit) {
    val spacing = LauncherTheme.spacing
    val shell = uiState.theme?.style?.shell.orEmpty()
    val crab = uiState.stats?.crab ?: CrabState(CrabMood.IDLE, barnacles = false)

    ScreenFrame(
        chrome = chrome,
        title = stringResource(R.string.crab_title),
        subtitle = { MutedText(stringResource(R.string.crab_subtitle)) },
        footer = { DoneButton(onDone = onDone) }
    ) {
        ScrollingColumn {
            CurrentCrabFrame(
                shell = shell,
                crab = crab,
                sprite = uiState.sprite ?: uiState.crabCatalog[crab]
            )
            Spacer(Modifier.height(spacing.lg))
            SectionLabel(stringResource(R.string.crab_moods_header))
            Spacer(Modifier.height(spacing.sm))
            if (uiState.crabCatalog.isEmpty()) LoadingLine()
            for (mood in CrabMood.entries) {
                CrabCatalogRow(
                    sprite = uiState.crabCatalog[CrabState(mood, crab.barnacles)]
                        ?: uiState.crabCatalog[CrabState(mood, barnacles = false)],
                    name = moodLabel(mood),
                    trigger = moodTriggerLabel(mood),
                    active = crab.mood == mood
                )
                RowDivider()
            }
            SectionLabel(
                stringResource(R.string.crab_extras_header),
                Modifier.padding(top = spacing.lg, bottom = spacing.sm)
            )
            CrabCatalogRow(
                sprite = uiState.crabCatalog[CrabState(crab.mood, barnacles = true)],
                name = stringResource(R.string.mood_barnacles),
                trigger = stringResource(R.string.mood_barnacles_trigger),
                active = crab.barnacles
            )
            RowDivider()
        }
    }
}

@Composable
private fun CurrentCrabFrame(shell: String, crab: CrabState, sprite: Sprite?) {
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    TitledFrame(
        title = stringResource(R.string.crab_now_header, shellLabel(shell)),
        contentPadding = spacing.lg,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        if (sprite != null) {
            CrabSprite(
                sprite = sprite,
                pixelSize = LauncherDimens.crabPixelLarge,
                contentDescription = crabContentDescription(shell, crab)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = nameAndNote(moodLabel(crab.mood), SEPARATOR + moodTriggerLabel(crab.mood)),
                style = type.body,
                textAlign = TextAlign.Center
            )
            if (crab.barnacles) {
                val accent = LauncherTheme.palette.accent
                val plus = stringResource(R.string.plus_glyph)
                val barnacles = nameAndNote(
                    stringResource(R.string.mood_barnacles),
                    SEPARATOR + stringResource(R.string.mood_barnacles_trigger)
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = accent)) { append("$plus ") }
                        append(barnacles)
                    },
                    style = type.body,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CrabCatalogRow(sprite: Sprite?, name: String, trigger: String, active: Boolean) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    TouchRow(
        modifier = Modifier
            .selectedBackground(active)
            .padding(horizontal = spacing.sm, vertical = spacing.sm),
        gap = spacing.md
    ) {
        if (sprite != null) {
            CrabSprite(
                sprite = sprite,
                pixelSize = LauncherDimens.crabPixelSmall,
                contentDescription = null
            )
        }
        Text(
            text = nameAndNote(name, SEPARATOR + trigger),
            style = type.body,
            modifier = Modifier.weight(1f)
        )
        if (active) {
            Text(
                text = stringResource(R.string.crab_now_badge),
                style = type.labelBold,
                color = palette.accent,
                maxLines = 1
            )
        }
    }
}
