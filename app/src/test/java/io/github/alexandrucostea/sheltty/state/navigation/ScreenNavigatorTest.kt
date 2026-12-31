package io.github.alexandrucostea.sheltty.state.navigation

import androidx.lifecycle.SavedStateHandle
import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenNavigatorTest {
    private val savedState = SavedStateHandle()
    private val navigator = ScreenNavigator(savedState)

    @Test
    fun startsOnHomeAndSavesTheOpenedScreen() = runTest {
        assertEquals(Screen.Home, navigator.screens.first())
        assertFalse(navigator.goBack())

        navigator.openScreen(Screen.ScreenTime)
        assertEquals("screen_time", savedState[ScreenNavigator.KEY_SCREEN])
        assertEquals(Screen.ScreenTime, navigator.screens.first())
        assertEquals(Screen.ScreenTime, ScreenNavigator(savedState).currentScreen)
        assertTrue(navigator.goBack())
        assertEquals(Screen.Home, navigator.currentScreen)
    }

    @Test
    fun pagesAreOnlySelectedOnTheirOwnScreen() {
        navigator.selectListPage("l2")
        navigator.selectFolderPage(2)
        assertEquals(Screen.Home, navigator.currentScreen)

        navigator.openScreen(Screen.Lists("l1"))
        navigator.selectListPage("l2")
        assertEquals(Screen.Lists("l2"), navigator.currentScreen)

        navigator.openScreen(Screen.Folders(2))
        navigator.selectFolderPage(5)
        assertEquals(Screen.Folders(5), navigator.currentScreen)
    }

    @Test
    fun backFromAboutGoesThroughTheIndexToWhereItWasOpened() {
        navigator.openAboutDocument(AboutDocument.RUST)
        assertEquals(Screen.Home, navigator.currentScreen)

        navigator.openScreen(Screen.About(null, AboutOrigin.SETTINGS))
        navigator.openAboutDocument(AboutDocument.FONT)
        assertTrue(navigator.goBack())
        assertEquals(Screen.About(null, AboutOrigin.SETTINGS), navigator.currentScreen)
        assertTrue(navigator.goBack())
        assertEquals(Screen.Settings, navigator.currentScreen)

        navigator.openScreen(Screen.About(AboutDocument.PRIVACY, AboutOrigin.DIRECT))
        assertTrue(navigator.goBack())
        assertEquals(Screen.Home, navigator.currentScreen)
    }

    @Test
    fun backFromFolderItemsReturnsToTheFolderOnlyWhenOpenedThere() {
        navigator.openScreen(Screen.FolderItems(1, backReturnsToFolders = true))
        assertTrue(navigator.goBack())
        assertEquals(Screen.Folders(1), navigator.currentScreen)

        navigator.openScreen(Screen.FolderItems(1, backReturnsToFolders = false))
        assertTrue(navigator.goBack())
        assertEquals(Screen.Home, navigator.currentScreen)
    }
}
