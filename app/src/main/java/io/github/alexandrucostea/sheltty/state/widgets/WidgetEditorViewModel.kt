package io.github.alexandrucostea.sheltty.state.widgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.byLabel
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.config.ConfigState
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsRepository
import io.github.alexandrucostea.sheltty.data.thenByLabel
import io.github.alexandrucostea.sheltty.data.usage.ScreenTimeRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetCatalogRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetProviderGroup
import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetFlow
import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetStep
import io.github.alexandrucostea.sheltty.domain.widgets.RemoveWidget
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.openAccessSettingsOrNotify
import io.github.alexandrucostea.sheltty.state.problem
import java.util.Collections
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal val BUILT_IN_WIDGET_KINDS = listOf(
    WidgetKind.STATS,
    WidgetKind.LIST,
    WidgetKind.SCREEN_TIME,
    WidgetKind.FOLDER
)

private const val MIN_ROWS = 1
private const val MAX_ROWS = 12
internal const val REMOVE_PAUSE_MS = 500L

private data class PickerMatches(
    val builtIns: List<WidgetKind>,
    val groups: List<WidgetProviderGroup>
)

private data class RowsAndChoices(
    val rows: List<WidgetEditorRow>,
    val folderChoices: List<FolderItem>
)

private data class PickerState(val isOpen: Boolean, val query: String, val matches: PickerMatches)

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetEditorViewModel(
    private val configRepository: ConfigRepository,
    widgetCatalogRepository: WidgetCatalogRepository,
    private val removeWidget: RemoveWidget,
    private val addFlow: AddWidgetFlow,
    private val screenTimeRepository: ScreenTimeRepository,
    appsRepository: AppsRepository,
    shortcutsRepository: ShortcutsRepository,
    private val noticeBus: NoticeBus,
    builtInDisplayName: (WidgetKind) -> String
) : ViewModel() {
    private val pickerOpen = MutableStateFlow(false)
    private val query = MutableStateFlow("")
    private val error = MutableStateFlow<UserMessage?>(null)
    private val editLock = Mutex()
    private var isRemovePaused = false

    val addStep: StateFlow<AddWidgetStep> = addFlow.step

    // Built-ins and app widgets arrive together, so "nothing matches" never flashes.
    private val matches = combine(pickerOpen, query, ::Pair).mapLatest { (open, text) ->
        if (open) {
            PickerMatches(
                widgetCatalogRepository.searchBuiltIns(
                    BUILT_IN_WIDGET_KINDS,
                    text,
                    builtInDisplayName
                ),
                widgetCatalogRepository.searchProvidersGroupedByApp(text)
            )
        } else {
            PickerMatches(BUILT_IN_WIDGET_KINDS, emptyList())
        }
    }

    private val folderChoices =
        combine(appsRepository.visibleApps, shortcutsRepository.state) { appList, shortcutState ->
            (
                appList.map { it.asFolderItem() } +
                    shortcutState.enabledAppShortcuts.map { it.asFolderItem() }
                ).sortedWith(
                byLabel<FolderItem> { it.label }.thenByLabel { it.secondaryLabel.orEmpty() }
            )
        }

    private val rowsAndChoices = combine(
        configRepository.state.filterNotNull(),
        folderChoices,
        ::Pair
    )
        .mapLatest { (state, choices) ->
            val widgets = state.config.widgets
            val providers = if (widgets.any { it.kind == WidgetKind.APP }) {
                widgetCatalogRepository.providers()
            } else {
                emptyList()
            }
            RowsAndChoices(
                WidgetEditorRowsBuilder.build(widgets, choices, providers),
                choices
            )
        }

    private val pickerState = combine(pickerOpen, query, matches, ::PickerState)

    val uiState: StateFlow<WidgetEditorUiState> = combine(
        rowsAndChoices,
        pickerState,
        error
    ) { listed, picker, message ->
        WidgetEditorUiState(
            rows = listed.rows,
            pickerOpen = picker.isOpen,
            query = picker.query,
            builtIns = picker.matches.builtIns,
            groups = picker.matches.groups,
            folderChoices = listed.folderChoices,
            error = message
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), WidgetEditorUiState())

    fun moveUp(index: Int) = move(index, index - 1)

    fun moveDown(index: Int) = move(index, index + 1)

    private fun move(from: Int, to: Int) {
        queueEdit {
            val places = currentWidgets().indices
            if (from in places && to in places) configRepository.moveWidget(from, to) else null
        }
    }

    // A remove goes by position and later rows move up, so a double tap would also remove the
    // next widget.
    fun tryRemove(index: Int): Boolean {
        if (isRemovePaused) return false
        isRemovePaused = true
        val removal = queueEdit { removeWidget(index) }
        viewModelScope.launch {
            removal.join()
            delay(REMOVE_PAUSE_MS)
            isRemovePaused = false
        }
        return true
    }

    fun setRows(index: Int, rows: Int) = changeWidget(index) { widget ->
        if (widget.kind == WidgetKind.STATS) {
            null
        } else {
            widget.copy(rows = rows.coerceIn(MIN_ROWS, MAX_ROWS).toUInt())
        }
    }

    fun setTitle(index: Int, title: String) = changeWidget(index) { widget ->
        val next = title.trim().ifEmpty { null }
        if (widget.title == next) null else widget.copy(title = next)
    }

    fun toggleStat(index: Int, key: StatKey) = changeWidget(index) { widget ->
        if (widget.kind == WidgetKind.STATS) {
            widget.copy(shownStats = widget.shownStats.toggled(key))
        } else {
            null
        }
    }

    fun toggleFolderItem(index: Int, itemId: String) = changeWidget(index) { widget ->
        if (widget.kind == WidgetKind.FOLDER) {
            widget.copy(folderAppAndShortcutIds = widget.folderAppAndShortcutIds.toggled(itemId))
        } else {
            null
        }
    }

    fun swapItems(index: Int, firstId: String, secondId: String) = changeWidget(index) { widget ->
        val ids = widget.folderAppAndShortcutIds.distinct()
        val firstIndex = ids.indexOf(firstId)
        val secondIndex = ids.indexOf(secondId)
        if (widget.kind != WidgetKind.FOLDER ||
            firstIndex < 0 ||
            secondIndex < 0 ||
            firstIndex == secondIndex
        ) {
            null
        } else {
            widget.copy(
                folderAppAndShortcutIds = ids.toMutableList().also {
                    Collections.swap(it, firstIndex, secondIndex)
                }
            )
        }
    }

    private fun <T> List<T>.toggled(item: T): List<T> =
        distinct().let { if (item in it) it - item else it + item }

    fun openPicker() {
        query.value = ""
        pickerOpen.value = true
    }

    fun closePicker() {
        pickerOpen.value = false
    }

    fun setQuery(text: String) {
        query.value = text
    }

    fun addBuiltInWidget(kind: WidgetKind) {
        pickerOpen.value = false
        val needsAccess = kind == WidgetKind.SCREEN_TIME && !screenTimeRepository.hasAccess()
        queueEdit(onSaved = {
            if (needsAccess) screenTimeRepository.openAccessSettingsOrNotify(noticeBus)
        }) { configRepository.addWidget(kind) }
    }

    fun addAppWidget(provider: String) {
        pickerOpen.value = false
        viewModelScope.launch { addFlow.startAddingOrRebinding(provider) }
    }

    fun bindImportedWidget(key: String, provider: String) {
        if (key.isBlank()) return
        viewModelScope.launch { addFlow.startAddingOrRebinding(provider, key) }
    }

    fun onBindResult(granted: Boolean) {
        viewModelScope.launch { addFlow.onBindResult(granted) }
    }

    fun onConfigureResult(ok: Boolean) {
        viewModelScope.launch { addFlow.onConfigureResult(ok) }
    }

    fun dismissAddResult() = addFlow.resetIfFinished()

    fun clearError() {
        error.value = null
    }

    private fun currentWidgets(): List<WidgetConfig> =
        configRepository.state.value?.config?.widgets.orEmpty()

    private fun widgetAt(index: Int): WidgetConfig? = currentWidgets().getOrNull(index)

    private fun changeWidget(index: Int, change: (WidgetConfig) -> WidgetConfig?) {
        queueEdit {
            widgetAt(index)?.let(change)?.let { configRepository.updateWidget(index, it) }
        }
    }

    // Locked, so that each edit reads the list its predecessor wrote.
    private fun queueEdit(onSaved: () -> Unit = {}, edit: suspend () -> ConfigState?): Job =
        viewModelScope.launch {
            editLock.withLock {
                val state = edit() ?: return@withLock
                error.value = state.problem
                if (state.error == null) onSaved()
            }
        }
}
