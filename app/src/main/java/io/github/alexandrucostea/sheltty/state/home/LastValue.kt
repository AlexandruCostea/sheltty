package io.github.alexandrucostea.sheltty.state.home

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart

// WhileSubscribed(0) restarts the flows on each return: the last value shows until the next one.
class LastValue<T>(initial: T) {
    var value: T = initial
        private set

    fun record(source: Flow<T>): Flow<T> = source.onEach { value = it }

    fun startWithLast(source: Flow<T>): Flow<T> = source.onStart { emit(value) }

    fun recordAndStartWithLast(source: Flow<T>): Flow<T> = startWithLast(record(source))
}
