package azoth

import azoth.colors.AzothSettings
import azoth.term.AzothPanel
import azoth.term.AzothWidget
import com.jediterm.terminal.TtyConnector
import com.jediterm.terminal.emulator.mouse.MouseFormat
import com.jediterm.terminal.emulator.mouse.MouseMode
import java.awt.event.InputEvent
import java.awt.event.MouseEvent
import javax.swing.JFrame
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals

/** Real mouse events into a real AzothWidget: a plain click in the typed line must send arrow keys, also while an app tracks the mouse. */
class ClickCursorMouseTest {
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

    private fun click(p: AzothPanel, x: Int, y: Int) {
        fun ev(id: Int, mods: Int, clicks: Int) = MouseEvent(p, id, System.currentTimeMillis(), mods, x, y, clicks, false, MouseEvent.BUTTON1)
        val down = InputEvent.BUTTON1_DOWN_MASK
        ui {
            p.dispatchEvent(ev(MouseEvent.MOUSE_PRESSED, down, 1))
            p.dispatchEvent(ev(MouseEvent.MOUSE_RELEASED, 0, 1))
            p.dispatchEvent(ev(MouseEvent.MOUSE_CLICKED, 0, 1))
        }
    }

    /** Writes [line] with the cursor at its end, clicks column 10 and returns what the program received. */
    private fun sentAfterClick(mode: MouseMode, alternate: Boolean = false, line: String = "PS C:\\> hello world"): String {
        val w = ui { AzothWidget(AzothSettings()) }
        val tty = Recorder()
        val frame = ui { JFrame().apply { add(w); setSize(700, 300); isVisible = true } }
        try {
            ui {
                w.ttyConnector = tty
                if (alternate) w.terminal.useAlternateBuffer(true)
                w.terminal.writeCharacters(line)
                w.terminal.setMouseMode(mode)
                w.terminal.setMouseFormat(MouseFormat.MOUSE_FORMAT_SGR)
            }
            Thread.sleep(400)
            val p = w.terminalPanel as AzothPanel
            ui { p.doLayout() }
            click(p, p.cellWidth * 10 + 2, p.cellHeight / 2)
            Thread.sleep(100)
            return tty.sent.toString()
        } finally { ui { frame.dispose() } }
    }

    private val left = "\u001B[D"
    @Test fun clickMovesCursorPlain() = assertEquals(left.repeat(9), sentAfterClick(MouseMode.MOUSE_REPORTING_NONE))
    @Test fun clickMovesCursorWhileAppTracksMouse() = assertEquals(left.repeat(9), sentAfterClick(MouseMode.MOUSE_REPORTING_NORMAL))
    @Test fun clickMovesCursorWhileAppTracksAllMotion() = assertEquals(left.repeat(9), sentAfterClick(MouseMode.MOUSE_REPORTING_ALL_MOTION))

    /** Regression: ConPTY passes Claude Code's alternate screen and mouse tracking through; its "\u276F text" input row must still take clicks. */
    @Test fun clickMovesCursorInClaudeCodeInputBox() =
        assertEquals(left.repeat(3), sentAfterClick(MouseMode.MOUSE_REPORTING_NORMAL, alternate = true, line = "\u276F\u00A0hello world"))
    @Test fun alternateScreenWithoutPromptRowGetsNoArrows() =
        assertEquals("", sentAfterClick(MouseMode.MOUSE_REPORTING_NORMAL, alternate = true, line = "-- INSERT -- hello world"))
    @Test fun alternateScreenWithoutMouseTrackingGetsNoArrows() =
        assertEquals("", sentAfterClick(MouseMode.MOUSE_REPORTING_NONE, alternate = true, line = "\u276F hello world"))
}
