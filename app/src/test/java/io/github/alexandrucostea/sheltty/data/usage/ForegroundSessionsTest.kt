package io.github.alexandrucostea.sheltty.data.usage

import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.PAUSED
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.RESUMED
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.SCREEN_OFF
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.STARTUP
import org.junit.Assert.assertEquals
import org.junit.Test

class ForegroundSessionsTest {
    @Test
    fun pauseAndScreenOffCloseSessionsStartupDropsThemAndOpenOnesRunToNow() {
        val sessions = ForegroundSessions.fromEvents(
            listOf(
                UsageEvent("a", RESUMED, 10),
                UsageEvent("a", PAUSED, 20),
                UsageEvent("b", RESUMED, 30),
                UsageEvent("android", SCREEN_OFF, 40),
                UsageEvent("c", RESUMED, 50),
                UsageEvent("android", STARTUP, 60),
                UsageEvent("d", RESUMED, 70)
            ),
            now = 90
        )

        assertEquals(
            listOf(
                ForegroundSession("a", 10, 20),
                ForegroundSession("b", 30, 40),
                ForegroundSession("d", 70, 90)
            ),
            sessions
        )
    }

    @Test
    fun overlapsCountOnceAndSessionsAreClippedToTheWindow() {
        val sessions = listOf(
            ForegroundSession("a", 0, 30),
            ForegroundSession("b", 20, 40),
            ForegroundSession("a", 50, 80)
        )

        assertEquals(40L, ForegroundSessions.mergedDurationMs(sessions, 10, 60))
        assertEquals(0L, ForegroundSessions.mergedDurationMs(sessions, 40, 50))
    }
}
