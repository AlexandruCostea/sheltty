package io.github.alexandrucostea.sheltty.ui.widgets

import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.core.WidgetKind

class WidgetEditorActions(
    val onOpenPicker: () -> Unit,
    val onClosePicker: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onAddBuiltIn: (WidgetKind) -> Unit,
    val onAddApp: (provider: String) -> Unit,
    val onMoveUp: (index: Int) -> Unit,
    val onMoveDown: (index: Int) -> Unit,
    val onRemove: (index: Int) -> Boolean,
    val onSetTitle: (index: Int, title: String) -> Unit,
    val onSetRows: (index: Int, rows: Int) -> Unit,
    val onToggleStat: (index: Int, key: StatKey) -> Unit,
    val onReconfigure: (key: String) -> Unit
)
