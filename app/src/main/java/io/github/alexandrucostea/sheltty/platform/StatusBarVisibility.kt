package io.github.alexandrucostea.sheltty.platform

import android.app.Activity
import android.view.Display
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class StatusBarVisibility(private val activity: Activity, private val currentDisplayId: () -> Int) {
    fun apply(keepSystemBar: Boolean) {
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (keepSystemBar || activity.isInMultiWindowMode || isSecondaryDisplay()) {
            controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    private fun isSecondaryDisplay(): Boolean {
        val id = currentDisplayId()
        return id != Display.DEFAULT_DISPLAY && id != Display.INVALID_DISPLAY
    }
}
