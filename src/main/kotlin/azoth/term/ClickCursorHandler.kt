package azoth.term

import azoth.core.ClickCursor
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
        val cols = buf.width
        val rows = buf.height
        val clickRow = y / panel.cellHeight
        val clickCol = x / panel.cellWidth
        val cursorRow = terminal.cursorY - 1
        val cursorCol = terminal.cursorX - 1
        val keys: String? = buf.run {
            lock()
            try {
                val text = { r: Int -> if (r in 0 until rows) getLine(r).text else "" }
                // Full-screen programs (vim, less) keep their own mouse; only a TUI that tracks the mouse and shows an input row (Claude Code) gets arrows.
                if (isUsingAlternateBuffer && !ClickCursor.isAppInputRow(panel.mouseReporting, text(cursorRow))) return
                val join = { r: Int -> ClickCursor.joinOf(text, { x -> getLine(x).isWrapped }, r, cols) }
                val block = ClickCursor.inputBlockJoined(cursorRow, rows, join)
                val info = block.map { r ->
                    val t = text(r).trimEnd(' ', '\u0000')
                    val start = if (r > block.first && join(r - 1) == ClickCursor.Join.NEWLINE) ClickCursor.continuationWidth(t) else 0
                    ClickCursor.RowInfo(start, maxOf(t.length, if (r == cursorRow) cursorCol else 0), if (r == block.last) ClickCursor.Join.NONE else join(r))
                }
                ClickCursor.keys(clickRow, clickCol, cursorRow, cursorCol, cols, block, info)
            } finally { unlock() }
        }
        if (keys == null || !ClickCursor.isArrowsOnly(keys)) return
        tty()?.write(keys)
    }
}
