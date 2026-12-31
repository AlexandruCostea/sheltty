package io.github.alexandrucostea.sheltty.platform

import android.appwidget.AppWidgetHostView
import android.os.Bundle
import android.util.SizeF
import android.util.SparseIntArray
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import io.github.alexandrucostea.sheltty.theme.WidgetColors
import io.github.alexandrucostea.sheltty.ui.widgets.HostedWidgetViews

class HostedWidgetViewsAdapter(private val host: AndroidWidgetHost, private val activityId: Int) :
    HostedWidgetViews {
    override var generation by mutableIntStateOf(0)
        private set

    override fun createViewIfProviderExists(appWidgetId: Int) =
        host.createView(appWidgetId, activityId)

    override fun colorResourceIdsByTokenName(): Map<String, Int> =
        WidgetColors.tokenNames.mapNotNull { name ->
            try {
                name to android.R.color::class.java.getField(name).getInt(null)
            } catch (_: ReflectiveOperationException) {
                null
            }
        }.toMap()

    override fun setColors(view: AppWidgetHostView, colors: Map<Int, Int>) {
        val array = SparseIntArray(colors.size)
        colors.forEach { (id, argb) -> array.put(id, argb) }
        view.setColorResources(array)
    }

    override fun updateSize(view: AppWidgetHostView, widthDp: Float, heightDp: Float) {
        view.updateAppWidgetSize(Bundle(), listOf(SizeF(widthDp, heightDp)))
    }

    fun recreateLostViews() {
        if (host.hasLostViews(activityId)) generation += 1
    }

    fun release() = host.releaseActivity(activityId)
}
