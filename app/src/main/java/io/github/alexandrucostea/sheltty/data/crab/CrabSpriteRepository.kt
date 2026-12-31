package io.github.alexandrucostea.sheltty.data.crab

import io.github.alexandrucostea.sheltty.core.CoreException
import io.github.alexandrucostea.sheltty.core.CrabMood
import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.core.Sprite
import io.github.alexandrucostea.sheltty.core.stackLayerSetsIntoSprites
import io.github.alexandrucostea.sheltty.core.stackLayersIntoSprite
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface CrabSpriteResult {
    data class Success(val sprite: Sprite) : CrabSpriteResult
    data class Failure(val reason: String) : CrabSpriteResult
}

class CrabSpriteRepository(
    private val source: CrabLayerSource,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private data class Key(val shell: String, val mood: CrabMood, val barnacles: Boolean)

    private val cache = ConcurrentHashMap<Key, Sprite>()

    suspend fun loadSprite(shell: String, mood: CrabMood, barnacles: Boolean): CrabSpriteResult {
        val key = Key(shell, mood, barnacles)
        cache[key]?.let { return CrabSpriteResult.Success(it) }
        val layers = try {
            layerSet(
                shellLayer(shell),
                moodLayer(mood),
                if (barnacles) barnacleLayer() else null
            )
        } catch (exception: IOException) {
            return CrabSpriteResult.Failure(exception.message.orEmpty())
        }
        return compose(onInvalidLayer = { CrabSpriteResult.Failure(it) }) {
            val sprite = stackLayersIntoSprite(layers)
            cache[key] = sprite
            CrabSpriteResult.Success(sprite)
        }
    }

    // One Rust call for all states, because each call across the bridge has a cost.
    suspend fun loadSpritesByState(shell: String, states: List<CrabState>): Map<CrabState, Sprite> {
        val wanted: List<CrabState>
        val sets: List<List<String>>
        try {
            val shellLayer = shellLayer(shell)
            val moods = states.map { it.mood }.distinct().associateWith { moodLayer(it) }
            val barnacles = if (states.any { it.barnacles }) {
                try {
                    barnacleLayer()
                } catch (_: IOException) {
                    null
                }
            } else {
                null
            }
            wanted = states.filter { !it.barnacles || barnacles != null }
            sets = wanted.map { state ->
                layerSet(
                    shellLayer,
                    moods.getValue(state.mood),
                    barnacles.takeIf { state.barnacles }
                )
            }
        } catch (_: IOException) {
            return emptyMap()
        }
        return compose(onInvalidLayer = { emptyMap() }) {
            wanted.zip(stackLayerSetsIntoSprites(sets)).toMap()
        }
    }

    private suspend fun <T> compose(onInvalidLayer: (String) -> T, stack: () -> T): T =
        withContext(dispatcher) {
            try {
                stack()
            } catch (exception: CoreException.InvalidSprite) {
                onInvalidLayer(exception.reason)
            }
        }

    private fun layerSet(shell: String, mood: String, barnacles: String?): List<String> =
        listOfNotNull(shell, mood, barnacles)

    private suspend fun shellLayer(shell: String) = source.readLayer("crab/shell-$shell.txt")

    private suspend fun moodLayer(mood: CrabMood) =
        source.readLayer("crab/mood-${mood.name.lowercase()}.txt")

    private suspend fun barnacleLayer() = source.readLayer("crab/barnacles.txt")
}
