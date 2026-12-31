package io.github.alexandrucostea.sheltty.data.system

import io.github.alexandrucostea.sheltty.testutil.FakeClock
import io.github.alexandrucostea.sheltty.testutil.FakeSystemSource
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusRepositoryTest {
    private val thursdayAt1507 = Instant.parse("2026-12-17T15:07:00Z")
    private val fixed = Clock.fixed(thursdayAt1507, ZoneOffset.UTC)

    private fun repo(scope: TestScope, source: FakeSystemSource, clock: Clock = fixed) =
        StatusRepository(source, clock, StandardTestDispatcher(scope.testScheduler))

    @Test
    fun formatsEveryWordOfTheBar() = runTest {
        val source = FakeSystemSource()
        source.network.value = NetworkKind.MOBILE
        val bar = repo(this, source).status.first()
        assertEquals("15:07", bar.time)
        assertEquals(LocalDate.of(2026, 12, 17), bar.date)
        assertEquals(NetworkKind.MOBILE, bar.network)
        assertEquals(84, bar.batteryPercent)
        assertFalse(bar.charging)
    }

    @Test
    fun twelveHourClockHasNoLeadingZeroOrSuffix() = runTest {
        val source = FakeSystemSource().apply { hour24 = false }
        val bar = repo(this, source).status.first()
        assertEquals("3:07", bar.time)
        assertEquals(NetworkKind.WIFI, bar.network)
    }

    @Test
    fun chargingOfflineAndEthernetFormatCleanly() = runTest {
        val source = FakeSystemSource()
        source.battery.value = BatteryReading(87, charging = true, tempTenthsC = 300)
        source.network.value = NetworkKind.OFFLINE
        val offline = repo(this, source).status.first()
        assertEquals(87, offline.batteryPercent)
        assertTrue(offline.charging)
        assertEquals(NetworkKind.OFFLINE, offline.network)

        source.network.value = NetworkKind.ETHERNET
        val ethernet = repo(this, source).status.first()
        assertEquals(NetworkKind.ETHERNET, ethernet.network)
    }

    @Test
    fun clockAndDateFollowAZoneChangedWhileCollected() = runTest {
        val clock = FakeClock(thursdayAt1507.toEpochMilli(), testScheduler)
        val seen = mutableListOf<Pair<String, LocalDate>>()
        val job = launch {
            repo(this@runTest, FakeSystemSource(), clock).status.collect {
                seen += it.time to it.date
            }
        }
        advanceTimeBy(1)
        clock.currentZone = ZoneOffset.ofHours(9)
        advanceTimeBy(5_000)
        assertEquals(
            listOf(
                "15:07" to LocalDate.of(2026, 12, 17),
                "00:07" to LocalDate.of(2026, 12, 18)
            ),
            seen
        )
        job.cancel()
    }

    @Test
    fun clockDigitsStayTheSameInEveryLanguage() = runTest {
        val usual = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
        try {
            assertEquals("15:07", repo(this, FakeSystemSource()).status.first().time)
        } finally {
            Locale.setDefault(usual)
        }
    }

    @Test
    fun refreshesOnTicksAndMinuteBoundariesOnlyWhileCollected() = runTest {
        val source = FakeSystemSource()
        val clock = FakeClock(thursdayAt1507.toEpochMilli() + 57_000, testScheduler)
        val seen = mutableListOf<String>()
        val job = launch { repo(this@runTest, source, clock).status.collect { seen += it.time } }
        advanceTimeBy(1)
        assertEquals(listOf("15:07"), seen)
        // Minute flips at +3_000 ms, before the 5_000 ms periodic tick.
        advanceTimeBy(3_000)
        assertEquals(listOf("15:07", "15:08"), seen)
        source.hour24 = false
        val onePeriodicTickWithinTheSameMinute = 5_000L
        advanceTimeBy(onePeriodicTickWithinTheSameMinute)
        assertEquals(listOf("15:07", "15:08", "3:08"), seen)
        val count = seen.size
        job.cancel()
        advanceTimeBy(120_000)
        assertEquals(count, seen.size)
    }
}
