package io.github.alexandrucostea.sheltty.data.usage

import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.KEYGUARD_HIDDEN
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.PAUSED
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.RESUMED
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.SCREEN_OFF
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.SHUTDOWN
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.STARTUP
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenTimeCalculatorTest {
    private val min = 60_000L
    private val day = 24 * 60 * min
    private val midnight = 20_000L * day
    private val now = midnight + 10 * 60 * min
    private val clock = Clock.fixed(Instant.ofEpochMilli(now), ZoneOffset.UTC)

    private fun at(m: Long) = midnight + m * min

    private fun ev(pkg: String, type: UsageEventType, ms: Long, cls: String = "Main") =
        UsageEvent(pkg, type, ms, cls)

    private fun run(events: List<UsageEvent>) =
        ScreenTimeCalculator.summarizeToday(events, clock, ZoneOffset.UTC)

    @Test
    fun sumsSessionsPerAppAndTracksDistinctActivitiesSeparately() {
        val s = run(
            listOf(
                ev("", RESUMED, at(1)),
                ev("a", RESUMED, at(10), "Home"),
                ev("a", RESUMED, at(15), "Chat"),
                ev("a", PAUSED, at(20), "Home"),
                ev("a", PAUSED, at(40), "Chat"),
                ev("a", PAUSED, at(45), "Chat"),
                ev("b", PAUSED, at(5))
            )
        )
        assertEquals(30 * min, s.totalMs)
        assertEquals(listOf(AppUsage("a", 30 * min, 1)), s.appsByDuration)
    }

    @Test
    fun overlappingDifferentAppsMergeTotalWithoutDoubleCountingWallTime() {
        val s = run(
            listOf(
                ev("b", RESUMED, at(30)),
                ev("a", RESUMED, at(10)),
                ev("a", RESUMED, at(15)),
                ev("a", PAUSED, at(40)),
                ev("b", PAUSED, at(50))
            )
        )
        assertEquals(40 * min, s.totalMs)
        assertEquals(
            listOf(AppUsage("a", 30 * min, 1), AppUsage("b", 20 * min, 1)),
            s.appsByDuration
        )
    }

    @Test
    fun screenOffAndShutdownCloseOpenSessionsAndStartupDiscardsStaleOnes() {
        val s = run(
            listOf(
                ev("a", RESUMED, at(10)),
                ev("android", SCREEN_OFF, at(25)),
                ev("b", RESUMED, at(40)),
                ev("android", SHUTDOWN, at(50)),
                // A sudden crash leaves no PAUSED or SHUTDOWN before STARTUP.
                ev("c", RESUMED, at(60)),
                ev("android", STARTUP, at(120)),
                ev("d", RESUMED, at(130)),
                ev("d", PAUSED, at(140))
            )
        )
        assertEquals(35 * min, s.totalMs)
        assertEquals(
            listOf(
                AppUsage("a", 15 * min, 1),
                AppUsage("b", 10 * min, 1),
                AppUsage("d", 10 * min, 1)
            ),
            s.appsByDuration
        )
    }

    @Test
    fun sessionAcrossMidnightIsClipped() {
        val s = run(
            listOf(ev("a", RESUMED, midnight - 30 * min), ev("a", PAUSED, at(20)))
        )
        assertEquals(20 * min, s.totalMs)
        assertEquals(listOf(AppUsage("a", 20 * min, 1)), s.appsByDuration)
        // Yesterday's 23:30 is past the 10:00 cut-off, so nothing counts there.
        assertEquals(20 * min, s.changeFromDayBeforeMs)
    }

    @Test
    fun visitsCountRevisitsScreenOffAndMidnightCarryoverWithoutCountingIntraAppSwitches() {
        val s = run(
            listOf(
                ev("", RESUMED, midnight - 50 * min),
                ev("z", RESUMED, midnight - 40 * min),
                ev("android", SCREEN_OFF, midnight - 35 * min),
                ev("a", RESUMED, midnight - 20 * min, "Inbox"),
                ev("a", RESUMED, at(2), "Thread"),
                ev("a", PAUSED, at(5), "Inbox"),
                ev("a", PAUSED, at(10), "Thread"),
                ev("b", RESUMED, at(11)),
                ev("b", PAUSED, at(15)),
                ev("a", RESUMED, at(20)),
                ev("android", SCREEN_OFF, at(25)),
                ev("android", KEYGUARD_HIDDEN, at(29)),
                ev("a", RESUMED, at(30)),
                ev("a", PAUSED, at(35)),
                ev("a", RESUMED, now + 5 * min)
            )
        )
        // z closed before midnight, and the last event lies after now.
        assertEquals(
            listOf(AppUsage("a", 20 * min, 3), AppUsage("b", 4 * min, 1)),
            s.appsByDuration
        )
    }

    @Test
    fun sessionCarriedAcrossMidnightWithoutAnyTodayEventsStillCountsOneAccess() {
        val s = run(listOf(ev("a", RESUMED, midnight - 10 * min)))
        assertEquals(listOf(AppUsage("a", now - midnight, 1)), s.appsByDuration)
    }

    @Test
    fun sessionEntirelyYesterdayAddsNothingToday() {
        val s = run(
            listOf(ev("a", RESUMED, at(-24 * 60 + 60)), ev("a", PAUSED, at(-24 * 60 + 100)))
        )
        assertEquals(0L, s.totalMs)
        assertEquals(-40 * min, s.changeFromDayBeforeMs)
        assertEquals(emptyList<AppUsage>(), s.appsByDuration)
    }

    @Test
    fun unlocksCountOnlyToday() {
        val s = run(
            listOf(
                ev("android", KEYGUARD_HIDDEN, midnight - min),
                ev("android", KEYGUARD_HIDDEN, at(1)),
                ev("android", KEYGUARD_HIDDEN, at(2)),
                ev("android", KEYGUARD_HIDDEN, now + min)
            )
        )
        assertEquals(2, s.unlocks)
    }

    @Test
    fun changeVersusYesterdayCanBePositive() {
        val s = run(
            listOf(
                ev("a", RESUMED, at(-24 * 60 + 60)),
                ev("a", PAUSED, at(-24 * 60 + 70)),
                ev("a", RESUMED, at(0)),
                ev("a", PAUSED, at(30))
            )
        )
        assertEquals(30 * min, s.totalMs)
        assertEquals(20 * min, s.changeFromDayBeforeMs)
    }

    @Test
    fun yesterdayCountsOnlyUpToTheSameTimeOfDay() {
        val s = run(
            listOf(
                ev("a", RESUMED, at(-24 * 60 + 9 * 60 + 50)),
                ev("a", PAUSED, at(-24 * 60 + 10 * 60 + 20)),
                ev("a", RESUMED, at(-24 * 60 + 11 * 60)),
                ev("a", PAUSED, at(-24 * 60 + 12 * 60))
            )
        )
        assertEquals(-10 * min, s.changeFromDayBeforeMs)
    }

    @Test
    fun allUsedAppsAreReturnedSortedWithTiesByPackage() {
        val events = listOf(
            ev("g", RESUMED, at(0)),
            ev("g", PAUSED, at(1)),
            ev("f", RESUMED, at(5)),
            ev("f", PAUSED, at(7)),
            ev("e", RESUMED, at(10)),
            ev("e", PAUSED, at(13)),
            ev("d", RESUMED, at(20)),
            ev("d", PAUSED, at(25)),
            ev("c", RESUMED, at(30)),
            ev("c", PAUSED, at(40)),
            ev("b", RESUMED, at(50)),
            ev("b", PAUSED, at(60)),
            ev("a", RESUMED, at(70)),
            ev("a", PAUSED, at(74))
        )
        assertEquals(
            listOf("b", "c", "d", "a", "e", "f", "g"),
            run(events).appsByDuration.map { it.packageName }
        )
        assertEquals(35 * min, run(events).totalMs)
    }

    private val today = LocalDate.ofEpochDay(20_000)

    private fun on(back: Long, m: Long) = at(m) - back * day

    private fun use(back: Long, fromMin: Long, toMin: Long, pkg: String = "a") = listOf(
        ev(pkg, RESUMED, on(back, fromMin)),
        ev(pkg, PAUSED, on(back, toMin))
    )

    private fun days(events: List<UsageEvent>) =
        ScreenTimeCalculator.summarizeDays(events, clock, ZoneOffset.UTC)

    @Test
    fun daysRunOldestFirstWithChangesAgainstTheWholeDayBefore() {
        // The day 3 back is only partly covered: the first event is after its midnight.
        val d = days(
            use(3, 60, 100) + use(2, 0, 30) + use(1, 60, 70) + use(1, 20 * 60, 20 * 60 + 40) +
                use(0, 0, 15)
        )
        assertEquals(listOf(2L, 1L, 0L).map { today.minusDays(it) }, d.map { it.date })
        assertEquals(listOf(30 * min, 50 * min, 15 * min), d.map { it.totalMs })
        assertNull(d[0].changeFromDayBeforeMs)
        assertEquals(20 * min, d[1].changeFromDayBeforeMs)
        // Today compares with yesterday up to 10:00 only.
        assertEquals(5 * min, d[2].changeFromDayBeforeMs)
    }

    @Test
    fun aSessionAcrossMidnightIsSplitAndAMidnightInstantBelongsToTheNewDay() {
        val d = days(
            listOf(
                ev("android", STARTUP, on(2, 0)),
                ev("a", RESUMED, on(2, 23 * 60)),
                ev("android", KEYGUARD_HIDDEN, on(1, 0)),
                ev("a", PAUSED, on(1, 30))
            )
        )
        assertEquals(listOf(60 * min, 30 * min, 0L), d.map { it.totalMs })
        assertEquals(listOf(0, 1, 0), d.map { it.unlocks })
        assertEquals(listOf(AppUsage("a", 60 * min, 1)), d[0].appsByDuration)
        assertEquals(listOf(AppUsage("a", 30 * min, 1)), d[1].appsByDuration)
    }

    @Test
    fun noEventsGiveOnlyTodayAtZero() {
        assertEquals(listOf(ScreenTimeDay(today, 0, 0, 0, emptyList())), days(emptyList()))
    }

    @Test
    fun anUnusedDayInTheMiddleStaysAtZero() {
        val d = days(use(3, 0, 10) + use(1, 0, 25))
        assertEquals(listOf(10 * min, 0L, 25 * min, 0L), d.map { it.totalMs })
        assertEquals(
            listOf(null, -10 * min, 25 * min, -25 * min),
            d.map {
                it.changeFromDayBeforeMs
            }
        )
    }

    @Test
    fun todayMatchesTheSummary() {
        val events = use(1, 9 * 60, 11 * 60) + use(0, 10, 40) + use(0, 50, 55, "b") +
            ev("android", KEYGUARD_HIDDEN, at(5))
        val s = run(events)
        assertEquals(
            ScreenTimeDay(today, s.totalMs, s.changeFromDayBeforeMs, s.unlocks, s.appsByDuration),
            days(events).last()
        )
    }

    @Test
    fun daysOfTwentyThreeAndTwentyFiveHoursFollowTheZone() {
        val zone = ZoneId.of("Europe/Bucharest")
        fun ms(date: LocalDate, hour: Int) =
            LocalDateTime.of(date, java.time.LocalTime.of(hour, 0)).atZone(zone).toInstant()
                .toEpochMilli()
        listOf(LocalDate.of(2026, 3, 29) to 23L, LocalDate.of(2026, 10, 25) to 25L)
            .forEach { (date, hours) ->
                val d = ScreenTimeCalculator.summarizeDays(
                    listOf(
                        ev("a", RESUMED, ms(date.minusDays(1), 0)),
                        ev("a", PAUSED, ms(date.plusDays(1), 12))
                    ),
                    Clock.fixed(Instant.ofEpochMilli(ms(date.plusDays(1), 12)), zone),
                    zone
                )
                assertEquals(
                    listOf(24 * 60 * min, hours * 60 * min, 12 * 60 * min),
                    d.map { it.totalMs }
                )
            }
    }
}
