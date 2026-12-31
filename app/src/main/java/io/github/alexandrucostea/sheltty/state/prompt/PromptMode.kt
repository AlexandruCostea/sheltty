package io.github.alexandrucostea.sheltty.state.prompt

enum class PromptMode {
    Home,
    Search;

    companion object {
        fun keyOf(mode: PromptMode): String = when (mode) {
            Home -> "home"
            Search -> "search"
        }

        fun fromKey(key: String?): PromptMode = when (key) {
            "search" -> Search
            else -> Home
        }
    }
}
