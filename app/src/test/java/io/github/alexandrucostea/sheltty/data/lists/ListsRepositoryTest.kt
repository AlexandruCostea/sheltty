package io.github.alexandrucostea.sheltty.data.lists

import io.github.alexandrucostea.sheltty.testutil.FakeListFileSource
import java.io.IOException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListsRepositoryTest {
    private val files = FakeListFileSource()

    private fun repo(scope: TestScope, source: ListFileSource = files): ListsRepository =
        ListsRepository(source, StandardTestDispatcher(scope.testScheduler))

    @Test
    fun eachWidgetKeyHasItsOwnIndependentListFile() = runTest {
        val r = repo(this)
        assertNull(r.addItem("l1", "call bank"))
        assertNull(r.addItem("l1", "2 milk"))
        assertNull(r.addItem("l2", "pay rent"))

        assertEquals(
            listOf("call bank", "2 milk"),
            r.snapshots.value["l1"]?.items?.map { it.text }
        )
        assertEquals(listOf("pay rent"), r.snapshots.value["l2"]?.items?.map { it.text })

        assertNull(r.swapItems("l1", 1u, 2u))
        assertEquals(
            listOf("2 milk", "call bank"),
            r.snapshots.value["l1"]?.items?.map { it.text }
        )

        assertNull(r.toggleItemDone("l1", 1u))
        assertEquals(listOf("call bank", "2 milk"), r.snapshots.value["l1"]?.items?.map { it.text })
        assertTrue(r.snapshots.value["l1"]?.items?.last()?.done == true)
        assertFalse(r.snapshots.value["l2"]?.items?.single()?.done == true)

        assertNull(r.removeDoneItems("l1"))
        assertEquals(listOf("call bank"), r.snapshots.value["l1"]?.items?.map { it.text })
        assertEquals(listOf("pay rent"), r.snapshots.value["l2"]?.items?.map { it.text })
    }

    @Test
    fun writesReadTheFileFirstAndRefreshAllReloadsEveryWidget() = runTest {
        val r = repo(this)
        r.addItem("l1", "one")
        files.files["l1"] = files.files.getValue("l1") + "- two\n"
        r.addItem("l1", "three")
        assertEquals(listOf("one", "two", "three"), r.snapshots.value["l1"]?.items?.map { it.text })

        files.files["l2"] = "- bread\n"
        r.reloadLists(setOf("l1", "l2"))
        assertEquals(listOf("bread"), r.snapshots.value["l2"]?.items?.map { it.text })
    }

    @Test
    fun deleteAndCleanOrphansRemoveUnownedFilesAndSnapshots() = runTest {
        val r = repo(this)
        r.addItem("k1", "keep")
        r.addItem("k2", "drop")
        r.addItem("k3", "orphan")

        r.deleteListWithItems("k2")
        assertNull(files.files["k2"])
        assertNull(r.snapshots.value["k2"])

        val removed = r.deleteListsNotIn(setOf("k1"))
        assertEquals(listOf("k3"), removed)
        assertEquals(setOf("k1"), files.files.keys)
        assertEquals(setOf("k1"), r.snapshots.value.keys)

        assertTrue(r.deleteListsNotIn(setOf("k1")).isEmpty())

        files.deleteError = "locked"
        r.deleteListWithItems("k1")
        assertNull(r.snapshots.value["k1"])
        assertTrue(r.deleteListsNotIn(emptySet()).isEmpty())

        files.deleteError = null
        files.listKeysError = "unreadable"
        assertTrue(r.deleteListsNotIn(emptySet()).isEmpty())
    }

    @Test
    fun itemsLostWithCountsEveryListFileThatCleanupWouldDelete() = runTest {
        val r = repo(this)
        files.files["keep"] = "- a\n"
        files.files["gone"] = "- milk\nx bread\n"
        files.files["empty"] = ""
        assertEquals(mapOf("gone" to 2), r.countItemsInListsNotIn(setOf("keep")))

        files.readError = "busy"
        assertEquals(mapOf("gone" to 1, "empty" to 1), r.countItemsInListsNotIn(setOf("keep")))

        files.listKeysError = "unreadable"
        assertTrue(r.countItemsInListsNotIn(emptySet()).isEmpty())
    }

    @Test
    fun invalidListAndIoFailuresAreReturnedAndStoredOnTheSnapshot() = runTest {
        val r = repo(this)
        assertNotNull(r.toggleItemDone("l1", 5u))
        assertNotNull(r.snapshots.value["l1"]?.error)
        assertNotNull(r.swapItems("l1", 1u, 2u))
        assertNotNull(r.snapshots.value["l1"]?.error)

        files.writeError = "disk full"
        assertEquals(ListError.Reason("disk full"), r.addItem("l1", "x"))
        assertEquals(ListError.Reason("disk full"), r.snapshots.value["l1"]?.error)
        files.writeError = null

        files.readError = "busy"
        assertEquals(ListError.Reason("busy"), r.addItem("l1", "x"))
        assertEquals(ListError.Reason("busy"), r.reloadList("l1"))

        val blankIo = object : ListFileSource {
            override suspend fun readListIfPresent(key: String): String? = throw IOException()
            override suspend fun writeList(key: String, text: String) = throw IOException()
            override suspend fun deleteList(key: String) = Unit
            override suspend fun listKeys(): Set<String> = emptySet()
        }
        val rBlankRead = repo(this, blankIo)
        assertEquals(ListError.CouldNotRead, rBlankRead.addItem("l1", "x"))
        assertEquals(ListError.CouldNotRead, rBlankRead.reloadList("l1"))

        val blankWrite = object : ListFileSource by blankIo {
            override suspend fun readListIfPresent(key: String): String? = ""
        }
        assertEquals(ListError.CouldNotWrite, repo(this, blankWrite).addItem("l1", "x"))
    }
}
