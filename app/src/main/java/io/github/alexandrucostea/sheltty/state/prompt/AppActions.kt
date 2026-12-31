package io.github.alexandrucostea.sheltty.state.prompt

data class AppActions(
    val appId: String,
    val appLabel: String,
    val packageName: String,
    val appHasNoEnabledShortcuts: Boolean,
    val rows: List<AppActionRow>
)
