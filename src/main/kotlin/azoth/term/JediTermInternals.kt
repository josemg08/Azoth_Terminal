package azoth.term

import com.jediterm.terminal.model.TerminalSelection
import com.jediterm.terminal.ui.TerminalPanel

/**
 * The ONE place that reaches into JediTerm's private members by reflection (JediTerm offers no API for these).
 * If a JediTerm upgrade renames something, only this object breaks.
 */
object JediTermInternals {
    /** Where the cursor block is drawn, or null when it is not showing as a filled block. */
    class Cursor(val col: Int, val row: Int)

    fun resetColorCache(panel: TerminalPanel) {
        runCatching { TerminalPanel::class.java.getDeclaredMethod("resetColorCache").apply { isAccessible = true }.invoke(panel) }
    }

    /** Replace the selection (JediTerm keeps it in a private field). */
    fun setSelection(panel: TerminalPanel, sel: TerminalSelection?) {
        TerminalPanel::class.java.getDeclaredField("mySelection").apply { isAccessible = true }.set(panel, sel)
        panel.repaint()
    }

    fun blockCursor(panel: TerminalPanel): Cursor? {
        val cursor = TerminalPanel::class.java.getDeclaredField("myCursor").apply { isAccessible = true }.get(panel)
        fun call(n: String) = cursor.javaClass.getDeclaredMethod(n).apply { isAccessible = true }.invoke(cursor)
        if ((call("computeCursorState") as Enum<*>).name != "SHOWING") return null
        if (!(call("getEffectiveShape") as Enum<*>).name.endsWith("BLOCK")) return null
        return Cursor(call("getCoordX") as Int, call("getCoordY") as Int)
    }
}
