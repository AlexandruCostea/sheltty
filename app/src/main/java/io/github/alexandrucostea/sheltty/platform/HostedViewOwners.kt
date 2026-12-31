package io.github.alexandrucostea.sheltty.platform

// AppWidgetHost keeps one view per id, so a view made for another display evicts the first.
internal class HostedViewOwners {
    private val activityIdByWidgetId = mutableMapOf<Int, Int>()
    private val widgetIdsByActivityId = mutableMapOf<Int, MutableSet<Int>>()

    fun claim(widgetId: Int, activityId: Int) {
        activityIdByWidgetId[widgetId] = activityId
        widgetIdsByActivityId.getOrPut(activityId) { mutableSetOf() }.add(widgetId)
    }

    fun hasLostViews(activityId: Int): Boolean =
        widgetIdsByActivityId[activityId].orEmpty().any { activityIdByWidgetId[it] != activityId }

    fun release(activityId: Int) {
        widgetIdsByActivityId.remove(activityId)
    }
}
