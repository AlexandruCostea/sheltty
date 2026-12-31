package io.github.alexandrucostea.sheltty

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.alexandrucostea.sheltty.core.MatchedCommand
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.platform.AddWidgetStepHandler
import io.github.alexandrucostea.sheltty.platform.AppContainer
import io.github.alexandrucostea.sheltty.platform.HardwareKeyAction
import io.github.alexandrucostea.sheltty.platform.HardwareKeyMapper
import io.github.alexandrucostea.sheltty.platform.HostedWidgetViewsAdapter
import io.github.alexandrucostea.sheltty.platform.StatusBarVisibility
import io.github.alexandrucostea.sheltty.platform.SystemScreenLauncher
import io.github.alexandrucostea.sheltty.platform.aboutViewModelFactory
import io.github.alexandrucostea.sheltty.platform.configViewModelFactory
import io.github.alexandrucostea.sheltty.platform.homeViewModelFactory
import io.github.alexandrucostea.sheltty.platform.promptActionsOf
import io.github.alexandrucostea.sheltty.platform.screenTimeViewModelFactory
import io.github.alexandrucostea.sheltty.platform.settingsViewModelFactory
import io.github.alexandrucostea.sheltty.platform.shortcutsViewModelFactory
import io.github.alexandrucostea.sheltty.platform.themePickerViewModelFactory
import io.github.alexandrucostea.sheltty.platform.widgetActionsOf
import io.github.alexandrucostea.sheltty.platform.widgetEditorViewModelFactory
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeKind
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.about.AboutViewModel
import io.github.alexandrucostea.sheltty.state.config.ConfigEffect
import io.github.alexandrucostea.sheltty.state.config.ConfigViewModel
import io.github.alexandrucostea.sheltty.state.home.HomeEffect
import io.github.alexandrucostea.sheltty.state.home.HomeUiState
import io.github.alexandrucostea.sheltty.state.home.HomeViewModel
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.state.prompt.PromptCommand
import io.github.alexandrucostea.sheltty.state.settings.SettingsViewModel
import io.github.alexandrucostea.sheltty.state.shortcuts.ShortcutsViewModel
import io.github.alexandrucostea.sheltty.state.themes.ThemePickerViewModel
import io.github.alexandrucostea.sheltty.state.usage.ScreenTimeViewModel
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorViewModel
import io.github.alexandrucostea.sheltty.ui.ScreenViewModels
import io.github.alexandrucostea.sheltty.ui.ShelttyApp
import io.github.alexandrucostea.sheltty.ui.ThemeErrorScreen
import kotlinx.coroutines.launch

open class MainActivity : ComponentActivity() {
    private val appContainer by lazy { AppContainer.get(this) }
    private val hostedWidgetViews by lazy {
        HostedWidgetViewsAdapter(appContainer.widgetHost, System.identityHashCode(this))
    }

    private val homeViewModel: HomeViewModel by viewModels { appContainer.homeViewModelFactory() }
    private val shortcutsViewModel: ShortcutsViewModel by viewModels {
        appContainer.shortcutsViewModelFactory()
    }
    private val widgetEditorViewModel: WidgetEditorViewModel by viewModels {
        appContainer.widgetEditorViewModelFactory()
    }
    private val settingsViewModel: SettingsViewModel by viewModels {
        appContainer.settingsViewModelFactory()
    }
    private val themePickerViewModel: ThemePickerViewModel by viewModels {
        appContainer.themePickerViewModelFactory()
    }
    private val screenTimeViewModel: ScreenTimeViewModel by viewModels {
        appContainer.screenTimeViewModelFactory()
    }
    private val aboutViewModel: AboutViewModel by viewModels {
        appContainer.aboutViewModelFactory()
    }
    private val configViewModel: ConfigViewModel by viewModels {
        appContainer.configViewModelFactory()
    }

    private val widgetActions by lazy {
        widgetActionsOf(homeViewModel, widgetEditorViewModel, screenTimeViewModel)
    }

    private val promptActions by lazy { promptActionsOf(homeViewModel) }

    private val screenViewModels by lazy {
        ScreenViewModels(
            home = homeViewModel,
            shortcuts = shortcutsViewModel,
            widgetEditor = widgetEditorViewModel,
            settings = settingsViewModel,
            config = configViewModel,
            themePicker = themePickerViewModel,
            screenTime = screenTimeViewModel,
            about = aboutViewModel
        )
    }

    private val shortcutConfigLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (result.resultCode ==
                RESULT_OK
            ) {
                appContainer.pinRequestHandler.handlePinRequest(result.data)
            }
        }

    private val bindLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            widgetEditorViewModel.onBindResult(result.resultCode == RESULT_OK)
        }

    private val exportConfigLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument(CONFIG_MIME)) { uri ->
            if (uri != null) configViewModel.onExportPicked(uri.toString())
        }

    private val importConfigLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) configViewModel.onImportPicked(uri.toString())
        }

    private val roleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    private val statusBarVisibility = StatusBarVisibility(this, ::currentDisplayId)

    private val systemScreens = SystemScreenLauncher(
        activity = this,
        roleLauncher = roleLauncher,
        exportConfigLauncher = exportConfigLauncher,
        importConfigLauncher = importConfigLauncher,
        shortcutConfigLauncher = shortcutConfigLauncher,
        openUsageAccess = { appContainer.screenTimeRepository.openAccessSettings() },
        postError = ::postError
    )

    private val addWidgetSteps by lazy {
        AddWidgetStepHandler(
            activity = this,
            appContainer = appContainer,
            widgetEditorViewModel = widgetEditorViewModel,
            bindLauncher = bindLauncher,
            currentDisplayId = ::currentDisplayId,
            postError = ::postError
        )
    }

    private var lastThemeError: UserMessage? = null
    private var lastKeepBar: Boolean? = null
    private var lastScreen: Screen? = null

    override fun onStart() {
        super.onStart()
        updateLastUsedDisplay()
        appContainer.widgetHost.startListening()
        hostedWidgetViews.recreateLostViews()
    }

    override fun onResume() {
        super.onResume()
        updateLastUsedDisplay()
    }

    override fun onStop() {
        appContainer.widgetHost.stopListening()
        super.onStop()
    }

    override fun onDestroy() {
        hostedWidgetViews.release()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) updateLastUsedDisplay()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        updateLastUsedDisplay()
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        onWindowChanged()
    }

    private fun onWindowChanged() {
        updateLastUsedDisplay()
        homeViewModel.uiState.value.config?.statusBar?.keepSystemBar?.let(
            statusBarVisibility::apply
        )
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        onWindowChanged()
    }

    // AppWidgetHost.startAppWidgetConfigureActivityForResult is the only configure API and it
    // answers only through onActivityResult, so the result launchers can't carry these two.
    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            AddWidgetStepHandler.REQUEST_CONFIGURE -> widgetEditorViewModel.onConfigureResult(
                resultCode == RESULT_OK
            )
            // Reconfiguring never runs the add flow: the app updates its own view, so the home state
            // only rereads what it shows.
            REQUEST_RECONFIGURE -> homeViewModel.refreshWidgets()
        }
    }

    private fun reconfigureWidget(key: String) {
        lifecycleScope.launch {
            val id = appContainer.widgetBindings.appWidgetIdFor(key)
            if (id == null ||
                !appContainer.widgetHost.startConfigure(this@MainActivity, id, REQUEST_RECONFIGURE)
            ) {
                postError(UserMessage.CouldNotOpenWidgetSetup)
            }
        }
    }

    private fun goBack() {
        if (!closePickerIfOpen()) homeViewModel.goBack()
    }

    private fun closePickerIfOpen(): Boolean = when {
        homeViewModel.uiState.value.screen == Screen.Shortcuts &&
            shortcutsViewModel.uiState.value.pickerOpen -> {
            shortcutsViewModel.navigateBackInPicker()
            true
        }
        homeViewModel.uiState.value.screen == Screen.Widgets &&
            widgetEditorViewModel.uiState.value.pickerOpen -> {
            widgetEditorViewModel.closePicker()
            true
        }
        else -> false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        drawBehindSystemBars()
        handleBackPresses()
        followViewModelsWhileStarted()
        showContent()
    }

    private fun drawBehindSystemBars() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
    }

    private fun handleBackPresses() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    goBack()
                }
            }
        )
    }

    private fun followViewModelsWhileStarted() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                homeViewModel.refreshWidgets()
                launch { homeViewModel.uiState.collect(::onHomeState) }
                launch { widgetEditorViewModel.addStep.collect(addWidgetSteps::onStep) }
                launch { configViewModel.effects.collect(::onConfigEffect) }
                launch { settingsViewModel.effects.collect(systemScreens::openSettings) }
                launch { homeViewModel.effects.collect(::onHomeEffect) }
            }
        }
    }

    private fun onHomeState(state: HomeUiState) {
        discardImportOnLeavingConfig(state.screen)
        logNewThemeError(state.themeError)
        applyChangedSystemBarSetting(state.config?.statusBar?.keepSystemBar)
    }

    private fun discardImportOnLeavingConfig(screen: Screen) {
        if (lastScreen == Screen.Config && screen != Screen.Config) {
            configViewModel.discardImport()
        }
        lastScreen = screen
    }

    private fun logNewThemeError(themeError: UserMessage?) {
        if (themeError != null && themeError != lastThemeError) {
            Log.e(TAG, "Theme load failed: $themeError")
            lastThemeError = themeError
        }
    }

    private fun applyChangedSystemBarSetting(keepBar: Boolean?) {
        if (keepBar != null && keepBar != lastKeepBar) {
            statusBarVisibility.apply(keepBar)
            lastKeepBar = keepBar
        }
    }

    private fun onHomeEffect(effect: HomeEffect) {
        when (effect) {
            is HomeEffect.OpenAppShortcuts ->
                shortcutsViewModel.openAppActions(effect.packageName, effect.appLabel)
        }
    }

    private fun showContent() {
        setContent { Content() }
    }

    @Composable
    private fun Content() {
        val state by homeViewModel.uiState.collectAsStateWithLifecycle()
        val themeError = state.themeError
        val theme = state.theme
        if (theme != null) {
            ShelttyApp(
                theme = theme,
                uiState = state,
                viewModels = screenViewModels,
                promptActions = promptActions,
                widgetActions = widgetActions,
                hostedWidgetViews = hostedWidgetViews,
                widgetPreviews = appContainer.androidWidgetPreviews,
                onOpenCrab = {
                    homeViewModel.runMatchedCommand(
                        MatchedCommand(PromptCommand.Crab.commandName, emptyList())
                    )
                },
                onSelectConfigActivity = ::launchShortcutConfig,
                onReconfigureWidget = ::reconfigureWidget,
                onOpenSource = systemScreens::openSourceCode
            )
        } else if (themeError != null) {
            ThemeErrorScreen(themeError)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        shortcutsViewModel.closePicker()
        homeViewModel.returnToTopOfHome()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        updateLastUsedDisplay()
        val onHome = homeViewModel.uiState.value.screen == Screen.Home
        val handled = when (val action = HardwareKeyMapper.actionFor(event, onHome)) {
            HardwareKeyAction.GoBack -> {
                goBack()
                true
            }
            is HardwareKeyAction.Press -> homeViewModel.pressPromptKey(action.key)
            is HardwareKeyAction.Type -> {
                homeViewModel.appendToPrompt(action.text)
                true
            }
            HardwareKeyAction.Ignore -> false
        }
        return handled || super.onKeyDown(keyCode, event)
    }

    private fun postError(message: UserMessage) {
        appContainer.noticeBus.post(Notice(message, NoticeKind.ERROR))
    }

    private fun onConfigEffect(effect: ConfigEffect) {
        when (effect) {
            ConfigEffect.PICK_EXPORT_TARGET -> systemScreens.pickExportTarget()
            ConfigEffect.PICK_IMPORT_SOURCE -> systemScreens.pickImportSource()
            ConfigEffect.CLOSE -> {
                val configScreenShown = homeViewModel.uiState.value.screen == Screen.Config
                if (configScreenShown) homeViewModel.goBack()
            }
        }
    }

    private fun launchShortcutConfig(activity: ShortcutConfigActivity) {
        shortcutsViewModel.closePicker()
        lifecycleScope.launch {
            val sender =
                appContainer.androidShortcutSource.configActivityIntentSender(activity.id)
            if (sender == null) {
                shortcutsViewModel.reportConfigLaunchFailure(activity.label)
                return@launch
            }
            if (!systemScreens.openShortcutConfig(sender)) {
                shortcutsViewModel.reportConfigLaunchFailure(activity.label)
            }
        }
    }

    private fun currentDisplayId(): Int =
        (window?.decorView?.display ?: display)?.displayId ?: Display.DEFAULT_DISPLAY

    private fun updateLastUsedDisplay() {
        appContainer.lastUsedDisplay.update(window?.decorView?.display ?: display)
    }

    private companion object {
        const val TAG = "MainActivity"
        const val REQUEST_RECONFIGURE = 0x5349

        // Not text/plain: Android would save the export as sheltty.toml.txt.
        const val CONFIG_MIME = "application/octet-stream"
    }
}
