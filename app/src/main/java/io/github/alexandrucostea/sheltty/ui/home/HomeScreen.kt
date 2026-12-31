package io.github.alexandrucostea.sheltty.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import io.github.alexandrucostea.sheltty.state.home.HomeUiState
import io.github.alexandrucostea.sheltty.state.home.homeLayoutFor
import io.github.alexandrucostea.sheltty.state.prompt.PromptMode
import io.github.alexandrucostea.sheltty.ui.common.LocalNameFieldListener
import io.github.alexandrucostea.sheltty.ui.common.StatusBarRow
import io.github.alexandrucostea.sheltty.ui.prompt.PromptActions
import io.github.alexandrucostea.sheltty.ui.prompt.PromptBar
import io.github.alexandrucostea.sheltty.ui.prompt.ResultList
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme
import io.github.alexandrucostea.sheltty.ui.widgets.HostedWidgetViews
import io.github.alexandrucostea.sheltty.ui.widgets.WidgetActions

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    promptActions: PromptActions,
    onOpenCrab: () -> Unit,
    hostedWidgetViews: HostedWidgetViews,
    widgetActions: WidgetActions
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val mode by rememberUpdatedState(uiState.prompt.mode)
    // A count, not a flag: a second name field can open before the first one closes.
    val openNameFields = remember { mutableIntStateOf(0) }
    val onNameFieldOpenChange =
        remember { { isOpen: Boolean -> openNameFields.intValue += if (isOpen) 1 else -1 } }
    val isRenamingWidget = uiState.prompt.mode == PromptMode.Home && openNameFields.intValue > 0

    // Clearing the focus saves a widget name that is being edited.
    LaunchedEffect(uiState.scrollToTopRequests) {
        if (uiState.scrollToTopRequests > 0) {
            focusManager.clearFocus()
            scrollState.scrollTo(0)
        }
    }

    val swipeGestureModifier = rememberSwipeUpToSearch(
        mode = uiState.prompt.mode,
        openNameFields = openNameFields,
        onOpenSearch = promptActions.onOpenSearch
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            // Only taps that nothing else took reach this.
            .pointerInput(Unit) {
                detectTapGestures { if (mode == PromptMode.Home) focusManager.clearFocus() }
            }
            .then(swipeGestureModifier)
    ) {
        val layout = homeLayoutFor(maxWidth.value.toInt())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(spacing.lg)
        ) {
            StatusBarRow(status = uiState.statusBar)
            Spacer(Modifier.height(spacing.md))
            uiState.configError?.let { error ->
                ConfigErrorBanner(error = error)
                Spacer(Modifier.height(spacing.sm))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.prompt.mode == PromptMode.Search) {
                    ResultList(
                        prompt = uiState.prompt,
                        hasShortcutHostPermission = uiState.hasShortcutHostPermission,
                        shortcutAppLabels = uiState.shortcutAppLabels,
                        shortcutCountByAppId = uiState.shortcutCountByAppId,
                        onOpenEntry = promptActions.onOpenEntry,
                        onRunCommand = promptActions.onRunCommand,
                        onHoldApp = widgetActions.onHoldApp,
                        onRunAppAction = promptActions.onRunAppAction,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CompositionLocalProvider(
                        LocalNameFieldListener provides onNameFieldOpenChange
                    ) {
                        ScrollingWidgetArea(
                            layout = layout,
                            uiState = uiState,
                            scrollState = scrollState,
                            onOpenCrab = onOpenCrab,
                            hostedWidgetViews = hostedWidgetViews,
                            widgetActions = widgetActions
                        )
                    }
                }
            }
            // Always composed, so its effects don't run again when the box returns.
            if (!isRenamingWidget || uiState.notice != null || uiState.prompt.error != null) {
                Spacer(Modifier.height(spacing.md))
            }
            PromptBar(
                prompt = uiState.prompt,
                notice = uiState.notice,
                onOpenSearch = promptActions.onOpenSearch,
                onQueryChange = promptActions.onQueryChange,
                onMoveSelection = promptActions.onMoveSelection,
                onSubmit = promptActions.onSubmit,
                onEscape = promptActions.onEscape,
                showBox = !isRenamingWidget
            )
        }
    }
}
