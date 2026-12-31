package io.github.alexandrucostea.sheltty.ui.config

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexandrucostea.sheltty.state.config.ConfigViewModel
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun ConfigRoute(viewModel: ConfigViewModel, chrome: ScreenChrome) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ConfigScreen(
        uiState = uiState,
        chrome = chrome,
        onExport = viewModel::requestExport,
        onImport = viewModel::requestImport,
        onDone = viewModel::applyDraftOrClose,
        onCancel = viewModel::cancel,
        onConfirmImport = viewModel::confirmImport,
        onDismissLoss = viewModel::dismissLossWarning
    )
}
