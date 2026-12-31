package io.github.alexandrucostea.sheltty.state.shortcuts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutAppGroup
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsRepository
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.UserMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val ACTION_FILTER_THRESHOLD = 6

private data class SearchInput(
    val available: List<ShortcutInfo>,
    val configActivities: List<ShortcutConfigActivity>,
    val picker: ShortcutPicker,
    val appQuery: String,
    val actionQuery: String
)

private data class SearchMatches(
    val apps: List<ShortcutAppGroup> = emptyList(),
    val picker: ShortcutPicker,
    val rankedActionKeys: List<String> = emptyList()
)

private data class PickerStatus(
    val picker: ShortcutPicker,
    val loading: Boolean,
    val configActivities: List<ShortcutConfigActivity>,
    val error: UserMessage?
)

private data class SearchQueries(val app: String, val action: String)

@OptIn(ExperimentalCoroutinesApi::class)
class ShortcutsViewModel(
    private val shortcutsRepository: ShortcutsRepository,
    private val noticeBus: NoticeBus
) : ViewModel() {
    private val picker = MutableStateFlow<ShortcutPicker>(ShortcutPicker.Closed)
    private val pickerLoading = MutableStateFlow(false)
    private val configActivities = MutableStateFlow<List<ShortcutConfigActivity>>(emptyList())
    private val appSearchQuery = MutableStateFlow("")
    private val actionSearchQuery = MutableStateFlow("")
    private val error = MutableStateFlow<UserMessage?>(null)
    private var pickerLoadJob: Job? = null

    private var backClosesPicker = false

    private val searchMatches: Flow<SearchMatches> = combine(
        shortcutsRepository.state.map { it.availableAppShortcuts }.distinctUntilChanged(),
        configActivities,
        picker,
        appSearchQuery,
        actionSearchQuery,
        ::SearchInput
    ).mapLatest(::search)

    private val pickerStatus: Flow<PickerStatus> = combine(
        picker,
        pickerLoading,
        configActivities,
        error,
        ::PickerStatus
    )

    private val searchQueries: Flow<SearchQueries> =
        combine(appSearchQuery, actionSearchQuery, ::SearchQueries)

    val uiState: StateFlow<ShortcutsUiState> = combine(
        shortcutsRepository.state,
        pickerStatus,
        searchQueries,
        searchMatches
    ) { state, status, queries, matches ->
        val allActions = (status.picker as? ShortcutPicker.AppActions)?.let { target ->
            ShortcutPickerOptionsBuilder.appActions(
                packageName = target.packageName,
                available = state.availableAppShortcuts,
                enabledIds = state.enabledAppShortcuts.mapTo(HashSet()) { it.id },
                configActivities = status.configActivities
            )
        }.orEmpty()
        ShortcutsUiState(
            hasHostPermission = state.hasHostPermission,
            enabledShortcuts = state.enabledAppShortcuts,
            picker = status.picker,
            pickerLoading = status.loading,
            appSearchQuery = queries.app,
            appGroups = matches.apps,
            actionSearchQuery = queries.action,
            appActions = visibleActions(allActions, queries.action, status.picker, matches),
            hasManyAppActions = allActions.size > ACTION_FILTER_THRESHOLD,
            error = status.error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), ShortcutsUiState())

    private suspend fun search(input: SearchInput): SearchMatches = when (input.picker) {
        ShortcutPicker.Closed -> SearchMatches(picker = input.picker)
        ShortcutPicker.AppList -> SearchMatches(
            picker = input.picker,
            apps = shortcutsRepository.searchAppGroups(
                ShortcutPickerOptionsBuilder.appGroups(input.available, input.configActivities),
                input.appQuery
            )
        )
        is ShortcutPicker.AppActions -> {
            val actions = ShortcutPickerOptionsBuilder.appActions(
                packageName = input.picker.packageName,
                available = input.available,
                enabledIds = emptySet(),
                configActivities = input.configActivities
            )
            val matched = shortcutsRepository.searchByLabel(
                actions,
                input.actionQuery,
                uniqueId = { it.key },
                label = { it.label }
            )
            SearchMatches(picker = input.picker, rankedActionKeys = matched.map { it.key })
        }
    }

    // Matches arrive after the picker changes, so another app's may still be at hand.
    private fun visibleActions(
        all: List<AppActionOption>,
        query: String,
        target: ShortcutPicker,
        matches: SearchMatches
    ): List<AppActionOption> {
        if (query.isBlank() || matches.picker != target) return all
        val byKey = all.associateBy { it.key }
        return matches.rankedActionKeys.mapNotNull(byKey::get)
    }

    fun openAppShortcut(shortcut: ShortcutInfo) {
        viewModelScope.launch {
            error.value =
                if (shortcutsRepository.open(shortcut.id)) {
                    null
                } else {
                    UserMessage.CouldNotOpen(shortcut.label)
                }
        }
    }

    fun disableAppShortcut(shortcut: ShortcutInfo) {
        viewModelScope.launch {
            shortcutsRepository.disableAppShortcut(shortcut.id, unpinIfPinned = shortcut.pinned)
            error.value = null
        }
    }

    fun openAppPicker() = openPicker(ShortcutPicker.AppList)

    fun openAppActions(packageName: String, appLabel: String) {
        openPicker(ShortcutPicker.AppActions(packageName, appLabel))
        backClosesPicker = true
    }

    private fun openPicker(target: ShortcutPicker) {
        closePicker()
        picker.value = target
        pickerLoading.value = true
        error.value = null
        pickerLoadJob = viewModelScope.launch {
            configActivities.value = shortcutsRepository.loadShortcutConfigActivities()
            pickerLoading.value = false
        }
    }

    fun setAppSearchQuery(query: String) {
        appSearchQuery.value = query
    }

    fun selectApp(app: ShortcutAppGroup) {
        backClosesPicker = false
        actionSearchQuery.value = ""
        picker.value = ShortcutPicker.AppActions(app.packageName, app.appLabel)
    }

    fun setActionSearchQuery(query: String) {
        actionSearchQuery.value = query
    }

    fun enableAppShortcut(action: AppActionOption.Published) {
        if (action.enabled) return
        closePicker()
        viewModelScope.launch {
            shortcutsRepository.enableAppShortcut(action.id)
            noticeBus.post(Notice(UserMessage.ShortcutEnabled(action.label)))
        }
    }

    fun navigateBackInPicker() {
        when (picker.value) {
            is ShortcutPicker.AppActions -> if (backClosesPicker) {
                closePicker()
            } else {
                actionSearchQuery.value = ""
                picker.value = ShortcutPicker.AppList
            }
            ShortcutPicker.AppList, ShortcutPicker.Closed -> closePicker()
        }
    }

    fun closePicker() {
        backClosesPicker = false
        pickerLoadJob?.cancel()
        pickerLoadJob = null
        picker.value = ShortcutPicker.Closed
        pickerLoading.value = false
        appSearchQuery.value = ""
        actionSearchQuery.value = ""
    }

    fun reportConfigLaunchFailure(label: String) {
        closePicker()
        error.value = UserMessage.CouldNotOpen(label)
    }
}
