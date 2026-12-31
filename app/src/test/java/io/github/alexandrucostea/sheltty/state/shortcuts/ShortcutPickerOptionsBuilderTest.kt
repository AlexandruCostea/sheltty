package io.github.alexandrucostea.sheltty.state.shortcuts

import io.github.alexandrucostea.sheltty.data.shortcuts.ShortcutAppGroup
import io.github.alexandrucostea.sheltty.testutil.shortcut
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutPickerOptionsBuilderTest {
    private val zoo = shortcut("Feed", pkg = "com.zoo", appLabel = "Zoo")
    private val compose = shortcut("Compose", pkg = "com.mail", appLabel = "Mail")
    private val archive = shortcut("Archive", pkg = "com.mail", appLabel = "Mail")
    private val unnamed = shortcut("Open", pkg = "com.blank", appLabel = " ")

    @Test
    fun appGroupsCountShortcutsAndFallBackToThePackageName() {
        val groups = ShortcutPickerOptionsBuilder.appGroups(
            listOf(zoo, compose, archive, unnamed),
            emptyList()
        )

        assertEquals(
            listOf(
                ShortcutAppGroup("com.blank", "com.blank", 1),
                ShortcutAppGroup("com.mail", "Mail", 2),
                ShortcutAppGroup("com.zoo", "Zoo", 1)
            ),
            groups
        )
    }

    @Test
    fun appActionsAreOneAppsSorted() {
        val all = ShortcutPickerOptionsBuilder.appActions(
            packageName = "com.mail",
            available = listOf(zoo, compose, archive),
            enabledIds = setOf(compose.id),
            configActivities = emptyList()
        )
        assertEquals(listOf("Archive", "Compose"), all.map { it.label })
        assertEquals(
            listOf(false, true),
            all.map { (it as AppActionOption.Published).enabled }
        )
    }
}
