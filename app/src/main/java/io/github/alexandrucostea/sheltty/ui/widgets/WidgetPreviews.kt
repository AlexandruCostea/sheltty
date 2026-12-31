package io.github.alexandrucostea.sheltty.ui.widgets

import android.widget.RemoteViews
import androidx.compose.ui.graphics.ImageBitmap

interface WidgetPreviews {
    suspend fun previewImage(provider: String, maxWidthPx: Int, maxHeightPx: Int): ImageBitmap?

    suspend fun previewViews(provider: String): RemoteViews?
}
