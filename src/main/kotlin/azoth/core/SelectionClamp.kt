package azoth.core

/** A terminal cell: [x] column, [y] row (0-based, rows above the screen are negative). */
data class Cell(val x: Int, val y: Int)

/**
 * Keeps a mouse selection on real text. Cells after the last character of a row (and rows with no text) are
 * not text, so a selection never starts, ends or spans there. [lineLen] is the row length without trailing blanks.
 */
object SelectionClamp {
    /** The selection reduced to typed text (start inclusive, end exclusive), or null when nothing real is selected. */
    fun clamp(a: Cell, b: Cell, lineLen: (Int) -> Int): Pair<Cell, Cell>? {
        val (first, last) = if (a.y < b.y || (a.y == b.y && a.x <= b.x)) a to b else b to a
        var y = first.y
        var x = first.x.coerceAtLeast(0)
        // Start in empty cells: the selection really starts at the next row that has text.
        if (x >= lineLen(y)) {
            x = 0; y++
            while (y <= last.y && lineLen(y) == 0) y++
        }
        if (y > last.y) return null
        var ey = last.y
        var ex = minOf(last.x, lineLen(ey))
        // End in empty cells or at column 0 of a later row: step back to the end of the row above.
        while (ey > y && ex <= 0) { ey--; ex = lineLen(ey) }
        if (ey == y && ex <= x) return null
        return Cell(x, y) to Cell(ex, ey)
    }

    /** Text of a clamped selection. [wrapsToNext] rows continue on the next row without a line break. */
    fun text(start: Cell, end: Cell, lineText: (Int) -> String, wrapsToNext: (Int) -> Boolean): String {
        val sb = StringBuilder()
        for (y in start.y..end.y) {
            val t = lineText(y).trimEnd(' ', '\u0000')
            val from = if (y == start.y) start.x.coerceAtMost(t.length) else 0
            val to = if (y == end.y) end.x.coerceAtMost(t.length) else t.length
            if (to > from) sb.append(t, from, to)
            if (y < end.y && !wrapsToNext(y)) sb.append('\n')
        }
        return clean(sb.toString())
    }

    /** Only printable text, tabs and line breaks may leave the terminal through the clipboard. */
    fun clean(s: String) = s.filter { it >= ' ' || it == '\t' || it == '\n' }
}
