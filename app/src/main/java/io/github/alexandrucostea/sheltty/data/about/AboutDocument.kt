package io.github.alexandrucostea.sheltty.data.about

enum class AboutDocument(val paths: List<String>) {
    PRIVACY(listOf("PRIVACY.md")),
    RUST(listOf("licenses/rust.txt")),
    ANDROID(listOf("licenses/android.txt")),
    THEMES(listOf("NOTICE.md")),
    FONT(
        listOf(
            "licenses/JetBrainsMonoNerdFont-OFL.txt",
            "licenses/JetBrainsMonoNerdFont-README.md",
            "licenses/NerdFonts-LICENSE.txt",
            "licenses/NerdFonts-icons.txt"
        )
    )
}
