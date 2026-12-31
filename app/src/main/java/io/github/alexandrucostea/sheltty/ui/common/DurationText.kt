package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.toHoursAndMinutes

@Composable
internal fun formatDuration(milliseconds: Long): String {
    val time = toHoursAndMinutes(milliseconds)
    return if (time.hours > 0) {
        stringResource(R.string.duration_hours_minutes, time.hours, time.minutes)
    } else {
        stringResource(R.string.duration_minutes, time.minutes)
    }
}
