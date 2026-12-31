package io.github.alexandrucostea.sheltty.state.home

sealed interface HomeEffect {
    data class OpenAppShortcuts(val packageName: String, val appLabel: String) : HomeEffect
}
