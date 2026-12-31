package io.github.alexandrucostea.sheltty.data.system

import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.merge

data class StatusBarValues(
    val time: String,
    val date: LocalDate,
    val network: NetworkKind,
    val batteryPercent: Int,
    val charging: Boolean
)

class StatusRepository(
    private val source: SystemSource,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    val status: Flow<StatusBarValues> = combine(
        merge(tickEvery(REFRESH_PERIOD_MS), tickEveryMinute(clock)),
        source.battery,
        source.network
    ) { _, battery, network -> readStatusBarValues(battery, network) }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    private fun readStatusBarValues(
        battery: BatteryReading,
        network: NetworkKind
    ): StatusBarValues {
        val now = clock.instant().atZone(clock.zone)
        // Numbers only, which these patterns write the same way in every language.
        val pattern = if (source.is24Hour()) "HH:mm" else "h:mm"
        return StatusBarValues(
            time = DateTimeFormatter.ofPattern(pattern, Locale.ROOT).format(now),
            date = now.toLocalDate(),
            network = network,
            batteryPercent = battery.percent,
            charging = battery.charging
        )
    }
}
