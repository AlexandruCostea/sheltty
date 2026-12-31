package io.github.alexandrucostea.sheltty.data.system

import kotlinx.coroutines.flow.Flow

enum class NetworkKind { WIFI, MOBILE, ETHERNET, OFFLINE }

data class BatteryReading(val percent: Int, val charging: Boolean, val tempTenthsC: Int)

data class ByteUsage(val usedBytes: Long, val totalBytes: Long)

data class DeviceInfo(
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val kernel: String
)

interface SystemSource {
    val device: DeviceInfo

    val battery: Flow<BatteryReading>
    val network: Flow<NetworkKind>

    fun memory(): ByteUsage

    fun storage(): ByteUsage

    fun uptimeMs(): Long

    fun isDoNotDisturbOn(): Boolean

    fun is24Hour(): Boolean
}
