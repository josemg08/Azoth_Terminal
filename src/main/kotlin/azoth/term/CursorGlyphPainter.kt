package azoth.term

import azoth.colors.AzothSettings
import com.jediterm.terminal.TextStyle
import com.jediterm.terminal.model.TerminalTextBuffer
import java.awt.Graphics2D
import java.awt.RenderingHints

/**
 * JediTerm draws the cursor cell from that cell's own style (PSReadLine colours, bold...), so the glyph under the
 * block keeps its own colour. After the normal paint, redraw that one cell: cursor colour block, background-colour glyph.
 * Only while the cursor block is showing (the unfocused hollow outline is untouched).
 */
class CursorGlyphPainter(private val panel: AzothPanel, private val az: AzothSettings, private val buf: TerminalTextBuffer) {
    fun paint(g: Graphics2D) {
        val cur = JediTermInternals.blockCursor(panel) ?: return
        if (cur.row < 0 || cur.row >= buf.height) return
        buf.lock()
        val (ch, cell) = try { buf.getStyledCharAt(cur.col, cur.row) } finally { buf.unlock() }
        val x = cur.col * panel.cellWidth + panel.insetXPx
        val y = cur.row * panel.cellHeight
        g.color = jc(az.cursor)
        g.fillRect(x, y, panel.cellWidth, panel.cellHeight)
        if (ch == ' ' || ch.code < 32) return
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.font = panel.fontFor(ch, cell ?: TextStyle(null, null))
        g.color = jc(az.background)
        g.drawString(ch.toString(), x, y + panel.cellHeight - g.fontMetrics.descent)
    }
}
