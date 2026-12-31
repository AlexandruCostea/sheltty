package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun SectionHeader(text: String) {
    RowDivider(Modifier.padding(top = LauncherTheme.spacing.sm))
    SectionLabel(text)
}
