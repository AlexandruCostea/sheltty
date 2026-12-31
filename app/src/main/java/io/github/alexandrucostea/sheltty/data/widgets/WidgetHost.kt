package io.github.alexandrucostea.sheltty.data.widgets

interface WidgetHost {
    fun allocateId(): Int?

    fun bindIfAllowed(id: Int, componentOrPackage: String): Boolean

    fun needsConfigure(id: Int): Boolean

    fun deleteId(id: Int)

    fun hostedIds(): List<Int>
}
