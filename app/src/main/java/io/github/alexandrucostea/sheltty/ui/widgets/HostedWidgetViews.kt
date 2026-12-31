package io.github.alexandrucostea.sheltty.ui.widgets

import android.appwidget.AppWidgetHostView

interface HostedWidgetViews {
    // Must be snapshot state: the views are created again when it changes.
    val generation: Int

    fun createViewIfProviderExists(appWidgetId: Int): AppWidgetHostView?

    fun colorResourceIdsByTokenName(): Map<String, Int>

    fun setColors(view: AppWidgetHostView, colors: Map<Int, Int>)

    fun updateSize(view: AppWidgetHostView, widthDp: Float, heightDp: Float)
}
