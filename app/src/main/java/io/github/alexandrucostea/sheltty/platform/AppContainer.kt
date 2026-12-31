package io.github.alexandrucostea.sheltty.platform

import android.content.Context
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.apps.HiddenApps
import io.github.alexandrucostea.sheltty.data.apps.LaunchHistory
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.crab.CrabSpriteRepository
import io.github.alexandrucostea.sheltty.data.lists.ListsRepository
import io.github.alexandrucostea.sheltty.data.shortcuts.EnabledShortcuts
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsRepository
import io.github.alexandrucostea.sheltty.data.themes.ThemeRepository
import io.github.alexandrucostea.sheltty.data.usage.ScreenTimeRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.WidgetCatalogRepository
import io.github.alexandrucostea.sheltty.domain.config.FindImportLosses
import io.github.alexandrucostea.sheltty.domain.config.ReloadConfigAndCleanUp
import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetFlow
import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetStep
import io.github.alexandrucostea.sheltty.domain.widgets.RemoveWidget
import io.github.alexandrucostea.sheltty.domain.widgets.UnsavedWidgetIds
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiStateProducer
import io.github.alexandrucostea.sheltty.ui.widgets.widgetKindNameResource
import java.time.Clock
import kotlinx.coroutines.flow.first

// One per process: view models are rebuilt with the activity and pin requests have none, yet all
// must share one config, one app list and one widget host.
internal class AppContainer private constructor(context: Context) {
    val clock: Clock = DeviceClock()
    val lastUsedDisplay = LastUsedDisplay()
    val noticeBus = NoticeBus()
    private val atomicFileWriter = AtomicFileWriter()
    private val configSource = AndroidConfigSource(context, atomicFileWriter)
    private val listFileSource = AndroidListFileSource(context, atomicFileWriter)
    val assetReader = AssetReader(context)
    private val documentSource = AndroidDocumentSource(context)
    val crabSpriteRepository = CrabSpriteRepository(assetReader)
    val systemSource = AndroidSystemSource(context)
    private val launchHistory = LaunchHistory(context.launchHistoryDataStore, clock)
    private val hiddenApps = HiddenApps(context.shelttyDataStore)
    val enabledShortcuts = EnabledShortcuts(context.shelttyDataStore)
    val androidShortcutSource = AndroidShortcutSource(context, lastUsedDisplay)
    val shortcutsRepository = ShortcutsRepository(
        source = androidShortcutSource,
        enabled = enabledShortcuts,
        history = launchHistory
    )
    val configRepository = ConfigRepository(configSource, documentSource)
    private val themeSource = AssetThemeSource(context)
    val themeRepository = ThemeRepository(themeSource, configRepository)
    val appsRepository = AppsRepository(
        source = AndroidAppSource(context, lastUsedDisplay),
        history = launchHistory,
        hidden = hiddenApps
    )
    val listsRepository = ListsRepository(listFileSource)
    val screenTimeRepository = ScreenTimeRepository(
        source = AndroidUsageSource(context, lastUsedDisplay),
        labels = { appsRepository.visibleApps.first().associate { it.packageName to it.label } },
        clock = clock,
        ownPackage = context.packageName
    )
    private val widgetProviderInfoCache = WidgetProviderInfoCache()
    val widgetHost = AndroidWidgetHost(context, widgetProviderInfoCache)
    val widgetBindings = WidgetBindings(context.shelttyDataStore)
    private val androidWidgetProviderSource =
        AndroidWidgetProviderSource(context, widgetProviderInfoCache)
    val androidWidgetPreviews = AndroidWidgetPreviews(context, androidWidgetProviderSource)
    val widgetCatalogRepository = WidgetCatalogRepository(androidWidgetProviderSource)
    val builtInWidgetName: (WidgetKind) -> String =
        { context.getString(widgetKindNameResource(it)) }
    private val unsavedWidgetIds = UnsavedWidgetIds()
    val addWidgetFlow = newAddWidgetFlow()
    val widgetUiStateProducer = WidgetUiStateProducer(
        listsRepository = listsRepository,
        screenTimeRepository = screenTimeRepository,
        bindings = widgetBindings,
        host = widgetHost,
        widgetCatalogRepository = widgetCatalogRepository
    )
    val reloadConfigAndCleanUp = ReloadConfigAndCleanUp(
        configRepository = configRepository,
        bindings = widgetBindings,
        host = widgetHost,
        listsRepository = listsRepository,
        unsavedIds = unsavedWidgetIds
    )
    val removeWidget = RemoveWidget(
        configRepository = configRepository,
        bindings = widgetBindings,
        host = widgetHost,
        listsRepository = listsRepository
    )
    val findImportLosses = FindImportLosses(
        configRepository = configRepository,
        listsRepository = listsRepository,
        bindings = widgetBindings
    )
    val pinRequestHandler = PinRequestHandler(
        context = context,
        enabledShortcuts = enabledShortcuts,
        newAddWidgetFlow = ::newAddWidgetFlow,
        noticeBus = noticeBus
    )

    // Here so that a recreated activity does not act on a step twice.
    var handledAddStep: AddWidgetStep? = null

    private fun newAddWidgetFlow() =
        AddWidgetFlow(widgetHost, widgetBindings, configRepository, unsavedWidgetIds)

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun get(context: Context): AppContainer = instance ?: synchronized(this) {
            instance ?: AppContainer(context.applicationContext).also { instance = it }
        }
    }
}
