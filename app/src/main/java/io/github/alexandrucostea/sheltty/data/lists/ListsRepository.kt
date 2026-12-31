package io.github.alexandrucostea.sheltty.data.lists

import io.github.alexandrucostea.sheltty.core.CoreException
import io.github.alexandrucostea.sheltty.core.ListItem
import io.github.alexandrucostea.sheltty.core.addListItem
import io.github.alexandrucostea.sheltty.core.parseListItems
import io.github.alexandrucostea.sheltty.core.removeDoneListItems
import io.github.alexandrucostea.sheltty.core.swapListLines
import io.github.alexandrucostea.sheltty.core.toggleListItemDone
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface ListError {
    data object CouldNotRead : ListError

    data object CouldNotWrite : ListError

    data class Reason(val reason: String) : ListError
}

data class ListSnapshot(val items: List<ListItem> = emptyList(), val error: ListError? = null)

class ListsRepository(
    private val files: ListFileSource,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private val mutex = Mutex()
    private val mutableSnapshots = MutableStateFlow<Map<String, ListSnapshot>>(emptyMap())
    val snapshots: StateFlow<Map<String, ListSnapshot>> = mutableSnapshots.asStateFlow()

    suspend fun reloadList(key: String) = locked {
        recordingErrorInSnapshot(key) { storeSnapshot(key, files.readListIfPresent(key).orEmpty()) }
    }

    suspend fun reloadLists(keys: Set<String>) = keys.forEach { reloadList(it) }

    suspend fun addItem(key: String, text: String): ListError? = editListFile(key) {
        addListItem(it, text)
    }

    suspend fun toggleItemDone(key: String, lineNumber: UInt): ListError? =
        editListFile(key) { toggleListItemDone(it, lineNumber) }

    suspend fun swapItems(key: String, firstLineNumber: UInt, secondLineNumber: UInt): ListError? =
        editListFile(key) { swapListLines(it, firstLineNumber, secondLineNumber) }

    suspend fun removeDoneItems(key: String): ListError? = editListFile(key, ::removeDoneListItems)

    suspend fun deleteListWithItems(key: String) = locked {
        tryDeleteList(key)
        mutableSnapshots.value -= key
    }

    suspend fun deleteListsNotIn(activeKeys: Set<String>): List<String> = locked {
        val removed = listKeysNotIn(activeKeys).filter { tryDeleteList(it) }
        mutableSnapshots.value -= removed.toSet()
        removed
    }

    /** An unreadable file counts as 1, so its loss is never silent. */
    suspend fun countItemsInListsNotIn(activeKeys: Set<String>): Map<String, Int> = locked {
        listKeysNotIn(activeKeys).associateWith { key ->
            try {
                parseListItems(files.readListIfPresent(key).orEmpty()).size
            } catch (_: IOException) {
                1
            }
        }.filterValues { it > 0 }
    }

    private suspend fun <T> locked(block: suspend () -> T): T =
        mutex.withLock { withContext(dispatcher) { block() } }

    private suspend fun listKeysNotIn(activeKeys: Set<String>): List<String> = try {
        files.listKeys().filterNot { it in activeKeys }
    } catch (_: IOException) {
        emptyList()
    }

    private suspend fun tryDeleteList(key: String): Boolean = try {
        files.deleteList(key)
        true
    } catch (_: IOException) {
        false
    }

    private suspend fun editListFile(key: String, edit: (String) -> String): ListError? = locked {
        recordingErrorInSnapshot(key) {
            val updated = edit(files.readListIfPresent(key).orEmpty())
            recordingErrorInSnapshot(key, ListError.CouldNotWrite) {
                files.writeList(key, updated)
                storeSnapshot(key, updated)
            }
        }
    }

    private inline fun recordingErrorInSnapshot(
        key: String,
        fallback: ListError = ListError.CouldNotRead,
        block: () -> ListError?
    ): ListError? {
        val failure = try {
            return block()
        } catch (exception: IOException) {
            val message = exception.message.orEmpty()
            if (message.isEmpty()) fallback else ListError.Reason(message)
        } catch (exception: CoreException.InvalidList) {
            ListError.Reason(exception.reason)
        }
        val shown = mutableSnapshots.value[key] ?: ListSnapshot()
        mutableSnapshots.value += key to shown.copy(error = failure)
        return failure
    }

    private fun storeSnapshot(key: String, text: String): ListError? {
        mutableSnapshots.value += key to ListSnapshot(items = parseListItems(text))
        return null
    }
}
