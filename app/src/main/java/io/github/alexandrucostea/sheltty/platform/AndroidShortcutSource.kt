package io.github.alexandrucostea.sheltty.platform

import android.content.ComponentName
import android.content.Context
import android.content.IntentSender
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo as PlatformShortcutInfo
import android.os.UserHandle
import android.os.UserManager
import io.github.alexandrucostea.sheltty.data.apps.AppId
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutConfigActivity
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutId
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutInfo
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutSnapshot
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal fun PlatformShortcutInfo.displayLabel(): String =
    shortLabel?.toString()?.takeIf { it.isNotBlank() }
        ?: longLabel?.toString()?.takeIf { it.isNotBlank() }
        ?: id

class AndroidShortcutSource(context: Context, private val lastUsedDisplay: LastUsedDisplay) :
    ShortcutSource {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)
    private val packageManager = appContext.packageManager

    override val snapshots: Flow<ShortcutSnapshot> =
        launcherApps.observeAppChanges(includeShortcuts = true).map {
            querySnapshot()
        }.flowOn(Dispatchers.IO)

    override fun open(id: String): Boolean = withShortcut(id) { shortcut, user ->
        lastUsedDisplay.launchOnLastUsedDisplay { options ->
            launcherApps.startShortcut(
                shortcut.packageName,
                shortcut.shortcutId,
                null,
                options,
                user
            )
        }
    }

    override fun pin(id: String): Boolean = updatePinnedShortcuts(id) { pinned, shortcutId ->
        pinned.orEmpty().let { if (shortcutId in it) it else it + shortcutId }
    }

    override fun unpin(id: String): Boolean = updatePinnedShortcuts(id) { pinned, shortcutId ->
        pinned?.filter { it != shortcutId }
    }

    // Android only takes an app's whole pinned set.
    private fun updatePinnedShortcuts(
        id: String,
        change: (List<String>?, String) -> List<String>?
    ): Boolean = withShortcut(id) { shortcut, user ->
        if (!launcherApps.hasShortcutHostPermission()) return@withShortcut false
        val query = LauncherApps.ShortcutQuery()
            .setPackage(shortcut.packageName)
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        val pinned = launcherApps.getShortcuts(query, user)?.map { it.id }
        val next = change(pinned, shortcut.shortcutId) ?: return@withShortcut false
        launcherApps.pinShortcuts(shortcut.packageName, next, user)
        true
    }

    private inline fun withShortcut(
        id: String,
        block: (ShortcutId, UserHandle) -> Boolean
    ): Boolean {
        val shortcut = ShortcutId.parse(id) ?: return false
        val user = userManager.getUserForSerialNumber(shortcut.userSerial) ?: return false
        return try {
            block(shortcut, user)
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    override fun listConfigActivities(): List<ShortcutConfigActivity> =
        queryConfigActivities(mutableMapOf())

    suspend fun configActivityIntentSender(id: String): IntentSender? =
        withContext(Dispatchers.IO) {
            findConfigActivityIntentSender(id)
        }

    private fun findConfigActivityIntentSender(id: String): IntentSender? {
        val parsed = AppId.parse(id) ?: return null
        val user = userManager.getUserForSerialNumber(parsed.userSerial) ?: return null
        val target = ComponentName(parsed.packageName, parsed.activity)
        val info = launcherApps
            .queryOrNull { getShortcutConfigActivityList(parsed.packageName, user) }
            ?.firstOrNull { it.componentName == target }
            ?: return null
        return launcherApps.queryOrNull { getShortcutConfigActivityIntent(info) }
    }

    private fun querySnapshot(): ShortcutSnapshot {
        val labelCache = mutableMapOf<Pair<String, Long>, String>()
        val hasHostPermission =
            launcherApps.queryOrNull { hasShortcutHostPermission() } ?: false
        val shortcuts = if (hasHostPermission) queryShortcuts(labelCache) else emptyList()
        return ShortcutSnapshot(
            hasHostPermission = hasHostPermission,
            shortcuts = shortcuts
        )
    }

    private fun queryShortcuts(
        labelCache: MutableMap<Pair<String, Long>, String>
    ): List<ShortcutInfo> = userManager.userProfiles.flatMap { user ->
        val serial = userManager.getSerialNumberForUser(user)
        val query = LauncherApps.ShortcutQuery().setQueryFlags(
            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED
        )
        launcherApps.queryOrNull { getShortcuts(query, user) }
            .orEmpty()
            .filter { it.isEnabled }
            .map { shortcut ->
                val packageName = shortcut.`package`
                ShortcutInfo(
                    id = ShortcutId(packageName, shortcut.id, serial).toString(),
                    label = shortcut.displayLabel(),
                    packageName = packageName,
                    appLabel = appLabelOf(packageName, user, serial, labelCache),
                    pinned = shortcut.isPinned
                )
            }
    }

    private fun queryConfigActivities(
        labelCache: MutableMap<Pair<String, Long>, String>
    ): List<ShortcutConfigActivity> = userManager.userProfiles.flatMap { user ->
        val serial = userManager.getSerialNumberForUser(user)
        launcherApps.queryOrNull { getShortcutConfigActivityList(null, user) }
            .orEmpty()
            .map { info ->
                val component = info.componentName
                ShortcutConfigActivity(
                    id = AppId(component.packageName, component.className, serial).toString(),
                    label = info.label.toString(),
                    appLabel = appLabelOf(component.packageName, user, serial, labelCache),
                    packageName = component.packageName
                )
            }
    }

    private fun appLabelOf(
        packageName: String,
        user: UserHandle,
        serial: Long,
        cache: MutableMap<Pair<String, Long>, String>
    ): String = cache.getOrPut(packageName to serial) {
        try {
            val appInfo = launcherApps.getApplicationInfo(packageName, 0, user)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        } catch (_: SecurityException) {
            packageName
        }
    }
}
