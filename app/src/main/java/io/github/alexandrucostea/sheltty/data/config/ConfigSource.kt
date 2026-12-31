package io.github.alexandrucostea.sheltty.data.config

import java.io.IOException

interface ConfigSource {
    @Throws(IOException::class)
    suspend fun readUserConfigIfPresent(): String?

    @Throws(IOException::class)
    suspend fun readDefaultConfig(): String

    @Throws(IOException::class)
    suspend fun writeUserConfigAtomically(text: String)
}
