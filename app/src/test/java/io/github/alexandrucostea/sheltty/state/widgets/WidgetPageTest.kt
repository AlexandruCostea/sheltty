package io.github.alexandrucostea.sheltty.state.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetPageTest {
    @Test
    fun pageOfSlicesClampsAndStepsByPageSize() {
        val empty = clampedPageOf(emptyList<Int>(), 4, 3)
        assertEquals(emptyList<Int>(), empty.items)
        assertEquals(0, empty.startIndex)
        assertEquals(0, empty.endIndex)
        assertEquals(0, empty.total)
        assertEquals(3, empty.pageSize)
        assertEquals(false, empty.hasPages)
        assertEquals(false, empty.canStepUp)
        assertEquals(false, empty.canStepDown)
        assertEquals(0, empty.lastPageOffset())
        assertEquals(0, empty.stepUpOffset())
        assertEquals(0, empty.stepDownOffset())

        val fits = clampedPageOf(listOf(1, 2), 0, 3)
        assertEquals(listOf(1, 2), fits.items)
        assertEquals(false, fits.hasPages)
        assertEquals(false, fits.canStepUp)
        assertEquals(false, fits.canStepDown)

        val items = listOf(1, 2, 3, 4, 5, 6, 7)
        val first = clampedPageOf(items, -5, 3)
        assertEquals(listOf(1, 2, 3), first.items)
        assertEquals(0, first.startIndex)
        assertEquals(3, first.endIndex)
        assertEquals(true, first.hasPages)
        assertEquals(false, first.canStepUp)
        assertEquals(true, first.canStepDown)
        assertEquals(4, first.lastPageOffset())
        assertEquals(0, first.stepUpOffset())
        assertEquals(3, first.stepDownOffset())

        val mid = clampedPageOf(items, first.stepDownOffset(), 3)
        assertEquals(listOf(4, 5, 6), mid.items)
        assertEquals(true, mid.canStepUp)
        assertEquals(true, mid.canStepDown)
        assertEquals(4, mid.lastPageOffset())
        assertEquals(0, mid.stepUpOffset())
        assertEquals(4, mid.stepDownOffset())

        val end = clampedPageOf(items, mid.lastPageOffset(), 3)
        assertEquals(listOf(5, 6, 7), end.items)
        assertEquals(4, end.startIndex)
        assertEquals(7, end.endIndex)
        assertEquals(true, end.canStepUp)
        assertEquals(false, end.canStepDown)
        assertEquals(4, end.lastPageOffset())
        assertEquals(1, end.stepUpOffset())
        assertEquals(4, end.stepDownOffset())

        val single = clampedPageOf(items, 0, 0)
        assertEquals(listOf(1), single.items)
        assertEquals(1, single.pageSize)
    }
}
