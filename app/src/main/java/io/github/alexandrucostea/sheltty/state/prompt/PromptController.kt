package io.github.alexandrucostea.sheltty.state.prompt

import androidx.lifecycle.SavedStateHandle
import io.github.alexandrucostea.sheltty.core.SearchResults
import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.state.UserMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach

private data class PromptInput(
    val query: String,
    val mode: PromptMode,
    val selectedIndex: Int,
    val error: UserMessage?,
    val showKeyboard: Boolean
)

private data class SearchRequest(
    val mode: PromptMode,
    val query: String,
    val apps: List<AppInfo>,
    val shortcuts: List<ShortcutInfo>,
    val heldAppId: String?
)

@OptIn(ExperimentalCoroutinesApi::class)
class PromptController(
    private val savedStateHandle: SavedStateHandle,
    private val promptSearch: PromptSearch
) {
    private val queries: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")
    private val modes: Flow<PromptMode> =
        savedStateHandle.getStateFlow(KEY_MODE, PromptMode.keyOf(PromptMode.Home))
            .map(PromptMode::fromKey)
    private val selectedIndex = MutableStateFlow(0)
    private val error = MutableStateFlow<UserMessage?>(null)
    private val showKeyboard = MutableStateFlow(true)

    // An id, not a label: two profiles can have apps with the same label.
    private val heldAppId = MutableStateFlow<String?>(null)

    private var lastShortcuts: List<ShortcutInfo> = emptyList()

    val query: String
        get() = queries.value

    val mode: PromptMode
        get() = PromptMode.fromKey(savedStateHandle[KEY_MODE])

    fun states(apps: Flow<List<AppInfo>>, shortcuts: Flow<List<ShortcutInfo>>): Flow<PromptState> {
        val input = combine(
            queries,
            modes,
            selectedIndex,
            error,
            showKeyboard,
            ::PromptInput
        )
        val outcomes = combine(
            modes,
            queries,
            apps,
            shortcuts,
            heldAppId,
            ::SearchRequest
        )
            .onEach { lastShortcuts = it.shortcuts }
            .conflate()
            .mapLatest { request ->
                if (request.mode == PromptMode.Home) {
                    SearchOutcome(request.query, SearchResults())
                } else {
                    promptSearch.searchOrListAppActions(
                        request.query,
                        request.apps,
                        request.shortcuts,
                        request.heldAppId
                    )
                }
            }
        return combine(input, outcomes) { current, outcome ->
            PromptState(
                query = current.query,
                mode = current.mode,
                selectedIndex = current.selectedIndex,
                error = current.error,
                appActions = outcome.appActions,
                showKeyboard = current.showKeyboard
            ).withResults(outcome.results, forQuery = outcome.query)
        }
    }

    suspend fun stateWithCurrentResults(
        shown: PromptState,
        query: String,
        visibleApps: List<AppInfo>
    ): PromptState {
        if (shown.resultsQuery == query) return shown
        val outcome = promptSearch.searchOrListAppActions(
            query,
            visibleApps,
            lastShortcuts,
            heldAppId.value
        )
        return shown.copy(query = query, selectedIndex = 0, appActions = outcome.appActions)
            .withResults(outcome.results, forQuery = query)
    }

    fun openSearch() {
        setMode(PromptMode.Search)
        error.value = null
        showKeyboard.value = true
    }

    fun closeSearch() {
        savedStateHandle[KEY_QUERY] = ""
        setMode(PromptMode.Home)
        selectedIndex.value = 0
        error.value = null
        showKeyboard.value = true
        heldAppId.value = null
    }

    fun holdApp(app: AppInfo, visibleApps: List<AppInfo>) {
        heldAppId.value = app.id
        changeQuery("${app.label}@", visibleApps)
        showKeyboard.value = false
    }

    fun changeQuery(query: String, visibleApps: List<AppInfo>) {
        savedStateHandle[KEY_QUERY] = query
        setMode(PromptMode.Search)
        selectedIndex.value = 0
        error.value = null
        showKeyboard.value = true
        val heldLabel = visibleApps.firstOrNull { it.id == heldAppId.value }?.label
        val typedAppLabel = query.substringBefore('@', "").trim()
        if (heldLabel == null || !heldLabel.equals(typedAppLabel, ignoreCase = true)) {
            heldAppId.value = null
        }
    }

    fun append(text: String, visibleApps: List<AppInfo>) {
        changeQuery(query + text, visibleApps)
    }

    fun moveSelection(shown: PromptState, delta: Int) {
        selectedIndex.value = shown.moveSelection(delta).selectedIndex
    }

    fun showError(message: UserMessage?) {
        error.value = message
    }

    private fun setMode(mode: PromptMode) {
        savedStateHandle[KEY_MODE] = PromptMode.keyOf(mode)
    }

    companion object {
        const val KEY_QUERY = "prompt_query"
        const val KEY_MODE = "prompt_mode"
    }
}
