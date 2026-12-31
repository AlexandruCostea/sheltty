package io.github.alexandrucostea.sheltty.platform

import android.content.Context
import io.github.alexandrucostea.sheltty.data.themes.ThemeSource
import io.github.alexandrucostea.sheltty.data.themes.sortForDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AssetThemeSource(context: Context) : ThemeSource {
    private val assets = context.applicationContext.assets

    private val bundledNames: List<String> by lazy {
        sortForDisplay(
            assets.list("").orEmpty()
                .filter { it.endsWith(TOML_EXT) && it != CONFIG_FILE }
                .map { it.removeSuffix(TOML_EXT) }
                .toSet()
        )
    }

    override suspend fun listBundledNames(): List<String> = withContext(Dispatchers.IO) {
        bundledNames
    }

    override suspend fun readTheme(name: String): String {
        requireSafeFileName(name, "invalid theme name: $name")
        return assets.readText("$name$TOML_EXT")
    }

    private companion object {
        const val TOML_EXT = ".toml"
    }
}
