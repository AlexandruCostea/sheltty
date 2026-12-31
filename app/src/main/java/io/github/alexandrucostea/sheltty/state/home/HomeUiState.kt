package io.github.alexandrucostea.sheltty.state.home

import io.github.alexandrucostea.sheltty.core.Config
import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.core.Theme
import io.github.alexandrucostea.sheltty.data.config.ConfigError
import io.github.alexandrucostea.sheltty.data.system.HomeStats
import io.github.alexandrucostea.sheltty.data.system.StatusBarValues
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.state.prompt.PromptState
import io.github.alexandrucostea.sheltty.state.widgets.WidgetUiState

data class HomeUiState(
    val theme: Theme? = null,
    val themeError: UserMessage? = null,
    val config: Config? = null,
    val configError: ConfigError? = null,
    val statusBar: StatusBarValues? = null,
    val stats: HomeStats? = null,
    val sprite: Sprite? = null,
    val crabCatalog: Map<CrabState, Sprite> = emptyMap(),
    val prompt: PromptState = PromptState(),
    val notice: Notice? = null,
    val hasShortcutHostPermission: Boolean = true,
    val shortcutAppLabels: Map<String, String> = emptyMap(),
    val widgets: List<WidgetUiState> = emptyList(),
    val shortcutCountByAppId: Map<String, Int> = emptyMap(),
    val screen: Screen = Screen.Home,
    val scrollToTopRequests: Int = 0,
    val focusListAddField: Boolean = false
)
