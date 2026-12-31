package io.github.alexandrucostea.sheltty.data.usage

enum class UsageEventType { RESUMED, PAUSED, SCREEN_OFF, SHUTDOWN, STARTUP, KEYGUARD_HIDDEN }

data class UsageEvent(
    val packageName: String,
    val type: UsageEventType,
    val timeMs: Long,
    val className: String = ""
)

interface UsageSource {
    fun events(fromMs: Long, toMs: Long): List<UsageEvent>

    fun hasAccess(): Boolean

    fun openAccessSettings(): Boolean
}
