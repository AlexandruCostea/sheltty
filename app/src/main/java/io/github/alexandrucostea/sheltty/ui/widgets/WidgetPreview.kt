package io.github.alexandrucostea.sheltty.ui.widgets

import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.data.widgets.WidgetPreviewKind
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProvider
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.ui.common.SectionLabel
import io.github.alexandrucostea.sheltty.ui.common.frame
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

private sealed interface Preview {
    data object Loading : Preview

    data object None : Preview

    data class Pixels(val image: ImageBitmap) : Preview

    data class Remote(val views: RemoteViews) : Preview
}

@Composable
internal fun WidgetPreview(entry: WidgetProvider, previews: WidgetPreviews) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val density = LocalDensity.current
    val widthPx = with(density) { LauncherDimens.previewWidth.roundToPx() }
    val heightPx = with(density) { LauncherDimens.previewHeight.roundToPx() }
    val preview by produceState<Preview>(Preview.Loading, entry.componentName) {
        value = loadPreview(entry, previews, widthPx, heightPx)
    }
    val description = stringResource(R.string.picker_preview_description, entry.label)
    Box(
        modifier = Modifier
            .size(LauncherDimens.previewWidth, LauncherDimens.previewHeight)
            .frame(background = palette.surface)
            .clipToBounds()
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        when (val loaded = preview) {
            is Preview.Pixels -> Image(
                bitmap = loaded.image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            is Preview.Remote -> RemotePreview(loaded.views, entry.label)
            Preview.Loading -> SectionLabel(stringResource(R.string.picker_loading))
            Preview.None -> PreviewLabel(entry.label)
        }
    }
}

@Composable
private fun RemotePreview(views: RemoteViews, label: String) {
    val context = LocalContext.current
    val inflated = remember(views) {
        try {
            views.apply(context, FrameLayout(context))
        } catch (_: RuntimeException) {
            null
        }
    }
    if (inflated == null) {
        PreviewLabel(label)
    } else {
        AndroidView(factory = { inflated }, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun PreviewLabel(label: String) {
    Text(
        text = label,
        style = LauncherTheme.type.label,
        color = LauncherTheme.palette.muted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(LauncherTheme.spacing.xs)
    )
}

private suspend fun loadPreview(
    entry: WidgetProvider,
    previews: WidgetPreviews,
    widthPx: Int,
    heightPx: Int
): Preview = when (entry.previewKind) {
    WidgetPreviewKind.GENERATED, WidgetPreviewKind.LAYOUT ->
        previews.previewViews(entry.componentName)?.let { Preview.Remote(it) } ?: Preview.None
    WidgetPreviewKind.IMAGE, WidgetPreviewKind.ICON ->
        previews.previewImage(entry.componentName, widthPx, heightPx)?.let { Preview.Pixels(it) }
            ?: Preview.None
}
