package io.github.alexandrucostea.sheltty.platform

import android.content.Context
import android.content.res.AssetManager
import io.github.alexandrucostea.sheltty.data.about.AboutSource
import io.github.alexandrucostea.sheltty.data.crab.CrabLayerSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun AssetManager.readText(path: String): String = withContext(Dispatchers.IO) {
    open(path).bufferedReader().use { it.readText() }
}

class AssetReader(context: Context) :
    CrabLayerSource,
    AboutSource {
    private val appContext = context.applicationContext

    override suspend fun readLayer(path: String): String = readAsset(path)

    // The flags object that replaces this call needs API 33.
    @Suppress("DEPRECATION")
    override fun versionName(): String =
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName.orEmpty()

    override suspend fun readAsset(path: String): String = appContext.assets.readText(path)
}
