package io.github.alexandrucostea.sheltty.platform

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.text.format.DateFormat
import io.github.alexandrucostea.sheltty.data.system.BatteryReading
import io.github.alexandrucostea.sheltty.data.system.ByteUsage
import io.github.alexandrucostea.sheltty.data.system.DeviceInfo
import io.github.alexandrucostea.sheltty.data.system.NetworkKind
import io.github.alexandrucostea.sheltty.data.system.SystemSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class AndroidSystemSource(context: Context) : SystemSource {
    private val appContext = context.applicationContext
    private val activityManager = appContext.getSystemService(ActivityManager::class.java)
    private val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
    private val notifications = appContext.getSystemService(NotificationManager::class.java)

    override val device = DeviceInfo(
        model = Build.MODEL,
        androidRelease = Build.VERSION.RELEASE,
        sdkInt = Build.VERSION.SDK_INT,
        kernel = System.getProperty("os.version").orEmpty()
    )

    // The battery broadcast is sticky: registering gives the current state at once.
    override val battery: Flow<BatteryReading> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(readBattery(intent))
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            appContext.registerReceiver(receiver, filter)
        }
        trySend(sticky?.let(::readBattery) ?: BatteryReading(0, false, 0))
        awaitClose { appContext.unregisterReceiver(receiver) }
    }.distinctUntilChanged()

    override val network: Flow<NetworkKind> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities
            ) {
                trySend(networkKind(capabilities))
            }

            override fun onLost(network: Network) {
                trySend(NetworkKind.OFFLINE)
            }
        }
        trySend(networkKind(connectivity.getNetworkCapabilities(connectivity.activeNetwork)))
        connectivity.registerDefaultNetworkCallback(callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    override fun memory(): ByteUsage {
        val info = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)
        return ByteUsage(
            usedBytes = (info.totalMem - info.availMem).coerceAtLeast(0L),
            totalBytes = info.totalMem.coerceAtLeast(0L)
        )
    }

    override fun storage(): ByteUsage {
        val fileSystem = StatFs(Environment.getDataDirectory().path)
        return ByteUsage(
            usedBytes = (fileSystem.totalBytes - fileSystem.availableBytes).coerceAtLeast(0L),
            totalBytes = fileSystem.totalBytes.coerceAtLeast(0L)
        )
    }

    override fun uptimeMs() = SystemClock.elapsedRealtime().coerceAtLeast(0L)

    override fun isDoNotDisturbOn(): Boolean {
        val filter = notifications.currentInterruptionFilter
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    override fun is24Hour() = DateFormat.is24HourFormat(appContext)

    private fun networkKind(capabilities: NetworkCapabilities?): NetworkKind = when {
        capabilities == null ||
            !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ->
            NetworkKind.OFFLINE
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.ETHERNET
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.MOBILE
        else -> NetworkKind.OFFLINE
    }

    private fun readBattery(intent: Intent): BatteryReading {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return BatteryReading(
            percent = (level * 100 / scale).coerceIn(0, 100),
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            tempTenthsC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        )
    }
}
