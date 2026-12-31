package io.github.alexandrucostea.sheltty.testutil

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.test.TestCoroutineScheduler

class FakeClock(var now: Long, private val scheduler: TestCoroutineScheduler? = null) : Clock() {
    var currentZone: ZoneId = ZoneOffset.UTC

    var zoneReads = 0
        private set

    override fun getZone(): ZoneId {
        zoneReads++
        return currentZone
    }

    override fun withZone(zone: ZoneId?): Clock = this

    override fun instant(): Instant = Instant.ofEpochMilli(now + (scheduler?.currentTime ?: 0))
}
