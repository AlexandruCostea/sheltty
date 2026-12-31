package io.github.alexandrucostea.sheltty.data.crab

interface CrabLayerSource {
    suspend fun readLayer(path: String): String
}
