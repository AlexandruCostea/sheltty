package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.WidgetKind

sealed interface WidgetTitle {
    data class Text(val text: String) : WidgetTitle

    data class KindName(val kind: WidgetKind) : WidgetTitle
}
