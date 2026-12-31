package io.github.alexandrucostea.sheltty.domain.widgets

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.config.ConfigSource
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.WidgetHost
import io.github.alexandrucostea.sheltty.testutil.BROKEN_AT_LINE_3
import io.github.alexandrucostea.sheltty.testutil.FakeConfigSource
import io.github.alexandrucostea.sheltty.testutil.FakeDocumentSource
import io.github.alexandrucostea.sheltty.testutil.FakeWidgetHost
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class AddWidgetFlowTest {
    @get:Rule val tempFolder = TemporaryFolder()

    private val provider = "com.example/com.example.Widget"
    private val host = FakeWidgetHost()
    private val source = FakeConfigSource()
    private val unsavedIds = UnsavedWidgetIds()

    private data class Setup(val flow: AddWidgetFlow, val bindings: WidgetBindings)

    private fun setup(
        scope: TestScope,
        configSource: ConfigSource = source,
        flowHost: WidgetHost = host,
        failingBindings: Boolean = false
    ): Setup {
        val bindings = WidgetBindings(
            if (failingBindings) {
                object : DataStore<Preferences> {
                    override val data = emptyFlow<Preferences>()

                    override suspend fun updateData(
                        transform: suspend (Preferences) -> Preferences
                    ): Preferences = throw IOException("disk full")
                }
            } else {
                PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
                    tempFolder.newFile("f${System.nanoTime()}.preferences_pb").also { it.delete() }
                }
            }
        )
        val configRepository = ConfigRepository(
            configSource,
            FakeDocumentSource(),
            StandardTestDispatcher(scope.testScheduler)
        )
        return Setup(AddWidgetFlow(flowHost, bindings, configRepository, unsavedIds), bindings)
    }

    @Test
    fun bindsWithoutAskingThenSaves() = runTest {
        val (flow, bindings) = setup(this)
        flow.startAddingOrRebinding(provider)
        val saved = flow.step.value as AddWidgetStep.Saved
        assertEquals(100, bindings.appWidgetIdFor(saved.key))
        assertTrue(source.userConfig!!.contains(provider))
        assertTrue(host.deleted.isEmpty())
        flow.resetIfFinished()
        assertEquals(AddWidgetStep.Idle, flow.step.value)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun asksForBindPermissionAndSavesWhenGranted() = runTest {
        host.allowBind = false
        val (flow, bindings) = setup(this)
        flow.startAddingOrRebinding(provider)
        assertEquals(
            AddWidgetStep.NeedsBindPermission(100, provider, rebindKey = null),
            flow.step.value
        )
        flow.onBindResult(true)
        val saved = flow.step.value as AddWidgetStep.Saved
        assertEquals(100, bindings.appWidgetIdFor(saved.key))
    }

    @Test
    fun refusedBindPermissionCancelsAndDeletesTheId() = runTest {
        host.allowBind = false
        val (flow, _) = setup(this)
        flow.startAddingOrRebinding(provider)
        flow.onBindResult(false)
        assertEquals(AddWidgetStep.Cancelled, flow.step.value)
        assertEquals(listOf(100), host.deleted)
    }

    @Test
    fun configuresBeforeSaving() = runTest {
        host.configure = true
        val (flow, bindings) = setup(this)
        flow.startAddingOrRebinding(provider)
        assertEquals(AddWidgetStep.NeedsConfigure(100, provider, rebindKey = null), flow.step.value)
        flow.onConfigureResult(true)
        val saved = flow.step.value as AddWidgetStep.Saved
        assertEquals(100, bindings.appWidgetIdFor(saved.key))
    }

    @Test
    fun cancelledConfigureDeletesTheId() = runTest {
        host.configure = true
        val (flow, bindings) = setup(this)
        flow.startAddingOrRebinding(provider)
        flow.onConfigureResult(false)
        assertEquals(AddWidgetStep.Cancelled, flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertTrue(bindings.appWidgetIdsByKey.first().isEmpty())
    }

    @Test
    fun allocateFailureFails() = runTest {
        host.failAllocate = true
        val (flow, _) = setup(this)
        flow.startAddingOrRebinding(provider)
        assertEquals(AddWidgetStep.Failed(reason = null), flow.step.value)
        flow.resetIfFinished()
        assertEquals(AddWidgetStep.Idle, flow.step.value)
    }

    @Test
    fun aParseErrorOnSaveNamesItsLine() = runTest {
        source.userConfig = BROKEN_AT_LINE_3
        val (flow, _) = setup(this)
        flow.startAddingOrRebinding(provider)
        assertEquals(3, (flow.step.value as AddWidgetStep.Failed).line)
    }

    @Test
    fun saveFailureFailsAndDeletesTheId() = runTest {
        source.writeError = "disk full"
        val (flow, bindings) = setup(this)
        flow.startAddingOrRebinding(provider)
        assertEquals(AddWidgetStep.Failed("disk full"), flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertTrue(bindings.appWidgetIdsByKey.first().isEmpty())
    }

    @Test
    fun resultsOutOfOrderAreIgnored() = runTest {
        val (flow, _) = setup(this)
        flow.onBindResult(true)
        flow.onConfigureResult(true)
        flow.finishPinWithoutConfiguring(true)
        flow.cancel()
        flow.resetIfFinished()
        assertEquals(AddWidgetStep.Idle, flow.step.value)
        assertTrue(host.deleted.isEmpty())
    }

    @Test
    fun startingAgainCancelsTheFlowUnderWay() = runTest {
        host.allowBind = false
        val (flow, _) = setup(this)
        flow.startAddingOrRebinding(provider)
        flow.startAddingOrRebinding(provider)
        assertEquals(listOf(100), host.deleted)
        assertEquals(
            AddWidgetStep.NeedsBindPermission(101, provider, rebindKey = null),
            flow.step.value
        )
    }

    @Test
    fun resetKeepsAnActiveStep() = runTest {
        host.allowBind = false
        val (flow, _) = setup(this)
        flow.startAddingOrRebinding(provider)
        flow.resetIfFinished()
        assertEquals(
            AddWidgetStep.NeedsBindPermission(100, provider, rebindKey = null),
            flow.step.value
        )
    }

    @Test
    fun pinnedWidgetIsSavedAsAnAppWidgetOnceAccepted() = runTest {
        val (flow, bindings) = setup(this)
        assertEquals(100, flow.allocateIdForPinRequest(provider))
        assertEquals(AddWidgetStep.Allocated(100, provider, rebindKey = null), flow.step.value)
        flow.finishPinWithoutConfiguring(true)
        val saved = flow.step.value as AddWidgetStep.Saved
        assertEquals(100, bindings.appWidgetIdFor(saved.key))
        assertTrue(source.userConfig!!.contains(WidgetKind.APP.name.lowercase()))
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun refusedPinDeletesTheId() = runTest {
        val (flow, _) = setup(this)
        flow.allocateIdForPinRequest(provider)
        flow.finishPinWithoutConfiguring(false)
        assertEquals(AddWidgetStep.Cancelled, flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun pinnedAllocateFailureReturnsNull() = runTest {
        host.failAllocate = true
        val (flow, _) = setup(this)
        assertEquals(null, flow.allocateIdForPinRequest(provider))
        assertEquals(AddWidgetStep.Failed(reason = null), flow.step.value)
    }

    @Test
    fun cancelWhileAskingForPermissionDeletesTheId() = runTest {
        host.allowBind = false
        val (flow, _) = setup(this)
        flow.startAddingOrRebinding(provider)
        assertEquals(setOf(100), unsavedIds.snapshot())
        flow.cancel()
        assertEquals(AddWidgetStep.Cancelled, flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun aBindingWriteFailureFailsAndDeletesTheId() = runTest {
        val (flow, _) = setup(this, failingBindings = true)
        flow.startAddingOrRebinding(provider)
        assertEquals(AddWidgetStep.Failed("disk full"), flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun aConfigFailureFailsAndDeletesTheId() = runTest {
        val broken = object : ConfigSource by source {
            override suspend fun writeUserConfigAtomically(text: String) =
                throw IllegalStateException()
        }
        val (flow, _) = setup(this, configSource = broken)
        flow.startAddingOrRebinding(provider)
        assertEquals(AddWidgetStep.Failed("IllegalStateException"), flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun aFailureAfterTheConfigureScreenDeletesTheId() = runTest {
        host.configure = true
        val (flow, _) = setup(this, failingBindings = true)
        flow.startAddingOrRebinding(provider)
        flow.onConfigureResult(true)
        assertEquals(AddWidgetStep.Failed("disk full"), flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun aFailureAfterAPinDeletesTheId() = runTest {
        val (flow, _) = setup(this, failingBindings = true)
        flow.allocateIdForPinRequest(provider)
        flow.finishPinWithoutConfiguring(true)
        assertEquals(AddWidgetStep.Failed("disk full"), flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun aFailureAfterTheBindDialogDeletesTheId() = runTest {
        host.allowBind = false
        val (flow, _) = setup(this, failingBindings = true)
        flow.startAddingOrRebinding(provider)
        flow.onBindResult(true)
        assertEquals(AddWidgetStep.Failed("disk full"), flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun aHostFailureWhileBindingDeletesTheId() = runTest {
        val broken = object : WidgetHost by host {
            override fun bindIfAllowed(id: Int, componentOrPackage: String): Boolean =
                throw SecurityException("no")
        }
        val (flow, _) = setup(this, flowHost = broken)
        flow.startAddingOrRebinding(provider)
        assertEquals(AddWidgetStep.Failed("no"), flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun cancellingMidSaveDeletesTheIdAndRethrows() = runTest {
        var cancelled: Throwable? = null
        val hanging = object : ConfigSource by source {
            override suspend fun writeUserConfigAtomically(text: String) = awaitCancellation()
        }
        val (flow, _) = setup(this, configSource = hanging)
        val job = launch {
            try {
                flow.startAddingOrRebinding(provider)
            } catch (e: CancellationException) {
                cancelled = e
                throw e
            }
        }
        runCurrent()
        job.cancel()
        runCurrent()
        assertTrue(cancelled is CancellationException)
        assertEquals(AddWidgetStep.Cancelled, flow.step.value)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun cancelWhileBoundDeletesTheId() = runTest {
        lateinit var flow: AddWidgetFlow
        val cancelling = object : WidgetHost by host {
            override fun needsConfigure(id: Int): Boolean {
                flow.cancel()
                return true
            }
        }
        flow = setup(this, flowHost = cancelling).flow
        flow.startAddingOrRebinding(provider)
        assertEquals(listOf(100), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    private fun configSourceHoldingWritesUntil(gate: CompletableDeferred<Unit>) =
        object : ConfigSource by source {
            override suspend fun writeUserConfigAtomically(text: String) {
                gate.await()
                source.writeUserConfigAtomically(text)
            }
        }

    @Test
    fun anAddStartedDuringASaveWaitsForItAndBothAreSaved() = runTest {
        val configuringSecond = object : WidgetHost by host {
            override fun needsConfigure(id: Int) = id == 101
        }
        val gate = CompletableDeferred<Unit>()
        val (flow, bindings) =
            setup(
                this,
                configSource = configSourceHoldingWritesUntil(gate),
                flowHost = configuringSecond
            )
        val first = launch { flow.startAddingOrRebinding(provider) }
        runCurrent()
        val second = launch { flow.startAddingOrRebinding(provider) }
        runCurrent()
        gate.complete(Unit)
        first.join()
        second.join()
        assertEquals(emptyList<Int>(), host.deleted)
        assertEquals(AddWidgetStep.NeedsConfigure(101, provider, rebindKey = null), flow.step.value)
        flow.onConfigureResult(true)
        assertEquals(listOf(100, 101), bindings.appWidgetIdsByKey.first().values.sorted())
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun cancelDuringASaveKeepsTheIdThatIsBound() = runTest {
        val gate = CompletableDeferred<Unit>()
        val (flow, bindings) = setup(this, configSource = configSourceHoldingWritesUntil(gate))
        val add = launch { flow.startAddingOrRebinding(provider) }
        runCurrent()
        flow.cancel()
        gate.complete(Unit)
        add.join()
        val saved = flow.step.value as AddWidgetStep.Saved
        assertEquals(100, bindings.appWidgetIdFor(saved.key))
        assertEquals(emptyList<Int>(), host.deleted)
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun rebindingSavesOnlyTheBindingForAnExistingEntry() = runTest {
        val (flow, bindings) = setup(this)
        flow.startAddingOrRebinding(provider, "abc123")
        assertEquals(AddWidgetStep.Saved("abc123"), flow.step.value)
        assertEquals(100, bindings.appWidgetIdFor("abc123"))
        assertEquals(null, source.userConfig)

        flow.startAddingOrRebinding(provider)
        val added = flow.step.value as AddWidgetStep.Saved
        assertTrue(added.key != "abc123")
        assertTrue(source.userConfig!!.contains(provider))
        assertEquals(emptySet<Int>(), unsavedIds.snapshot())
    }

    @Test
    fun rebindingAsksAndCancelsLikeAddingAndForgetsTheKey() = runTest {
        host.allowBind = false
        val (flow, bindings) = setup(this)
        flow.startAddingOrRebinding(provider, "abc123")
        assertEquals(
            AddWidgetStep.NeedsBindPermission(100, provider, "abc123"),
            flow.step.value
        )
        flow.onBindResult(false)
        assertEquals(AddWidgetStep.Cancelled, flow.step.value)
        host.allowBind = true
        flow.startAddingOrRebinding(provider)
        assertEquals(null, bindings.appWidgetIdFor("abc123"))
        assertTrue(flow.step.value is AddWidgetStep.Saved)
    }
}
