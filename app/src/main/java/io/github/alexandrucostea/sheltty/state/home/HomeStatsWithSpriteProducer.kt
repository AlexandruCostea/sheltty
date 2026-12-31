package io.github.alexandrucostea.sheltty.state.home

import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.core.Theme
import io.github.alexandrucostea.sheltty.data.crab.CrabSpriteRepository
import io.github.alexandrucostea.sheltty.data.crab.CrabSpriteResult
import io.github.alexandrucostea.sheltty.data.system.HomeStats
import io.github.alexandrucostea.sheltty.data.system.StatsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest

data class StatsWithSprite(val stats: HomeStats, val sprite: Sprite?)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeStatsWithSpriteProducer(
    private val statsRepository: StatsRepository,
    private val crabSpriteRepository: CrabSpriteRepository
) {
    private val lastStats = LastValue<StatsWithSprite?>(null)

    fun statsWithSprite(theme: Flow<Theme?>, appCount: Flow<Int>): Flow<StatsWithSprite?> {
        val homeStatsUpdates = statsRepository.observeHomeStats(
            themeName = theme.filterNotNull()
                .map { it.name }
                .distinctUntilChanged(),
            appCount = appCount.distinctUntilChanged()
        )
        val shells = theme.filterNotNull()
            .map { it.style.shell }
            .distinctUntilChanged()
        val withSprite = combine(homeStatsUpdates, shells) { stats, shell -> stats to shell }
            .mapLatest { (stats, shell) ->
                val result = crabSpriteRepository.loadSprite(
                    shell,
                    stats.crab.mood,
                    stats.crab.barnacles
                )
                StatsWithSprite(stats, (result as? CrabSpriteResult.Success)?.sprite)
            }
        return lastStats.recordAndStartWithLast(withSprite)
    }
}
