package io.github.alexandrucostea.sheltty.data.themes

import io.github.alexandrucostea.sheltty.core.ConfigValue
import io.github.alexandrucostea.sheltty.core.CoreException
import io.github.alexandrucostea.sheltty.core.Theme
import io.github.alexandrucostea.sheltty.core.parseTheme
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface ThemeError {
    data class UnknownTheme(val name: String) : ThemeError

    data class Reason(val reason: String, val configLine: Int? = null) : ThemeError
}

sealed interface ThemeResult {
    data class Success(val theme: Theme) : ThemeResult
    data class Failure(val error: ThemeError) : ThemeResult
}

data class ThemeEntry(val name: String, val theme: Theme)

@OptIn(ExperimentalCoroutinesApi::class)
class ThemeRepository(
    private val source: ThemeSource,
    private val configRepository: ConfigRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private val selectionLock = Mutex()

    @Volatile
    private var bundledCache: List<ThemeEntry>? = null

    val bundledThemes: Flow<List<ThemeEntry>> = flow { emit(loadBundledThemes()) }

    val configuredTheme: Flow<ThemeResult> = configRepository.state
        .filterNotNull()
        .map { it.config.theme.name }
        .distinctUntilChanged()
        .mapLatest { name -> loadTheme(name) }

    suspend fun loadTheme(name: String): ThemeResult {
        val text = try {
            source.readTheme(name)
        } catch (exception: IOException) {
            return ThemeResult.Failure(ThemeError.Reason(exception.message.orEmpty()))
        }
        return withContext(dispatcher) {
            try {
                ThemeResult.Success(parseTheme(text))
            } catch (exception: CoreException.InvalidTheme) {
                ThemeResult.Failure(ThemeError.Reason(exception.reason))
            }
        }
    }

    suspend fun selectTheme(name: String): ThemeResult = selectionLock.withLock {
        if (name !in listBundledNamesOrEmpty()) {
            return@withLock ThemeResult.Failure(ThemeError.UnknownTheme(name))
        }
        val loaded = loadTheme(name)
        if (loaded is ThemeResult.Failure) return@withLock loaded
        val saved = configRepository.setValueAtPath("theme.name", ConfigValue.Text(name))
        val error = saved.error ?: return@withLock loaded
        ThemeResult.Failure(ThemeError.Reason(error.reason, error.line))
    }

    private suspend fun listBundledNamesOrEmpty(): List<String> = try {
        source.listBundledNames()
    } catch (_: IOException) {
        emptyList()
    }

    private suspend fun loadBundledThemes(): List<ThemeEntry> {
        bundledCache?.let { return it }
        return listBundledNamesOrEmpty()
            .mapNotNull { name ->
                (loadTheme(name) as? ThemeResult.Success)?.let { ThemeEntry(name, it.theme) }
            }
            .also { if (it.isNotEmpty()) bundledCache = it }
    }
}
