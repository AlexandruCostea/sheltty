package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.widgets.WidgetHost

class FakeWidgetHost(held: Collection<Int> = emptyList()) : WidgetHost {
    var allowBind = true
    var configure = false
    var failAllocate = false
    val held = held.toMutableList()
    val deleted = mutableListOf<Int>()
    var hostedIdsReads = 0
    private var next = 100

    override fun allocateId(): Int? {
        if (failAllocate) return null
        return next++.also { held += it }
    }

    override fun bindIfAllowed(id: Int, componentOrPackage: String) = allowBind

    override fun needsConfigure(id: Int) = configure

    override fun deleteId(id: Int) {
        held -= id
        deleted += id
    }

    override fun hostedIds(): List<Int> {
        hostedIdsReads += 1
        return held.toList()
    }
}
