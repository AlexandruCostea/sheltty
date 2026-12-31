package io.github.alexandrucostea.sheltty.ui.about

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import io.github.alexandrucostea.sheltty.state.about.AboutViewModel
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome

@Composable
fun AboutRoute(
    screen: Screen.About,
    viewModel: AboutViewModel,
    chrome: ScreenChrome,
    onOpenDocument: (AboutDocument) -> Unit,
    onOpenSource: () -> Unit,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AboutScreen(
        screen = screen,
        uiState = uiState,
        chrome = chrome,
        onLoadDocument = viewModel::open,
        onOpenDocument = onOpenDocument,
        onOpenSource = onOpenSource,
        onBack = onBack
    )
}
