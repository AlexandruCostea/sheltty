package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.data.system.MINUTE_MS

private const val MINUTES_PER_HOUR = 60L

data class HoursMinutes(val hours: Long, val minutes: Long)

fun toHoursAndMinutes(ms: Long): HoursMinutes {
    val minutes = ms / MINUTE_MS
    return HoursMinutes(minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
}
