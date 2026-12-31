package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.testutil.provider
import io.github.alexandrucostea.sheltty.testutil.widgetConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetEditorRowsBuilderTest {
    private val mail = FolderItem("mail", "Mail", null, FolderItemKind.App)

    @Test
    fun titlesFallBackToTheKindTheProviderOrTheFolderItems() {
        val rows = WidgetEditorRowsBuilder.build(
            widgets = listOf(
                widgetConfig(WidgetKind.LIST, title = " "),
                widgetConfig(WidgetKind.STATS, title = "machine"),
                widgetConfig(WidgetKind.APP, appWidgetProvider = "p.cal/p.cal.W"),
                widgetConfig(WidgetKind.FOLDER, folderAppAndShortcutIds = listOf("mail", "gone")),
                widgetConfig(WidgetKind.FOLDER)
            ),
            folderChoices = listOf(mail),
            providers = emptyList()
        )

        assertEquals(
            listOf(
                WidgetTitle.KindName(WidgetKind.LIST),
                WidgetTitle.Text("machine"),
                WidgetTitle.Text("p.cal/p.cal.W"),
                WidgetTitle.Text("Mail"),
                WidgetTitle.KindName(WidgetKind.FOLDER)
            ),
            rows.map { it.title }
        )
        assertEquals(WidgetTitle.KindName(WidgetKind.STATS), rows[1].defaultTitle)
    }

    @Test
    fun appRowsNameTheirAppAndOfferItsSetup() {
        val app = widgetConfig(
            WidgetKind.APP,
            appWidgetProvider = "p.cal/p.cal.W",
            savedDataKey = "k1"
        )
        val entry = provider("p.cal/p.cal.W", appLabel = "Calendar", reconfigurable = true)

        val row = WidgetEditorRowsBuilder.build(listOf(app), emptyList(), listOf(entry)).single()
        assertEquals("Calendar", row.providerAppLabel)
        assertEquals(true, row.canReconfigure)
        assertEquals(false, row.canMoveUp)
        assertEquals(false, row.canMoveDown)

        val gone = WidgetEditorRowsBuilder.build(listOf(app), emptyList(), emptyList()).single()
        assertEquals("p.cal", gone.providerAppLabel)
        assertEquals(false, gone.canReconfigure)
    }
}
