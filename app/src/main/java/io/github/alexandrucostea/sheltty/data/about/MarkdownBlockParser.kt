package io.github.alexandrucostea.sheltty.data.about

data class AboutBlock(val text: String, val heading: Boolean = false)

private const val FENCE = "```"
private val HEADING = Regex("^#{1,6} +")
private val INLINE_MARKS = Regex("\\*\\*|`")

object MarkdownBlockParser {
    fun splitIntoBlocks(text: String, markdown: Boolean): List<AboutBlock> {
        val blocks = mutableListOf<AboutBlock>()
        val lines = mutableListOf<String>()
        var fenced = false
        fun flush() {
            if (lines.isNotEmpty()) blocks += AboutBlock(lines.joinToString("\n"))
            lines.clear()
        }
        for (line in text.lineSequence()) {
            val heading = if (markdown && !fenced) HEADING.find(line) else null
            when {
                markdown && line.trimStart().startsWith(FENCE) -> fenced = !fenced
                line.isBlank() -> flush()
                heading != null -> {
                    flush()
                    val title = line.substring(heading.value.length).replace(INLINE_MARKS, "")
                    blocks += AboutBlock(title, heading = true)
                }
                markdown && !fenced -> lines += line.replace(INLINE_MARKS, "")
                else -> lines += line
            }
        }
        flush()
        return blocks
    }
}
