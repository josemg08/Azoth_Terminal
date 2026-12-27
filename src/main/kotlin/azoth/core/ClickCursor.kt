package azoth.core

/** Pure maths for click-to-cursor at the prompt. Rows and columns are 0-based screen cells. */
object ClickCursor {
    const val LEFT = "\u001B[D"
    const val RIGHT = "\u001B[C"

    /** True when [s] holds only Left/Right arrow sequences: nothing else may be sent for a mouse action. */
    fun isArrowsOnly(s: String) = s.isNotEmpty() && s.replace(LEFT, "").replace(RIGHT, "").isEmpty()

    /** Press and release within [TOLERANCE] px count as a click, not a drag. */
    const val TOLERANCE = 8
    fun isPlainClick(x0: Int, y0: Int, x1: Int, y1: Int) =
        (x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) <= TOLERANCE * TOLERANCE

    /** Same test in physical pixels: Swing coordinates are scaled by [scale] (Windows display scale, 1.25 = 125%). */
    fun isPlainClick(x0: Int, y0: Int, x1: Int, y1: Int, scale: Double): Boolean {
        val dx = (x1 - x0) * scale
        val dy = (y1 - y0) * scale
        return dx * dx + dy * dy <= TOLERANCE.toDouble() * TOLERANCE
    }

    /**
     * On the alternate screen a click may move the cursor only in a program that tracks the mouse and whose cursor row
     * is an input row: a heavy right-angle-bracket or ">" then a space or no-break space (Claude Code's prompt box uses the no-break one).
     * ConPTY passes the alternate screen through, so Claude Code lives there.
     */
    fun isAppInputRow(mouseTracking: Boolean, cursorRowText: String) =
        mouseTracking && cursorRowText.length > 1 && cursorRowText[0] in "\u276F>" && cursorRowText[1] in " \u00A0"

    /** Rows of the input that contains [cursorRow]: wrapped rows chained together. */
    fun inputBlock(cursorRow: Int, rows: Int, wrapsToNext: (Int) -> Boolean): IntRange {
        var top = cursorRow
        while (top > 0 && wrapsToNext(top - 1)) top--
        var bottom = cursorRow
        while (bottom < rows - 1 && wrapsToNext(bottom)) bottom++
        return top..bottom
    }

    /**
     * Arrow keys that move the cursor to the clicked cell, or null when the click is outside the input block.
     * [textEnd] is the cell count of the typed text from the block start, so a click past it stops at the end
     * (a Right arrow at the end of the line could accept a PSReadLine suggestion).
     */
    fun keys(
        clickRow: Int, clickCol: Int, cursorRow: Int, cursorCol: Int,
        cols: Int, block: IntRange, textEnd: Int,
    ): String? {
        if (clickRow < block.first || cursorRow !in block) return null
        val from = (cursorRow - block.first) * cols + cursorCol
        // Below the last input row (or past the right edge): go to the end of the input.
        val target = if (clickRow > block.last) Int.MAX_VALUE
        else (clickRow - block.first) * cols + clickCol.coerceIn(0, cols - 1)
        val to = minOf(target, maxOf(textEnd, from))
        val delta = to - from
        return when {
            delta < 0 -> LEFT.repeat(-delta)
            delta > 0 -> RIGHT.repeat(delta)
            else -> null
        }
    }

    /** How a screen row connects to the next one inside one input. */
    enum class Join { NONE, WRAP, NEWLINE }

    /** One screen row of an input block: [start] first editable column, [end] column after the last character. */
    data class RowInfo(val start: Int, val end: Int, val join: Join)

    /** Continuation prompt PSReadLine prints for later lines of a multi-line input. */
    private val continuation = Regex("^>+ ")
    fun continuationWidth(rowText: String): Int = continuation.find(rowText)?.value?.length ?: 0

    /**
     * Join of row [r] to row [r+1] from what is on screen. ConPTY repaints do not always set the wrapped flag, so a row
     * that is full to the last column also counts as wrapped, and a next row that starts with ">> " is a new input line.
     */
    fun joinOf(rowText: (Int) -> String, isWrappedFlag: (Int) -> Boolean, r: Int, cols: Int): Join {
        val t = rowText(r).trimEnd(' ', '\u0000')
        if (isWrappedFlag(r) || t.length >= cols) return Join.WRAP
        if (continuationWidth(rowText(r + 1)) > 0) return Join.NEWLINE
        return Join.NONE
    }

    /** Rows of the input holding [cursorRow]; [join] tells how row r connects to r+1. */
    fun inputBlockJoined(cursorRow: Int, rows: Int, join: (Int) -> Join): IntRange {
        var top = cursorRow
        while (top > 0 && join(top - 1) != Join.NONE) top--
        var bottom = cursorRow
        while (bottom < rows - 1 && join(bottom) != Join.NONE) bottom++
        return top..bottom
    }

    /**
     * Arrow keys to the clicked cell for an input of several rows (wrapped and/or continuation lines).
     * [info] has one entry per block row. Clicks left of the text stop at its start, clicks past it at its end,
     * clicks below the block go to the end of the input, clicks above it are ignored. A line break counts as one key.
     */
    fun keys(clickRow: Int, clickCol: Int, cursorRow: Int, cursorCol: Int, cols: Int, block: IntRange, info: List<RowInfo>): String? {
        if (clickRow < block.first || cursorRow !in block || info.size != block.last - block.first + 1) return null
        val offsets = IntArray(info.size)
        var acc = 0
        for (i in info.indices) {
            offsets[i] = acc
            val r = info[i]
            acc += (if (r.join == Join.WRAP) cols else r.end - r.start) + (if (r.join == Join.NEWLINE) 1 else 0)
        }
        fun pos(i: Int, col: Int): Int {
            val r = info[i]
            val hi = if (r.join == Join.WRAP) cols else maxOf(r.start, r.end)
            val lo = if (r.join == Join.WRAP) 0 else r.start
            return offsets[i] + col.coerceIn(lo, hi) - lo
        }
        val ci = cursorRow - block.first
        val from = pos(ci, cursorCol)
        val last = info.lastIndex
        val end = pos(last, info[last].end)
        val target = if (clickRow > block.last) Int.MAX_VALUE else pos(clickRow - block.first, clickCol)
        val to = minOf(target, maxOf(end, from))
        val delta = to - from
        return when {
            delta < 0 -> LEFT.repeat(-delta)
            delta > 0 -> RIGHT.repeat(delta)
            else -> null
        }
    }
}
