package io.github.alexandrucostea.sheltty.platform

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.UserManager
import io.github.alexandrucostea.sheltty.data.byLabel
import io.github.alexandrucostea.sheltty.data.thenByLabel
import io.github.alexandrucostea.sheltty.data.widgets.WidgetPreviewKind
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProvider
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProviderSource

private const val CELL_BASE_DP = 70
private const val CELL_MARGIN_DP = 30

internal fun AppWidgetManager.providersOfAllProfiles(context: Context) =
    context.getSystemService(UserManager::class.java).userProfiles
        .flatMap { getInstalledProvidersForProfile(it) }

class AndroidWidgetProviderSource(
    context: Context,
    private val providerInfoCache: WidgetProviderInfoCache
) : WidgetProviderSource {
    private val appContext = context.applicationContext
    private val manager = AppWidgetManager.getInstance(appContext)
    private val packages = appContext.packageManager

    override fun providers(): List<WidgetProvider> = queryProviderInfos()
        .also { list ->
            providerInfoCache.byComponentName = list.associateBy { it.provider.flattenToString() }
        }
        .map(::toProviderEntry)
        .sortedWith(byLabel<WidgetProvider> { it.appLabel }.thenByLabel { it.label })

    private fun queryProviderInfos(): List<AppWidgetProviderInfo> =
        manager.providersOfAllProfiles(appContext)
            .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }

    internal fun findCachedProvider(provider: String): AppWidgetProviderInfo? {
        if (providerInfoCache.byComponentName.isEmpty()) providers()
        return providerInfoCache.byComponentName[provider]
    }

    private fun toProviderEntry(info: AppWidgetProviderInfo): WidgetProvider {
        val density = appContext.resources.displayMetrics.density
        fun cells(px: Int) =
            ((px / density + CELL_MARGIN_DP) / CELL_BASE_DP).toInt().coerceAtLeast(1)
        return WidgetProvider(
            componentName = info.provider.flattenToString(),
            appLabel = appLabel(info),
            label = info.loadLabel(packages).orEmpty(),
            defaultCols = info.targetCellWidth.takeIf { it > 0 } ?: cells(info.minWidth),
            defaultRows = info.targetCellHeight.takeIf { it > 0 } ?: cells(info.minHeight),
            resizeHorizontal = info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0,
            resizeVertical = info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0,
            hasConfigure = info.configure != null,
            reconfigurable = info.configure != null &&
                info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE != 0,
            previewKind = previewKindOf(info)
        )
    }

    private fun appLabel(info: AppWidgetProviderInfo): String = try {
        packages.getApplicationInfo(info.provider.packageName, 0).loadLabel(packages).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        info.provider.packageName
    }
}

internal fun previewKindOf(info: AppWidgetProviderInfo): WidgetPreviewKind = when {
    hasGeneratedPreview(info) -> WidgetPreviewKind.GENERATED
    info.previewLayout != 0 -> WidgetPreviewKind.LAYOUT
    info.previewImage != 0 -> WidgetPreviewKind.IMAGE
    else -> WidgetPreviewKind.ICON
}

private fun hasGeneratedPreview(info: AppWidgetProviderInfo): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
    val homeScreen = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
    return info.generatedPreviewCategories and homeScreen != 0
}
