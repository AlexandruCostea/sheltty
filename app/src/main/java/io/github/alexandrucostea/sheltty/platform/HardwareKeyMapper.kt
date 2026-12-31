package io.github.alexandrucostea.sheltty.platform

import android.view.KeyEvent
import io.github.alexandrucostea.sheltty.state.prompt.PromptKey

sealed interface HardwareKeyAction {
    data object GoBack : HardwareKeyAction

    data class Press(val key: PromptKey) : HardwareKeyAction

    data class Type(val text: String) : HardwareKeyAction

    data object Ignore : HardwareKeyAction
}

object HardwareKeyMapper {
    // Away from home only Escape counts, because the prompt is not there to take the rest.
    fun actionFor(event: KeyEvent, onHome: Boolean): HardwareKeyAction {
        if (!onHome) {
            return if (event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
                HardwareKeyAction.GoBack
            } else {
                HardwareKeyAction.Ignore
            }
        }
        val key = promptKeyFor(event.keyCode)
        if (key != null) return HardwareKeyAction.Press(key)
        val unicode = event.unicodeChar
        return if (unicode != 0 &&
            !event.isCtrlPressed &&
            !event.isAltPressed &&
            !event.isMetaPressed &&
            !Character.isISOControl(unicode)
        ) {
            HardwareKeyAction.Type(String(Character.toChars(unicode)))
        } else {
            HardwareKeyAction.Ignore
        }
    }

    private fun promptKeyFor(keyCode: Int): PromptKey? = when (keyCode) {
        KeyEvent.KEYCODE_DEL -> PromptKey.Backspace
        KeyEvent.KEYCODE_DPAD_UP -> PromptKey.Up
        KeyEvent.KEYCODE_DPAD_DOWN -> PromptKey.Down
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> PromptKey.Enter
        KeyEvent.KEYCODE_ESCAPE -> PromptKey.Escape
        else -> null
    }
}
