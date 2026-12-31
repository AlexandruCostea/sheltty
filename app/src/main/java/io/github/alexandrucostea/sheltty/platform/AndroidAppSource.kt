package io.github.alexandrucostea.sheltty.platform

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import io.github.alexandrucostea.sheltty.data.apps.AppId
import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.apps.AppSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class AndroidAppSource(context: Context, private val lastUsedDisplay: LastUsedDisplay) : AppSource {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)

    override val apps: Flow<List<AppInfo>> =
        launcherApps.observeAppChanges().map { queryInstalledApps() }.flowOn(Dispatchers.IO)

    private fun queryInstalledApps(): List<AppInfo> = userManager.userProfiles.flatMap { user ->
        val serial = userManager.getSerialNumberForUser(user)
        launcherApps.queryOrNull { getActivityList(null, user) }
            .orEmpty()
            .filter { it.componentName.packageName != appContext.packageName }
            .map {
                val component = it.componentName
                AppInfo(
                    id = AppId(component.packageName, component.className, serial).toString(),
                    label = it.label.toString(),
                    packageName = component.packageName
                )
            }
    }

    override fun launch(id: String): Boolean = launchForApp(id) { app, user, options ->
        launcherApps.startMainActivity(app.component(), user, null, options)
    }

    override fun showInfo(id: String): Boolean = launchForApp(id) { app, user, options ->
        launcherApps.startAppDetailsActivity(app.component(), user, null, options)
    }

    override fun uninstall(id: String): Boolean = launchForApp(id) { app, user, options ->
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
            .putExtra(Intent.EXTRA_USER, user)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent, options)
    }

    private fun launchForApp(id: String, open: (AppId, UserHandle, Bundle?) -> Unit): Boolean {
        val app = AppId.parse(id) ?: return false
        val user = userManager.getUserForSerialNumber(app.userSerial) ?: return false
        return lastUsedDisplay.launchOnLastUsedDisplay { options -> open(app, user, options) }
    }

    private fun AppId.component() = ComponentName(packageName, activity)
}
