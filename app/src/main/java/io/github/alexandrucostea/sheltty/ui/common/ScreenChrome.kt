package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.runtime.Immutable
import io.github.alexandrucostea.sheltty.data.system.StatusBarValues
import io.github.alexandrucostea.sheltty.state.Notice

// Compared by value, so a screen recomposes only when one of the two changes.
@Immutable
data class ScreenChrome(val statusBar: StatusBarValues?, val notice: Notice?)
