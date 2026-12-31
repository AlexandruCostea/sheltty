package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.crab.CrabLayerSource
import java.io.File
import java.io.IOException

class FakeCrabLayerSource(
    private val overrides: Map<String, String> = emptyMap(),
    private val missing: Set<String> = emptySet()
) : CrabLayerSource {
    val reads = mutableListOf<String>()

    override suspend fun readLayer(path: String): String {
        reads += path
        if (path in missing) throw IOException("missing $path")
        overrides[path]?.let { return it }
        val file = File("../sprites/$path")
        if (!file.isFile) throw IOException("not found: $path")
        return file.readText()
    }
}
