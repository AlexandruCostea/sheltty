package io.github.alexandrucostea.sheltty.platform

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import io.github.alexandrucostea.sheltty.domain.widgets.AddWidgetStep
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.state.widgets.WidgetEditorViewModel

internal class AddWidgetStepHandler(
    private val activity: Activity,
    private val appContainer: AppContainer,
    private val widgetEditorViewModel: WidgetEditorViewModel,
    private val bindLauncher: ActivityResultLauncher<Intent>,
    private val currentDisplayId: () -> Int,
    private val postError: (UserMessage) -> Unit
) {
    fun onStep(step: AddWidgetStep) {
        if (step == AddWidgetStep.Idle) {
            appContainer.handledAddStep = null
            return
        }
        if (appContainer.lastUsedDisplay.displayId != currentDisplayId()) return
        if (step == appContainer.handledAddStep) return
        appContainer.handledAddStep = step
        when (step) {
            is AddWidgetStep.NeedsBindPermission -> {
                val intent = appContainer.widgetHost.bindPermissionIntent(step.id, step.provider)
                if (intent == null) {
                    widgetEditorViewModel.onBindResult(false)
                } else {
                    try {
                        bindLauncher.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        widgetEditorViewModel.onBindResult(false)
                    }
                }
            }
            is AddWidgetStep.NeedsConfigure -> {
                if (!appContainer.widgetHost.startConfigure(activity, step.id, REQUEST_CONFIGURE)) {
                    widgetEditorViewModel.onConfigureResult(false)
                }
            }
            is AddWidgetStep.Saved -> {
                appContainer.noticeBus.post(Notice(UserMessage.WidgetAdded))
                widgetEditorViewModel.dismissAddResult()
            }
            is AddWidgetStep.Failed -> {
                postError(UserMessage.CouldNotAddWidget(step.reason, step.line))
                widgetEditorViewModel.dismissAddResult()
            }
            AddWidgetStep.Cancelled -> widgetEditorViewModel.dismissAddResult()
            else -> Unit
        }
    }

    companion object {
        const val REQUEST_CONFIGURE = 0x5348
    }
}
