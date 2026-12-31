package io.github.alexandrucostea.sheltty.state

import io.github.alexandrucostea.sheltty.data.config.ConfigState
import io.github.alexandrucostea.sheltty.data.lists.ListError
import io.github.alexandrucostea.sheltty.data.themes.ThemeError

sealed interface UserMessage {
    data class CouldNotOpen(val label: String) : UserMessage

    data object CouldNotOpenSettings : UserMessage

    data object CouldNotOpenFilePicker : UserMessage

    data object CouldNotOpenLink : UserMessage

    data object CouldNotOpenWidgetSetup : UserMessage

    data object WidgetAdded : UserMessage

    data class CouldNotAddWidget(val reason: String?, val configLine: Int?) : UserMessage

    data class Pinned(val label: String) : UserMessage

    data class ShortcutEnabled(val label: String) : UserMessage

    data class ThemeChanged(val name: String) : UserMessage

    data object ConfigExported : UserMessage

    data object ConfigImported : UserMessage

    data object ConfigReloaded : UserMessage

    data class ConfigProblem(val line: Int?, val reason: String) : UserMessage

    data class AddedToList(val customTitle: String?) : UserMessage

    data class UnknownCommand(val name: String) : UserMessage

    data object CouldNotReadList : UserMessage

    data object CouldNotWriteList : UserMessage

    data class UnknownTheme(val name: String) : UserMessage

    data class CouldNotRead(val reason: String?) : UserMessage

    data class Details(val untranslatedText: String) : UserMessage
}

val ConfigState.problem: UserMessage?
    get() = error?.let { UserMessage.ConfigProblem(it.line, it.reason) }

fun ListError.toUserMessage(): UserMessage = when (this) {
    ListError.CouldNotRead -> UserMessage.CouldNotReadList
    ListError.CouldNotWrite -> UserMessage.CouldNotWriteList
    is ListError.Reason -> UserMessage.Details(reason)
}

fun ThemeError.toUserMessage(): UserMessage = when (this) {
    is ThemeError.UnknownTheme -> UserMessage.UnknownTheme(name)
    is ThemeError.Reason ->
        configLine?.let { UserMessage.ConfigProblem(it, reason) } ?: UserMessage.Details(reason)
}
