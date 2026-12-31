package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.AppUsageBar
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun UsageBar(usage: AppUsageBar) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val stack = isLargeFont()
    val name = usage.label
    val time = formatDuration(usage.durationMs)
    val visits = usage.visits
    val metrics = time + SEPARATOR + stringResource(R.string.usage_bar_accesses, visits)
    val visitsDescription = pluralStringResource(
        R.plurals.usage_bar_accesses_description,
        visits,
        visits
    )
    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(vertical = spacing.xs)
        .clearAndSetSemantics { contentDescription = "$name, $time, $visitsDescription" }

    val nameText: @Composable (Modifier) -> Unit = { textModifier ->
        SingleLineText(text = name, style = type.body, modifier = textModifier)
    }
    val metricsText: @Composable () -> Unit = {
        Text(text = metrics, style = type.body, color = palette.muted, maxLines = 1)
    }
    val bar: @Composable (Modifier) -> Unit = { barModifier ->
        Box(modifier = barModifier) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(usage.fractionOfTopApp)
                    .height(LauncherDimens.usageBarHeight)
                    .background(palette.accent)
            )
        }
    }

    if (stack) {
        Column(modifier = rowModifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                nameText(Modifier.weight(1f))
                metricsText()
            }
            bar(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            nameText(Modifier.width(LauncherDimens.usageNameWidth))
            bar(Modifier.weight(1f))
            metricsText()
        }
    }
}
