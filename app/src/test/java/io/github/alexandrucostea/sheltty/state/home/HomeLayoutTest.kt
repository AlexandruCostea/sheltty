package io.github.alexandrucostea.sheltty.state.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutTest {
    @Test
    fun picksLayoutByWindowWidthBreakpoints() {
        assertEquals(HomeLayout.Phone, homeLayoutFor(360))
        assertEquals(HomeLayout.Phone, homeLayoutFor(599))
        assertEquals(1, HomeLayout.Phone.columns)
        assertEquals(HomeLayout.Medium, homeLayoutFor(600))
        assertEquals(HomeLayout.Medium, homeLayoutFor(673))
        assertEquals(HomeLayout.Medium, homeLayoutFor(839))
        assertEquals(2, HomeLayout.Medium.columns)
        assertEquals(HomeLayout.Desktop, homeLayoutFor(840))
        assertEquals(HomeLayout.Desktop, homeLayoutFor(1280))
        assertEquals(3, HomeLayout.Desktop.columns)
    }
}
