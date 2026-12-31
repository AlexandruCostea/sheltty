package io.github.alexandrucostea.sheltty.data.config

import io.github.alexandrucostea.sheltty.core.Config
import io.github.alexandrucostea.sheltty.core.ConfigValue
import io.github.alexandrucostea.sheltty.core.CoreException
import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.core.addMissingWidgetKeys
import io.github.alexandrucostea.sheltty.core.addWidget
import io.github.alexandrucostea.sheltty.core.moveWidget
import io.github.alexandrucostea.sheltty.core.parseConfig
import io.github.alexandrucostea.sheltty.core.removeWidget
import io.github.alexandrucostea.sheltty.core.setConfigValue
import io.github.alexandrucostea.sheltty.core.updateWidget
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class ConfigError(val line: Int?, val reason: String)

data class ConfigState(val config: Config, val rawText: String, val error: ConfigError? = null)

class ConfigRepository(
    private val source: ConfigSource,
    private val documents: DocumentSource,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    // One read or write of sheltty.toml at a time, so an edit cannot overwrite another.
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow<ConfigState?>(null)
    val state: StateFlow<ConfigState?> = mutableState.asStateFlow()

    suspend fun loadKeepingLastGood(): ConfigState = updateState { previous ->
        stateOrLastGood(previous) {
            val userText = source.readUserConfigIfPresent()
            if (userText == null) {
                loadDefaultConfig(previous)
            } else {
                loadUserConfig(previous, userText)
            }
        }
    }

    suspend fun addWidget(kind: WidgetKind, provider: String? = null): ConfigState =
        editConfigText { addWidget(it, kind, provider) }

    suspend fun removeWidget(index: Int): ConfigState = editConfigText {
        removeWidget(it, index.toUInt())
    }

    suspend fun moveWidget(from: Int, to: Int): ConfigState =
        editConfigText { moveWidget(it, from.toUInt(), to.toUInt()) }

    suspend fun updateWidget(index: Int, widget: WidgetConfig): ConfigState =
        editConfigText { updateWidget(it, index.toUInt(), widget) }

    suspend fun setValueAtPath(dottedKey: String, value: ConfigValue): ConfigState =
        editConfigText { setConfigValue(it, dottedKey, value) }

    suspend fun exportTo(uri: String): ConfigError? = mutex.withLock {
        withContext(dispatcher) {
            configErrorFrom { documents.writeDocument(uri, readUserOrDefaultConfig()) }
        }
    }

    suspend fun previewImport(uri: String): ConfigState = withContext(dispatcher) {
        stateOrLastGood(previous = null) {
            val text = documents.readDocument(uri)
            stateOrLastGood(previous = null, text) { parseState(addMissingWidgetKeys(text)) }
        }
    }

    suspend fun saveImportIfValid(text: String): ConfigError? = mutex.withLock {
        withContext(dispatcher) {
            configErrorFrom {
                val config = parseConfig(text)
                source.writeUserConfigAtomically(text)
                mutableState.value = ConfigState(config, rawText = text)
            }
        }
    }

    private suspend fun editConfigText(transform: (String) -> String): ConfigState =
        updateState { previous ->
            stateOrLastGood(previous) {
                val text = readUserOrDefaultConfig()
                stateOrLastGood(previous, text) { parseAndSave(transform(text)) }
            }
        }

    private suspend fun parseAndSave(edited: String): ConfigState {
        val state = parseState(edited)
        source.writeUserConfigAtomically(edited)
        return state
    }

    private suspend fun loadDefaultConfig(previous: ConfigState?): ConfigState {
        val text = source.readDefaultConfig()
        return stateOrLastGood(previous, text) { parseState(text) }
    }

    private suspend fun loadUserConfig(previous: ConfigState?, text: String): ConfigState =
        stateOrLastGood(previous, text) { parseState(addAndSaveMissingWidgetKeys(text)) }

    private fun parseState(text: String) = ConfigState(parseConfig(text), rawText = text)

    private suspend fun updateState(next: suspend (ConfigState?) -> ConfigState): ConfigState =
        mutex.withLock {
            withContext(dispatcher) { next(mutableState.value) }.also { mutableState.value = it }
        }

    private suspend fun readUserOrDefaultConfig(): String =
        source.readUserConfigIfPresent() ?: source.readDefaultConfig()

    private suspend fun addAndSaveMissingWidgetKeys(text: String): String {
        val keyed = addMissingWidgetKeys(text)
        if (keyed == text) return text
        return try {
            source.writeUserConfigAtomically(keyed)
            keyed
        } catch (_: IOException) {
            text
        }
    }

    private inline fun stateOrLastGood(
        previous: ConfigState?,
        textOnFailure: String = previous?.rawText.orEmpty(),
        build: () -> ConfigState
    ): ConfigState {
        lateinit var state: ConfigState
        val error = configErrorFrom { state = build() } ?: return state
        return ConfigState(previous?.config ?: parseConfig(""), textOnFailure, error)
    }

    private inline fun configErrorFrom(block: () -> Unit): ConfigError? = try {
        block()
        null
    } catch (exception: IOException) {
        ConfigError(line = null, reason = exception.message.orEmpty())
    } catch (exception: CoreException.InvalidConfig) {
        ConfigError(exception.line.toInt(), exception.reason)
    }
}
