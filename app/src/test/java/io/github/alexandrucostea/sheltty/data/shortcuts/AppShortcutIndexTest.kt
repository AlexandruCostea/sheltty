package io.github.alexandrucostea.sheltty.data.shortcuts

import io.github.alexandrucostea.sheltty.testutil.app
import io.github.alexandrucostea.sheltty.testutil.shortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppShortcutIndexTest {
    private val mail = app("Mail")
    private val workMail = app("Mail", serial = 10)
    private val maps = app("Maps")
    private val compose = shortcut("Compose", pkg = "com.Mail")
    private val archive = shortcut("Archive", pkg = "com.Mail")
    private val workCompose = shortcut("Compose", pkg = "com.Mail", serial = 10)
    private val route = shortcut("Route", pkg = "com.other")
    private val broken = compose.copy(id = "not-an-id")

    private val index = AppShortcutIndex(listOf(compose, route, archive, workCompose, broken))

    @Test
    fun anAppOwnsTheShortcutsWithItsPackageAndUserSerial() {
        assertEquals(listOf(compose, archive), index.shortcutsOfApp(mail.id))
        assertEquals(listOf(workCompose), index.shortcutsOfApp(workMail.id))
        assertTrue(index.shortcutsOfApp(maps.id).isEmpty())
    }

    @Test
    fun anUnparsableAppIdOwnsNothing() {
        assertTrue(index.shortcutsOfApp("not-an-id").isEmpty())
    }

    @Test
    fun countsHoldOnlyAppsWithShortcutsKeyedByAppId() {
        assertEquals(
            mapOf(mail.id to 2, workMail.id to 1),
            index.shortcutCountByAppId(listOf(mail, workMail, maps))
        )
        assertTrue(AppShortcutIndex(emptyList()).shortcutCountByAppId(listOf(mail)).isEmpty())
    }
}
