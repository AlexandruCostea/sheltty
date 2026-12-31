package io.github.alexandrucostea.sheltty.platform

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import io.github.alexandrucostea.sheltty.data.widgets.WidgetHost

private const val HOST_ID = 1024

class AndroidWidgetHost(context: Context, private val providerInfoCache: WidgetProviderInfoCache) :
    WidgetHost {
    private val appContext = context.applicationContext
    private val manager = AppWidgetManager.getInstance(appContext)
    private val host = AppWidgetHost(appContext, HOST_ID)

    // Counted, so that stopping one display's activity keeps the other one updating.
    private var listenerCount = 0

    private val viewOwners = HostedViewOwners()

    @Synchronized
    fun startListening() {
        if (listenerCount == 0) host.startListening()
        listenerCount += 1
    }

    @Synchronized
    fun stopListening() {
        if (listenerCount == 0) return
        listenerCount -= 1
        if (listenerCount == 0) host.stopListening()
    }

    override fun allocateId(): Int? = try {
        host.allocateAppWidgetId()
    } catch (_: RuntimeException) {
        null
    }

    override fun bindIfAllowed(id: Int, componentOrPackage: String): Boolean {
        val info = findProvider(componentOrPackage) ?: return false
        return try {
            manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)
        } catch (_: RuntimeException) {
            false
        }
    }

    fun bindPermissionIntent(id: Int, provider: String): Intent? {
        val info = findProvider(provider) ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
    }

    override fun needsConfigure(id: Int): Boolean {
        val info = manager.getAppWidgetInfo(id) ?: return false
        return info.configure != null &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL == 0
    }

    fun startConfigure(activity: Activity, id: Int, requestCode: Int): Boolean = try {
        host.startAppWidgetConfigureActivityForResult(activity, id, 0, requestCode, null)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    override fun deleteId(id: Int) = host.deleteAppWidgetId(id)

    override fun hostedIds(): List<Int> = host.appWidgetIds.toList()

    @Synchronized
    fun createView(id: Int, activityId: Int): AppWidgetHostView? {
        val info = manager.getAppWidgetInfo(id) ?: return null
        viewOwners.claim(id, activityId)
        return host.createView(appContext, id, info)
    }

    @Synchronized
    fun hasLostViews(activityId: Int): Boolean = viewOwners.hasLostViews(activityId)

    @Synchronized
    fun releaseActivity(activityId: Int) = viewOwners.release(activityId)

    private fun findProvider(componentOrPackage: String): AppWidgetProviderInfo? {
        val all = providerInfoCache.byComponentName.values
            .ifEmpty { manager.providersOfAllProfiles(appContext) }
        val component = ComponentName.unflattenFromString(componentOrPackage)
        return if (component != null) {
            all.firstOrNull { it.provider == component }
        } else {
            all.firstOrNull { it.provider.packageName == componentOrPackage }
        }
    }
}
