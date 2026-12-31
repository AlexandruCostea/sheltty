package io.github.alexandrucostea.sheltty.data.system

import io.github.alexandrucostea.sheltty.core.CrabState
import io.github.alexandrucostea.sheltty.core.CrabStateInput
import io.github.alexandrucostea.sheltty.core.FormattedStats
import io.github.alexandrucostea.sheltty.core.RawStats
import io.github.alexandrucostea.sheltty.core.StatKey
import io.github.alexandrucostea.sheltty.core.StatLine
import io.github.alexandrucostea.sheltty.core.chooseCrabState
import io.github.alexandrucostea.sheltty.core.formatStats
import java.time.Clock
import java.time.LocalTime
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

data class HomeStats(
    val header: String,
    val linesByKey: Map<StatKey, StatLine>,
    val crab: CrabState
) {
    fun viewFor(keys: List<StatKey>): FormattedStats =
        FormattedStats(header = header, lines = keys.mapNotNull { linesByKey[it] })
}

private data class StatsParams(val themeName: String, val appCount: Int)

class StatsRepository(
    private val source: SystemSource,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    fun observeHomeStats(themeName: Flow<String>, appCount: Flow<Int>): Flow<HomeStats> {
        val params = combine(themeName, appCount, ::StatsParams)
        return combine(tickEvery(REFRESH_PERIOD_MS), source.battery, source.network, params) {
                _,
                battery,
                network,
                params
            ->
            compute(battery, network, params)
        }.distinctUntilChanged().flowOn(dispatcher)
    }

    private fun compute(
        battery: BatteryReading,
        network: NetworkKind,
        params: StatsParams
    ): HomeStats {
        val uptimeMs = source.uptimeMs().toULong()
        return homeStatsOf(
            rawStats(battery, uptimeMs, params),
            crabStateInput(battery, network, uptimeMs)
        )
    }

    private fun rawStats(battery: BatteryReading, uptimeMs: ULong, params: StatsParams): RawStats {
        val device = source.device
        val memory = source.memory()
        val storage = source.storage()
        return RawStats(
            model = device.model,
            androidRelease = device.androidRelease,
            sdkInt = device.sdkInt.toUInt(),
            kernel = device.kernel,
            uptimeMs = uptimeMs,
            batteryPercent = battery.percent.toUByte(),
            charging = battery.charging,
            batteryTempTenthsC = battery.tempTenthsC,
            memUsedBytes = memory.usedBytes.toULong(),
            memTotalBytes = memory.totalBytes.toULong(),
            storageUsedBytes = storage.usedBytes.toULong(),
            storageTotalBytes = storage.totalBytes.toULong(),
            appCount = params.appCount.toUInt(),
            themeName = params.themeName
        )
    }

    private fun crabStateInput(battery: BatteryReading, network: NetworkKind, uptimeMs: ULong) =
        CrabStateInput(
            hour = LocalTime.now(clock).hour.toUByte(),
            dnd = source.isDoNotDisturbOn(),
            online = network != NetworkKind.OFFLINE,
            batteryTempTenthsC = battery.tempTenthsC,
            batteryPercent = battery.percent.toUByte(),
            charging = battery.charging,
            uptimeMs = uptimeMs
        )

    private fun homeStatsOf(rawStats: RawStats, crabStateInput: CrabStateInput): HomeStats {
        val allKeys = StatKey.entries
        val view = formatStats(rawStats, allKeys)
        return HomeStats(
            header = view.header,
            linesByKey = allKeys.zip(view.lines).toMap(),
            crab = chooseCrabState(crabStateInput)
        )
    }
}
