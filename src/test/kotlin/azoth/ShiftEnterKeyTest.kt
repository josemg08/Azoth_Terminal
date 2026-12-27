package azoth

import azoth.colors.AzothSettings
import azoth.term.AzothPanel
import azoth.term.AzothWidget
import com.jediterm.terminal.TtyConnector
import com.jediterm.terminal.emulator.mouse.MouseFormat
import com.jediterm.terminal.emulator.mouse.MouseMode
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.JFrame
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals

/** Real key events into a real AzothWidget: Shift+Enter is a new line in Claude Code's box, and nothing else changes. */
class ShiftEnterKeyTest {
    private fun <T> ui(f: () -> T): T { var r: Result<T>? = null; SwingUtilities.invokeAndWait { r = runCatching(f) }; return r!!.getOrThrow() }

    private class Recorder : TtyConnector {
        val sent = StringBuffer()
        override fun read(b: CharArray, o: Int, l: Int): Int { Thread.sleep(Long.MAX_VALUE); return -1 }
        override fun write(b: ByteArray) { sent.append(String(b)) }
        override fun write(s: String) { sent.append(s) }
        override fun isConnected() = true
        override fun waitFor() = 0
        override fun ready() = false
        override fun getName() = "recorder"
        override fun close() {}
    }

    private val rule = "\u2500".repeat(60)
    private val claudeBox = listOf("answer text", rule, "\u276F\u00A0first line", "  second", rule, "  Sonnet footer")

    /** Draws [screen] (cursor at [cursor], row/col), presses [mods]+Enter like the OS does (pressed, typed, released) and returns what the program received. */
    private fun sentAfterEnter(screen: List<String>, cursor: Pair<Int, Int>, mode: MouseMode, alternate: Boolean, mods: Int, typed: Char = '\n'): String {
        val w = ui { AzothWidget(AzothSettings()) }
        val tty = Recorder()
        val frame = ui { JFrame().apply { add(w); setSize(1000, 400); isVisible = true } }
        try {
            ui {
                w.ttyConnector = tty; w.start()
                if (alternate) w.terminal.useAlternateBuffer(true)
                screen.forEachIndexed { r, line -> w.terminal.cursorPosition(1, r + 1); w.terminal.writeCharacters(line) }
                w.terminal.cursorPosition(cursor.second + 1, cursor.first + 1)
                w.terminal.setMouseMode(mode)
                w.terminal.setMouseFormat(MouseFormat.MOUSE_FORMAT_SGR)
            }
            Thread.sleep(400)
            val p = w.terminalPanel as AzothPanel
            ui {
                fun ev(id: Int, ch: Char) = KeyEvent(p, id, System.currentTimeMillis(), mods, if (id == KeyEvent.KEY_TYPED) 0 else KeyEvent.VK_ENTER, ch)
                p.dispatchEvent(ev(KeyEvent.KEY_PRESSED, '\n'))
                p.dispatchEvent(ev(KeyEvent.KEY_TYPED, typed))
                p.dispatchEvent(ev(KeyEvent.KEY_RELEASED, '\n'))
            }
            Thread.sleep(100)
            return tty.sent.toString()
        } finally { ui { frame.dispose() } }
    }

    private val shift = InputEvent.SHIFT_DOWN_MASK
    private fun inClaude(cursor: Pair<Int, Int>, mods: Int, typed: Char = '\n') =
        sentAfterEnter(claudeBox, cursor, MouseMode.MOUSE_REPORTING_NORMAL, alternate = true, mods = mods, typed = typed)

    @Test fun shiftEnterInClaudeFirstRowSendsOnlyLineFeed() = assertEquals("\n", inClaude(2 to 8, shift))
    @Test fun shiftEnterInClaudeContinuationRowSendsOnlyLineFeed() = assertEquals("\n", inClaude(3 to 8, shift))
    @Test fun shiftEnterTypedAsCarriageReturnIsAlsoSwallowed() = assertEquals("\n", inClaude(2 to 8, shift, typed = '\r'))
    @Test fun plainEnterInClaudeStillSends() = assertEquals("\r", inClaude(2 to 8, 0))
    @Test fun ctrlEnterInClaudeIsUnchanged() = assertEquals(inClaude(2 to 8, InputEvent.CTRL_DOWN_MASK), inClaude(2 to 8, InputEvent.CTRL_DOWN_MASK))

    @Test fun shiftEnterAboveTheBoxIsUnchanged() {
        val plain = inClaude(0 to 3, 0)
        assertEquals(plain, inClaude(0 to 3, shift))
    }

    /** PowerShell (no mouse tracking, normal screen): the key is not touched, it sends what it always sent. */
    @Test fun shiftEnterInPowerShellIsUnchanged() {
        val sent = sentAfterEnter(listOf("PS C:\\> hello"), 0 to 13, MouseMode.MOUSE_REPORTING_NONE, alternate = false, mods = shift)
        assertEquals(sentAfterEnter(listOf("PS C:\\> hello"), 0 to 13, MouseMode.MOUSE_REPORTING_NONE, alternate = false, mods = 0), sent)
        assertEquals("\r", sent)
    }
    @Test fun shiftEnterAtAPromptRowWithoutBorderBoxIsUnchanged() {
        val sent = sentAfterEnter(listOf("\u276F\u00A0hi"), 0 to 4, MouseMode.MOUSE_REPORTING_NONE, alternate = true, mods = shift)
        assertEquals("\r", sent)
    }
}
