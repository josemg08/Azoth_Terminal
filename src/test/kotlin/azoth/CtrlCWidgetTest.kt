package azoth

import azoth.term.AzothPanel
import azoth.term.AzothSettings
import azoth.term.AzothWidget
import com.jediterm.terminal.TtyConnector
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.JFrame
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals

/** Ctrl+C in a real widget: what the program receives depends on a running command and on typed text. */
class CtrlCWidgetTest {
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

    private fun sentAfterCtrlC(line: String, running: Boolean, presses: Int = 1): String {
        val w = ui { AzothWidget(AzothSettings()) }
        val tty = Recorder()
        val frame = ui { JFrame().apply { add(w); setSize(700, 300); isVisible = true } }
        try {
            ui { w.ttyConnector = tty; w.commandRunning = { running }; w.start(); w.terminal.writeCharacters(line) }
            Thread.sleep(400)
            val p = w.terminalPanel as AzothPanel
            ui {
                repeat(presses) {
                    p.dispatchEvent(KeyEvent(p, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), InputEvent.CTRL_DOWN_MASK, KeyEvent.VK_C, '\u0003'))
                    p.dispatchEvent(KeyEvent(p, KeyEvent.KEY_TYPED, System.currentTimeMillis(), InputEvent.CTRL_DOWN_MASK, KeyEvent.VK_UNDEFINED, '\u0003'))
                }
            }
            Thread.sleep(100)
            return tty.sent.toString()
        } finally { ui { frame.dispose() } }
    }

    @Test fun aRunningCommandIsInterruptedEveryTime() = assertEquals("\u0003\u0003", sentAfterCtrlC("PS C:\\> ping x", running = true, presses = 2))
    @Test fun anIdlePromptWithTypedTextSendsNothing() = assertEquals("", sentAfterCtrlC("PS C:\\> hello", running = false))
    @Test fun anIdleEmptyPromptGetsOneInterrupt() = assertEquals("\u0003", sentAfterCtrlC("PS C:\\> ", running = false, presses = 3))
}
