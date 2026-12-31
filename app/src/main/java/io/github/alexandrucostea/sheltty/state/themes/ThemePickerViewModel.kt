package io.github.alexandrucostea.sheltty.state.themes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.themes.ThemeEntry
import io.github.alexandrucostea.sheltty.data.themes.ThemeRepository
import io.github.alexandrucostea.sheltty.data.themes.ThemeResult
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ThemePickerUiState(
    val themes: List<ThemeEntry> = emptyList(),
    val activeName: String = "",
    val error: UserMessage? = null
)

class ThemePickerViewModel(
    private val themeRepository: ThemeRepository,
    configRepository: ConfigRepository,
    private val noticeBus: NoticeBus
) : ViewModel() {
    private val error = MutableStateFlow<UserMessage?>(null)

    val uiState: StateFlow<ThemePickerUiState> = combine(
        themeRepository.bundledThemes,
        configRepository.state.filterNotNull(),
        error
    ) { catalog, configState, message ->
        ThemePickerUiState(
            themes = catalog,
            activeName = configState.config.theme.name,
            error = message
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), ThemePickerUiState())

    fun selectTheme(name: String) {
        viewModelScope.launch {
            when (val result = themeRepository.selectTheme(name)) {
                is ThemeResult.Success -> {
                    error.value = null
                    noticeBus.post(Notice(UserMessage.ThemeChanged(result.theme.name)))
                }
                is ThemeResult.Failure -> error.value = result.error.toUserMessage()
            }
        }
    }
}
