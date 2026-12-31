package io.github.alexandrucostea.sheltty.data.widgets

import io.github.alexandrucostea.sheltty.testutil.FakeWidgetProviderSource
import io.github.alexandrucostea.sheltty.testutil.provider
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCatalogRepositoryTest {
    private val source = FakeWidgetProviderSource(
        listOf(
            provider("p.cal/p.cal.Month", appLabel = "Calendar", label = "Month"),
            provider("p.cal/p.cal.Day", appLabel = "Calendar", label = "Day"),
            provider("p.wx/p.wx.Now", appLabel = "Weather", label = "Now")
        )
    )
    private val repository = WidgetCatalogRepository(source, UnconfinedTestDispatcher())

    @Test
    fun listsProviders() = runTest {
        assertEquals(3, repository.providers().size)
    }

    @Test
    fun blankQueryGroupsByAppInCatalogOrder() = runTest {
        val groups = repository.searchProvidersGroupedByApp(" ")
        assertEquals(listOf("Calendar", "Weather"), groups.map { it.appLabel })
        assertEquals(listOf("Month", "Day"), groups[0].providers.map { it.label })
    }

    @Test
    fun aQuerySearchesAppAndWidgetNames() = runTest {
        assertEquals(
            listOf("Weather"),
            repository.searchProvidersGroupedByApp("weath").map {
                it.appLabel
            }
        )
        assertEquals(
            listOf("Day"),
            repository.searchProvidersGroupedByApp("cal day").single().providers.map {
                it.label
            }
        )
        assertTrue(repository.searchProvidersGroupedByApp("zzzz").isEmpty())
    }
}
