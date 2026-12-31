package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.format.DateTimeFormatter

private const val SHORT_DATE_PATTERN = "EEE d MMM"

// Follows the language on screen, so never store it.
@Composable
fun shortDateFormatter(): DateTimeFormatter =
    DateTimeFormatter.ofPattern(SHORT_DATE_PATTERN, LocalConfiguration.current.locales[0])
