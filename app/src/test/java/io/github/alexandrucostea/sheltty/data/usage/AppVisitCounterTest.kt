package io.github.alexandrucostea.sheltty.data.usage

import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.RESUMED
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType.SCREEN_OFF
import org.junit.Assert.assertEquals
import org.junit.Test

class AppVisitCounterTest {
    @Test
    fun countsEntriesNotActivitySwitchesAndAnAppAlreadyOpenOnce() {
        val visits = AppVisitCounter.countVisitsPerApp(
            listOf(
                UsageEvent("a", RESUMED, 5, "Inbox"),
                UsageEvent("a", RESUMED, 20, "Thread"),
                UsageEvent("b", RESUMED, 30),
                UsageEvent("a", RESUMED, 40),
                UsageEvent("android", SCREEN_OFF, 50),
                UsageEvent("a", RESUMED, 60),
                UsageEvent("a", RESUMED, 200)
            ),
            fromMs = 10,
            toMs = 100
        )

        assertEquals(mapOf("a" to 3, "b" to 1), visits)
    }
}
