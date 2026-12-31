package io.github.alexandrucostea.sheltty.platform

import java.time.ZoneId
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceClockTest {
    @Test
    fun followsADefaultZoneChangedAfterItWasMade() {
        val usual = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val clock = DeviceClock()
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
            assertEquals(ZoneId.of("Asia/Tokyo"), clock.zone)
        } finally {
            TimeZone.setDefault(usual)
        }
    }

    @Test
    fun tellsTheSystemTime() {
        val clock = DeviceClock()
        val before = System.currentTimeMillis()
        val millis = clock.millis()
        val instant = clock.instant().toEpochMilli()
        val after = System.currentTimeMillis()
        assertEquals(true, millis in before..after)
        assertEquals(true, instant in before..after)
        assertEquals(
            ZoneId.of("Europe/Bucharest"),
            clock.withZone(ZoneId.of("Europe/Bucharest")).zone
        )
    }
}
