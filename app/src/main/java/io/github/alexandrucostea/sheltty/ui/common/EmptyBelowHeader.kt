package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// [header] is measured by intrinsic height, so a lazy list or BoxWithConstraints in it crashes.
@Composable
fun ColumnScope.EmptyBelowHeader(text: String, header: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        // In this order, it fills the space to centre the message and still scrolls when too short.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .height(IntrinsicSize.Min)
        ) {
            header()
            EmptyMessage(text, Modifier.weight(1f).fillMaxWidth())
        }
    }
}
