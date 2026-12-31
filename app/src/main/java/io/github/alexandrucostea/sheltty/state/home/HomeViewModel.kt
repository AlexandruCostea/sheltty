package io.github.alexandrucostea.sheltty.state.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alexandrucostea.sheltty.core.Command
import io.github.alexandrucostea.sheltty.core.MatchedCommand
import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import io.github.alexandrucostea.sheltty.data.apps.AppsRepository
import io.github.alexandrucostea.sheltty.data.commands.CommandParser
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.crab.CrabSpriteRepository
import io.github.alexandrucostea.sheltty.data.lists.ListError
import io.github.alexandrucostea.sheltty.data.lists.ListsRepository
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutsRepository
import io.github.alexandrucostea.sheltty.data.system.StatsRepository
import io.github.alexandrucostea.sheltty.data.system.StatusRepository
import io.github.alexandrucostea.sheltty.data.themes.ThemeRepository
import io.github.alexandrucostea.sheltty.domain.config.ReloadConfigAndCleanUp
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.NoticeKind
import io.github.alexandrucostea.sheltty.state.NoticeState
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.navigation.AboutOrigin
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.state.navigation.ScreenNavigator
import io.github.alexandrucostea.sheltty.state.oneShotEventFlow
import io.github.alexandrucostea.sheltty.state.prompt.AppActionRow
import io.github.alexandrucostea.sheltty.state.prompt.AppActions
import io.github.alexandrucostea.sheltty.state.prompt.PromptController
import io.github.alexandrucostea.sheltty.state.prompt.PromptKey
import io.github.alexandrucostea.sheltty.state.prompt.PromptKeyAction
import io.github.alexandrucostea.sheltty.state.prompt.PromptMode
import io.github.alexandrucostea.sheltty.state.prompt.PromptSearch
import io.github.alexandrucostea.sheltty.state.prompt.PromptState
import io.github.alexandrucostea.sheltty.state.prompt.SearchItem
import io.github.alexandrucostea.sheltty.state.toUserMessage
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiStateProducer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val configRepository: ConfigRepository,
    themeRepository: ThemeRepository,
    private val appsRepository: AppsRepository,
    private val shortcutsRepository: ShortcutsRepository,
    private val listsRepository: ListsRepository,
    statsRepository: StatsRepository,
    statusRepository: StatusRepository,
    crabSpriteRepository: CrabSpriteRepository,
    private val commandParser: CommandParser,
    savedStateHandle: SavedStateHandle,
    private val noticeBus: NoticeBus,
    private val widgetStateProducer: WidgetUiStateProducer,
    private val reloadConfigAndCleanUp: ReloadConfigAndCleanUp
) : ViewModel() {
    private val scrollToTopRequests = MutableStateFlow(0)
    private val focusListAddField = MutableStateFlow(false)
    private val mutableEffects = oneShotEventFlow<HomeEffect>()
    private val noticeState = NoticeState(noticeBus, viewModelScope)

    val effects: SharedFlow<HomeEffect> = mutableEffects.asSharedFlow()

    private val navigator = ScreenNavigator(savedStateHandle)
    private val promptController =
        PromptController(savedStateHandle, PromptSearch(appsRepository))
    private val themeState = ThemeStateProducer(themeRepository, crabSpriteRepository)
    private val uiStateProducer = HomeUiStateProducer(
        configRepository = configRepository,
        appsRepository = appsRepository,
        shortcutsRepository = shortcutsRepository,
        statusRepository = statusRepository,
        themeState = themeState,
        statsWithSpriteProducer =
        HomeStatsWithSpriteProducer(statsRepository, crabSpriteRepository),
        widgetStateProducer = widgetStateProducer,
        scope = viewModelScope
    )

    val uiState: StateFlow<HomeUiState> = uiStateProducer.uiStates(
        promptController = promptController,
        screens = navigator.screens,
        notices = noticeState.current,
        scrollToTopRequests = scrollToTopRequests,
        focusListAddField = focusListAddField
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(0), HomeUiState())

    init {
        reloadConfig()
        viewModelScope.launch { themeState.collectThemes() }
    }

    fun refreshWidgets() = widgetStateProducer.refreshAllWidgetData()

    fun toggleListItem(key: String, line: UInt) = editList {
        listsRepository.toggleItemDone(key, line)
    }

    fun swapListItems(key: String, firstLine: UInt, secondLine: UInt) =
        editList { listsRepository.swapItems(key, firstLine, secondLine) }

    fun clearDoneItems(key: String) = editList { listsRepository.removeDoneItems(key) }

    private fun reloadConfig() {
        viewModelScope.launch { reloadConfigAndCleanUp() }
    }

    private fun editList(edit: suspend () -> ListError?) {
        viewModelScope.launch { promptController.showError(edit()?.toUserMessage()) }
    }

    fun openList(key: String) {
        focusListAddField.value = false
        openScreen(Screen.Lists(key))
    }

    fun openListWithAddFocused(key: String) {
        focusListAddField.value = true
        openScreen(Screen.Lists(key))
    }

    fun consumeListAddFieldFocus() {
        focusListAddField.value = false
    }

    fun selectListPage(key: String) = navigator.selectListPage(key)

    fun openFolder(widgetIndex: Int) = openScreen(Screen.Folders(widgetIndex))

    fun selectFolderPage(widgetIndex: Int) = navigator.selectFolderPage(widgetIndex)

    fun openScreenTime() = openScreen(Screen.ScreenTime)

    fun openFolderItems(widgetIndex: Int) =
        openScreen(Screen.FolderItems(widgetIndex, navigator.currentScreen is Screen.Folders))

    fun openAboutFromSettings() = openScreen(Screen.About(null, AboutOrigin.SETTINGS))

    fun openAboutDocument(document: AboutDocument) = navigator.openAboutDocument(document)

    fun addListItem(key: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val error = listsRepository.addItem(key, trimmed)
            if (error == null) {
                noticeBus.post(Notice(UserMessage.AddedToList(listTitle(key))))
            } else {
                promptController.showError(error.toUserMessage())
            }
        }
    }

    fun openWidgetApp(id: String) {
        viewModelScope.launch {
            if (!appsRepository.launch(id)) noticeCouldNotOpenApp(id)
        }
    }

    fun openShortcut(id: String) {
        viewModelScope.launch {
            if (!shortcutsRepository.open(id)) {
                val label = uiStateProducer.lastShortcuts.enabledAppShortcuts
                    .firstOrNull { it.id == id }
                    ?.label
                    ?: id
                noticeCouldNotOpen(label)
            }
        }
    }

    fun openSearch() = promptController.openSearch()

    private fun closeSearch() = promptController.closeSearch()

    fun showAppActions(appId: String) {
        val app = uiStateProducer.lastVisibleApps.firstOrNull { it.id == appId } ?: return
        navigator.openScreen(Screen.Home)
        promptController.holdApp(app, uiStateProducer.lastVisibleApps)
    }

    fun changeQuery(query: String) =
        promptController.changeQuery(query, uiStateProducer.lastVisibleApps)

    fun appendToPrompt(text: String) =
        promptController.append(text, uiStateProducer.lastVisibleApps)

    fun pressPromptKey(key: PromptKey): Boolean {
        when (val action = uiState.value.prompt.actionFor(key)) {
            PromptKeyAction.Ignore -> return false
            is PromptKeyAction.SetQuery -> changeQuery(action.query)
            is PromptKeyAction.MoveSelection -> moveSelection(action.delta)
            PromptKeyAction.Submit -> submit()
            PromptKeyAction.Close -> goBack()
        }
        return true
    }

    fun moveSelection(delta: Int) = promptController.moveSelection(uiState.value.prompt, delta)

    fun submit() {
        val currentQuery = promptController.query
        val snapshot = uiState.value.prompt
        viewModelScope.launch {
            val freshPrompt = promptController.stateWithCurrentResults(
                snapshot,
                currentQuery,
                uiStateProducer.lastVisibleApps
            )
            val actions = freshPrompt.appActions
            if (actions != null) {
                submitAppActions(actions, freshPrompt)
            } else {
                submitSearch(freshPrompt, currentQuery)
            }
        }
    }

    private suspend fun submitAppActions(actions: AppActions, prompt: PromptState) {
        prompt.selectedAppRow()?.let { activateAppRow(actions, it) }
    }

    private suspend fun submitSearch(prompt: PromptState, query: String) {
        val selected = prompt.selectedItem()
        val parsed = commandParser.parse(query)
        if (parsed != null) {
            if (parsed is Command.Unknown && selected is SearchItem.Command) {
                executeMatchedCommand(selected.command)
            } else {
                runCommand(parsed)
            }
            return
        }
        when (selected) {
            is SearchItem.Entry -> openEntry(selected.entry)
            is SearchItem.Command -> executeMatchedCommand(selected.command)
            null -> Unit
        }
    }

    fun openSearchResult(entry: MatchedEntry) {
        viewModelScope.launch { openEntry(entry) }
    }

    fun activateAppActionRow(row: AppActionRow) {
        val actions = uiState.value.prompt.appActions ?: return
        viewModelScope.launch { activateAppRow(actions, row) }
    }

    fun runMatchedCommand(command: MatchedCommand) {
        viewModelScope.launch { executeMatchedCommand(command) }
    }

    private fun showAppInfo(id: String) {
        if (!appsRepository.showAppInfo(id)) noticeCouldNotOpenApp(id)
    }

    private fun uninstallApp(id: String) {
        if (!appsRepository.uninstall(id)) noticeCouldNotOpenApp(id)
    }

    private fun noticeCouldNotOpenApp(id: String) =
        noticeCouldNotOpen(uiStateProducer.lastVisibleApps.firstOrNull { it.id == id }?.label ?: id)

    private fun noticeCouldNotOpen(label: String) {
        noticeBus.post(Notice(UserMessage.CouldNotOpen(label), NoticeKind.ERROR))
    }

    private fun hideApp(id: String) {
        viewModelScope.launch { appsRepository.hide(id) }
    }

    fun goBack(): Boolean = when {
        navigator.goBack() -> true
        promptController.mode == PromptMode.Search -> {
            closeSearch()
            true
        }
        else -> false
    }

    fun returnToTopOfHome() {
        navigator.openScreen(Screen.Home)
        closeSearch()
        scrollToTopRequests.update { it + 1 }
    }

    private suspend fun activateAppRow(actions: AppActions, row: AppActionRow) {
        when (row) {
            AppActionRow.OpenApp ->
                openEntry(
                    MatchedEntry(actions.appId, actions.appLabel, SearchEntryKind.APP, emptyList())
                )
            is AppActionRow.Shortcut ->
                openEntry(MatchedEntry(row.id, row.label, SearchEntryKind.SHORTCUT, emptyList()))
            AppActionRow.MoreShortcuts -> {
                openScreen(Screen.Shortcuts)
                mutableEffects.tryEmit(
                    HomeEffect.OpenAppShortcuts(actions.packageName, actions.appLabel)
                )
            }
            AppActionRow.AppInfo -> showAppInfo(actions.appId)
            AppActionRow.Uninstall -> uninstallApp(actions.appId)
            AppActionRow.Hide -> {
                hideApp(actions.appId)
                closeSearch()
            }
        }
    }

    private suspend fun openEntry(entry: MatchedEntry) {
        val opened = when (entry.kind) {
            SearchEntryKind.APP -> appsRepository.launch(entry.id)
            SearchEntryKind.SHORTCUT -> shortcutsRepository.open(entry.id)
        }
        if (opened) {
            closeSearch()
        } else {
            promptController.showError(UserMessage.CouldNotOpen(entry.label))
        }
    }

    private suspend fun executeMatchedCommand(command: MatchedCommand) {
        commandParser.parse(":${command.nameWithoutColon}")?.let { runCommand(it) }
    }

    private suspend fun runCommand(command: Command) {
        val screen = screenFor(command)
        when {
            screen != null -> openScreen(screen)
            command is Command.Reload -> reload()
            command is Command.Unknown ->
                promptController.showError(UserMessage.UnknownCommand(command.name))
        }
    }

    private fun screenFor(command: Command): Screen? = when (command) {
        Command.Crab -> Screen.Crab
        Command.Shortcuts -> Screen.Shortcuts
        Command.Widgets -> Screen.Widgets
        Command.Settings -> Screen.Settings
        Command.About -> Screen.About(null, AboutOrigin.HOME)
        Command.Privacy -> Screen.About(AboutDocument.PRIVACY, AboutOrigin.DIRECT)
        Command.Theme -> Screen.Theme
        Command.Config -> Screen.Config
        Command.Reload, is Command.Unknown -> null
    }

    private suspend fun reload() {
        val loaded = reloadConfigAndCleanUp()
        widgetStateProducer.refreshAllWidgetData()
        val error = loaded.error
        if (error == null) {
            noticeBus.post(Notice(UserMessage.ConfigReloaded))
            closeSearch()
        } else {
            promptController.showError(UserMessage.ConfigProblem(error.line, error.reason))
        }
    }

    private fun openScreen(screen: Screen) {
        navigator.openScreen(screen)
        closeSearch()
    }

    private fun listTitle(key: String): String? = configRepository.state.value?.config?.widgets
        ?.firstOrNull { it.savedDataKey == key }
        ?.title
        ?.takeIf { it.isNotBlank() }
}
