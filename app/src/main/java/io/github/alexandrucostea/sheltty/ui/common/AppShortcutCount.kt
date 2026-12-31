package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun AppShortcutCount(count: Int) {
    val description = pluralStringResource(R.plurals.shortcut_count_description, count, count)
    Text(
        text = stringResource(R.string.shortcut_count, count),
        style = LauncherTheme.type.bodyBold,
        color = LauncherTheme.palette.accent,
        maxLines = 1,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description }
    )
}
