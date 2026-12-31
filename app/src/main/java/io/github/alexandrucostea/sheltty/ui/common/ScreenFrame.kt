package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ScreenFrame(
    chrome: ScreenChrome,
    title: String,
    subtitle: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable FlowRowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LauncherTheme.palette
    val spacing = LauncherTheme.spacing
    val type = LauncherTheme.type
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(spacing.lg)
    ) {
        StatusBarRow(status = chrome.statusBar)
        Spacer(Modifier.height(spacing.md))
        Text(
            text = title,
            style = type.inputBold,
            color = palette.foreground,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(spacing.xs))
        subtitle()
        Spacer(Modifier.height(spacing.md))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            content = content
        )
        val notice = chrome.notice
        if (notice != null) {
            Spacer(Modifier.height(spacing.sm))
            NoticeLine(notice)
        }
        Spacer(Modifier.height(spacing.md))
        ButtonRow(footer)
    }
}
