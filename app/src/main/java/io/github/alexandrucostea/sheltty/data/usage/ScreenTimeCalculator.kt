package io.github.alexandrucostea.sheltty.data.usage

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class AppUsage(val packageName: String, val durationMs: Long, val visits: Int)

data class ScreenTimeDay(
    val date: LocalDate,
    val totalMs: Long,
    val changeFromDayBeforeMs: Long?,
    val unlocks: Int,
    val appsByDuration: List<AppUsage>
)

internal fun LocalDate.startMs(zone: ZoneId): Long = atStartOfDay(zone).toInstant().toEpochMilli()

private data class UsageTotals(
    val totalMs: Long,
    val unlocks: Int,
    val appsByDuration: List<AppUsage>
)

object ScreenTimeCalculator {
    fun summarizeToday(events: List<UsageEvent>, clock: Clock, zone: ZoneId): ScreenTimeDay {
        val sortedEvents = events.sortedBy { it.timeMs }
        return summarizeTodayFromSessions(
            sortedEvents,
            ForegroundSessions.fromEvents(sortedEvents, clock.millis()),
            clock,
            zone
        )
    }

    fun summarizeDays(events: List<UsageEvent>, clock: Clock, zone: ZoneId): List<ScreenTimeDay> {
        val sortedEvents = events.sortedBy { it.timeMs }
        val sessions = ForegroundSessions.fromEvents(sortedEvents, clock.millis())
        val date = clock.instant().atZone(zone).toLocalDate()
        val past = generateSequence(firstFullyCoveredDay(sortedEvents, date, zone)) {
            it.plusDays(1)
        }
            .takeWhile { it < date }
            .map { day ->
                val next = day.plusDays(1).startMs(zone)
                day to usageBetween(sortedEvents, sessions, day.startMs(zone), next, next - 1)
            }
            .toList()
        return past.mapIndexed { i, (day, usage) ->
            val change = past.getOrNull(i - 1)?.let { usage.totalMs - it.second.totalMs }
            ScreenTimeDay(day, usage.totalMs, change, usage.unlocks, usage.appsByDuration)
        } + summarizeTodayFromSessions(sortedEvents, sessions, clock, zone)
    }

    private fun summarizeTodayFromSessions(
        sortedEvents: List<UsageEvent>,
        sessions: List<ForegroundSession>,
        clock: Clock,
        zone: ZoneId
    ): ScreenTimeDay {
        val now = clock.millis()
        val date = clock.instant().atZone(zone).toLocalDate()
        val midnight = date.startMs(zone)
        val yesterdayStartMs = date.minusDays(1).startMs(zone)
        val today = usageBetween(sortedEvents, sessions, midnight, now, now)
        val yesterdayByNowMs = ForegroundSessions.mergedDurationMs(
            sessions,
            yesterdayStartMs,
            yesterdayStartMs + (now - midnight)
        )
        return ScreenTimeDay(
            date,
            today.totalMs,
            today.totalMs - yesterdayByNowMs,
            today.unlocks,
            today.appsByDuration
        )
    }

    // [lastEventMs] is inclusive: an event at the next midnight belongs to the next day.
    private fun usageBetween(
        sortedEvents: List<UsageEvent>,
        sessions: List<ForegroundSession>,
        fromMs: Long,
        toMs: Long,
        lastEventMs: Long
    ): UsageTotals {
        val visits = AppVisitCounter.countVisitsPerApp(sortedEvents, fromMs, lastEventMs)
        val perApp = usagePerApp(sessions, visits, fromMs, toMs)
        return UsageTotals(
            totalMs = ForegroundSessions.mergedDurationMs(sessions, fromMs, toMs),
            unlocks = sortedEvents.count {
                it.type == UsageEventType.KEYGUARD_HIDDEN && it.timeMs in fromMs..lastEventMs
            },
            appsByDuration = perApp.sortedWith(
                compareByDescending<AppUsage> { it.durationMs }
                    .thenBy { it.packageName }
            )
        )
    }

    private fun firstFullyCoveredDay(
        sortedEvents: List<UsageEvent>,
        today: LocalDate,
        zone: ZoneId
    ): LocalDate {
        val earliest = sortedEvents.firstOrNull()?.timeMs ?: return today
        val date = Instant.ofEpochMilli(earliest).atZone(zone).toLocalDate()
        return if (date.startMs(zone) < earliest) date.plusDays(1) else date
    }

    private fun usagePerApp(
        sessions: List<ForegroundSession>,
        visitCounts: Map<String, Int>,
        fromMs: Long,
        toMs: Long
    ): List<AppUsage> = sessions
        .groupBy { it.packageName }
        .mapNotNull { (packageName, ofApp) ->
            val durationMs = ForegroundSessions.mergedDurationMs(ofApp, fromMs, toMs)
            if (durationMs >
                0L
            ) {
                AppUsage(packageName, durationMs, visitCounts[packageName] ?: 0)
            } else {
                null
            }
        }
}
