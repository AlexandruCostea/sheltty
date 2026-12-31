package io.github.alexandrucostea.sheltty.state.home

import io.github.alexandrucostea.sheltty.core.CrabMood
import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.core.Theme
import io.github.alexandrucostea.sheltty.data.crab.CrabSpriteRepository
import io.github.alexandrucostea.sheltty.data.themes.ThemeRepository
import io.github.alexandrucostea.sheltty.data.themes.ThemeResult
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private val CATALOG_STATES: List<CrabState> =
    listOf(false, true).flatMap { barnacles ->
        CrabMood.entries.map { CrabState(it, barnacles) }
    }

class ThemeStateProducer(
    private val themeRepository: ThemeRepository,
    private val crabSpriteRepository: CrabSpriteRepository
) {
    private val mutableTheme = MutableStateFlow<Theme?>(null)
    private val mutableError = MutableStateFlow<UserMessage?>(null)
    private val mutableCrabCatalog = MutableStateFlow<Map<CrabState, Sprite>>(emptyMap())

    val lastGoodTheme: StateFlow<Theme?> = mutableTheme.asStateFlow()
    val error: StateFlow<UserMessage?> = mutableError.asStateFlow()
    val crabCatalog: StateFlow<Map<CrabState, Sprite>> = mutableCrabCatalog.asStateFlow()

    suspend fun collectThemes() {
        themeRepository.configuredTheme.collect { result ->
            when (result) {
                is ThemeResult.Success -> show(result.theme)
                is ThemeResult.Failure -> mutableError.value = result.error.toUserMessage()
            }
        }
    }

    private suspend fun show(theme: Theme) {
        val previousShell = mutableTheme.value?.style?.shell
        mutableTheme.value = theme
        mutableError.value = null
        if (theme.style.shell != previousShell) {
            mutableCrabCatalog.value =
                crabSpriteRepository.loadSpritesByState(theme.style.shell, CATALOG_STATES)
        }
    }
}
