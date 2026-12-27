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

    /** Draws [screen] rows (row 0 first), puts the cursor at [cursor] (row, col), clicks [click] (row, col) and returns what the program received. */
    private fun sentAfterClickOn(screen: List<String>, cursor: Pair<Int, Int>, click: Pair<Int, Int>, mode: MouseMode, alternate: Boolean): String {
        val w = ui { AzothWidget(AzothSettings()) }
        val tty = Recorder()
        val frame = ui { JFrame().apply { add(w); setSize(1000, 400); isVisible = true } }
        try {
            ui {
                w.ttyConnector = tty
                if (alternate) w.terminal.useAlternateBuffer(true)
                screen.forEachIndexed { r, line -> w.terminal.cursorPosition(1, r + 1); w.terminal.writeCharacters(line) }
                w.terminal.cursorPosition(cursor.second + 1, cursor.first + 1)
                w.terminal.setMouseMode(mode)
                w.terminal.setMouseFormat(MouseFormat.MOUSE_FORMAT_SGR)
            }
            Thread.sleep(400)
            val p = w.terminalPanel as AzothPanel
            ui { p.doLayout() }
            click(p, p.cellWidth * click.second + 2, p.cellHeight * click.first + p.cellHeight / 2)
            Thread.sleep(100)
            return tty.sent.toString()
        } finally { ui { frame.dispose() } }
    }

    private val up = "\u001B[A"
    private val down = "\u001B[B"
    private val right = "\u001B[C"
    private val rule = "\u2500".repeat(60)
    private val claudeBox = listOf("answer text", rule, "\u276F\u00A0first line", "  second line", "  third", rule, "  Sonnet footer")

    private fun inClaude(cursor: Pair<Int, Int>, click: Pair<Int, Int>) =
        sentAfterClickOn(claudeBox, cursor, click, MouseMode.MOUSE_REPORTING_NORMAL, alternate = true)

    /** Claude Code's box with three rows: a click on any row moves the cursor there (Left to row start, Up/Down, Right). */
    @Test fun claudeBoxClickOnFirstRowFromLastRow() = assertEquals(left.repeat(5) + up.repeat(2) + right.repeat(3), inClaude(4 to 7, 2 to 5))
    @Test fun claudeBoxClickOnMiddleRowFromLastRow() = assertEquals(left.repeat(5) + up + right.repeat(4), inClaude(4 to 7, 3 to 6))
    @Test fun claudeBoxClickOnLastRowFromFirstRow() = assertEquals(left.repeat(8) + down.repeat(2) + right.repeat(3), inClaude(2 to 10, 4 to 5))
    @Test fun claudeBoxClickOnSameRowStillUsesArrowsOnly() = assertEquals(left.repeat(3), inClaude(4 to 7, 4 to 4))
    @Test fun claudeBoxClickAboveAndBelowDoNothing() {
        assertEquals("", inClaude(4 to 7, 0 to 5))
        assertEquals("", inClaude(4 to 7, 6 to 5))
    }

    /** Plain PowerShell: ">>" continuation lines. */
    private fun inPowerShell(cursor: Pair<Int, Int>, click: Pair<Int, Int>, screen: List<String>) =
        sentAfterClickOn(screen, cursor, click, MouseMode.MOUSE_REPORTING_NONE, alternate = false)
    private val psMulti = listOf("PS C:\\> if (1) {", ">> foo", ">> bar")

    @Test fun powerShellContinuationClickOnEveryLine() {
        assertEquals(left.repeat(5), inPowerShell(2 to 6, 1 to 5, psMulti))                 // fo|o + break + bar
        assertEquals(left.repeat(5 + 1 + 3 + 1 + 3), inPowerShell(2 to 6, 0 to 11, psMulti)) // 5 chars of "if (1) {" + break + foo + break + bar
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
