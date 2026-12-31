package io.github.alexandrucostea.sheltty.ui.widgets

import android.appwidget.AppWidgetHostView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.widgets.AppWidgetBinding
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.theme.WidgetColors
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme
import kotlin.math.roundToInt

@Composable
fun AppWidgetFrame(
    widget: WidgetUiState.App,
    hostedViews: HostedWidgetViews,
    actions: WidgetActions
) {
    val tag = stringResource(R.string.widget_tag_app)
    val focusManager = LocalFocusManager.current
    when (val binding = widget.binding) {
        AppWidgetBinding.Uninstalled -> UnavailableFrame(
            title = widgetTitleText(widget.title),
            problem = stringResource(R.string.widget_app_uninstalled),
            hint = stringResource(R.string.widget_app_uninstalled_hint),
            action = stringResource(R.string.widget_app_remove),
            onAction = {
                // Saves a name being edited on another widget while its index still holds.
                focusManager.clearFocus()
                actions.onRemove(widget.index)
            }
        )
        AppWidgetBinding.NeedsBind -> HintFrame(
            title = widgetTitleText(widget.title),
            tag = tag,
            hint = stringResource(R.string.widget_app_bind_hint),
            button = stringResource(R.string.widget_app_bind),
            onClick = { actions.onBind(widget.key, widget.provider) },
            onRename = { actions.onRename(widget.index, it) }
        )
        is AppWidgetBinding.Bound -> {
            val view = remember(binding.appWidgetId, hostedViews, hostedViews.generation) {
                hostedViews.createViewIfProviderExists(binding.appWidgetId)
            }
            if (view == null) {
                UnavailableFrame(
                    title = widgetTitleText(widget.title),
                    problem = stringResource(R.string.widget_app_unavailable),
                    hint = stringResource(R.string.widget_app_unavailable_hint)
                )
            } else {
                WidgetFrame(widget, actions, tag) {
                    key(binding.appWidgetId, hostedViews.generation) {
                        HostedView(widget, view, hostedViews)
                    }
                }
            }
        }
    }
}

private class LastAppliedToHostView {
    var colors: Map<Int, Int>? = null
    var widthDp = 0
    var heightDp = 0
}

@Composable
private fun HostedView(
    widget: WidgetUiState.App,
    view: AppWidgetHostView,
    hostedViews: HostedWidgetViews
) {
    val palette = LauncherTheme.palette
    val density = LocalDensity.current
    val colors = remember(palette, hostedViews) {
        WidgetColors.colorsByResourceId(palette, hostedViews.colorResourceIdsByTokenName())
    }
    val lastApplied = remember(view) { LastAppliedToHostView() }
    var widthDp by remember { mutableIntStateOf(0) }
    var heightDp by remember { mutableIntStateOf(0) }
    val description = stringResource(
        R.string.widget_app_description,
        widgetTitleText(widget.title)
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(LauncherDimens.appWidgetRowHeight * widget.rows)
            .onSizeChanged {
                widthDp = with(density) { it.width.toDp().value.roundToInt() }
                heightDp = with(density) { it.height.toDp().value.roundToInt() }
            }
            .semantics { contentDescription = description }
    ) {
        AndroidView(
            factory = { view },
            update = { hosted ->
                if (lastApplied.colors != colors) {
                    hostedViews.setColors(hosted, colors)
                    lastApplied.colors = colors
                }
                if (widthDp > 0 &&
                    heightDp > 0 &&
                    (lastApplied.widthDp != widthDp || lastApplied.heightDp != heightDp)
                ) {
                    hostedViews.updateSize(hosted, widthDp.toFloat(), heightDp.toFloat())
                    lastApplied.widthDp = widthDp
                    lastApplied.heightDp = heightDp
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
