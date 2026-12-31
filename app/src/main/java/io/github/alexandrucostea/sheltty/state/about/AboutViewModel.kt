package io.github.alexandrucostea.sheltty.state.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alexandrucostea.sheltty.data.about.AboutBlock
import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import io.github.alexandrucostea.sheltty.data.about.AboutRepository
import io.github.alexandrucostea.sheltty.state.UserMessage
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AboutUiState(
    val version: String = "",
    val document: AboutDocument? = null,
    val blocks: List<AboutBlock>? = null,
    val error: UserMessage? = null
)

class AboutViewModel(private val aboutRepository: AboutRepository) : ViewModel() {
    private val state = MutableStateFlow(AboutUiState())
    val uiState: StateFlow<AboutUiState> = state.asStateFlow()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            val version = aboutRepository.version()
            state.update { it.copy(version = version) }
        }
    }

    fun open(document: AboutDocument) {
        val shown = state.value
        if (shown.document == document && shown.blocks != null) return
        loadJob?.cancel()
        state.update { it.copy(document = document, blocks = null, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val blocks = aboutRepository.readBlocks(document)
                state.update { it.copy(blocks = blocks) }
            } catch (exception: IOException) {
                state.update { it.copy(error = UserMessage.CouldNotRead(exception.message)) }
            }
        }
    }
}
