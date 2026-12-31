package io.github.alexandrucostea.sheltty.state.prompt

import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.core.SearchEntryKind
import io.github.alexandrucostea.sheltty.testutil.shortcut
import org.junit.Assert.assertEquals
import org.junit.Test

class AppActionRowsBuilderTest {
    private val compose = shortcut("Compose")
    private val archive = shortcut("archive")
    private val actionRows = listOf(
        AppActionRow.MoreShortcuts,
        AppActionRow.AppInfo,
        AppActionRow.Uninstall,
        AppActionRow.Hide
    )

    @Test
    fun aBlankRestOffersTheAppAndEveryShortcutByLabel() {
        assertEquals(
            listOf(
                AppActionRow.OpenApp,
                AppActionRow.Shortcut(archive.id, "archive"),
                AppActionRow.Shortcut(compose.id, "Compose")
            ) + actionRows,
            AppActionRowsBuilder.build(" ", listOf(compose, archive), emptyList())
        )
    }

    @Test
    fun aNonBlankRestListsOnlyTheRankedShortcuts() {
        val ranked = MatchedEntry(compose.id, "Compose", SearchEntryKind.SHORTCUT, listOf(0u))
        assertEquals(
            listOf(AppActionRow.Shortcut(compose.id, "Compose")) + actionRows,
            AppActionRowsBuilder.build("com", listOf(compose, archive), listOf(ranked))
        )
    }
}
