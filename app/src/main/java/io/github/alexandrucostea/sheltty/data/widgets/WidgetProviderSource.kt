package io.github.alexandrucostea.sheltty.data.widgets

enum class WidgetPreviewKind { GENERATED, LAYOUT, IMAGE, ICON }

data class WidgetProvider(
    val componentName: String,
    val appLabel: String,
    val label: String,
    val defaultCols: Int,
    val defaultRows: Int,
    val resizeHorizontal: Boolean,
    val resizeVertical: Boolean,
    val hasConfigure: Boolean,
    val reconfigurable: Boolean,
    val previewKind: WidgetPreviewKind
)

fun List<WidgetProvider>.findByComponentOrPackage(componentOrPackage: String): WidgetProvider? =
    firstOrNull {
        it.componentName == componentOrPackage ||
            it.componentName.substringBefore('/') == componentOrPackage
    }

interface WidgetProviderSource {
    fun providers(): List<WidgetProvider>
}
