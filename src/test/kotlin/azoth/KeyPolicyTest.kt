package azoth

import azoth.core.KeyAction
import azoth.core.KeyChord
import azoth.core.KeyPolicy
import java.awt.event.KeyEvent.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KeyPolicyTest {
    private fun ctrl(code: Int, shift: Boolean = false, alt: Boolean = false) = KeyChord(code, ctrl = true, shift = shift, alt = alt)

    @Test fun ctrlCCopiesWithSelection() = assertEquals(KeyAction.Copy, KeyPolicy.decide(ctrl(VK_C), hasSelection = true))
    @Test fun ctrlCInterruptsWithoutSelection() = assertEquals(KeyAction.Interrupt, KeyPolicy.decide(ctrl(VK_C), hasSelection = false))
    @Test fun ctrlShiftCCopiesWithSelection() = assertEquals(KeyAction.Copy, KeyPolicy.decide(ctrl(VK_C, shift = true), true))
    @Test fun ctrlShiftCWithoutSelectionIsBlocked() = assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(VK_C, shift = true), false))
    @Test fun ctrlTOpensTab() = assertEquals(KeyAction.NewTab, KeyPolicy.decide(ctrl(VK_T), false))
    @Test fun ctrlTabSwitchesNext() = assertEquals(KeyAction.NextTab, KeyPolicy.decide(ctrl(VK_TAB), false))
    @Test fun ctrlShiftTabSwitchesPrevious() = assertEquals(KeyAction.PrevTab, KeyPolicy.decide(ctrl(VK_TAB, shift = true), false))
    @Test fun plainTabAndTPassThrough() {
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(VK_TAB), false))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(VK_T), false))
    }
    @Test fun ctrlWNeverClosesATab() = assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(VK_W), false))
    @Test fun ctrlVPastes() = assertEquals(KeyAction.Paste, KeyPolicy.decide(ctrl(VK_V), false))
    @Test fun ctrlShiftVPastes() = assertEquals(KeyAction.Paste, KeyPolicy.decide(ctrl(VK_V, shift = true), true))
    @Test fun exitKeysAreBlocked() {
        for (c in listOf(VK_D, VK_W, VK_Q)) {
            assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(c), false))
            assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(c, shift = true), true))
        }
    }
    @Test fun navigationPassesThrough() {
        for (c in listOf(VK_HOME, VK_END, VK_LEFT, VK_RIGHT, VK_BACK_SPACE)) {
            assertEquals(KeyAction.PassThrough, KeyPolicy.decide(ctrl(c), true))
            assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(c), false))
        }
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(VK_C), true)) // plain "c" is just text
    }
    @Test fun altGrIsNotCtrlAlt() = assertEquals(KeyAction.PassThrough, KeyPolicy.decide(ctrl(VK_Q, alt = true), false))

    @Test fun mashedCtrlNeverReturnsAnExitAction() {
        val rnd = Random(42)
        val codes = (VK_A..VK_Z).toList() + listOf(VK_HOME, VK_END, VK_LEFT, VK_RIGHT, VK_ENTER, VK_ESCAPE, VK_F4, VK_TAB)
        repeat(50) {
            repeat(200) {
                val a = KeyPolicy.decide(KeyChord(codes.random(rnd), rnd.nextBoolean(), rnd.nextBoolean(), rnd.nextBoolean()), rnd.nextBoolean())
                assertTrue(a in KeyAction.entries, "unexpected $a")
            }
        }
        assertTrue(KeyAction.entries.none { it.name.contains("Exit") || it.name.contains("Close") })
    }

    @Test fun typedControlCharsAreSwallowed() {
        for (ch in listOf('\u0003', '\u0004', '\u0011', '\u0016', '\u0017')) assertTrue(KeyPolicy.swallowTyped(ch))
        assertTrue(!KeyPolicy.swallowTyped('a'))
        assertTrue(!KeyPolicy.swallowTyped('\u0001')) // Ctrl+A stays
    }
}
