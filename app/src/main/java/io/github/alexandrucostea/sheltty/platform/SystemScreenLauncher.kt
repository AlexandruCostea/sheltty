package io.github.alexandrucostea.sheltty.platform

import android.app.Activity
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.IntentSender
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.core.net.toUri
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.settings.SettingsEffect

private const val SOURCE_URL = "https://github.com/AlexandruCostea/sheltty"

// The activity registers the result launchers, because that has to happen while it is constructed.
class SystemScreenLauncher(
    private val activity: Activity,
    private val roleLauncher: ActivityResultLauncher<Intent>,
    private val exportConfigLauncher: ActivityResultLauncher<String>,
    private val importConfigLauncher: ActivityResultLauncher<Array<String>>,
    private val shortcutConfigLauncher: ActivityResultLauncher<IntentSenderRequest>,
    private val openUsageAccess: () -> Boolean,
    private val postError: (UserMessage) -> Unit
) {
    fun openSettings(effect: SettingsEffect) {
        val opened = when (effect) {
            SettingsEffect.USAGE_ACCESS -> openUsageAccess()
            SettingsEffect.DISPLAY_SETTINGS -> start(Intent(Settings.ACTION_DISPLAY_SETTINGS))
            SettingsEffect.DEFAULT_HOME_APP -> {
                val roles = activity.getSystemService(RoleManager::class.java)
                roles.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    start(roles.createRequestRoleIntent(RoleManager.ROLE_HOME), true)
            }
        }
        if (!opened) {
            postError(UserMessage.CouldNotOpenSettings)
        }
    }

    fun openSourceCode() {
        if (!start(Intent(Intent.ACTION_VIEW, SOURCE_URL.toUri()))) {
            postError(UserMessage.CouldNotOpenLink)
        }
    }

    fun pickExportTarget() = openPicker { exportConfigLauncher.launch(CONFIG_FILE) }

    fun pickImportSource() = openPicker { importConfigLauncher.launch(arrayOf("*/*")) }

    fun openShortcutConfig(sender: IntentSender): Boolean = try {
        shortcutConfigLauncher.launch(IntentSenderRequest.Builder(sender).build())
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: IntentSender.SendIntentException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun openPicker(launch: () -> Unit) {
        try {
            launch()
        } catch (_: ActivityNotFoundException) {
            postError(UserMessage.CouldNotOpenFilePicker)
        }
    }

    private fun start(intent: Intent, forResult: Boolean = false): Boolean = try {
        if (forResult) roleLauncher.launch(intent) else activity.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
