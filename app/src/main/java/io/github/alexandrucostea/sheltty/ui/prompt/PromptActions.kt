package io.github.alexandrucostea.sheltty.ui.prompt

import io.github.alexandrucostea.sheltty.core.MatchedCommand
import io.github.alexandrucostea.sheltty.core.MatchedEntry
import io.github.alexandrucostea.sheltty.state.prompt.AppActionRow

class PromptActions(
    val onOpenSearch: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onMoveSelection: (Int) -> Unit,
    val onSubmit: () -> Unit,
    val onEscape: () -> Unit,
    val onOpenEntry: (MatchedEntry) -> Unit,
    val onRunCommand: (MatchedCommand) -> Unit,
    val onRunAppAction: (AppActionRow) -> Unit
)
