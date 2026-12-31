package io.github.alexandrucostea.sheltty.domain.widgets

sealed interface AddWidgetStep {
    data object Idle : AddWidgetStep

    sealed interface Pending : AddWidgetStep {
        val id: Int
        val provider: String

        val rebindKey: String?
    }

    data class Allocated(
        override val id: Int,
        override val provider: String,
        override val rebindKey: String?
    ) : Pending

    data class NeedsBindPermission(
        override val id: Int,
        override val provider: String,
        override val rebindKey: String?
    ) : Pending

    data class Bound(
        override val id: Int,
        override val provider: String,
        override val rebindKey: String?
    ) : Pending

    data class NeedsConfigure(
        override val id: Int,
        override val provider: String,
        override val rebindKey: String?
    ) : Pending

    data class Saved(val key: String) : AddWidgetStep

    data object Cancelled : AddWidgetStep

    data class Failed(val reason: String?, val line: Int? = null) : AddWidgetStep
}
