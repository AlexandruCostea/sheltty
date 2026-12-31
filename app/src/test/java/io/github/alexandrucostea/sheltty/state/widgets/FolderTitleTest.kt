package io.github.alexandrucostea.sheltty.state.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderTitleTest {
    @Test
    fun folderTitleNamesTheFirstItems() {
        val fallback = WidgetTitle.Text("app shortcuts")
        assertEquals(
            WidgetTitle.Text("Work"),
            folderTitle("  Work  ", listOf("Mail", "Maps"), fallback)
        )
        assertEquals(fallback, folderTitle(" ", emptyList(), fallback))
        assertEquals(WidgetTitle.Text("Mail"), folderTitle(null, listOf("Mail"), fallback))
        assertEquals(
            WidgetTitle.Text("Mail, Maps"),
            folderTitle(null, listOf("Mail", "Maps"), fallback)
        )
        assertEquals(
            WidgetTitle.Text("Mail, Maps +2"),
            folderTitle(null, listOf("Mail", "Maps", "Notes", "Calc"), fallback)
        )
    }
}
