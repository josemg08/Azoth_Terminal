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
}
