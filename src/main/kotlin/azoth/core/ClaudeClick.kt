package azoth.core

import azoth.term.cells

/**
 * Click-to-cursor in Claude Code's input box. Pure: rows are strings of screen cells (a double-width character's
 * right cell is [ClickCursor.WIDE_TAIL]), rows and columns are 0-based.
 *
 * What Claude draws: a border row of "─", the input (first row "❯" + no-break space, later rows indented by [INDENT]),
 * a border row, then its footer. Claude breaks lines itself (no wrapped flag), a long input scrolls inside the box.
 *
 * Claude's editor: Left/Right step over one character and cross a line break or a soft wrap (at a space) with one key,
 * a hard wrap in the middle of a word with none. Up/Down move one screen row and keep a goal column.
 * So a click on another row sends: Left to the start of the cursor row (this also resets the goal column), Up/Down for
 * the row distance, Right for the characters up to the click. Only the cursor row and the clicked row are measured,
 * so a trailing space or a wrap elsewhere cannot make the cursor land wrong.
 */
object ClaudeClick {
    /** Columns taken by the marker or the indent: text starts here on every row. */
    const val INDENT = 2

    /** Claude wraps text before the last columns: a row that reaches this margin is cut in the middle of a word. */
    const val MARGIN = 2

    private fun isBorder(t: String) = t.startsWith("──")
    private fun isScrolledTop(t: String) = isBorder(t) && '↑' in t

    /**
     * Rows of the input box that holds [cursorRow], or null when the cursor is not in one. Needs the marker row and a
     * border above it, or the box scrolled ("─── ↑ 3 more ───" above the first shown row), and a border below.
     * Without borders only the marker row itself is the box.
     */
    fun block(cursorRow: Int, rows: Int, text: (Int) -> String): IntRange? {
        var top = -1
        var topBorder = false
        for (r in cursorRow downTo 0) {
            val t = text(r)
            if (ClickCursor.isAppInputRow(true, t)) { top = r; topBorder = r > 0 && isBorder(text(r - 1)); break }
            if (r < cursorRow && isScrolledTop(t)) { top = r + 1; topBorder = true; break }
            if (isBorder(t)) return null
        }
        if (top < 0) return null
        val bottomBorder = (cursorRow + 1 until rows).firstOrNull { isBorder(text(it)) }
        if (topBorder && bottomBorder != null) return top..(bottomBorder - 1)
        return if (cursorRow == top) top..top else null
    }

    /** Keys that put the cursor on the clicked cell of the box, or null for no move. [cells] has one entry per row of [block]. */
    fun keys(clickRow: Int, clickCol: Int, cursorRow: Int, cursorCol: Int, cols: Int, block: IntRange, cells: List<String>): String? {
        if (clickRow !in block || cursorRow !in block || cells.size != block.last - block.first + 1) return null
        val last = block.last - block.first
        val text = cells.map { it.trimEnd(' ', '\u0000') }
        fun end(i: Int) = maxOf(INDENT, text[i].length, if (i == cursorRow - block.first) cursorCol else 0)
        fun chars(i: Int, col: Int): Int {
            var c = col.coerceIn(INDENT, end(i))
            while (c > INDENT && cells[i].getOrNull(c).let { it == ClickCursor.WIDE_TAIL || it?.isLowSurrogate() == true }) c--
            return ClickCursor.charsBetween(text[i], INDENT, c)
        }
        fun cut(i: Int) = i < last && text[i].length >= cols - MARGIN

        val ci = cursorRow - block.first
        val ti = clickRow - block.first
        val from = chars(ci, cursorCol)
        var to = chars(ti, clickCol)
        // The end of a hard-wrapped row is the start of the next row: stay on the last character of this one.
        if (cut(ti)) to = minOf(to, maxOf(0, chars(ti, end(ti)) - 1))
        if (ti == ci) return horizontal(to - from)
        val rowsDown = ti - ci
        // The cursor's Left/Right pair keeps the goal column right when it already is at the row start.
        val reset = if (from > 0) ClickCursor.LEFT.repeat(from) else if (ci == 0) ClickCursor.RIGHT + ClickCursor.LEFT else ClickCursor.LEFT + ClickCursor.RIGHT
        val vertical = (if (rowsDown > 0) ClickCursor.DOWN else ClickCursor.UP).repeat(kotlin.math.abs(rowsDown))
        return reset + vertical + ClickCursor.RIGHT.repeat(to)
    }

    private fun horizontal(delta: Int) = when {
        delta < 0 -> ClickCursor.LEFT.repeat(-delta)
        delta > 0 -> ClickCursor.RIGHT.repeat(delta)
        else -> null
    }
}
