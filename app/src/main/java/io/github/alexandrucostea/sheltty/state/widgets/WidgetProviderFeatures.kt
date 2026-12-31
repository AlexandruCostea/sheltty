package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.data.widgets.WidgetProvider

enum class WidgetProviderFeature { RESIZABLE, HAS_SETUP }

fun WidgetProvider.features(): List<WidgetProviderFeature> = listOfNotNull(
    WidgetProviderFeature.RESIZABLE.takeIf { resizeHorizontal || resizeVertical },
    WidgetProviderFeature.HAS_SETUP.takeIf { hasConfigure }
)
