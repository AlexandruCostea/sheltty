package io.github.alexandrucostea.sheltty.platform

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.UserManager
import io.github.alexandrucostea.sheltty.data.shortcuts.EnabledShortcuts
import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutId
import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetFlow
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.UserMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal class PinRequestHandler(
    private val context: Context,
    private val enabledShortcuts: EnabledShortcuts,
    private val newAddWidgetFlow: () -> AddWidgetFlow,
    private val noticeBus: NoticeBus
) {
    // PinItemActivity finishes at once, so a save must outlive it: this scope lasts as long as
    // the process.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun handlePinRequest(data: Intent?) {
        try {
            val request = data
                ?.let { context.getSystemService(LauncherApps::class.java)?.getPinItemRequest(it) }
                ?.takeIf { it.isValid }
            when (request?.requestType) {
                LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT -> acceptShortcut(request)
                LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET -> acceptWidget(request)
            }
        } catch (_: RuntimeException) {
            // Another app sent the request, so a malformed or expired one must not crash the launcher.
        }
    }

    private fun acceptShortcut(request: LauncherApps.PinItemRequest) {
        val info = request.shortcutInfo ?: return
        if (!request.accept()) return
        val userManager = context.getSystemService(UserManager::class.java)
        val serial = userManager?.getSerialNumberForUser(info.userHandle) ?: 0L
        val id = ShortcutId(info.`package`, info.id, serial).toString()
        scope.launch { enabledShortcuts.enable(id) }
        postPinned(info.displayLabel())
    }

    private fun acceptWidget(request: LauncherApps.PinItemRequest) {
        val info = request.getAppWidgetProviderInfo(context) ?: return
        // A flow of its own, so a pin doesn't cancel a widget the user is adding on the home screen.
        val flow = newAddWidgetFlow()
        val label = info.loadLabel(context.packageManager)
        scope.launch {
            val id = flow.allocateIdForPinRequest(info.provider.flattenToString()) ?: return@launch
            val accepted = try {
                request.accept(
                    Bundle().apply { putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, id) }
                )
            } catch (_: RuntimeException) {
                false
            }
            flow.finishPinWithoutConfiguring(accepted)
            if (accepted) postPinned(label)
        }
    }

    private fun postPinned(label: String) = noticeBus.post(Notice(UserMessage.Pinned(label)))
}
