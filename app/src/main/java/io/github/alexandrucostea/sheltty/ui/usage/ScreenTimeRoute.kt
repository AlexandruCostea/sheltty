package io.github.alexandrucostea.sheltty.ui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexandrucostea.sheltty.state.usage.ScreenTimeViewModel
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun ScreenTimeRoute(viewModel: ScreenTimeViewModel, chrome: ScreenChrome, onDone: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Also fires when the screen first shows.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.reloadKeepingSelection()
    }
    ScreenTimeScreen(
        uiState = uiState,
        chrome = chrome,
        onSelectDay = viewModel::selectDay,
        onAllowAccess = viewModel::openAccessSettingsOrNotify,
        onDone = onDone
    )
}
