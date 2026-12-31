package io.github.alexandrucostea.sheltty.state.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class EditSelectionTest {
    @Test
    fun theSelectionFollowsAMove() {
        assertEquals(1, selectionAfterMove(2, 2, 1))
        assertEquals(2, selectionAfterMove(1, 2, 1))
        assertEquals(0, selectionAfterMove(0, 2, 1))
        assertEquals(NO_SELECTION, selectionAfterMove(NO_SELECTION, 2, 1))
    }

    @Test
    fun aTapSelectsOrDeselects() {
        assertEquals(1, selectionAfterToggle(NO_SELECTION, 1))
        assertEquals(NO_SELECTION, selectionAfterToggle(1, 1))
        assertEquals(2, selectionAfterToggle(1, 2))
    }

    @Test
    fun theSelectionSurvivesARemoveElsewhere() {
        assertEquals(NO_SELECTION, selectionAfterRemove(1, 1))
        assertEquals(1, selectionAfterRemove(2, 0))
        assertEquals(0, selectionAfterRemove(0, 1))
        assertEquals(NO_SELECTION, selectionAfterRemove(NO_SELECTION, 1))
    }
}
