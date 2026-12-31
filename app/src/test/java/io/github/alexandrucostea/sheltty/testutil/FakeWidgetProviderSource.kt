package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.widgets.WidgetPreviewKind
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProvider
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProviderSource

class FakeWidgetProviderSource(var entries: List<WidgetProvider> = emptyList()) :
    WidgetProviderSource {
    var calls = 0

    override fun providers(): List<WidgetProvider> {
        calls += 1
        return entries
    }
}

fun provider(
    provider: String,
    appLabel: String = "App",
    label: String = "Widget",
    reconfigurable: Boolean = false
) = WidgetProvider(
    componentName = provider,
    appLabel = appLabel,
    label = label,
    defaultCols = 4,
    defaultRows = 2,
    resizeHorizontal = true,
    resizeVertical = true,
    hasConfigure = reconfigurable,
    reconfigurable = reconfigurable,
    previewKind = WidgetPreviewKind.ICON
)
