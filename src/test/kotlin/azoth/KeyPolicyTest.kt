package azoth

import azoth.core.KeyAction
import azoth.core.KeyChord
import azoth.core.KeyPolicy
import azoth.core.Key
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KeyPolicyTest {
    private fun ctrl(code: Key, shift: Boolean = false, alt: Boolean = false) = KeyChord(code, ctrl = true, shift = shift, alt = alt)

    @Test fun ctrlCCopiesWithSelection() = assertEquals(KeyAction.Copy, KeyPolicy.decide(ctrl(Key.C), hasSelection = true))
    @Test fun ctrlCInterruptsWithoutSelection() = assertEquals(KeyAction.Interrupt, KeyPolicy.decide(ctrl(Key.C), hasSelection = false))
    @Test fun ctrlShiftCCopiesWithSelection() = assertEquals(KeyAction.Copy, KeyPolicy.decide(ctrl(Key.C, shift = true), true))
    @Test fun ctrlShiftCWithoutSelectionIsBlocked() = assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(Key.C, shift = true), false))
    @Test fun ctrlTOpensTab() = assertEquals(KeyAction.NewTab, KeyPolicy.decide(ctrl(Key.T), false))
    @Test fun ctrlTabSwitchesNext() = assertEquals(KeyAction.NextTab, KeyPolicy.decide(ctrl(Key.Tab), false))
    @Test fun ctrlShiftTabSwitchesPrevious() = assertEquals(KeyAction.PrevTab, KeyPolicy.decide(ctrl(Key.Tab, shift = true), false))
    @Test fun plainTabAndTPassThrough() {
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Tab), false))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.T), false))
    }
    @Test fun ctrlWNeverClosesATab() = assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(Key.W), false))
    @Test fun ctrlVPastes() = assertEquals(KeyAction.Paste, KeyPolicy.decide(ctrl(Key.V), false))
    @Test fun ctrlShiftVPastes() = assertEquals(KeyAction.Paste, KeyPolicy.decide(ctrl(Key.V, shift = true), true))
    @Test fun exitKeysAreBlocked() {
        for (c in listOf(Key.D, Key.W, Key.Q)) {
            assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(c), false))
            assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(c, shift = true), true))
        }
    }
    @Test fun navigationPassesThrough() {
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(ctrl(Key.Other), true))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Other), false))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.C), true)) // plain "c" is just text
    }
    @Test fun altGrIsNotCtrlAlt() = assertEquals(KeyAction.PassThrough, KeyPolicy.decide(ctrl(Key.Q, alt = true), false))

    @Test fun mashedCtrlNeverReturnsAnExitAction() {
        val rnd = Random(42)
        val codes = Key.entries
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

    private val shiftEnter = KeyChord(Key.Enter, shift = true)
    @Test fun shiftEnterInAppInputInsertsNewline() = assertEquals(KeyAction.NewlineInPrompt, KeyPolicy.decide(shiftEnter, false, inAppInput = true))
    @Test fun shiftEnterElsewhereIsUnchanged() = assertEquals(KeyAction.PassThrough, KeyPolicy.decide(shiftEnter, false))
    @Test fun plainEnterAlwaysPassesThrough() {
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Enter), false, inAppInput = true))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Enter), false))
    }
    @Test fun otherEnterChordsAreUnchanged() {
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Enter, ctrl = true), false, inAppInput = true))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Enter, ctrl = true, shift = true), false, inAppInput = true))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Enter, alt = true), false, inAppInput = true))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Enter, shift = true, alt = true), false, inAppInput = true))
    }
    @Test fun newlineIsLineFeed() = assertEquals("\n", KeyPolicy.PROMPT_NEWLINE)
    @Test fun inAppInputDoesNotChangeOtherKeys() {
        assertEquals(KeyAction.Interrupt, KeyPolicy.decide(ctrl(Key.C), false, inAppInput = true))
        assertEquals(KeyAction.Block, KeyPolicy.decide(ctrl(Key.W), false, inAppInput = true))
        assertEquals(KeyAction.PassThrough, KeyPolicy.decide(KeyChord(Key.Other, shift = true), false, inAppInput = true))
    }
}
