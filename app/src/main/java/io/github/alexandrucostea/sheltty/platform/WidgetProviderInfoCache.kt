package io.github.alexandrucostea.sheltty.platform

import android.appwidget.AppWidgetProviderInfo

// Shared, so that a preview or a bind doesn't list every provider again.
class WidgetProviderInfoCache {
    @Volatile
    var byComponentName: Map<String, AppWidgetProviderInfo> = emptyMap()
}
