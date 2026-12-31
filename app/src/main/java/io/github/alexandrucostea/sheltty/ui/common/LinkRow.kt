package io.github.alexandrucostea.sheltty.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
fun LinkRow(label: String, onOpen: () -> Unit, description: String = label) {
    TouchRow(
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = description }
    ) {
        LabelAndDetail(label = label, detail = null, labelMaxLines = 2)
        OpenGlyph()
    }
}
