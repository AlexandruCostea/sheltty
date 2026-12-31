package io.github.alexandrucostea.sheltty.data.about

interface AboutSource {
    suspend fun readAsset(path: String): String

    fun versionName(): String
}
