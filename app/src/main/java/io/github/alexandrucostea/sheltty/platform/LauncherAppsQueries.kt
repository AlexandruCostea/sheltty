package io.github.alexandrucostea.sheltty.platform

import android.content.pm.LauncherApps

// LauncherApps throws IllegalStateException for a locked or stopped user and SecurityException
// without the permission.
internal inline fun <T> LauncherApps.queryOrNull(query: LauncherApps.() -> T): T? = try {
    query()
} catch (_: RuntimeException) {
    null
}
