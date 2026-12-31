package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProviderGroup
import io.github.alexandrucostea.sheltty.state.UserMessage

data class WidgetEditorRow(
    val index: Int,
    val widget: WidgetConfig,
    val title: WidgetTitle,
    val defaultTitle: WidgetTitle,
    val canMoveUp: Boolean,
    val canMoveDown: Boolean,
    val providerAppLabel: String?,
    val canReconfigure: Boolean
) {
    val isStats: Boolean get() = widget.kind == WidgetKind.STATS

    val isApp: Boolean get() = widget.kind == WidgetKind.APP

    val isFolder: Boolean get() = widget.kind == WidgetKind.FOLDER
}

data class WidgetEditorUiState(
    val rows: List<WidgetEditorRow> = emptyList(),
    val pickerOpen: Boolean = false,
    val query: String = "",
    val builtIns: List<WidgetKind> = BUILT_IN_WIDGET_KINDS,
    val groups: List<WidgetProviderGroup> = emptyList(),
    val folderChoices: List<FolderItem> = emptyList(),
    val error: UserMessage? = null
)
