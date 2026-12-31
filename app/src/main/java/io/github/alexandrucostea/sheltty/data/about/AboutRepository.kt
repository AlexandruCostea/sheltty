package io.github.alexandrucostea.sheltty.data.about

import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AboutRepository(
    private val source: AboutSource,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun version(): String = withContext(dispatcher) { source.versionName() }

    @Throws(IOException::class)
    suspend fun readBlocks(document: AboutDocument): List<AboutBlock> = withContext(dispatcher) {
        document.paths.flatMap { path ->
            MarkdownBlockParser.splitIntoBlocks(
                source.readAsset(path),
                markdown = path.endsWith(".md")
            )
        }
    }
}
