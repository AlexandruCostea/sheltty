package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ConfirmDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: @Composable ColumnScope.() -> Unit
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frame(background = palette.background)
                .padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(
                text = title,
                style = LauncherTheme.type.inputBold,
                color = palette.foreground,
                modifier = Modifier.semantics { heading() }
            )
            // Weighted, so the buttons are measured first and the message gets what is left.
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                content = message
            )
            ButtonRow {
                CancelButton(
                    onClick = onDismiss,
                    modifier = footerButtonWidth()
                )
                PrimaryButton(
                    text = confirmText,
                    onClick = onConfirm,
                    modifier = footerButtonWidth()
                )
            }
        }
    }
}
