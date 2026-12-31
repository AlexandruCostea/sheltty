package io.github.alexandrucostea.sheltty.domain.widgets

import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.WidgetHost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AddWidgetFlow(
    private val host: WidgetHost,
    private val bindings: WidgetBindings,
    private val configRepository: ConfigRepository,
    private val unsavedIds: UnsavedWidgetIds
) {
    private val mutableStep = MutableStateFlow<AddWidgetStep>(AddWidgetStep.Idle)
    val step: StateFlow<AddWidgetStep> = mutableStep.asStateFlow()

    // A save under way finishes before another add or result is handled.
    private val stepLock = Mutex()
    private var saving = false

    private val isActive: Boolean get() = mutableStep.value is AddWidgetStep.Pending

    suspend fun startAddingOrRebinding(provider: String, rebindKey: String? = null) =
        stepLock.withLock {
            cancel()
            val pending = allocate(provider, rebindKey = rebindKey) ?: return@withLock
            deletingIdOnFailure(pending.id) {
                if (host.bindIfAllowed(pending.id, provider)) {
                    configureOrSave(pending)
                } else {
                    mutableStep.value =
                        AddWidgetStep.NeedsBindPermission(pending.id, provider, pending.rebindKey)
                }
            }
        }

    suspend fun onBindResult(granted: Boolean) = stepLock.withLock {
        val current =
            mutableStep.value as? AddWidgetStep.NeedsBindPermission ?: return@withLock
        if (granted) {
            deletingIdOnFailure(current.id) { configureOrSave(current) }
        } else {
            cancel()
        }
    }

    suspend fun onConfigureResult(ok: Boolean) = stepLock.withLock {
        val current = mutableStep.value as? AddWidgetStep.NeedsConfigure ?: return@withLock
        if (ok) deletingIdOnFailure(current.id) { save(current) } else cancel()
    }

    suspend fun allocateIdForPinRequest(provider: String): Int? = stepLock.withLock {
        cancel()
        allocate(provider, rebindKey = null)?.id
    }

    suspend fun finishPinWithoutConfiguring(accepted: Boolean) = stepLock.withLock {
        val current = mutableStep.value as? AddWidgetStep.Allocated ?: return@withLock
        if (accepted) {
            deletingIdOnFailure(current.id) { save(current) }
        } else {
            cancel()
        }
    }

    // Too late once the save has started: the id is about to be bound.
    fun cancel() {
        if (saving) return
        val current = mutableStep.value as? AddWidgetStep.Pending ?: return
        deleteUnsavedId(current.id)
        mutableStep.value = AddWidgetStep.Cancelled
    }

    fun resetIfFinished() {
        if (!isActive) mutableStep.value = AddWidgetStep.Idle
    }

    private fun allocate(provider: String, rebindKey: String?): AddWidgetStep.Allocated? {
        // Nothing may suspend between these two, or cleanup could see the id as an orphan.
        val pending = host.allocateId()?.let {
            unsavedIds.add(it)
            AddWidgetStep.Allocated(it, provider, rebindKey)
        }
        mutableStep.value = pending ?: AddWidgetStep.Failed(reason = null)
        return pending
    }

    private suspend fun configureOrSave(pending: AddWidgetStep.Pending) {
        val id = pending.id
        mutableStep.value = AddWidgetStep.Bound(id, pending.provider, pending.rebindKey)
        if (host.needsConfigure(id)) {
            mutableStep.value =
                AddWidgetStep.NeedsConfigure(id, pending.provider, pending.rebindKey)
        } else {
            save(pending)
        }
    }

    private suspend fun deletingIdOnFailure(id: Int, block: suspend () -> Unit) {
        try {
            block()
        } catch (exception: CancellationException) {
            deleteUnsavedId(id)
            mutableStep.value = AddWidgetStep.Cancelled
            throw exception
        } catch (exception: Exception) {
            deleteUnsavedId(id)
            mutableStep.value =
                AddWidgetStep.Failed(exception.message ?: exception.javaClass.simpleName)
        }
    }

    private suspend fun save(pending: AddWidgetStep.Pending) {
        saving = true
        try {
            addEntryAndBind(pending)
        } finally {
            saving = false
        }
    }

    private suspend fun addEntryAndBind(pending: AddWidgetStep.Pending) {
        val id = pending.id
        val rebindKey = pending.rebindKey
        if (rebindKey != null) {
            storeBinding(rebindKey, id)
            mutableStep.value = AddWidgetStep.Saved(rebindKey)
            return
        }
        val state = configRepository.addWidget(WidgetKind.APP, pending.provider)
        val error = state.error
        if (error != null) {
            deleteUnsavedId(id)
            mutableStep.value = AddWidgetStep.Failed(error.reason, error.line)
        } else {
            // Rust always assigns a key to an app widget.
            val key = state.config.widgets.last().savedDataKey.orEmpty()
            storeBinding(key, id)
            mutableStep.value = AddWidgetStep.Saved(key)
        }
    }

    // Released only once the binding is stored, so cleanup always sees the id in one of the two.
    private suspend fun storeBinding(key: String, id: Int) {
        bindings.bind(key, id)
        unsavedIds.release(id)
    }

    private fun deleteUnsavedId(id: Int) {
        host.deleteId(id)
        unsavedIds.release(id)
    }
}
