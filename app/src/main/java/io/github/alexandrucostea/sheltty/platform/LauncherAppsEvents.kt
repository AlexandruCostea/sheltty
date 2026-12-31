package io.github.alexandrucostea.sheltty.platform

import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

internal fun LauncherApps.observeAppChanges(includeShortcuts: Boolean = false): Flow<Unit> =
    callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackageAdded(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackageChanged(packageName: String, user: UserHandle) {
                trySend(Unit)
            }

            override fun onPackagesAvailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean
            ) {
                trySend(Unit)
            }

            override fun onPackagesUnavailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean
            ) {
                trySend(Unit)
            }

            override fun onShortcutsChanged(
                packageName: String,
                changed: MutableList<ShortcutInfo>,
                user: UserHandle
            ) {
                if (includeShortcuts) trySend(Unit)
            }
        }
        registerCallback(callback, Handler(Looper.getMainLooper()))
        trySend(Unit)
        awaitClose { unregisterCallback(callback) }
    }.conflate()
