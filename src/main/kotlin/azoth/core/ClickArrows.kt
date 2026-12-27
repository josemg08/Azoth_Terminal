package azoth.core

/** The screen as click-to-cursor reads it: [cells] is a row as screen cells (empty outside the screen). */
class Screen(val cols: Int, val rows: Int, val alternate: Boolean, val cells: (Int) -> String, val wrapped: (Int) -> Boolean)

/** Which arrow keys a plain click means, given what is on screen. */
object ClickArrows {
    /**
     * A program that tracks the mouse and shows Claude Code's input box gets arrows for the box (see [ClaudeClick]);
     * other full-screen programs (vim, less) keep their own mouse; anything else is a shell prompt, one or more rows.
     */
    fun keys(screen: Screen, click: Cell, cursor: Cell, appTracksMouse: Boolean): String? {
        val box = if (appTracksMouse) ClaudeClick.block(cursor.y, screen.rows, screen.cells) else null
        if (box != null) return ClaudeClick.keys(click.y, click.x, cursor.y, cursor.x, screen.cols, box, box.map(screen.cells))
        if (screen.alternate) return null
        return promptKeys(screen, click, cursor)
    }

    private fun promptKeys(screen: Screen, click: Cell, cursor: Cell): String? {
        val cols = screen.cols
        val join = { r: Int -> ClickCursor.joinOf(screen.cells, screen.wrapped, r, cols) }
        val block = ClickCursor.inputBlockJoined(cursor.y, screen.rows, join)
        val info = block.map { r ->
            val c = screen.cells(r)
            val t = c.trimEnd(' ', '\u0000')
            val j = if (r == block.last) ClickCursor.Join.NONE else join(r)
            val start = if (r > block.first && join(r - 1) == ClickCursor.Join.NEWLINE) ClickCursor.continuationWidth(t) else 0
            // A typed trailing space is trimmed from the text, so the cursor's own column also counts as text.
            ClickCursor.RowInfo(start, if (j == ClickCursor.Join.WRAP) cols else maxOf(t.length, if (r == cursor.y) cursor.x else 0), j, c)
        }
        return ClickCursor.keys(click.y, click.x, cursor.y, cursor.x, cols, block, info)
    }
}
