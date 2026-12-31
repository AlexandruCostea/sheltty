package io.github.alexandrucostea.sheltty.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import io.github.alexandrucostea.sheltty.state.about.AboutUiState
import io.github.alexandrucostea.sheltty.state.navigation.AboutOrigin
import io.github.alexandrucostea.sheltty.state.navigation.Screen
import io.github.alexandrucostea.sheltty.ui.common.DoneButton
import io.github.alexandrucostea.sheltty.ui.common.ErrorLine
import io.github.alexandrucostea.sheltty.ui.common.LabelAndDetail
import io.github.alexandrucostea.sheltty.ui.common.LinkRow
import io.github.alexandrucostea.sheltty.ui.common.LoadingLine
import io.github.alexandrucostea.sheltty.ui.common.ScreenChrome
import io.github.alexandrucostea.sheltty.ui.common.ScreenFrame
import io.github.alexandrucostea.sheltty.ui.common.ScrollingColumn
import io.github.alexandrucostea.sheltty.ui.common.SectionHeader
import io.github.alexandrucostea.sheltty.ui.common.ThemedSelection
import io.github.alexandrucostea.sheltty.ui.common.TouchRow
import io.github.alexandrucostea.sheltty.ui.common.userMessageText
import io.github.alexandrucostea.sheltty.ui.theme.LauncherTheme

private val LICENSE_DOCUMENTS = listOf(
    AboutDocument.RUST,
    AboutDocument.ANDROID,
    AboutDocument.THEMES,
    AboutDocument.FONT
)

@Composable
fun AboutScreen(
    screen: Screen.About,
    uiState: AboutUiState,
    chrome: ScreenChrome,
    onLoadDocument: (AboutDocument) -> Unit,
    onOpenDocument: (AboutDocument) -> Unit,
    onOpenSource: () -> Unit,
    onBack: () -> Unit
) {
    val document = screen.document
    val title = when {
        document == null -> stringResource(R.string.about_title)
        screen.origin == AboutOrigin.DIRECT -> stringResource(R.string.privacy_title)
        else -> stringResource(R.string.about_document_title, documentName(document))
    }
    ScreenFrame(
        chrome = chrome,
        title = title,
        footer = { DoneButton(stringResource(R.string.screen_back_action), onBack) }
    ) {
        if (document == null) {
            AboutIndex(uiState.version, onOpenDocument, onOpenSource)
        } else {
            LaunchedEffect(document) { onLoadDocument(document) }
            DocumentText(uiState, document)
        }
    }
}

@Composable
private fun ColumnScope.AboutIndex(
    version: String,
    onOpenDocument: (AboutDocument) -> Unit,
    onOpenSource: () -> Unit
) {
    val spacing = LauncherTheme.spacing
    ScrollingColumn(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        InfoRow(stringResource(R.string.about_version), version)
        InfoRow(stringResource(R.string.about_license), stringResource(R.string.about_license_id))
        LinkRow(stringResource(R.string.about_source), onOpenSource)
        LinkRow(documentName(AboutDocument.PRIVACY), { onOpenDocument(AboutDocument.PRIVACY) })
        SectionHeader(stringResource(R.string.about_section_licenses))
        LICENSE_DOCUMENTS.forEach { document ->
            LinkRow(documentName(document), { onOpenDocument(document) })
        }
    }
}

@Composable
private fun ColumnScope.DocumentText(uiState: AboutUiState, document: AboutDocument) {
    val palette = LauncherTheme.palette
    val type = LauncherTheme.type
    val current = uiState.document == document
    val blocks = uiState.blocks
    if (current && uiState.error != null) {
        ErrorLine(userMessageText(uiState.error))
    } else if (!current || blocks == null) {
        LoadingLine()
    } else {
        ThemedSelection {
            SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(LauncherTheme.spacing.md)
                ) {
                    items(blocks) { block ->
                        Text(
                            text = block.text,
                            style = if (block.heading) type.bodyBold else type.body,
                            color = palette.foreground,
                            modifier = if (block.heading) {
                                Modifier.semantics { heading() }
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    TouchRow(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        LabelAndDetail(label = label, detail = value)
    }
}

@Composable
private fun documentName(document: AboutDocument): String = stringResource(
    when (document) {
        AboutDocument.PRIVACY -> R.string.about_privacy
        AboutDocument.RUST -> R.string.about_rust
        AboutDocument.ANDROID -> R.string.about_android
        AboutDocument.THEMES -> R.string.about_themes
        AboutDocument.FONT -> R.string.about_font
    }
)
