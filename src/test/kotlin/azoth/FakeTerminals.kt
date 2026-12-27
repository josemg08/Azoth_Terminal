package azoth

import azoth.term.TabTerminal
import azoth.term.TerminalStart
import azoth.term.Watermark
import azoth.core.TermColors
import javax.swing.JPanel

/** A terminal with no shell: tests drive [report], [start] and read what the app did to it. */
class FakeTerminal(val start: TerminalStart) : TabTerminal {
    override val startDir = start.startDir
    override var cwd = start.startDir
    override var busy = false
    override val view = JPanel()
    var colors = start.colors
    var watermark = start.watermark
    var closed = false
    override fun focus() {}
    override fun applyColors(c: TermColors) { colors = c }
    override fun applyWatermark(w: Watermark?) { watermark = w }
    override fun close() { closed = true }

    /** The shell moved to [dir]. */
    fun report(dir: String) { cwd = dir; start.onCwd(dir) }
}

/** Keeps every terminal the app asked for, in order. */
class FakeTerminals : (TerminalStart) -> TabTerminal {
    val made = mutableListOf<FakeTerminal>()
    override fun invoke(start: TerminalStart) = FakeTerminal(start).also { made += it }
}
