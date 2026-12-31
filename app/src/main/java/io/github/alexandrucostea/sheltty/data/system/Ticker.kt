package io.github.alexandrucostea.sheltty.data.system

import java.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

const val MINUTE_MS = 60_000L
const val REFRESH_PERIOD_MS = 5_000L

fun tickEvery(periodMs: Long): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(periodMs)
    }
}

fun tickEveryMinute(clock: Clock): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(MINUTE_MS - Math.floorMod(clock.millis(), MINUTE_MS))
    }
}
