package io.github.alexandrucostea.sheltty.state.usage

import io.github.alexandrucostea.sheltty.data.usage.ScreenTimeRepository
import io.github.alexandrucostea.sheltty.data.usage.UsageEvent
import io.github.alexandrucostea.sheltty.data.usage.UsageEventType
import io.github.alexandrucostea.sheltty.state.Notice
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.NoticeKind
import io.github.alexandrucostea.sheltty.state.UserMessage
import io.github.alexandrucostea.sheltty.testutil.FakeClock
import io.github.alexandrucostea.sheltty.testutil.FakeUsageSource
import io.github.alexandrucostea.sheltty.testutil.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val DAY = 24 * 60 * 60_000L

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenTimeViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val today = LocalDate.ofEpochDay(20_000)
    private val clock = FakeClock(20_000 * DAY + 3_600_000)
    private val usage = FakeUsageSource().apply { events = since(2) }
    private val noticeBus = NoticeBus()
    private var labels: suspend () -> Map<String, String> = { emptyMap() }
    private val viewModel by lazy {
        val repository = ScreenTimeRepository(
            usage,
            { labels() },
            clock,
            "own",
            mainRule.dispatcher
        )
        ScreenTimeViewModel(repository, noticeBus)
    }

    private fun since(back: Long) =
        listOf(UsageEvent("android", UsageEventType.STARTUP, (20_000 - back) * DAY))

    private fun openScreen() {
        viewModel.resetToLoading()
        viewModel.reloadKeepingSelection()
    }

    private fun state() = viewModel.uiState.value as ScreenTimeUiState.Days

    private fun dates() = state().daysOldestFirst.map { it.date }

    @Test
    fun openLoadsAndSelectsTodayEvenAfterAnotherDayWasSelected() = runTest(mainRule.dispatcher) {
        assertEquals(ScreenTimeUiState.Loading, viewModel.uiState.value)
        openScreen()
        runCurrent()
        assertEquals(listOf(today.minusDays(2), today.minusDays(1), today), dates())
        assertEquals(today, state().selected)

        viewModel.selectDay(today.minusDays(1))
        assertEquals(today.minusDays(1), state().selected)
        viewModel.selectDay(today.minusDays(9))
        assertEquals(today.minusDays(1), state().selected)

        viewModel.resetToLoading()
        runCurrent()
        assertEquals(ScreenTimeUiState.Loading, viewModel.uiState.value)
        viewModel.reloadKeepingSelection()
        runCurrent()
        assertEquals(today, state().selected)
    }

    @Test
    fun openCancelsARunningLoad() = runTest(mainRule.dispatcher) {
        val gate = CompletableDeferred<Map<String, String>>()
        labels = { gate.await() }
        viewModel.reloadKeepingSelection()
        runCurrent()
        viewModel.resetToLoading()
        gate.complete(emptyMap())
        runCurrent()
        assertEquals(ScreenTimeUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun withoutAccessItAsksForItAndRefreshPicksUpTheGrant() = runTest(mainRule.dispatcher) {
        usage.access = false
        viewModel.selectDay(today)
        openScreen()
        runCurrent()
        assertEquals(ScreenTimeUiState.NeedsAccess, viewModel.uiState.value)

        usage.access = true
        viewModel.reloadKeepingSelection()
        runCurrent()
        assertEquals(today, state().selected)

        usage.access = false
        viewModel.reloadKeepingSelection()
        runCurrent()
        assertEquals(ScreenTimeUiState.NeedsAccess, viewModel.uiState.value)
    }

    @Test
    fun refreshKeepsTheOldDaysMeanwhileAndTheSelectedDay() = runTest(mainRule.dispatcher) {
        openScreen()
        runCurrent()
        viewModel.selectDay(today.minusDays(1))
        val before = state()

        clock.now += DAY
        viewModel.reloadKeepingSelection()
        assertEquals(before, viewModel.uiState.value)
        runCurrent()
        assertEquals(today.plusDays(1), dates().last())
        assertEquals(today.minusDays(1), state().selected)

        val eventsWithoutThatDay = since(0)
        usage.events = eventsWithoutThatDay
        viewModel.reloadKeepingSelection()
        runCurrent()
        assertEquals(today.plusDays(1), state().selected)
    }

    @Test
    fun refreshAfterMidnightMovesFromTodayToTheNewToday() = runTest(mainRule.dispatcher) {
        openScreen()
        runCurrent()
        clock.now += DAY
        viewModel.reloadKeepingSelection()
        runCurrent()
        assertEquals(today.plusDays(1), state().selected)
    }

    @Test
    fun aNewerLoadCancelsTheOlderOne() = runTest(mainRule.dispatcher) {
        val gates = mutableListOf<CompletableDeferred<Map<String, String>>>()
        labels = { CompletableDeferred<Map<String, String>>().also { gates += it }.await() }
        openScreen()
        runCurrent()
        usage.events = since(1)
        viewModel.reloadKeepingSelection()
        runCurrent()
        gates[1].complete(emptyMap())
        runCurrent()
        gates[0].complete(emptyMap())
        runCurrent()
        assertEquals(listOf(today.minusDays(1), today), dates())
    }

    @Test
    fun opensAccessSettingsOrSaysItCouldNot() = runTest(mainRule.dispatcher) {
        val notices = mutableListOf<Notice>()
        backgroundScope.launch { noticeBus.events.collect { notices += it } }
        runCurrent()
        assertTrue(viewModel.openAccessSettingsOrNotify())
        runCurrent()
        assertTrue(notices.isEmpty())

        usage.settingsOpens = false
        assertFalse(viewModel.openAccessSettingsOrNotify())
        runCurrent()
        assertEquals(
            listOf(Notice(UserMessage.CouldNotOpenSettings, NoticeKind.ERROR)),
            notices
        )
    }
}
