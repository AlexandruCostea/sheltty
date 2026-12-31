package io.github.alexandrucostea.sheltty.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexandrucostea.sheltty.state.settings.SettingsViewModel
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    chrome: ScreenChrome,
    onOpenAbout: () -> Unit,
    onDone: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        uiState = uiState,
        chrome = chrome,
        onKeepSystemBarChange = viewModel::setKeepSystemBar,
        onUnhideApp = viewModel::unhide,
        onOpenUsageAccess = viewModel::openUsageAccess,
        onOpenDisplaySettings = viewModel::openDisplaySettings,
        onOpenDefaultHomeApp = viewModel::openDefaultHomeApp,
        onOpenAbout = onOpenAbout,
        onDone = onDone
    )
}
