package io.github.alexandrucostea.sheltty.testutil

import io.github.alexandrucostea.sheltty.data.apps.AppInfo
import io.github.alexandrucostea.sheltty.data.apps.AppSource
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAppSource(initial: List<AppInfo> = emptyList()) : AppSource {
    override val apps = MutableStateFlow(initial)
    val launched = mutableListOf<String>()
    val infoShown = mutableListOf<String>()
    val uninstalled = mutableListOf<String>()
    var launchSucceeds = true
    var infoSucceeds = true
    var uninstallSucceeds = true

    override fun launch(id: String): Boolean {
        launched += id
        return launchSucceeds
    }

    override fun showInfo(id: String): Boolean {
        infoShown += id
        return infoSucceeds
    }

    override fun uninstall(id: String): Boolean {
        uninstalled += id
        return uninstallSucceeds
    }
}

fun app(label: String, pkg: String = "com.$label", serial: Long = 0) =
    AppInfo("$pkg/$pkg.Main#$serial", label, pkg)
