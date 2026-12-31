package io.github.alexandrucostea.sheltty.state.prompt

enum class PromptCommand(val commandName: String) {
    Crab("crab"),
    Shortcuts("shortcuts"),
    Widgets("widgets"),
    Settings("settings"),
    Config("config"),
    Theme("theme"),
    Reload("reload"),
    About("about"),
    Privacy("privacy");

    companion object {
        val names: List<String> = entries.map { it.commandName }

        fun findByName(name: String): PromptCommand? = entries.firstOrNull {
            it.commandName == name
        }
    }
}
