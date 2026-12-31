package io.github.alexandrucostea.sheltty.data.usage

internal data class ActivityKey(val packageName: String, val className: String)

internal data class ForegroundSession(val packageName: String, val startMs: Long, val endMs: Long)

internal object ForegroundSessions {
    fun fromEvents(sortedEvents: List<UsageEvent>, now: Long): List<ForegroundSession> {
        val open = mutableMapOf<ActivityKey, Long>()
        val done = mutableListOf<ForegroundSession>()
        for (event in sortedEvents) {
            when (event.type) {
                UsageEventType.RESUMED ->
                    if (event.packageName.isNotEmpty()) {
                        open.putIfAbsent(
                            ActivityKey(event.packageName, event.className),
                            event.timeMs
                        )
                    }
                UsageEventType.PAUSED ->
                    open.remove(ActivityKey(event.packageName, event.className))?.let {
                        done += ForegroundSession(event.packageName, it, event.timeMs)
                    }
                UsageEventType.SCREEN_OFF, UsageEventType.SHUTDOWN -> {
                    open.forEach { (key, start) ->
                        done += ForegroundSession(key.packageName, start, event.timeMs)
                    }
                    open.clear()
                }
                UsageEventType.STARTUP -> open.clear()
                UsageEventType.KEYGUARD_HIDDEN -> Unit
            }
        }
        open.forEach { (key, start) -> done += ForegroundSession(key.packageName, start, now) }
        return done
    }

    fun mergedDurationMs(sessions: List<ForegroundSession>, fromMs: Long, toMs: Long): Long {
        var total = 0L
        var coveredUntilMs = fromMs
        for (session in sessions.sortedBy { it.startMs }) {
            val uncoveredStartMs = maxOf(session.startMs, coveredUntilMs)
            val endMs = minOf(session.endMs, toMs)
            if (endMs > uncoveredStartMs) {
                total += endMs - uncoveredStartMs
                coveredUntilMs = endMs
            }
        }
        return total
    }
}
