package io.github.alexandrucostea.sheltty.ui.common

internal class SentQueries {
    private val notYetReturned = ArrayDeque<String>()

    fun add(query: String) = notYetReturned.addLast(query)

    fun clear() = notYetReturned.clear()

    fun consumeReturned(query: String): Boolean {
        val matchIndex = notYetReturned.indexOf(query)
        if (matchIndex >= 0) {
            // Intermediate queries can be conflated away, so the earlier ones may never return.
            repeat(matchIndex + 1) { notYetReturned.removeFirst() }
        } else {
            clear()
        }
        return matchIndex >= 0
    }
}
