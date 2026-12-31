package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun totalAndUnlocksText(totalMs: Long, unlocks: Int, isToday: Boolean): AnnotatedString =
    nameAndNote(
        formatDuration(totalMs),
        " " + pluralStringResource(
            if (isToday) R.plurals.total_and_unlocks_today else R.plurals.total_and_unlocks_day,
            unlocks,
            unlocks
        )
    )

@Composable
internal fun ScreenTimeChangeLine(changeMs: Long, isToday: Boolean) {
    val palette = LauncherTheme.palette
    val (text, color) = when {
        changeMs < 0 -> stringResource(
            if (isToday) R.string.change_line_today_less else R.string.change_line_day_less,
            formatDuration(-changeMs)
        ) to palette.good
        changeMs > 0 -> stringResource(
            if (isToday) R.string.change_line_today_more else R.string.change_line_day_more,
            formatDuration(changeMs)
        ) to palette.warning
        else -> stringResource(
            if (isToday) R.string.change_line_today_same else R.string.change_line_day_same
        ) to palette.muted
    }
    Text(text = text, style = LauncherTheme.type.body, color = color)
}
