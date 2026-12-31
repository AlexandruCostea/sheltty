package io.github.alexandrucostea.sheltty.ui.widgets

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.ui.common.TitledFrame

@Composable
internal fun WidgetFrame(
    widget: WidgetUiState,
    actions: WidgetActions,
    tag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    TitledFrame(
        title = widgetTitleText(widget.title),
        tag = tag,
        onRename = { actions.onRename(widget.index, it) },
        content = content
    )
}
