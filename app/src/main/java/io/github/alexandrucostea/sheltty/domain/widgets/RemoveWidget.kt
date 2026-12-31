package io.github.alexandrucostea.sheltty.domain.widgets

import io.github.alexandrucostea.sheltty.core.WidgetConfig
import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.config.ConfigState
import io.github.alexandrucostea.sheltty.data.lists.ListsRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.WidgetHost

class RemoveWidget(
    private val configRepository: ConfigRepository,
    private val bindings: WidgetBindings,
    private val host: WidgetHost,
    private val listsRepository: ListsRepository
) {
    suspend operator fun invoke(index: Int): ConfigState? {
        val widget = configRepository.state.value?.config?.widgets?.getOrNull(index) ?: return null
        val state = configRepository.removeWidget(index)
        if (state.error == null) deleteDataOf(widget)
        return state
    }

    private suspend fun deleteDataOf(widget: WidgetConfig) {
        when (widget.kind) {
            WidgetKind.APP -> widget.savedDataKey?.let { key ->
                bindings.unbind(key)?.let(host::deleteId)
            }
            WidgetKind.LIST -> widget.savedDataKey?.let { listsRepository.deleteListWithItems(it) }
            else -> Unit
        }
    }
}
