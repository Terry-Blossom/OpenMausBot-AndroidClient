package com.openmausbot.companion.ui

/**
 * Which Return presses send the draft.
 *
 * By default, only a hardware Return without Shift sends (the phone's own
 * keyboard inserts a newline, like Messages, and the arrow button on the chat
 * bar is the one send). When [shiftEnterOnly] is enabled, Return inserts a
 * newline and Shift+Return sends instead. Kept outside Compose so the rule is
 * testable without a key event.
 */
object ComposerReturn {
    fun sends(
        isReturnKey: Boolean,
        keyDown: Boolean,
        shift: Boolean,
        fromSoftwareKeyboard: Boolean,
        shiftEnterOnly: Boolean = false,
    ): Boolean {
        if (!isReturnKey || !keyDown) return false
        return if (shiftEnterOnly) shift else !shift && !fromSoftwareKeyboard
    }
}
