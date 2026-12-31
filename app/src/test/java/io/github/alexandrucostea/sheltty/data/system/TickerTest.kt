package io.github.alexandrucostea.sheltty.data.system

import io.github.alexandrucostea.sheltty.testutil.FakeClock
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TickerTest {
    @Test
    fun tickerEmitsAtOnceThenEveryPeriod() = runTest {
        val times = mutableListOf<Long>()
        backgroundScope.launch { tickEvery(5_000).collect { times += currentTime } }
        advanceTimeBy(10_001)
        assertEquals(listOf(0L, 5_000L, 10_000L), times)
    }

    @Test
    fun stopsWhenCollectionStops() = runTest {
        var count = 0
        val job = launch { tickEvery(5_000).collect { count++ } }
        advanceTimeBy(5_001)
        job.cancel()
        advanceTimeBy(60_000)
        assertEquals(2, count)
    }

    @Test
    fun minuteTickerFiresOnMinuteBoundaries() = runTest {
        val clock = FakeClock(45_000, testScheduler)
        val times = mutableListOf<Long>()
        backgroundScope.launch { tickEveryMinute(clock).collect { times += currentTime } }
        advanceTimeBy(75_001)
        assertEquals(listOf(0L, 15_000L, 75_000L), times)
    }
}
