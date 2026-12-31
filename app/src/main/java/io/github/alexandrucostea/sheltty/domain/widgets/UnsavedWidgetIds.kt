package io.github.alexandrucostea.sheltty.domain.widgets

// Every [AddWidgetFlow] shares one, so cleanup can spare the ids none has saved yet.
class UnsavedWidgetIds {
    private val ids = mutableSetOf<Int>()

    @Synchronized
    fun add(id: Int) {
        ids += id
    }

    @Synchronized
    fun release(id: Int) {
        ids -= id
    }

    @Synchronized
    fun snapshot(): Set<Int> = ids.toSet()
}
