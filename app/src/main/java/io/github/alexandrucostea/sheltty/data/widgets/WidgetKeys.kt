package io.github.alexandrucostea.sheltty.data.widgets

import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind

internal fun List<WidgetConfig>.widgetKeysOfKind(kind: WidgetKind): Set<String> =
    filter { it.kind == kind }
        .mapNotNull { widget -> widget.savedDataKey?.takeIf { it.isNotBlank() } }
        .toSet()
