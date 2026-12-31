package io.github.alexandrucostea.sheltty.ui.widgets

import io.github.alexandrucostea.sheltty.R
import io.github.alexandrucostea.sheltty.core.WidgetKind
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetTitleTextTest {
    @Test
    fun everyKindHasItsOwnName() {
        assertEquals(R.string.widget_name_stats, widgetKindNameResource(WidgetKind.STATS))
        assertEquals(R.string.widget_name_list, widgetKindNameResource(WidgetKind.LIST))
        assertEquals(R.string.screen_time_title, widgetKindNameResource(WidgetKind.SCREEN_TIME))
        assertEquals(R.string.widget_name_folder, widgetKindNameResource(WidgetKind.FOLDER))
        assertEquals(R.string.widget_tag_app, widgetKindNameResource(WidgetKind.APP))
    }
}
