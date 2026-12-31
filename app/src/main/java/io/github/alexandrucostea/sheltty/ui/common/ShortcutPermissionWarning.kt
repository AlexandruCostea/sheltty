package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun ShortcutPermissionWarning(
    modifier: Modifier = Modifier,
    style: TextStyle = LauncherTheme.type.body
) {
    Text(
        text = stringResource(R.string.shortcut_permission_warning),
        style = style,
        color = LauncherTheme.palette.warning,
        modifier = modifier
    )
}
