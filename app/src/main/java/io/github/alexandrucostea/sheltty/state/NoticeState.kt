package io.github.alexandrucostea.sheltty.state

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

const val NOTICE_DURATION_MS = 3_000L

enum class NoticeKind { OK, ERROR }

data class Notice(val message: UserMessage, val kind: NoticeKind = NoticeKind.OK)

// In memory, so that the translucent activities post notices without touching disk.
class NoticeBus {
    private val mutableEvents = oneShotEventFlow<Notice>()
    val events: SharedFlow<Notice> = mutableEvents.asSharedFlow()

    fun post(notice: Notice) {
        mutableEvents.tryEmit(notice)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class NoticeState(bus: NoticeBus, scope: CoroutineScope) {
    val current: StateFlow<Notice?> = bus.events
        .transformLatest { notice ->
            emit(notice)
            delay(NOTICE_DURATION_MS)
            emit(null)
        }
        .stateIn(scope, SharingStarted.Eagerly, null)
}
