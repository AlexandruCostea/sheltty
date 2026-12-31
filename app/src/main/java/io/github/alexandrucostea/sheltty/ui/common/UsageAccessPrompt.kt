package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alexandrucostea.sheltty.R

@Composable
fun UsageAccessPrompt(onAllowAccess: () -> Unit) {
    MutedText(stringResource(R.string.usage_access_prompt_hint))
    HintButton(stringResource(R.string.usage_access_prompt_button), onAllowAccess)
}
