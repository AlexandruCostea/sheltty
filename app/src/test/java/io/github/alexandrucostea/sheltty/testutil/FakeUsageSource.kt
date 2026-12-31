package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.usage.UsageEvent
import io.github.alexandrucostea.sheltty.data.usage.UsageSource

class FakeUsageSource : UsageSource {
    var access = true
    var settingsOpens = true
    var events = emptyList<UsageEvent>()
    var settingsOpened = 0
    var asked: Pair<Long, Long>? = null

    override fun events(fromMs: Long, toMs: Long): List<UsageEvent> {
        asked = fromMs to toMs
        return events
    }

    override fun hasAccess() = access

    override fun openAccessSettings(): Boolean {
        settingsOpened += 1
        return settingsOpens
    }
}
