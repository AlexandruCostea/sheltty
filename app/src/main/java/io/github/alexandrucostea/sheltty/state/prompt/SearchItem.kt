package io.github.alexandrucostea.sheltty.state.prompt

import io.github.alexandrucostea.sheltty.core.MatchedCommand
import io.github.alexandrucostea.sheltty.core.MatchedEntry

sealed interface SearchItem {
    data class Entry(val entry: MatchedEntry) : SearchItem
    data class Command(val command: MatchedCommand) : SearchItem
}
