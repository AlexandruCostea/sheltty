package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.state.widgets.WidgetTitle

@StringRes
fun widgetKindNameResource(kind: WidgetKind): Int = when (kind) {
    WidgetKind.STATS -> R.string.widget_name_stats
    WidgetKind.LIST -> R.string.widget_name_list
    WidgetKind.SCREEN_TIME -> R.string.screen_time_title
    WidgetKind.FOLDER -> R.string.widget_name_folder
    WidgetKind.APP -> R.string.widget_tag_app
}

@Composable
fun widgetTitleText(title: WidgetTitle): String = when (title) {
    is WidgetTitle.Text -> title.text
    is WidgetTitle.KindName -> stringResource(widgetKindNameResource(title.kind))
}
