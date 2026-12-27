package azoth.term

import azoth.core.ClaudeClick
import azoth.core.ClickCursor
import azoth.core.PromptLine
import com.jediterm.terminal.Terminal
import com.jediterm.terminal.model.TerminalLine
import com.jediterm.terminal.model.TerminalTextBuffer
import com.jediterm.terminal.util.CharUtils

/** The row's screen cells as text: empty cells are spaces, the right half of a double-width character is [ClickCursor.WIDE_TAIL]. */
fun TerminalLine.cells(cols: Int): String = buildString {
    for (c in 0 until cols) {
        val ch = runCatching { charAt(c) }.getOrDefault(CharUtils.NUL_CHAR)
        append(when (ch) { CharUtils.DWC -> ClickCursor.WIDE_TAIL; CharUtils.NUL_CHAR -> ' '; else -> ch })
    }
}

/** Is the cursor inside Claude Code's input box (an app that tracks the mouse, with the "❯" row and its borders)? Any thread. */
fun claudeInputActive(panel: AzothPanel, buf: TerminalTextBuffer, terminal: Terminal): Boolean {
    if (!panel.mouseReporting) return false
    return buf.run {
        lock()
        try {
            val rows = height
            val row = terminal.cursorY - 1
            row in 0 until rows && ClaudeClick.block(row, rows) { r -> if (r in 0 until rows) getLine(r).cells(width) else "" } != null
        } finally { unlock() }
    }
}

/** Does the input line at [cursorY] (1-based) hold typed text? Only the wrapped rows around the cursor are read. Any thread. */
fun lineHasTypedText(buf: TerminalTextBuffer, cursorY: Int): Boolean = buf.run {
    lock()
    try {
        val row = (cursorY - 1).coerceIn(0, height - 1)
        val block = ClickCursor.inputBlock(row, height) { r -> getLine(r).isWrapped }
        // The block's last row ends the typed text; a wrapped block means text is there.
        block.first != block.last || PromptLine.hasTypedText(getLine(block.last).text)
    } finally { unlock() }
}
