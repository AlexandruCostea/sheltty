package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.ListItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetUiStateTest {
    private val title = WidgetTitle.Text("title")

    private fun item(done: Boolean = false) = ListItem(1u, done, "item")

    @Test
    fun listCountsOpenDoneAndReorderability() {
        val list = WidgetUiState.ItemList(
            0,
            title,
            "l1",
            3,
            listOf(item(), item(done = true), item()),
            null
        )
        assertEquals(2, list.openCount)
        assertEquals(1, list.doneCount)
        assertTrue(list.canReorder)

        assertFalse(
            WidgetUiState.ItemList(
                0,
                title,
                "l1",
                3,
                listOf(item(), item(done = true)),
                null
            ).canReorder
        )
        assertTrue(
            WidgetUiState.ItemList(
                0,
                title,
                "l1",
                3,
                listOf(item(done = true), item(done = true)),
                null
            ).canReorder
        )
    }

    @Test
    fun folderReorderability() {
        val one = FolderItem("a", "Mail", null, FolderItemKind.App)
        val two = FolderItem("b", "Maps", null, FolderItemKind.App)
        assertFalse(WidgetUiState.Folder(0, title, 3, listOf(one)).canReorder)
        assertTrue(WidgetUiState.Folder(0, title, 3, listOf(one, two)).canReorder)
    }
}
