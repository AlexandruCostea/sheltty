package io.github.alexandrucostea.sheltty.data.shortcuts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShortcutIdTest {
    @Test
    fun roundTripsPlainAndSlashOrHashBearingIds() {
        val plain = ShortcutId("com.example.chat", "claude", 0)
        assertEquals("com.example.chat/claude#0", plain.toString())
        assertEquals(plain, ShortcutId.parse(plain.toString()))

        val nested = ShortcutId("com.example.chat", "tasks/notes#1", 10)
        assertEquals("com.example.chat/tasks/notes#1#10", nested.toString())
        assertEquals(nested, ShortcutId.parse(nested.toString()))
    }

    @Test
    fun rejectsMalformedIds() {
        assertNull(ShortcutId.parse(""))
        assertNull(ShortcutId.parse("no-serial"))
        assertNull(ShortcutId.parse("com.pkg/id#abc"))
        assertNull(ShortcutId.parse("com.pkg#0"))
        assertNull(ShortcutId.parse("/id#0"))
        assertNull(ShortcutId.parse("com.pkg/#0"))
    }
}
