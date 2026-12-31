package io.github.alexandrucostea.sheltty.state.config

import io.github.alexandrucostea.sheltty.core.ConfigHighlightKind
import io.github.alexandrucostea.sheltty.core.ConfigHighlightSpan
import io.github.alexandrucostea.sheltty.core.HighlightedConfigLine
import io.github.alexandrucostea.sheltty.core.UnknownKey
import io.github.alexandrucostea.sheltty.data.config.ConfigError
import io.github.alexandrucostea.sheltty.domain.config.ImportLosses
import io.github.alexandrucostea.sheltty.state.StyledRange
import io.github.alexandrucostea.sheltty.state.styledRange

enum class ConfigLineMark { NONE, UNKNOWN_KEY, PARSE_ERROR }

data class ConfigLine(
    val number: Int,
    val text: String,
    val spans: List<ConfigHighlightSpan>,
    val mark: ConfigLineMark
) {
    val ranges: List<StyledRange<ConfigHighlightKind>> =
        spans.mapNotNull { text.styledRange(it.kind, it.start, it.end) }
}

data class ConfigUiState(
    val lines: List<ConfigLine> = emptyList(),
    val unknownKeys: List<UnknownKey> = emptyList(),
    val error: ConfigError? = null,
    val importing: Boolean = false,
    val reading: Boolean = false,
    val canFinish: Boolean = false,
    val loss: ImportLosses? = null
)

internal fun markedConfigLines(
    source: String,
    highlighted: List<HighlightedConfigLine>,
    errorLine: Int?
): List<ConfigLine> {
    val rawLines = source.split('\n')
    return highlighted.map {
        val number = it.number.toInt()
        ConfigLine(
            number = number,
            text = rawLines.getOrElse(number - 1) { "" },
            spans = it.spans,
            mark = when {
                errorLine == number -> ConfigLineMark.PARSE_ERROR
                it.unknown -> ConfigLineMark.UNKNOWN_KEY
                else -> ConfigLineMark.NONE
            }
        )
    }
}
