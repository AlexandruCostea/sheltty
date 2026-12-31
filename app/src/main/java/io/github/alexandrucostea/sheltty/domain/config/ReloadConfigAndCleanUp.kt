package io.github.alexandrucostea.sheltty.domain.config

import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.config.ConfigState
import io.github.alexandrucostea.sheltty.data.lists.ListsRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.WidgetHost
import io.github.alexandrucostea.sheltty.data.widgets.widgetKeysOfKind
import io.github.alexandrucostea.sheltty.domain.widgets.UnsavedWidgetIds
import kotlinx.coroutines.flow.first

class ReloadConfigAndCleanUp(
    private val configRepository: ConfigRepository,
    private val bindings: WidgetBindings,
    private val host: WidgetHost,
    private val listsRepository: ListsRepository,
    private val unsavedIds: UnsavedWidgetIds
) {
    suspend operator fun invoke(): ConfigState {
        val bindingsBeforeRead = bindings.appWidgetIdsByKey.first()
        val loaded = configRepository.loadKeepingLastGood()
        deleteUnownedWidgetData(loaded, bindingsBeforeRead)
        return loaded
    }

    private suspend fun deleteUnownedWidgetData(
        state: ConfigState,
        bindingsBeforeRead: Map<String, Int>
    ) {
        if (state.error != null) return
        bindings.deleteStaleBindingsAndOrphanIds(
            host,
            bindingsBeforeRead,
            state.config.widgets.widgetKeysOfKind(WidgetKind.APP),
            unsavedIds::snapshot
        )
        listsRepository.deleteListsNotIn(state.config.widgets.widgetKeysOfKind(WidgetKind.LIST))
    }
}
