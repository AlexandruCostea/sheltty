package io.github.alexandrucostea.sheltty.state.widgets

import io.github.alexandrucostea.sheltty.data.usage.LabeledAppUsage

data class AppUsageBar(
    val label: String,
    val durationMs: Long,
    val visits: Int,
    val fractionOfTopApp: Float
)

fun toAppUsageBars(appsByDuration: List<LabeledAppUsage>): List<AppUsageBar> {
    val most = appsByDuration.maxOfOrNull { it.durationMs }?.coerceAtLeast(1L) ?: 1L
    return appsByDuration.map {
        AppUsageBar(it.label, it.durationMs, it.visits, it.durationMs.toFloat() / most)
    }
}
