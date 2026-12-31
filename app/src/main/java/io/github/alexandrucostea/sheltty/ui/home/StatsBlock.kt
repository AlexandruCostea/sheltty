package io.github.alexandrucostea.sheltty.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.core.FormattedStats
import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.MutedText
import io.github.alexandrucostea.sheltty.ui.common.isLargeFont
import io.github.alexandrucostea.sheltty.ui.crab.CrabSprite
import io.github.alexandrucostea.sheltty.ui.crab.crabContentDescription
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun StatsBlock(
    stats: FormattedStats?,
    sprite: Sprite?,
    crab: CrabState?,
    shell: String,
    onOpenCrab: () -> Unit
) {
    val spacing = LauncherTheme.spacing
    if (stats == null) {
        MutedText(stringResource(R.string.loading_stats))
        return
    }
    val largeFont = isLargeFont()
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val swatchCount = LauncherTheme.palette.swatchColors().size
        val stackVertically = sprite != null &&
            crab != null &&
            run {
                val sideBySideMinWidth = LauncherDimens.crabPixel * sprite.width.toInt() +
                    spacing.lg +
                    LauncherDimens.swatchWidth * swatchCount +
                    spacing.xs * (swatchCount - 1)
                maxWidth < sideBySideMinWidth ||
                    (largeFont && maxWidth <= LauncherDimens.statsColumnWidth)
            }
        val crabButton: @Composable () -> Unit = {
            if (sprite != null && crab != null) {
                CrabButton(sprite = sprite, crab = crab, shell = shell, onOpenCrab = onOpenCrab)
            }
        }
        if (stackVertically) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                crabButton()
                StatsDetails(stats = stats)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                verticalAlignment = Alignment.Top
            ) {
                crabButton()
                StatsDetails(stats = stats, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CrabButton(sprite: Sprite, crab: CrabState, shell: String, onOpenCrab: () -> Unit) {
    Box(
        modifier = Modifier
            .defaultMinSize(
                minWidth = LauncherDimens.touchTarget,
                minHeight = LauncherDimens.touchTarget
            )
            .clickable(
                onClickLabel = stringResource(R.string.crab_open_action),
                role = Role.Button,
                onClick = onOpenCrab
            ),
        contentAlignment = Alignment.Center
    ) {
        CrabSprite(
            sprite = sprite,
            pixelSize = LauncherDimens.crabPixel,
            contentDescription = crabContentDescription(shell, crab)
        )
    }
}
