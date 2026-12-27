package azoth

import azoth.core.Key
import azoth.core.KeyChord
import azoth.term.toChord
import java.awt.Component
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.JPanel
import kotlin.test.Test
import kotlin.test.assertEquals

class AwtKeysTest {
    private fun ev(code: Int, mods: Int = 0) = KeyEvent(JPanel() as Component, KeyEvent.KEY_PRESSED, 0L, mods, code, KeyEvent.CHAR_UNDEFINED)

    @Test fun mapsPolicyKeysAndModifiers() {
        assertEquals(KeyChord(Key.C, ctrl = true, shift = true), ev(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK or InputEvent.SHIFT_DOWN_MASK).toChord())
        assertEquals(KeyChord(Key.Tab), ev(KeyEvent.VK_TAB).toChord())
        for ((vk, k) in listOf(KeyEvent.VK_V to Key.V, KeyEvent.VK_D to Key.D, KeyEvent.VK_W to Key.W, KeyEvent.VK_Q to Key.Q, KeyEvent.VK_T to Key.T))
            assertEquals(k, ev(vk).toChord().key)
    }

    @Test fun mapsEnterWithShift() {
        assertEquals(KeyChord(Key.Enter, shift = true), ev(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK).toChord())
        assertEquals(KeyChord(Key.Enter), ev(KeyEvent.VK_ENTER).toChord())
    }

    @Test fun otherKeysAreOther() = assertEquals(Key.Other, ev(KeyEvent.VK_HOME).toChord().key)
}
