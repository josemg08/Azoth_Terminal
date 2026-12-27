package azoth.term

import azoth.core.Cell
import azoth.core.ClickArrows
import azoth.core.ClickCursor
import azoth.core.Screen
import com.jediterm.terminal.Terminal
import com.jediterm.terminal.TtyConnector
import com.jediterm.terminal.model.TerminalTextBuffer
import java.awt.Point
import java.awt.event.InputEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.SwingUtilities

/** A plain left click on the input line moves the cursor there: sends arrow keys computed by [ClickCursor]. */
class ClickCursorHandler(
    private val panel: AzothPanel,
    private val selection: SelectionOps,
    private val buf: TerminalTextBuffer,
    private val terminal: Terminal,
    private val tty: () -> TtyConnector?,
) : MouseAdapter() {
    private var pressed: Point? = null

    override fun mousePressed(e: MouseEvent) {
        pressed = if (SwingUtilities.isLeftMouseButton(e)) e.point else null
    }

    override fun mouseReleased(e: MouseEvent) {
        selection.clamp() // nothing after the end of the text stays selected
        val p = pressed ?: return
        pressed = null
        if (!SwingUtilities.isLeftMouseButton(e) || e.clickCount != 1) return
        if (e.modifiersEx and (InputEvent.SHIFT_DOWN_MASK or InputEvent.CTRL_DOWN_MASK or InputEvent.ALT_DOWN_MASK) != 0) return
        val scale = panel.graphicsConfiguration?.defaultTransform?.scaleX ?: 1.0
        if (!ClickCursor.isPlainClick(p.x, p.y, e.x, e.y, scale)) return
        selection.dropEmpty()
        moveCursorTo(e.x, e.y)
    }

    private fun moveCursorTo(x: Int, y: Int) {
        if (panel.verticalScrollModel.value != 0) return
        if (panel.cellWidth <= 0 || panel.cellHeight <= 0) return
        val click = Cell(x / panel.cellWidth, y / panel.cellHeight)
        val cursor = Cell(terminal.cursorX - 1, terminal.cursorY - 1)
        val keys = buf.run {
            lock()
            try {
                val cols = width
                val rows = height
                val screen = Screen(
                    cols, rows, isUsingAlternateBuffer,
                    cells = { r -> if (r in 0 until rows) getLine(r).cells(cols) else "" }, wrapped = { r -> getLine(r).isWrapped },
                )
                ClickArrows.keys(screen, click, cursor, panel.mouseReporting)
            } finally { unlock() }
        }
        if (keys == null || !ClickCursor.isArrowsOnly(keys)) return
        tty()?.write(keys)
    }
}
