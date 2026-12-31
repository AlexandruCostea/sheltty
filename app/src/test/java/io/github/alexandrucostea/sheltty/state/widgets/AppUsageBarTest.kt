package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.usage.LabeledAppUsage
import io.github.alexandrucostea.sheltty.data.usage.LabeledScreenTimeDay
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AppUsageBarTest {
    @Test
    fun screenTimeBarsAreFractionsOfTheLongestAppAndCarryAccesses() {
        val view = LabeledScreenTimeDay(
            LocalDate.EPOCH,
            0,
            0,
            0,
            listOf(
                LabeledAppUsage("a", "Alpha", 400, 5),
                LabeledAppUsage("b", "Beta", 100, 2),
                LabeledAppUsage("c", "Gamma", 200, 1)
            )
        )
        val widget = WidgetUiState.ScreenTime(
            0,
            WidgetTitle.KindName(WidgetKind.SCREEN_TIME),
            2,
            view
        )
        assertEquals(2, widget.rows)
        assertEquals(
            listOf(
                AppUsageBar("Alpha", 400, 5, 1f),
                AppUsageBar("Beta", 100, 2, 0.25f),
                AppUsageBar("Gamma", 200, 1, 0.5f)
            ),
            widget.bars
        )
        val idle = WidgetUiState.ScreenTime(
            0,
            WidgetTitle.KindName(WidgetKind.SCREEN_TIME),
            2,
            LabeledScreenTimeDay(LocalDate.EPOCH, 0, 0, 0, emptyList())
        )
        assertEquals(emptyList<AppUsageBar>(), idle.bars)
        val zero =
            LabeledScreenTimeDay(
                LocalDate.EPOCH,
                0,
                0,
                0,
                listOf(LabeledAppUsage("a", "Alpha", 0, 1))
            )
        assertEquals(
            0f,
            WidgetUiState.ScreenTime(
                0,
                WidgetTitle.Text("s"),
                1,
                zero
            ).bars.single().fractionOfTopApp
        )
        assertEquals(
            emptyList<AppUsageBar>(),
            WidgetUiState.ScreenTime(0, WidgetTitle.Text("s"), 1, null).bars
        )
        assertEquals(widget.bars, toAppUsageBars(view.appsByDuration))
    }
}
