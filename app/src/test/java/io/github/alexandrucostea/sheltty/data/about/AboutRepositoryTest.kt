package io.github.alexandrucostea.sheltty.data.about

import io.github.alexandrucostea.sheltty.testutil.FakeAboutSource
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutRepositoryTest {
    private fun TestScope.repository(files: Map<String, String>) =
        AboutRepository(FakeAboutSource(files), StandardTestDispatcher(testScheduler))

    @Test
    fun onlyMdFilesAreReadAsMarkdown() = runTest {
        val files = mapOf("PRIVACY.md" to "**a**", "licenses/rust.txt" to "**a**")
        val repository = repository(files)

        assertEquals(listOf(AboutBlock("a")), repository.readBlocks(AboutDocument.PRIVACY))
        assertEquals(listOf(AboutBlock("**a**")), repository.readBlocks(AboutDocument.RUST))
    }

    @Test
    fun severalAssetsAreReadInOrder() = runTest {
        val files = AboutDocument.FONT.paths.associateWith { it }

        val blocks = repository(files).readBlocks(AboutDocument.FONT)

        assertEquals(AboutDocument.FONT.paths, blocks.map { it.text })
    }

    @Test
    fun aMissingAssetThrows() = runTest {
        val repository = repository(emptyMap())
        val error = runCatching { repository.readBlocks(AboutDocument.THEMES) }.exceptionOrNull()
        assertThrows(IOException::class.java) { throw checkNotNull(error) }
    }

    @Test
    fun readsTheVersion() = runTest {
        assertEquals("1.0.0", repository(emptyMap()).version())
    }

    @Test
    fun everyDocumentPathIsBundled() {
        val roots = listOf("../legal", "../themes", "src/main/assets")
        for (path in AboutDocument.entries.flatMap { it.paths }) {
            assertTrue(path, roots.any { File(it, path).isFile })
        }
    }
}
