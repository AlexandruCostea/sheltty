package io.github.alexandrucostea.sheltty.data.commands

import io.github.alexandrucostea.sheltty.core.Command
import io.github.alexandrucostea.sheltty.core.parseCommand
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CommandParser(private val dispatcher: CoroutineDispatcher = Dispatchers.Default) {
    suspend fun parse(line: String): Command? = withContext(dispatcher) { parseCommand(line) }
}
