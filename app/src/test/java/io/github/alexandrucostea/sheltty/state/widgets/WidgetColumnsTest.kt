package io.github.alexandrucostea.sheltty.state.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetColumnsTest {
    @Test
    fun columnsOfDealsWidgetsInTurn() {
        assertEquals(
            listOf(listOf(1, 3, 5), listOf(2, 4)),
            dealIntoColumns(listOf(1, 2, 3, 4, 5), 2)
        )
        assertEquals(listOf(listOf(1, 2)), dealIntoColumns(listOf(1, 2), 1))
        assertEquals(listOf(listOf(1, 2)), dealIntoColumns(listOf(1, 2), 0))
        assertEquals(listOf(listOf(1), emptyList()), dealIntoColumns(listOf(1), 2))
    }
}
