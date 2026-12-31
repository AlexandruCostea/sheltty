package io.github.alexandrucostea.sheltty.platform

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.Display

class LastUsedDisplay {
    @Volatile
    var displayId: Int = Display.DEFAULT_DISPLAY
        private set

    fun update(display: Display?) {
        val id = display?.displayId ?: return
        if (id != Display.INVALID_DISPLAY) displayId = id
    }

    fun launchOnLastUsedDisplay(start: (Bundle?) -> Unit): Boolean {
        val options = launchOptionsOrNull()
        return try {
            try {
                start(options)
            } catch (exception: SecurityException) {
                // Android can refuse to launch on another display.
                if (options == null) throw exception
                start(null)
            }
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun launchOptionsOrNull(): Bundle? {
        val id = displayId
        if (id == Display.INVALID_DISPLAY || id == Display.DEFAULT_DISPLAY) return null
        return ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle()
    }
}
