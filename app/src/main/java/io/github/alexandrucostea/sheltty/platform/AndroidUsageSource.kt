package io.github.alexandrucostea.sheltty.platform

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import io.github.alexandrucostea.sheltty.data.usage.UsageEvent
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType
import io.github.alexandrucostea.sheltty.data.usage.UsageSource

class AndroidUsageSource(context: Context, private val lastUsedDisplay: LastUsedDisplay) :
    UsageSource {
    private val appContext = context.applicationContext
    private val stats = appContext.getSystemService(UsageStatsManager::class.java)
    private val appOps = appContext.getSystemService(AppOpsManager::class.java)

    override fun events(fromMs: Long, toMs: Long): List<UsageEvent> {
        val raw = stats.queryEvents(fromMs, toMs)
        val event = UsageEvents.Event()
        return buildList {
            while (raw.hasNextEvent()) {
                raw.getNextEvent(event)
                val type = when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventType.RESUMED
                    UsageEvents.Event.ACTIVITY_PAUSED -> UsageEventType.PAUSED
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> UsageEventType.SCREEN_OFF
                    UsageEvents.Event.DEVICE_SHUTDOWN -> UsageEventType.SHUTDOWN
                    UsageEvents.Event.DEVICE_STARTUP -> UsageEventType.STARTUP
                    UsageEvents.Event.KEYGUARD_HIDDEN -> UsageEventType.KEYGUARD_HIDDEN
                    else -> continue
                }
                add(
                    UsageEvent(
                        packageName = event.packageName.orEmpty(),
                        type = type,
                        timeMs = event.timeStamp,
                        className = event.className.orEmpty()
                    )
                )
            }
        }
    }

    override fun hasAccess(): Boolean = appOps.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        appContext.packageName
    ) == AppOpsManager.MODE_ALLOWED

    override fun openAccessSettings(): Boolean =
        lastUsedDisplay.launchOnLastUsedDisplay { options ->
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent, options)
        }
}
