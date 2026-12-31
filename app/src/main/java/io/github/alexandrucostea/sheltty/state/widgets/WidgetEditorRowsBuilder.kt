package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProvider
import io.github.alexandrucostea.sheltty.data.widgets.findByComponentOrPackage

object WidgetEditorRowsBuilder {
    fun build(
        widgets: List<WidgetConfig>,
        folderChoices: List<FolderItem>,
        providers: List<WidgetProvider>
    ): List<WidgetEditorRow> {
        val labels = folderChoices.associate { it.id to it.label }
        return widgets.mapIndexed { index, widget ->
            val fallback = widget.appWidgetProvider?.let(WidgetTitle::Text)
                ?: WidgetTitle.KindName(widget.kind)
            val distinctItems = widget.folderAppAndShortcutIds.distinct()
            val defaultName = if (widget.kind == WidgetKind.FOLDER) {
                folderTitle(
                    customTitle = null,
                    itemLabels = distinctItems.mapNotNull { labels[it] },
                    fallback = fallback
                )
            } else {
                fallback
            }
            val providerEntry = widget.appWidgetProvider?.let(
                providers::findByComponentOrPackage
            )
            WidgetEditorRow(
                index = index,
                widget = widget,
                title = widget.title?.takeIf { it.isNotBlank() }?.let(WidgetTitle::Text)
                    ?: defaultName,
                defaultTitle = defaultName,
                canMoveUp = index > 0,
                canMoveDown = index < widgets.lastIndex,
                providerAppLabel = widget.appWidgetProvider?.let {
                    providerEntry?.appLabel ?: it.substringBefore('/')
                },
                canReconfigure = widget.kind == WidgetKind.APP &&
                    widget.savedDataKey != null &&
                    providerEntry?.reconfigurable == true
            )
        }
    }
}
