package io.github.alexandrucostea.sheltty.data.usage

private data class OpenAtStart(val packageNames: Set<String>, val activePackage: String?)

internal object AppVisitCounter {
    fun countVisitsPerApp(
        sortedEvents: List<UsageEvent>,
        fromMs: Long,
        toMs: Long
    ): Map<String, Int> {
        val untilEnd = sortedEvents.takeWhile { it.timeMs <= toMs }
        val beforeStart = untilEnd.takeWhile { it.timeMs < fromMs }
        return countVisits(openAfter(beforeStart), untilEnd.drop(beforeStart.size))
    }

    private fun openAfter(events: List<UsageEvent>): OpenAtStart {
        val openActivities = mutableSetOf<ActivityKey>()
        var activePackage: String? = null
        for (event in events) {
            when (event.type) {
                UsageEventType.RESUMED -> if (event.packageName.isNotEmpty()) {
                    openActivities += ActivityKey(event.packageName, event.className)
                    activePackage = event.packageName
                }
                UsageEventType.PAUSED ->
                    openActivities -= ActivityKey(event.packageName, event.className)
                UsageEventType.SCREEN_OFF,
                UsageEventType.SHUTDOWN,
                UsageEventType.STARTUP -> {
                    openActivities.clear()
                    activePackage = null
                }
                UsageEventType.KEYGUARD_HIDDEN -> Unit
            }
        }
        val openPackages = openActivities.mapTo(mutableSetOf()) { it.packageName }
        return OpenAtStart(openPackages, activePackage?.takeIf { it in openPackages })
    }

    private fun countVisits(atStart: OpenAtStart, events: List<UsageEvent>): Map<String, Int> {
        val counts = atStart.packageNames.associateWithTo(mutableMapOf()) { 1 }
        var activePackage = atStart.activePackage
        for (event in events) {
            when (event.type) {
                UsageEventType.RESUMED -> if (event.packageName.isNotEmpty()) {
                    if (event.packageName != activePackage) {
                        counts[event.packageName] = (counts[event.packageName] ?: 0) + 1
                    }
                    activePackage = event.packageName
                }
                UsageEventType.SCREEN_OFF,
                UsageEventType.SHUTDOWN,
                UsageEventType.STARTUP -> activePackage = null
                UsageEventType.PAUSED,
                UsageEventType.KEYGUARD_HIDDEN -> Unit
            }
        }
        return counts
    }
}
