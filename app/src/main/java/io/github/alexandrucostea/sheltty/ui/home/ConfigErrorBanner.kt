package io.github.alexandrucostea.sheltty.ui.home

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.alexandrucostea.sheltty.data.config.ConfigError
import io.github.alexandrucostea.sheltty.ui.common.configProblemText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
internal fun ConfigErrorBanner(error: ConfigError) {
    Text(
        text = configProblemText(error.line, error.reason),
        style = LauncherTheme.type.label,
        color = LauncherTheme.palette.critical
    )
}
