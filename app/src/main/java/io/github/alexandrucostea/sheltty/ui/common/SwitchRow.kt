package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

@Composable
fun SwitchRow(
    label: String,
    on: Boolean,
    onToggle: (Boolean) -> Unit,
    labelStyle: TextStyle = LauncherTheme.type.body
) {
    CheckRow(checked = on, role = Role.Switch, onToggle = onToggle) {
        Text(text = label, style = labelStyle, modifier = Modifier.weight(1f))
        MutedText(stringResource(if (on) R.string.settings_on else R.string.settings_off))
    }
}
