package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.config.ConfigSource
import java.io.File
import java.io.IOException

class FakeConfigSource(
    var userConfig: String? = null,
    var ioError: String? = null,
    var writeError: String? = null
) : ConfigSource {
    val defaultConfig: String = File("../config/sheltty.toml").readText()

    var duringNextRead: suspend () -> Unit = {}

    override suspend fun readUserConfigIfPresent(): String? {
        ioError?.let { throw IOException(it) }
        // Read first: duringNextRead stands for a write that races this read.
        val text = userConfig
        duringNextRead.also { duringNextRead = {} }.invoke()
        return text
    }

    override suspend fun readDefaultConfig(): String {
        ioError?.let { throw IOException(it) }
        return defaultConfig
    }

    override suspend fun writeUserConfigAtomically(text: String) {
        writeError?.let { throw IOException(it) }
        userConfig = text
    }
}
