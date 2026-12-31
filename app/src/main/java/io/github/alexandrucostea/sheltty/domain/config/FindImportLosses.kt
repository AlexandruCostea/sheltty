package io.github.alexandrucostea.sheltty.domain.config

import io.github.alexandrucostea.sheltty.core.WidgetKind
import io.github.alexandrucostea.sheltty.data.config.ConfigRepository
import io.github.alexandrucostea.sheltty.data.config.ConfigState
import io.github.alexandrucostea.sheltty.data.lists.ListsRepository
import io.github.alexandrucostea.sheltty.data.widgets.WidgetBindings
import io.github.alexandrucostea.sheltty.data.widgets.widgetKeysOfKind
import kotlinx.coroutines.flow.first

data class ListLoss(val customTitle: String?, val itemCount: Int)

data class ImportLosses(val lists: List<ListLoss>, val appWidgetCount: Int) {
    val isEmpty: Boolean get() = lists.isEmpty() && appWidgetCount == 0
}

class FindImportLosses(
    private val configRepository: ConfigRepository,
    private val listsRepository: ListsRepository,
    private val bindings: WidgetBindings
) {
    suspend operator fun invoke(imported: ConfigState): ImportLosses {
        val widgets = imported.config.widgets
        val titles = configRepository.state.value?.config?.widgets.orEmpty()
            .associate { it.savedDataKey to it.title }
        val lostLists = listsRepository.countItemsInListsNotIn(
            widgets.widgetKeysOfKind(WidgetKind.LIST)
        ).map { (key, itemCount) -> ListLoss(titles[key], itemCount) }
        val appKeys = widgets.widgetKeysOfKind(WidgetKind.APP)
        val appWidgetCount = bindings.appWidgetIdsByKey.first().keys.count { it !in appKeys }
        return ImportLosses(lostLists, appWidgetCount)
    }
}
