package io.github.alexandrucostea.sheltty.state.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alexandrucostea.sheltty.core.ConfigValue
import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.oneShotEventFlow
import io.github.alexandrucostea.sheltty.state.problem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val keepSystemBar: Boolean = false,
    val hiddenApps: List<AppInfo> = emptyList(),
    val error: UserMessage? = null
)

enum class SettingsEffect { USAGE_ACCESS, DISPLAY_SETTINGS, DEFAULT_HOME_APP }

class SettingsViewModel(
    private val configRepository: ConfigRepository,
    private val appsRepository: AppsRepository
) : ViewModel() {
    private val error = MutableStateFlow<UserMessage?>(null)
    private val mutableEffects = oneShotEventFlow<SettingsEffect>()

    val effects: SharedFlow<SettingsEffect> = mutableEffects.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        configRepository.state.filterNotNull(),
        appsRepository.hiddenApps,
        error
    ) { state, hidden, message ->
        SettingsUiState(
            keepSystemBar = state.config.statusBar.keepSystemBar,
            hiddenApps = hidden,
            error = message
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), SettingsUiState())

    fun setKeepSystemBar(keep: Boolean) {
        viewModelScope.launch {
            error.value =
                configRepository.setValueAtPath(
                    "status_bar.keep_system_bar",
                    ConfigValue.Flag(keep)
                ).problem
        }
    }

    fun unhide(id: String) {
        viewModelScope.launch { appsRepository.unhide(id) }
    }

    fun openUsageAccess() {
        mutableEffects.tryEmit(SettingsEffect.USAGE_ACCESS)
    }

    fun openDisplaySettings() {
        mutableEffects.tryEmit(SettingsEffect.DISPLAY_SETTINGS)
    }

    fun openDefaultHomeApp() {
        mutableEffects.tryEmit(SettingsEffect.DEFAULT_HOME_APP)
    }
}
