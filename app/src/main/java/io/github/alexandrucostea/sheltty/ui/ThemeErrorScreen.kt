package io.github.alexandrucostea.sheltty.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.theme.LauncherDimens
import io.github.alexandrucostea.sheltty.theme.LauncherSpacing
import io.github.alexandrucostea.sheltty.ui.common.userMessageText

// No theme loaded here, so there are no theme tokens to use.
@Composable
fun ThemeErrorScreen(themeError: UserMessage) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(LauncherSpacing(gap = LauncherDimens.zero).lg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.theme_error_title, userMessageText(themeError)),
            color = colorResource(R.color.boot_foreground),
            fontFamily = FontFamily.Monospace
        )
    }
}
