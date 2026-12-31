package io.github.alexandrucostea.sheltty.data.config

import io.github.alexandrucostea.sheltty.core.HighlightedConfigLine
import io.github.alexandrucostea.sheltty.core.highlightConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ConfigHighlighter(private val dispatcher: CoroutineDispatcher = Dispatchers.Default) {
    suspend fun highlight(source: String): List<HighlightedConfigLine> =
        withContext(dispatcher) { highlightConfig(source) }
}
