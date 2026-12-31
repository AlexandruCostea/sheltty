package io.github.alexandrucostea.sheltty.data.usage

import io.github.alexandrucostea.sheltty.testutil.FakeClock
import io.github.alexandrucostea.sheltty.testutil.FakeUsageSource
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTimeRepositoryTest {
    private val day = 24 * 60 * 60_000L
    private val midnight = 20_000L * day
    private val now = midnight + 3_600_000L
    private val source = FakeUsageSource()
    private val clock = FakeClock(now)
    private val repository = ScreenTimeRepository(
        source,
        { mapOf("a" to "Alpha", "me" to "Sheltty") },
        clock,
        "me",
        UnconfinedTestDispatcher()
    )

    @Test
    fun noAccessGivesNull() = runTest {
        source.access = false
        assertFalse(repository.hasAccess())
        assertNull(repository.readTodayIfAllowed())
        assertNull(source.asked)
    }

    @Test
    fun summaryLabelsOwnPackageAsHomeOtherAppsByNameAndFallsBackToPackage() = runTest {
        source.events = listOf(
            UsageEvent("me", UsageEventType.RESUMED, midnight),
            UsageEvent("me", UsageEventType.PAUSED, midnight + 3000),
            UsageEvent("a", UsageEventType.RESUMED, midnight + 4000),
            UsageEvent("a", UsageEventType.PAUSED, midnight + 6000),
            UsageEvent("z.pkg", UsageEventType.RESUMED, midnight + 7000),
            UsageEvent("z.pkg", UsageEventType.PAUSED, midnight + 8000),
            UsageEvent("android", UsageEventType.KEYGUARD_HIDDEN, midnight + 10)
        )
        val view = repository.readTodayIfAllowed()!!
        assertTrue(repository.hasAccess())
        assertEquals((midnight - day) to now, source.asked)
        assertEquals(6000L, view.totalMs)
        assertEquals(6000L, view.changeFromDayBeforeMs)
        assertEquals(1, view.unlocks)
        assertEquals(
            listOf(
                LabeledAppUsage("me", "Home", 3000, 1),
                LabeledAppUsage("a", "Alpha", 2000, 1),
                LabeledAppUsage("z.pkg", "z.pkg", 1000, 1)
            ),
            view.appsByDuration
        )
    }

    @Test
    fun passesThroughSettings() {
        assertTrue(repository.openAccessSettings())
        source.settingsOpens = false
        assertFalse(repository.openAccessSettings())
    }

    @Test
    fun daysAskElevenDaysBackAndLabelAppsLikeTheSummary() = runTest {
        source.events = listOf(
            UsageEvent("me", UsageEventType.RESUMED, midnight - day),
            UsageEvent("me", UsageEventType.PAUSED, midnight - day + 3000),
            UsageEvent("a", UsageEventType.RESUMED, midnight),
            UsageEvent("a", UsageEventType.PAUSED, midnight + 2000),
            UsageEvent("z.pkg", UsageEventType.RESUMED, midnight + 7000),
            UsageEvent("z.pkg", UsageEventType.PAUSED, midnight + 8000)
        )
        val days = repository.readDaysIfAllowed()!!
        assertEquals((midnight - 11 * day) to now, source.asked)
        assertEquals(
            listOf(
                LabeledScreenTimeDay(
                    LocalDate.ofEpochDay(19_999),
                    3000,
                    null,
                    0,
                    listOf(LabeledAppUsage("me", "Home", 3000, 1))
                ),
                LabeledScreenTimeDay(
                    LocalDate.ofEpochDay(20_000),
                    3000,
                    0,
                    0,
                    listOf(
                        LabeledAppUsage("a", "Alpha", 2000, 1),
                        LabeledAppUsage("z.pkg", "z.pkg", 1000, 1)
                    )
                )
            ),
            days
        )
    }

    @Test
    fun daysFollowAZoneChangedBetweenTwoReads() = runTest {
        source.events = listOf(
            UsageEvent("a", UsageEventType.RESUMED, midnight),
            UsageEvent("a", UsageEventType.PAUSED, midnight + 2000)
        )
        assertEquals(LocalDate.ofEpochDay(20_000), repository.readTodayIfAllowed()!!.date)

        // 01:00 UTC is 15:00 of the day before at UTC-10.
        clock.currentZone = ZoneOffset.ofHours(-10)
        val today = repository.readTodayIfAllowed()!!
        assertEquals(LocalDate.ofEpochDay(19_999), today.date)
        assertEquals(2000L, today.totalMs)
        assertEquals((19_998 * day + 10 * 3_600_000L) to now, source.asked)
        assertEquals(LocalDate.ofEpochDay(19_999), repository.readDaysIfAllowed()!!.last().date)
    }

    @Test
    fun eachReadAsksForTheZoneOnce() = runTest {
        repository.readTodayIfAllowed()
        assertEquals(1, clock.zoneReads)
        repository.readDaysIfAllowed()
        assertEquals(2, clock.zoneReads)
    }

    @Test
    fun noAccessGivesNoDays() = runTest {
        source.access = false
        assertNull(repository.readDaysIfAllowed())
        assertNull(source.asked)
    }
}
