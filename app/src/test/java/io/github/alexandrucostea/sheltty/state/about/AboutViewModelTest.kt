package io.github.alexandrucostea.sheltty.state.about

import io.github.alexandrucostea.sheltty.data.about.AboutBlock
import io.github.alexandrucostea.sheltty.data.about.AboutDocument
import io.github.alexandrucostea.sheltty.data.about.AboutRepository
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.testutil.FakeAboutSource
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AboutViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val source = FakeAboutSource(mapOf("PRIVACY.md" to "policy"))

    private fun viewModel() = AboutViewModel(AboutRepository(source, mainRule.dispatcher))

    @Test
    fun showsTheVersionAndReadsADocumentOnce() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.open(AboutDocument.PRIVACY)
        assertNull(vm.uiState.value.blocks)
        runCurrent()
        vm.open(AboutDocument.PRIVACY)
        runCurrent()

        assertEquals("1.0.0", vm.uiState.value.version)
        assertEquals(listOf(AboutBlock("policy")), vm.uiState.value.blocks)
        assertEquals(listOf("PRIVACY.md"), source.reads)
    }

    @Test
    fun aReadErrorIsShownAndClearedByTheNextDocument() = runTest(mainRule.dispatcher) {
        val vm = viewModel()
        vm.open(AboutDocument.RUST)
        runCurrent()
        assertEquals(
            UserMessage.CouldNotRead("licenses/rust.txt"),
            vm.uiState.value.error
        )
        assertNull(vm.uiState.value.blocks)

        vm.open(AboutDocument.PRIVACY)
        runCurrent()
        assertNull(vm.uiState.value.error)
        assertEquals(AboutDocument.PRIVACY, vm.uiState.value.document)
    }
}
