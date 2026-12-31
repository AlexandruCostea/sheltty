package io.github.alexandrucostea.sheltty.ui.themes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexandrucostea.sheltty.state.themes.ThemePickerViewModel
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun ThemePickerRoute(viewModel: ThemePickerViewModel, chrome: ScreenChrome, onDone: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ThemePickerScreen(
        uiState = uiState,
        chrome = chrome,
        onSelectTheme = viewModel::selectTheme,
        onDone = onDone
    )
}
