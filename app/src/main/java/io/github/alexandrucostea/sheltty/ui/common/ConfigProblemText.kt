package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R

@Composable
fun configProblemText(line: Int?, reason: String): String = if (line != null) {
    stringResource(R.string.config_error_line, line, reason)
} else {
    stringResource(R.string.config_error_io, reason)
}
