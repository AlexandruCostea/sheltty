package io.github.alexandrucostea.sheltty.state.prompt

sealed interface PromptKeyAction {
    data object Ignore : PromptKeyAction
    data class SetQuery(val query: String) : PromptKeyAction
    data class MoveSelection(val delta: Int) : PromptKeyAction
    data object Submit : PromptKeyAction
    data object Close : PromptKeyAction
}
