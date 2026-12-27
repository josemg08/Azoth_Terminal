package azoth

import azoth.core.InterruptGuard
import azoth.core.Key
import azoth.core.KeyAction
import azoth.core.KeyChord
import azoth.core.PromptLine
import azoth.core.ShellState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InterruptGuardTest {
    private val ctrlC = KeyChord(Key.C, ctrl = true)
    private val idleTyped = ShellState(running = false, lineHasText = true)
    private val idleEmpty = ShellState(running = false, lineHasText = false)
    private val running = ShellState(running = true, lineHasText = false)

    @Test fun twentyRapidPressesWithTypedTextSendNothing() {
        val g = InterruptGuard()
        repeat(20) { assertEquals(KeyAction.Block, g.decide(ctrlC, false, idleTyped, it * 50L)) }
    }
    @Test fun twentyRapidPressesAtEmptyPromptSendOne() {
        val g = InterruptGuard()
        val sent = (0 until 20).count { g.decide(ctrlC, false, idleEmpty, it * 50L) == KeyAction.Interrupt }
        assertEquals(1, sent)
    }
    @Test fun idleInterruptAllowedAgainAfterWindow() {
        val g = InterruptGuard()
        assertEquals(KeyAction.Interrupt, g.decide(ctrlC, false, idleEmpty, 0))
        assertEquals(KeyAction.Block, g.decide(ctrlC, false, idleEmpty, 1999))
        assertEquals(KeyAction.Interrupt, g.decide(ctrlC, false, idleEmpty, 2000))
    }
    @Test fun runningCommandIsInterruptedEveryPress() {
        val g = InterruptGuard()
        repeat(5) { assertEquals(KeyAction.Interrupt, g.decide(ctrlC, false, running, it * 10L)) }
    }
    @Test fun runningCommandWithPartialLineStillInterrupts() =
        assertEquals(KeyAction.Interrupt, InterruptGuard().decide(ctrlC, false, ShellState(true, true), 0))
    @Test fun selectionStillCopies() =
        assertEquals(KeyAction.Copy, InterruptGuard().decide(ctrlC, true, idleTyped, 0))
    @Test fun repeatedPasteAlwaysPastes() {
        val g = InterruptGuard()
        repeat(20) { assertEquals(KeyAction.Paste, g.decide(KeyChord(Key.V, ctrl = true), false, idleTyped, it * 10L)) }
    }
    @Test fun promptLineDetection() {
        assertFalse(PromptLine.hasTypedText("PS C:\\Users\\User> "))
        assertFalse(PromptLine.hasTypedText(""))
        assertTrue(PromptLine.hasTypedText("PS C:\\Users\\User> hello"))
        assertFalse(PromptLine.hasTypedText("user@pc:~$ "))
    }
}
