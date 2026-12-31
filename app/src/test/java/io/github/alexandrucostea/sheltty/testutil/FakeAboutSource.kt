package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.about.AboutSource
import java.io.IOException

class FakeAboutSource(private val files: Map<String, String> = emptyMap()) : AboutSource {
    val reads = mutableListOf<String>()

    override suspend fun readAsset(path: String): String {
        reads += path
        // The real asset manager throws an IOException too.
        return files[path] ?: throw IOException(path)
    }

    override fun versionName(): String = "1.0.0"
}
