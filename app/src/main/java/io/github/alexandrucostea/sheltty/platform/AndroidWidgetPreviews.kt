package io.github.alexandrucostea.sheltty.platform

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.alexandrucostea.sheltty.data.widgets.WidgetPreviewKind
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetPreviews
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidWidgetPreviews(
    context: Context,
    private val providerSource: AndroidWidgetProviderSource
) : WidgetPreviews {
    private val appContext = context.applicationContext
    private val manager = AppWidgetManager.getInstance(appContext)

    override suspend fun previewImage(
        provider: String,
        maxWidthPx: Int,
        maxHeightPx: Int
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        previewDrawable(provider)?.toBitmapWithin(maxWidthPx, maxHeightPx)
    }

    override suspend fun previewViews(provider: String): RemoteViews? =
        withContext(Dispatchers.IO) { buildPreviewViews(provider) }

    private fun previewDrawable(provider: String): Drawable? {
        val info = providerSource.findCachedProvider(provider) ?: return null
        return when (previewKindOf(info)) {
            WidgetPreviewKind.IMAGE -> info.loadPreviewImage(appContext, 0)
            else -> info.loadIcon(appContext, 0)
        }
    }

    private fun buildPreviewViews(provider: String): RemoteViews? {
        val info = providerSource.findCachedProvider(provider) ?: return null
        return when (previewKindOf(info)) {
            WidgetPreviewKind.GENERATED ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    manager.getWidgetPreview(
                        info.provider,
                        info.profile,
                        AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
                    )
                } else {
                    null
                }
            WidgetPreviewKind.LAYOUT -> RemoteViews(info.provider.packageName, info.previewLayout)
            else -> null
        }
    }
}

private fun Drawable.toBitmapWithin(widthPx: Int, heightPx: Int): ImageBitmap {
    val known = intrinsicWidth > 0 && intrinsicHeight > 0
    val scale = if (known) {
        minOf(widthPx.toFloat() / intrinsicWidth, heightPx.toFloat() / intrinsicHeight)
    } else {
        1f
    }
    val width = if (known) (intrinsicWidth * scale).roundToInt().coerceAtLeast(1) else widthPx
    val height = if (known) (intrinsicHeight * scale).roundToInt().coerceAtLeast(1) else heightPx
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    setBounds(0, 0, width, height)
    draw(Canvas(bitmap))
    return bitmap.asImageBitmap()
}
