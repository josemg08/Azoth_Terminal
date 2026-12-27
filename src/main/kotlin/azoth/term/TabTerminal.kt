package azoth.term

import azoth.core.KeyAction
import azoth.core.TermColors
import javax.swing.JComponent

/** What the app needs from one tab's terminal. [TerminalTab] is the real one; tests use a fake with no shell. */
interface TabTerminal {
    /** The folder the shell was started in. */
    val startDir: String
    /** The folder the shell is in now. */
    val cwd: String
    /** A program (the AI) reports it is working. */
    val busy: Boolean
    /** What to put on screen. */
    val view: JComponent
    fun focus()
    fun applyColors(c: TermColors)
    fun applyWatermark(w: Watermark?)
    fun close()
}

/** Everything a new terminal starts with. The callbacks may come from any thread, except [onCwd] and [onTabKey] (UI thread). */
class TerminalStart(
    val colors: TermColors,
    val startDir: String,
    val watermark: Watermark?,
    val onCwd: (String) -> Unit,
    val onTabKey: (KeyAction) -> Unit,
    val onActivity: () -> Unit,
)

typealias TerminalFactory = (TerminalStart) -> TabTerminal
