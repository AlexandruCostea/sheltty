package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.data.system.NetworkKind
import io.github.alexandrucostea.sheltty.data.system.StatusBarValues
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun StatusBarRow(status: StatusBarValues?) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    val dateFormat = shortDateFormatter()
    // Equal-weight side slots keep the middle centred whatever the length of their texts.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = LauncherDimens.statusBarHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SideSlot(status?.let { networkText(it.network) }, Alignment.CenterStart, TextAlign.Start)
        Box(
            modifier = Modifier.padding(horizontal = spacing.xs),
            contentAlignment = Alignment.Center
        ) {
            if (status != null) {
                val center = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = palette.foreground,
                            fontWeight = FontWeight.Bold
                        )
                    ) { append(status.time) }
                    withStyle(SpanStyle(color = palette.muted)) {
                        append(SEPARATOR)
                        append(dateFormat.format(status.date))
                    }
                }
                Text(
                    text = center,
                    style = type.label,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        SideSlot(status?.let { batteryText(it) }, Alignment.CenterEnd, TextAlign.End)
    }
}

@Composable
private fun networkText(network: NetworkKind): String = stringResource(
    when (network) {
        NetworkKind.WIFI -> R.string.status_network_wifi
        NetworkKind.MOBILE -> R.string.status_network_mobile
        NetworkKind.ETHERNET -> R.string.status_network_ethernet
        NetworkKind.OFFLINE -> R.string.status_network_offline
    }
)

// The percent goes in as text, so its digits stay the same in every language.
@Composable
private fun batteryText(status: StatusBarValues): String = stringResource(
    if (status.charging) R.string.status_battery_charging else R.string.status_battery,
    status.batteryPercent.toString()
)

@Composable
private fun RowScope.SideSlot(text: String?, alignment: Alignment, textAlign: TextAlign) {
    Box(modifier = Modifier.weight(1f), contentAlignment = alignment) {
        if (text != null) {
            SingleLineText(
                text = text,
                style = LauncherTheme.type.label,
                color = LauncherTheme.palette.muted,
                textAlign = textAlign
            )
        }
    }
}
