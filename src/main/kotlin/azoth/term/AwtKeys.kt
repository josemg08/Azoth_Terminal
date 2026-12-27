package azoth.term

import azoth.core.Key
import azoth.core.KeyChord
import java.awt.event.KeyEvent

/** The Swing side of [KeyChord]: maps AWT key codes to the policy's [Key]s. */
fun KeyEvent.toChord() = KeyChord(
    when (keyCode) {
        KeyEvent.VK_C -> Key.C
        KeyEvent.VK_V -> Key.V
        KeyEvent.VK_D -> Key.D
        KeyEvent.VK_W -> Key.W
        KeyEvent.VK_Q -> Key.Q
        KeyEvent.VK_T -> Key.T
        KeyEvent.VK_TAB -> Key.Tab
        KeyEvent.VK_ENTER -> Key.Enter
        else -> Key.Other
    },
    isControlDown, isShiftDown, isAltDown,
)
