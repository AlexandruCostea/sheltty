package io.github.alexandrucostea.sheltty.state.config

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alexandrucostea.sheltty.core.HighlightedConfigLine
import io.github.alexandrucostea.sheltty.data.config.ConfigError
import io.github.alexandrucostea.sheltty.data.config.ConfigHighlighter
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.config.ConfigState
import io.github.alexandrucostea.sheltty.domain.config.FindImportLosses
import io.github.alexandrucostea.sheltty.domain.config.ImportLosses
import io.github.alexandrucostea.sheltty.domain.config.ReloadConfigAndCleanUp
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.oneShotEventFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ConfigEffect { PICK_EXPORT_TARGET, PICK_IMPORT_SOURCE, CLOSE }

private data class ShownConfig(val config: ConfigState, val isImportDraft: Boolean)

private data class HighlightedSource(val text: String, val lines: List<HighlightedConfigLine>)

@OptIn(ExperimentalCoroutinesApi::class)
class ConfigViewModel(
    private val configRepository: ConfigRepository,
    highlighter: ConfigHighlighter,
    private val noticeBus: NoticeBus,
    private val reloadConfigAndCleanUp: ReloadConfigAndCleanUp,
    private val findImportLosses: FindImportLosses
) : ViewModel() {
    private val mutableEffects = oneShotEventFlow<ConfigEffect>()
    private val draft = MutableStateFlow<ConfigState?>(null)
    private val loss = MutableStateFlow<ImportLosses?>(null)
    private val reading = MutableStateFlow(false)

    private val fileError = MutableStateFlow<ConfigError?>(null)
    private var readJob: Job? = null
    private var lossJob: Job? = null

    // Never cancelled: a write that happened must still reach reloadConfigAndCleanUp.
    private var applyJob: Job? = null

    val effects: SharedFlow<ConfigEffect> = mutableEffects.asSharedFlow()

    private val shown = combine(configRepository.state.filterNotNull(), draft) { stored, picked ->
        ShownConfig(picked ?: stored, isImportDraft = picked != null)
    }

    private val highlighted = shown
        .map { it.config.rawText }
        .distinctUntilChanged()
        .mapLatest { text -> HighlightedSource(text, highlighter.highlight(text)) }

    val uiState: StateFlow<ConfigUiState> = combine(
        shown,
        highlighted,
        fileError,
        loss,
        reading
    ) { current, source, failed, lost, busy ->
        val state = current.config
        ConfigUiState(
            lines = markedConfigLines(
                source.text,
                source.lines,
                errorLine = state.error?.line ?: failed?.line
            ),
            unknownKeys = state.config.unknownKeys,
            error = failed ?: state.error,
            importing = current.isImportDraft,
            reading = busy,
            canFinish = !busy && state.error?.line == null,
            loss = lost
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), ConfigUiState())

    fun requestExport() {
        mutableEffects.tryEmit(ConfigEffect.PICK_EXPORT_TARGET)
    }

    fun requestImport() {
        mutableEffects.tryEmit(ConfigEffect.PICK_IMPORT_SOURCE)
    }

    fun onExportPicked(uri: String) {
        viewModelScope.launch {
            val error = configRepository.exportTo(uri)
            fileError.value = error
            if (error == null) noticeBus.post(Notice(UserMessage.ConfigExported))
        }
    }

    fun onImportPicked(uri: String) {
        readJob?.cancel()
        // Nothing older may be applied while the newer file is on its way.
        lossJob?.cancel()
        loss.value = null
        reading.value = true
        readJob = viewModelScope.launch {
            fileError.value = null
            val read = configRepository.previewImport(uri)
            val error = read.error
            if (error != null && error.line == null) {
                fileError.value = error
            } else {
                draft.value = read
            }
            // Not in a `finally`: a replaced read must not end the newer one's.
            reading.value = false
        }
    }

    fun applyDraftOrClose() {
        if (reading.value || lossJob?.isActive == true || applyJob?.isActive == true) return
        val picked = draft.value
        val state = picked ?: configRepository.state.value ?: return
        if (state.error?.line != null) return
        if (picked == null) {
            mutableEffects.tryEmit(ConfigEffect.CLOSE)
            return
        }
        lossJob = viewModelScope.launch {
            val losses = findImportLosses(picked)
            if (losses.isEmpty) {
                applyDraft(picked)
            } else {
                loss.value = losses
            }
        }
    }

    fun confirmImport() {
        val picked = draft.value
        if (reading.value || loss.value == null || picked == null) return
        loss.value = null
        applyDraft(picked)
    }

    fun dismissLossWarning() {
        loss.value = null
    }

    fun cancel() {
        discardImport()
        mutableEffects.tryEmit(ConfigEffect.CLOSE)
    }

    fun discardImport() {
        readJob?.cancel()
        lossJob?.cancel()
        draft.value = null
        loss.value = null
        fileError.value = null
        reading.value = false
    }

    private fun applyDraft(picked: ConfigState) {
        applyJob = viewModelScope.launch {
            val error = configRepository.saveImportIfValid(picked.rawText)
            fileError.value = error
            if (error == null) {
                // Its own job, so the notice and the close don't wait for the clean-up.
                viewModelScope.launch { reloadConfigAndCleanUp() }
                noticeBus.post(Notice(UserMessage.ConfigImported))
                draft.compareAndSet(picked, null)
                mutableEffects.tryEmit(ConfigEffect.CLOSE)
            }
        }
    }
}
