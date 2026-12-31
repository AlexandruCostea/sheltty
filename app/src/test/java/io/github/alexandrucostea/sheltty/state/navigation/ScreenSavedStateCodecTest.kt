package io.github.alexandrucostea.sheltty.state.navigation

import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenSavedStateCodecTest {
    @Test
    fun roundTripsScreenKeys() {
        assertEquals(
            Screen.Home,
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Home))
        )
        assertEquals(
            Screen.Crab,
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Crab))
        )
        assertEquals(
            Screen.Shortcuts,
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Shortcuts))
        )
        assertEquals(
            Screen.Widgets,
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Widgets))
        )
        assertEquals(
            Screen.Settings,
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Settings))
        )
        assertEquals(
            Screen.Config,
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Config))
        )
        assertEquals(
            Screen.Theme,
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Theme))
        )
        assertEquals(
            Screen.Lists("k1"),
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Lists("k1")))
        )
        assertEquals(
            Screen.Folders(2),
            ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(Screen.Folders(2)))
        )
        assertEquals(Screen.Home, ScreenSavedStateCodec.decodeOrHome("folder:bad"))
        listOf(false, true).forEach { backReturnsToFolders ->
            val items = Screen.FolderItems(2, backReturnsToFolders)
            assertEquals(
                items,
                ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(items))
            )
        }
        assertEquals(
            "folder_items:2:true",
            ScreenSavedStateCodec.encode(Screen.FolderItems(2, true))
        )
        listOf("", "bad:true", "2", "2:", "2:yes").forEach {
            assertEquals(Screen.Home, ScreenSavedStateCodec.decodeOrHome("folder_items:$it"))
        }
        assertEquals(Screen.Home, ScreenSavedStateCodec.decodeOrHome(null))
        AboutOrigin.entries.forEach { origin ->
            (AboutDocument.entries + null).forEach { document ->
                val about = Screen.About(document, origin)
                assertEquals(
                    about,
                    ScreenSavedStateCodec.decodeOrHome(ScreenSavedStateCodec.encode(about))
                )
            }
        }
        assertEquals("about", ScreenSavedStateCodec.encode(Screen.About(null, AboutOrigin.HOME)))
        assertEquals(
            Screen.About(null, AboutOrigin.HOME),
            ScreenSavedStateCodec.decodeOrHome("about:nope|x")
        )
        assertEquals(Screen.Home, ScreenSavedStateCodec.decodeOrHome("aboutx"))
    }
}
