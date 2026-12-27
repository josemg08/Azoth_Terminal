package azoth

import azoth.colors.AzothSettings
import azoth.term.AzothPanel
import azoth.term.AzothWidget
import java.awt.event.MouseEvent
import javax.swing.JFrame
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Real mouse events into a real AzothPanel: a plain drag must select, also while an app asked for mouse reporting. */
class MouseSelectionTest {
    private fun <T> ui(f: () -> T): T { var r: Result<T>? = null; SwingUtilities.invokeAndWait { r = runCatching(f) }; return r!!.getOrThrow() }

    private fun drag(p: AzothPanel, x1: Int, y: Int, x2: Int) {
        fun ev(id: Int, x: Int, mods: Int) = MouseEvent(p, id, System.currentTimeMillis(), mods, x, y, if (id == MouseEvent.MOUSE_RELEASED) 1 else 1, false, MouseEvent.BUTTON1)
        val down = java.awt.event.InputEvent.BUTTON1_DOWN_MASK
        ui {
            p.dispatchEvent(ev(MouseEvent.MOUSE_PRESSED, x1, down))
            for (x in x1..x2 step 3) p.dispatchEvent(ev(MouseEvent.MOUSE_DRAGGED, x, down))
            p.dispatchEvent(ev(MouseEvent.MOUSE_DRAGGED, x2, down))
            p.dispatchEvent(ev(MouseEvent.MOUSE_RELEASED, x2, 0))
        }
    }

    private fun check(mode: com.jediterm.terminal.emulator.mouse.MouseMode) {
        val w = ui { AzothWidget(AzothSettings()) }
        val frame = ui { JFrame().apply { add(w); setSize(700, 300); isVisible = true } }
        try {
            ui { w.terminal.writeCharacters("hello world from azoth"); w.terminal.setMouseMode(mode); w.terminal.setMouseFormat(com.jediterm.terminal.emulator.mouse.MouseFormat.MOUSE_FORMAT_SGR) }
            Thread.sleep(400)
            val p = w.terminalPanel as AzothPanel
            ui { p.doLayout() }
            drag(p, p.cellWidth * 2 + 2, p.cellHeight / 2, p.cellWidth * 12 + 2)
            val sel = ui { p.selection }
            println("SELECTION $sel")
            assertNotNull(sel, "no selection after drag")
            assertTrue(sel.start != sel.end)
        } finally { ui { frame.dispose() } }
    }

    @Test fun dragSelectsPlainPrompt() = check(com.jediterm.terminal.emulator.mouse.MouseMode.MOUSE_REPORTING_NONE)
    @Test fun dragSelectsWhileAppTracksMouse() = check(com.jediterm.terminal.emulator.mouse.MouseMode.MOUSE_REPORTING_ALL_MOTION)
}
