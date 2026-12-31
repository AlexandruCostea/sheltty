package io.github.alexandrucostea.sheltty.state.home

import io.github.alexandrucostea.sheltty.core.Config
import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.core.Theme
import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.config.ConfigError
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.shortcuts.AppShortcutIndex
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsRepository
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsState
import io.github.alexandrucostea.sheltty.data.system.HomeStats
import io.github.alexandrucostea.sheltty.data.system.StatusBarValues
import io.github.alexandrucostea.sheltty.data.system.StatusRepository
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.state.prompt.PromptController
import io.github.alexandrucostea.sheltty.state.prompt.PromptState
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiStateProducer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn

private data class ConfigAndTheme(
    val config: Config?,
    val configError: ConfigError?,
    val theme: Theme?,
    val themeError: UserMessage?,
    val crabCatalog: Map<CrabState, Sprite>
)

private data class LiveHomeData(
    val statusBar: StatusBarValues?,
    val homeStats: HomeStats?,
    val sprite: Sprite?,
    val shortcuts: ShortcutsState,
    val widgets: List<WidgetUiState>,
    val shortcutCountByAppId: Map<String, Int>
)

private data class ScreenAndNotice(
    val screen: Screen,
    val notice: Notice?,
    val scrollToTopRequests: Int,
    val focusListAddField: Boolean
)

class HomeUiStateProducer(
    private val configRepository: ConfigRepository,
    private val appsRepository: AppsRepository,
    shortcutsRepository: ShortcutsRepository,
    private val statusRepository: StatusRepository,
    private val themeState: ThemeStateProducer,
    private val statsWithSpriteProducer: HomeStatsWithSpriteProducer,
    private val widgetStateProducer: WidgetUiStateProducer,
    scope: CoroutineScope
) {
    var lastVisibleApps: List<AppInfo> = emptyList()
        private set
    private val lastStatus = LastValue<StatusBarValues?>(null)
    private val lastShortcutsState = LastValue(ShortcutsState(hasHostPermission = true))
    val lastShortcuts: ShortcutsState get() = lastShortcutsState.value

    private val sharedApps: Flow<List<AppInfo>> = appsRepository.visibleApps
        .onEach { lastVisibleApps = it }
        .shareIn(scope, SharingStarted.WhileSubscribed(0), replay = 1)

    private val sharedShortcutsState: Flow<ShortcutsState> =
        lastShortcutsState.record(shortcutsRepository.state)
            .shareIn(scope, SharingStarted.WhileSubscribed(0), replay = 1)

    private val shortcutsStartingWithLast: Flow<ShortcutsState> =
        lastShortcutsState.startWithLast(sharedShortcutsState).distinctUntilChanged()

    fun uiStates(
        promptController: PromptController,
        screens: Flow<Screen>,
        notices: Flow<Notice?>,
        scrollToTopRequests: Flow<Int>,
        focusListAddField: Flow<Boolean>
    ): Flow<HomeUiState> {
        val screenAndNotice = combine(
            screens,
            notices,
            scrollToTopRequests,
            focusListAddField,
            ::ScreenAndNotice
        )
        return combine(
            configAndTheme(),
            liveHomeData(),
            promptStates(promptController),
            screenAndNotice
        ) { base, live, prompt, chrome ->
            HomeUiState(
                theme = base.theme,
                themeError = base.themeError,
                config = base.config,
                configError = base.configError,
                statusBar = live.statusBar,
                stats = live.homeStats,
                sprite = live.sprite,
                crabCatalog = base.crabCatalog,
                prompt = prompt,
                notice = chrome.notice,
                hasShortcutHostPermission = live.shortcuts.hasHostPermission,
                shortcutAppLabels = live.shortcuts.enabledAppShortcuts.associate {
                    it.id to it.appLabel
                },
                shortcutCountByAppId = live.shortcutCountByAppId,
                widgets = live.widgets,
                screen = chrome.screen,
                scrollToTopRequests = chrome.scrollToTopRequests,
                focusListAddField = chrome.focusListAddField
            )
        }
    }

    private fun promptStates(promptController: PromptController): Flow<PromptState> =
        promptController.states(
            apps = sharedApps,
            shortcuts = sharedShortcutsState.map { it.enabledAppShortcuts }.distinctUntilChanged()
        )

    private fun configAndTheme(): Flow<ConfigAndTheme> = combine(
        configRepository.state,
        themeState.lastGoodTheme,
        themeState.error,
        themeState.crabCatalog
    ) { configState, theme, themeError, catalog ->
        ConfigAndTheme(
            config = configState?.config,
            configError = configState?.error,
            theme = theme,
            themeError = themeError,
            crabCatalog = catalog
        )
    }

    private fun liveHomeData(): Flow<LiveHomeData> {
        val statsAndSprite = statsWithSpriteProducer.statsWithSprite(
            theme = themeState.lastGoodTheme,
            appCount = appsRepository.installedAppCount
        )
        val widgetStates = widgetStateProducer.widgetStates(
            configs = configRepository.state.map { it?.config?.widgets.orEmpty() },
            apps = sharedApps,
            shortcuts = shortcutsStartingWithLast
        )
        return combine(
            lastStatus.recordAndStartWithLast(statusRepository.status),
            statsAndSprite,
            shortcutsStartingWithLast,
            widgetStates,
            sharedApps
        ) { status, statsWithSprite, shortcuts, widgets, apps ->
            LiveHomeData(
                statusBar = status,
                homeStats = statsWithSprite?.stats,
                sprite = statsWithSprite?.sprite,
                shortcuts = shortcuts,
                widgets = widgets,
                shortcutCountByAppId = AppShortcutIndex(
                    shortcuts.enabledAppShortcuts
                ).shortcutCountByAppId(apps)
            )
        }
    }
}
