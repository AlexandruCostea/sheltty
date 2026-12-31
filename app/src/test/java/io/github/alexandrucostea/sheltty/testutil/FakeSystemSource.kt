package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.system.BatteryReading
import io.github.alexandrucostea.sheltty.data.system.ByteUsage
import io.github.alexandrucostea.sheltty.data.system.DeviceInfo
import io.github.alexandrucostea.sheltty.data.system.NetworkKind
import io.github.alexandrucostea.sheltty.data.system.SystemSource
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSystemSource : SystemSource {
    override val device = DeviceInfo("Pixel 9", "16", 36, "6.1.99")
    override val battery = MutableStateFlow(BatteryReading(84, charging = false, tempTenthsC = 312))
    override val network = MutableStateFlow(NetworkKind.WIFI)
    var memoryUsage = ByteUsage(3L shl 30, 8L shl 30)
    var storageUsage = ByteUsage(10L shl 30, 100L shl 30)
    var uptime = 60_000L
    var dndOn = false
    var hour24 = true

    override fun memory() = memoryUsage

    override fun storage() = storageUsage

    override fun uptimeMs() = uptime

    override fun isDoNotDisturbOn() = dndOn

    override fun is24Hour() = hour24
}
