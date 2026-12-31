package io.github.alexandrucostea.sheltty.data.usage

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val HOME_LABEL = "Home"

/** Just past the 10 days of daily files that Android keeps. */
private const val HISTORY_DAYS = 11L

data class LabeledAppUsage(
    val packageName: String,
    val label: String,
    val durationMs: Long,
    val visits: Int
)

data class LabeledScreenTimeDay(
    val date: LocalDate,
    val totalMs: Long,
    val changeFromDayBeforeMs: Long?,
    val unlocks: Int,
    val appsByDuration: List<LabeledAppUsage>
)

class ScreenTimeRepository(
    private val source: UsageSource,
    private val labels: suspend () -> Map<String, String>,
    private val clock: Clock,
    private val ownPackage: String,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    fun hasAccess(): Boolean = source.hasAccess()

    fun openAccessSettings(): Boolean = source.openAccessSettings()

    suspend fun readTodayIfAllowed(): LabeledScreenTimeDay? = withContext(dispatcher) {
        if (!source.hasAccess()) return@withContext null
        // Read once, so the events asked for and the days made from them share one zone.
        val zone = clock.zone
        toLabeledView(
            ScreenTimeCalculator.summarizeToday(eventsSinceMidnightDaysAgo(1, zone), clock, zone),
            labels()
        )
    }

    suspend fun readDaysIfAllowed(): List<LabeledScreenTimeDay>? = withContext(dispatcher) {
        if (!source.hasAccess()) return@withContext null
        val zone = clock.zone
        val days = ScreenTimeCalculator.summarizeDays(
            eventsSinceMidnightDaysAgo(HISTORY_DAYS, zone),
            clock,
            zone
        )
        val names = labels()
        days.map { toLabeledView(it, names) }
    }

    private fun toLabeledView(day: ScreenTimeDay, names: Map<String, String>) =
        LabeledScreenTimeDay(
            day.date,
            day.totalMs,
            day.changeFromDayBeforeMs,
            day.unlocks,
            withLabels(day.appsByDuration, names)
        )

    private fun eventsSinceMidnightDaysAgo(days: Long, zone: ZoneId): List<UsageEvent> {
        val from = clock.instant().atZone(zone).toLocalDate().minusDays(days).startMs(zone)
        return source.events(from, clock.millis())
    }

    private fun withLabels(
        usages: List<AppUsage>,
        names: Map<String, String>
    ): List<LabeledAppUsage> = usages.map {
        val label = if (it.packageName == ownPackage) {
            HOME_LABEL
        } else {
            names[it.packageName] ?: it.packageName
        }
        LabeledAppUsage(it.packageName, label, it.durationMs, it.visits)
    }
}
