package io.github.alexandrucostea.sheltty.state

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

internal fun <T> oneShotEventFlow(): MutableSharedFlow<T> =
    MutableSharedFlow(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
