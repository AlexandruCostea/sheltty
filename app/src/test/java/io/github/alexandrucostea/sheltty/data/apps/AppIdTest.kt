package io.github.alexandrucostea.sheltty.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppIdTest {
    @Test
    fun roundTrips() {
        val id = AppId("com.a", "com.a.Main", 10)
        assertEquals("com.a/com.a.Main#10", id.toString())
        assertEquals(id, AppId.parse(id.toString()))
    }

    @Test
    fun rejectsMalformedIds() {
        assertNull(AppId.parse("nonsense"))
        assertNull(AppId.parse("com.a/com.a.Main"))
        assertNull(AppId.parse("com.a/com.a.Main#x"))
        assertNull(AppId.parse("com.a#1"))
        assertNull(AppId.parse("/Main#1"))
        assertNull(AppId.parse("com.a/#1"))
    }
}
