package io.github.alexandrucostea.sheltty.ui.config

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.domain.config.ImportLosses
import io.github.alexandrucostea.sheltty.ui.common.ConfirmDialog
import io.github.alexandrucostea.sheltty.ui.common.WarningText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme
import io.github.alexandrucostea.sheltty.ui.widgets.widgetKindNameResource

@Composable
internal fun ImportLossDialog(loss: ImportLosses, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.config_loss_title),
        confirmText = stringResource(R.string.config_import),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    ) {
        val untitledListName = stringResource(widgetKindNameResource(WidgetKind.LIST))
        loss.lists.forEach {
            WarningText(
                pluralStringResource(
                    R.plurals.config_loss_list,
                    it.itemCount,
                    it.customTitle ?: untitledListName,
                    it.itemCount
                )
            )
        }
        if (loss.appWidgetCount > 0) {
            WarningText(
                pluralStringResource(
                    R.plurals.config_loss_app_widgets,
                    loss.appWidgetCount,
                    loss.appWidgetCount
                )
            )
        }
        Text(
            text = stringResource(R.string.config_loss_final),
            style = LauncherTheme.type.body,
            color = LauncherTheme.palette.foreground
        )
    }
}
