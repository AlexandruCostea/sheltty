package io.github.alexandrucostea.sheltty.state

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NoticeStateTest {
    @Test
    fun aNoticeIsOkUnlessItSaysOtherwise() {
        assertEquals(NoticeKind.OK, Notice(UserMessage.Pinned("claude")).kind)
        assertEquals(NoticeKind.ERROR, Notice(UserMessage.CouldNotOpen("x"), NoticeKind.ERROR).kind)
    }

    @Test
    fun noticeShowsImmediatelyAndExpiresAfterThreeSeconds() = runTest {
        val bus = NoticeBus()
        val state = NoticeState(bus, backgroundScope)
        runCurrent()
        assertNull(state.current.value)

        bus.post(Notice(UserMessage.Pinned("claude")))
        runCurrent()
        assertEquals(Notice(UserMessage.Pinned("claude")), state.current.value)

        advanceTimeBy(NOTICE_DURATION_MS - 1)
        runCurrent()
        assertEquals(Notice(UserMessage.Pinned("claude")), state.current.value)

        advanceTimeBy(1)
        runCurrent()
        assertNull(state.current.value)
    }

    @Test
    fun newerNoticeReplacesPreviousAndResetsTimer() = runTest {
        val bus = NoticeBus()
        val state = NoticeState(bus, backgroundScope)
        runCurrent()

        bus.post(Notice(UserMessage.Pinned("claude")))
        advanceTimeBy(2_000)
        runCurrent()
        bus.post(Notice(UserMessage.Pinned("agy")))
        runCurrent()
        assertEquals(Notice(UserMessage.Pinned("agy")), state.current.value)

        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(Notice(UserMessage.Pinned("agy")), state.current.value)

        advanceTimeBy(1_000)
        runCurrent()
        assertNull(state.current.value)
    }

    @Test
    fun anEqualNoticeRestartsTheTimer() = runTest {
        val bus = NoticeBus()
        val state = NoticeState(bus, backgroundScope)
        runCurrent()

        bus.post(Notice(UserMessage.ConfigReloaded))
        advanceTimeBy(2_000)
        bus.post(Notice(UserMessage.ConfigReloaded))
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(Notice(UserMessage.ConfigReloaded), state.current.value)

        advanceTimeBy(1_001)
        assertNull(state.current.value)
    }

    @Test
    fun rapidBurstDropsOldestAndKeepsLatestNotice() = runTest {
        val bus = NoticeBus()
        val state = NoticeState(bus, backgroundScope)
        runCurrent()

        for (i in 1..20) {
            bus.post(Notice(UserMessage.Pinned("s$i")))
        }
        runCurrent()
        assertEquals(Notice(UserMessage.Pinned("s20")), state.current.value)
        advanceTimeBy(NOTICE_DURATION_MS)
        runCurrent()
        assertNull(state.current.value)
    }
}
