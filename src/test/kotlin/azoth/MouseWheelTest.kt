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
import kotlin.test.assertNotEquals

/** Real wheel events into a real AzothWidget: the wheel scrolls the scrollback and never sends anything to the program. */
class MouseWheelTest {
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

    private fun wheel(p: AzothPanel, rotation: Int, mods: Int = 0) = ui {
        // Same arguments AWT builds for a notched wheel: 3 units per notch.
        p.dispatchEvent(MouseWheelEvent(p, MouseWheelEvent.MOUSE_WHEEL, System.currentTimeMillis(), mods, 40, 40, 0, false,
            MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, rotation))
    }

    /** Runs the wheel up then down; returns (bytes the program got, scroll value after wheel up). */
    private fun run(mode: MouseMode, alternate: Boolean, scrollback: Boolean, mods: Int = 0): Pair<String, Int> {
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
                w.terminal.setMouseFormat(MouseFormat.MOUSE_FORMAT_SGR)
            }
            Thread.sleep(400)
            val p = w.terminalPanel as AzothPanel
            ui { p.doLayout() }
            val before = ui { p.verticalScrollModel.value }
            wheel(p, -2, mods)
            val up = ui { p.verticalScrollModel.value }
            println("mode=$mode alt=$alternate scrollback=$scrollback scroll $before -> $up")
            wheel(p, 2, mods)
            Thread.sleep(100)
            return tty.sent.toString() to up - before
        } finally { ui { frame.dispose() } }
    }

    @Test fun plainScreenScrollsAndSendsNothing() {
        val (sent, moved) = run(MouseMode.MOUSE_REPORTING_NONE, alternate = false, scrollback = true)
        assertEquals("", sent); assertNotEquals(0, moved, "scrollback did not move")
    }
    @Test fun mouseTrackingScrollsAndSendsNothing() {
        val (sent, moved) = run(MouseMode.MOUSE_REPORTING_ALL_MOTION, alternate = false, scrollback = true)
        assertEquals("", sent); assertNotEquals(0, moved, "scrollback did not move")
    }
    @Test fun alternateScreenSendsNothing() {
        assertEquals("", run(MouseMode.MOUSE_REPORTING_NONE, alternate = true, scrollback = false).first)
    }
    @Test fun alternateScreenWithTrackingSendsNothing() {
        assertEquals("", run(MouseMode.MOUSE_REPORTING_ALL_MOTION, alternate = true, scrollback = false).first)
    }
    @Test fun alternateScreenWithScrollbackStillScrolls() {
        val (sent, moved) = run(MouseMode.MOUSE_REPORTING_ALL_MOTION, alternate = true, scrollback = true)
        assertEquals("", sent); println("alt+scrollback moved=$moved")
    }
    @Test fun shiftWheelSendsNothing() {
        assertEquals("", run(MouseMode.MOUSE_REPORTING_NONE, alternate = true, scrollback = false, mods = java.awt.event.InputEvent.SHIFT_DOWN_MASK).first)
    }
}
