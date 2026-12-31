package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.testutil.provider
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetProviderFeaturesTest {
    @Test
    fun notesNameResizingAndSetup() {
        val base = provider("a/b")
        assertEquals(listOf(WidgetProviderFeature.RESIZABLE), base.features())
        assertEquals(
            listOf(WidgetProviderFeature.RESIZABLE, WidgetProviderFeature.HAS_SETUP),
            base.copy(hasConfigure = true).features()
        )
        assertEquals(
            listOf(WidgetProviderFeature.RESIZABLE),
            base.copy(resizeHorizontal = false).features()
        )
        assertEquals(
            listOf(WidgetProviderFeature.HAS_SETUP),
            base.copy(
                resizeVertical = false,
                resizeHorizontal = false,
                hasConfigure = true
            ).features()
        )
        assertEquals(
            emptyList<WidgetProviderFeature>(),
            base.copy(resizeVertical = false, resizeHorizontal = false).features()
        )
    }
}
