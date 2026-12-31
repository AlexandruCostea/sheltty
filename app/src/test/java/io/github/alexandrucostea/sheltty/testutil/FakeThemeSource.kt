package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.themes.ThemeSource
import io.github.alexandrucostea.sheltty.data.themes.sortForDisplay
import java.io.IOException

class FakeThemeSource(bundled: Map<String, String> = emptyMap()) : ThemeSource {
    val bundled: MutableMap<String, String> = bundled.toMutableMap()
    var listBundledError: IOException? = null
    var readError: IOException? = null

    override suspend fun listBundledNames(): List<String> {
        listBundledError?.let { throw it }
        return sortForDisplay(bundled.keys)
    }

    override suspend fun readTheme(name: String): String {
        readError?.let { throw it }
        return bundled[name] ?: throw IOException("No theme file $name")
    }
}
