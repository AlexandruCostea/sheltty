package io.github.alexandrucostea.sheltty.data.about

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownBlockParserTest {
    @Test
    fun markdownDropsItsMarksAndSplitsAtBlankLinesAndHeadings() {
        val text = "# `Title`\r\nintro **bold** `code`\n\n  \n## Sub\n- **one**\n- two\n" +
            "```\n# not a heading **kept**\n\nlast\n```\nafter #1\n"

        val blocks = MarkdownBlockParser.splitIntoBlocks(text, markdown = true)

        assertEquals(
            listOf(
                AboutBlock("Title", heading = true),
                AboutBlock("intro bold code"),
                AboutBlock("Sub", heading = true),
                AboutBlock("- one\n- two\n# not a heading **kept**"),
                AboutBlock("last\nafter #1")
            ),
            blocks
        )
    }

    @Test
    fun textFilesAreShownUnchanged() {
        val text = "# not **a** `heading`\n```\n  indented\n\nnext"

        val blocks = MarkdownBlockParser.splitIntoBlocks(text, markdown = false)

        assertEquals(
            listOf(AboutBlock("# not **a** `heading`\n```\n  indented"), AboutBlock("next")),
            blocks
        )
    }
}
