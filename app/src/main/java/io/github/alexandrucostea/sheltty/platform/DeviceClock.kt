package io.github.alexandrucostea.sheltty.platform

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

// Unlike [Clock.systemDefaultZone], follows a time zone changed while the app is running.
internal class DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now()

    override fun millis(): Long = System.currentTimeMillis()
}
