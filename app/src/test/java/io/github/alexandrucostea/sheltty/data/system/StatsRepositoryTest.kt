package io.github.alexandrucostea.sheltty.data.system

import io.github.alexandrucostea.sheltty.core.CrabMood
import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.testutil.FakeSystemSource
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsRepositoryTest {
    private fun clockAt(time: String) =
        Clock.fixed(Instant.parse("2026-12-17T${time}Z"), ZoneOffset.UTC)

    private fun repo(
        scope: TestScope,
        source: FakeSystemSource,
        clock: Clock = clockAt("12:00:00")
    ) = StatsRepository(source, clock, StandardTestDispatcher(scope.testScheduler))

    private suspend fun StatsRepository.first() =
        observeHomeStats(flowOf("gruvbox"), flowOf(142)).first()

    @Test
    fun formatsReadingsThroughRustAndProjectsPerWidgetKeys() = runTest {
        val home = repo(this, FakeSystemSource()).first()
        val view = home.viewFor(listOf(StatKey.OS, StatKey.BATTERY, StatKey.MEMORY, StatKey.APPS))
        assertEquals("pixel 9", view.header)
        assertEquals(
            listOf("os", "battery", "memory", "apps"),
            view.lines.map { it.label }
        )
        assertEquals(
            listOf("Android 16 (API 36)", "84%, 31.2°C", "3.0 / 8.0 GiB", "142"),
            view.lines.map { it.value }
        )
        assertTrue(home.viewFor(emptyList()).lines.isEmpty())
    }

    @Test
    fun calmDaytimePhoneIsIdle() = runTest {
        val crab = repo(this, FakeSystemSource()).first().crab
        assertEquals(CrabMood.IDLE, crab.mood)
        assertFalse(crab.barnacles)
    }

    @Test
    fun nightDndHeatAndLongUptimeChangeTheCrab() = runTest {
        assertEquals(
            CrabMood.ASLEEP,
            repo(this, FakeSystemSource(), clockAt("23:30:00")).first().crab.mood
        )
        assertEquals(
            CrabMood.ASLEEP,
            repo(
                this,
                FakeSystemSource().apply {
                    dndOn = true
                }
            ).first().crab.mood
        )
        val hot = FakeSystemSource()
        hot.battery.value = BatteryReading(50, charging = false, tempTenthsC = 450)
        assertEquals(CrabMood.HOT, repo(this, hot).first().crab.mood)
        val old = FakeSystemSource().apply { uptime = 8L * 24 * 3_600_000 }
        assertTrue(repo(this, old).first().crab.barnacles)
    }

    @Test
    fun lowBatteryIsTiredChargingIsEatingAndOfflineIsHiding() = runTest {
        val source = FakeSystemSource()
        source.battery.value = BatteryReading(10, charging = false, tempTenthsC = 250)
        assertEquals(CrabMood.TIRED, repo(this, source).first().crab.mood)
        source.battery.value = BatteryReading(10, charging = true, tempTenthsC = 250)
        assertEquals(CrabMood.EATING, repo(this, source).first().crab.mood)
        source.network.value = NetworkKind.OFFLINE
        assertEquals(CrabMood.HIDING, repo(this, source).first().crab.mood)
    }

    @Test
    fun recomputesOnEachTickAndWhenParametersChange() = runTest {
        val source = FakeSystemSource()
        val theme = MutableStateFlow("gruvbox")
        val seen = mutableListOf<HomeStats>()
        val job = launch {
            repo(this@runTest, source).observeHomeStats(theme, flowOf(1)).collect { seen += it }
        }
        val keys = listOf(StatKey.UPTIME, StatKey.THEME)
        advanceTimeBy(1)
        assertEquals("1m", seen.last().viewFor(keys).lines.first().value.substringBefore(" "))
        source.uptime = 3_600_000
        advanceTimeBy(5_000)
        assertEquals("1h", seen.last().viewFor(keys).lines.first().value.substringBefore(" "))
        theme.value = "everforest"
        advanceTimeBy(1)
        assertEquals("everforest", seen.last().viewFor(keys).lines.last().value)
        val count = seen.size
        job.cancel()
        advanceTimeBy(60_000)
        assertEquals(count, seen.size)
    }
}
