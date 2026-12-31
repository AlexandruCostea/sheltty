package io.github.alexandrucostea.sheltty.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StyledRangeTest {
    @Test
    fun rangesAreUtf16OffsetsClampedAndNonEmpty() {
        val text = "\uD83E\uDD80 buy milk"
        assertEquals(StyledRange("a", 0, 2), text.styledRange("a", 0u, 1u))
        assertEquals(StyledRange("b", 3, 6), text.styledRange("b", 2u, 5u))
        assertEquals(StyledRange("c", 10, 11), text.styledRange("c", 9u, 99u))
        assertNull(text.styledRange("d", 4u, 4u))
        assertNull(text.styledRange("e", 50u, 60u))
    }
}
