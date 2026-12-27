package azoth

import azoth.colors.AzothSettings
import azoth.term.AzothPanel
import azoth.term.AzothWidget
import com.jediterm.terminal.TtyConnector
import com.jediterm.terminal.emulator.mouse.MouseFormat
import com.jediterm.terminal.emulator.mouse.MouseMode
import java.awt.event.MouseWheelEvent
import javax.swing.JFrame
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Real wheel events into a real AzothWidget: scrollback on the normal screen, wheel reports (never arrow keys) on the alternate screen. */
class MouseWheelTest {
    private fun <T> ui(f: () -> T): T { var r: Result<T>? = null; SwingUtilities.invokeAndWait { r = runCatching(f) }; return r!!.getOrThrow() }

    private class Recorder(private var startup: String = "") : TtyConnector {
        val sent = StringBuffer()
        override fun read(b: CharArray, o: Int, l: Int): Int {
            if (startup.isNotEmpty()) { val n = minOf(l, startup.length); startup.toCharArray(0, n).copyInto(b, o); startup = startup.substring(n); return n }
            Thread.sleep(Long.MAX_VALUE); return -1
        }
        override fun write(b: ByteArray) { sent.append(String(b)) }
        override fun write(s: String) { sent.append(s) }
        override fun isConnected() = true
        override fun waitFor() = 0
        override fun ready() = false
        override fun getName() = "recorder"
        override fun close() {}
    }

    private fun wheel(p: AzothPanel, rotation: Int, mods: Int = 0) = ui {
        // Same arguments AWT builds for a notched wheel: 3 units per notch.
        p.dispatchEvent(MouseWheelEvent(p, MouseWheelEvent.MOUSE_WHEEL, System.currentTimeMillis(), mods, 40, 40, 0, false,
            MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, rotation))
    }

    /** [sent] = all bytes the program got, [afterUp] = bytes after the wheel-up only, [moved] = scroll value change after wheel up. */
    private class Run(val sent: String, val afterUp: String, val moved: Int)

    /** Runs the wheel up (rotation -2) then down (+2). */
    private fun run(mode: MouseMode, alternate: Boolean, scrollback: Boolean, mods: Int = 0, format: MouseFormat = MouseFormat.MOUSE_FORMAT_SGR): Run {
        val w = ui { AzothWidget(AzothSettings()) }
        val tty = Recorder()
        val frame = ui { JFrame().apply { add(w); setSize(700, 300); isVisible = true } }
        try {
            ui {
                w.ttyConnector = tty
                if (scrollback) for (i in 1..200) w.terminal.writeCharacters("line $i\r\n")
                if (alternate) w.terminal.useAlternateBuffer(true)
                w.terminal.writeCharacters("prompt> hello")
                w.terminal.setMouseMode(mode)
                w.terminal.setMouseFormat(format)
            }
            Thread.sleep(400)
            val p = w.terminalPanel as AzothPanel
            ui { p.doLayout() }
            val before = ui { p.verticalScrollModel.value }
            wheel(p, -2, mods)
            val sentUp = tty.sent.toString()
            val up = ui { p.verticalScrollModel.value }
            println("mode=$mode alt=$alternate scrollback=$scrollback scroll $before -> $up")
            wheel(p, 2, mods)
            Thread.sleep(100)
            return Run(tty.sent.toString(), sentUp, up - before)
        } finally { ui { frame.dispose() } }
    }

    @Test fun plainScreenScrollsAndSendsNothing() {
        val r = run(MouseMode.MOUSE_REPORTING_NONE, alternate = false, scrollback = true)
        assertEquals("", r.sent); assertNotEquals(0, r.moved, "scrollback did not move")
    }
    @Test fun mouseTrackingScrollsAndSendsNothing() {
        val r = run(MouseMode.MOUSE_REPORTING_ALL_MOTION, alternate = false, scrollback = true)
        assertEquals("", r.sent); assertNotEquals(0, r.moved, "scrollback did not move")
    }
    @Test fun alternateScreenWithoutTrackingSendsNothing() {
        assertEquals("", run(MouseMode.MOUSE_REPORTING_NONE, alternate = true, scrollback = false).sent)
    }
    @Test fun alternateScreenWithTrackingSendsSgrWheelReports() {
        val sent = run(MouseMode.MOUSE_REPORTING_ALL_MOTION, alternate = true, scrollback = false).sent
        assertEquals(2, Regex("\u001B\\[<64;\\d+;\\d+M").findAll(sent).count(), sent)    // wheel up: -2 rotation
        assertEquals(2, Regex("\u001B\\[<65;\\d+;\\d+M").findAll(sent).count(), sent)    // wheel down: +2
        assertFalse(sent.contains("\u001B[A") || sent.contains("\u001B[B") || sent.contains("\u001BOA") || sent.contains("\u001BOB"), "arrow keys")
    }
    @Test fun reportCarriesThePointerCell() {
        val up = run(MouseMode.MOUSE_REPORTING_NORMAL, alternate = true, scrollback = false).afterUp
        val (c, r) = Regex("<64;(\\d+);(\\d+)M").find(up)!!.destructured
        assertTrue(c.toInt() in 2..20 && r.toInt() in 1..5, "cell $c,$r for pixel 40,40")
    }
    @Test fun alternateScreenWithoutSgrSendsX10Reports() {
        val sent = run(MouseMode.MOUSE_REPORTING_ALL_MOTION, alternate = true, scrollback = false, format = MouseFormat.MOUSE_FORMAT_XTERM).sent
        assertEquals(2, Regex("\u001B\\[M`..").findAll(sent).count(), sent)
        assertEquals(2, Regex("\u001B\\[Ma..").findAll(sent).count(), sent)
    }
    @Test fun shiftWheelSendsNothing() {
        assertEquals("", run(MouseMode.MOUSE_REPORTING_NONE, alternate = true, scrollback = false, mods = java.awt.event.InputEvent.SHIFT_DOWN_MASK).sent)
    }

    /** The bytes real Claude Code 2.1.358 writes at startup (captured): alternate screen, then mouse tracking 1000/1002/1003 with SGR 1006. */
    @Test fun claudeCodeStartupModesGetSgrWheelReports() {
        val w = ui { AzothWidget(AzothSettings()) }
        val tty = Recorder("\u001B[?1049h\u001B[2J\u001B[H\u001B[?1000h\u001B[?1002h\u001B[?1003h\u001B[?1006h\u001B[?25l")
        val frame = ui { JFrame().apply { add(w); setSize(700, 300); isVisible = true } }
        try {
            ui { w.ttyConnector = tty; w.start() }
            Thread.sleep(600)
            val p = w.terminalPanel as AzothPanel
            wheel(p, -1)
            Thread.sleep(100)
            assertTrue(Regex("^\u001B\\[<64;\\d+;\\d+M$").matches(tty.sent.toString()), tty.sent.toString().replace("\u001B", "<ESC>"))
        } finally { ui { frame.dispose() } }
    }
}
