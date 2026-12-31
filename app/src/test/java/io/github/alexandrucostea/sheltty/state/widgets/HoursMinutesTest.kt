package io.github.alexandrucostea.sheltty.state.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class HoursMinutesTest {
    @Test
    fun hoursMinutesSplitsWholeMinutes() {
        assertEquals(HoursMinutes(0, 0), toHoursAndMinutes(59_999))
        assertEquals(HoursMinutes(0, 48), toHoursAndMinutes(48 * 60_000L))
        assertEquals(HoursMinutes(2, 14), toHoursAndMinutes((2 * 60 + 14) * 60_000L))
        assertEquals(HoursMinutes(1, 0), toHoursAndMinutes(3_600_000))
    }
}
