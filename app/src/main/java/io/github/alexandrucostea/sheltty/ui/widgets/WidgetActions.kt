package io.github.alexandrucostea.sheltty.ui.widgets

class WidgetActions(
    val onToggleItem: (key: String, line: UInt) -> Unit,
    val onSwapListItems: (key: String, firstLine: UInt, secondLine: UInt) -> Unit,
    val onAddListItem: (key: String) -> Unit,
    val onClearDone: (key: String) -> Unit,
    val onOpenList: (key: String) -> Unit,
    val onOpenFolder: (widgetIndex: Int) -> Unit,
    val onOpenFolderItems: (widgetIndex: Int) -> Unit,
    val onRename: (index: Int, title: String) -> Unit,
    val onSwapFolderItems: (widgetIndex: Int, firstId: String, secondId: String) -> Unit,
    val onOpenShortcut: (String) -> Unit,
    val onHoldApp: (String) -> Unit,
    val onOpenApp: (String) -> Unit,
    val onOpenScreenTime: () -> Unit,
    val onAllowAccess: () -> Unit,
    val onBind: (key: String, provider: String) -> Unit,
    val onRemove: (index: Int) -> Unit
)
