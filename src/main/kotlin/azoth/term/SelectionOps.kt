package azoth.term

import azoth.core.Cell
import azoth.core.SelectionClamp
import com.jediterm.core.compatibility.Point
import com.jediterm.terminal.model.TerminalSelection
import com.jediterm.terminal.model.TerminalTextBuffer
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

/** Selection glue between JediTerm's panel and the pure [SelectionClamp]: clamp to real text, copy clean text, clear. */
class SelectionOps(private val panel: AzothPanel, private val buf: TerminalTextBuffer) {
    /** Cut the selection back to real text: nothing after the last character of a row, nothing on empty rows. */
    fun clamp() {
        val sel = panel.selection ?: return
        buf.lock()
        try {
            val r = SelectionClamp.clamp(Cell(sel.start.x, sel.start.y), Cell(sel.end.x, sel.end.y)) { y -> lineLen(y) }
            val clamped = r?.let { (a, b) -> TerminalSelection(Point(a.x, a.y), Point(b.x, b.y)) }
            if (clamped == null || clamped.start != sel.start || clamped.end != sel.end) JediTermInternals.setSelection(panel, clamped)
        } finally { buf.unlock() }
    }

    private fun lineLen(y: Int): Int =
        if (y < -buf.historyLinesCount || y >= buf.height) 0 else buf.getLine(y).text.trimEnd(' ', '\u0000').length

    /** Copy the (clamped) selection as clean text, then clear it. Never copies empty cells or control characters. */
    fun copyAndClear() {
        clamp()
        panel.selection?.let { sel ->
            val text = buf.run {
                lock()
                try {
                    val (a, b) = if (sel.start.y < sel.end.y || (sel.start.y == sel.end.y && sel.start.x <= sel.end.x)) sel.start to sel.end else sel.end to sel.start
                    SelectionClamp.text(Cell(a.x, a.y), Cell(b.x, b.y), { y -> if (y < -historyLinesCount || y >= height) "" else getLine(y).text }, { y -> getLine(y).isWrapped })
                } finally { unlock() }
            }
            if (text.isNotEmpty()) Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        }
        clear()
    }

    fun clear() = JediTermInternals.setSelection(panel, null)

    /** A click is not a selection: drop a zero-length selection JediTerm started on press. */
    fun dropEmpty() { panel.selection?.let { if (it.start == it.end) clear() } }
}
