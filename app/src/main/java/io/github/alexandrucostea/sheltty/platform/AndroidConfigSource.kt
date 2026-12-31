package io.github.alexandrucostea.sheltty.platform

import android.content.Context
import io.github.alexandrucostea.sheltty.data.config.ConfigSource
import java.io.File

internal const val CONFIG_FILE = "sheltty.toml"

class AndroidConfigSource(context: Context, private val writer: AtomicFileWriter) : ConfigSource {
    private val appContext = context.applicationContext
    private val configFile = File(appContext.filesDir, CONFIG_FILE)

    override suspend fun readUserConfigIfPresent(): String? = configFile.readTextIfPresent()

    override suspend fun readDefaultConfig(): String = appContext.assets.readText(CONFIG_FILE)

    override suspend fun writeUserConfigAtomically(text: String) = writer.write(configFile, text)
}
