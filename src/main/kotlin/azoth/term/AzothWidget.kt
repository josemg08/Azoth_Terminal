package azoth.term

import azoth.colors.AzothSettings
import azoth.colors.TermColors
import azoth.core.ClickCursor
import azoth.core.InterruptGuard
import azoth.core.KeyAction
import azoth.core.PromptLine
import azoth.core.ShellState
import com.jediterm.terminal.model.StyleState
import com.jediterm.terminal.model.TerminalTextBuffer
import com.jediterm.terminal.ui.JediTermWidget
import com.jediterm.terminal.ui.TerminalPanel
import com.jediterm.terminal.ui.settings.SettingsProvider
import javax.swing.JScrollBar

/** JediTerm widget with a dark scrollbar and click-to-cursor at the prompt. */
class AzothWidget(private val azSettings: AzothSettings) : JediTermWidget(azSettings) {
    /** Change this terminal's colours live (call on the UI thread). */
    fun applyColors(c: TermColors) {
        (terminalPanel as AzothPanel).applyColors(c)
        background = jc(azSettings.background)
        repaint()
    }

    /** Set or remove the background icon (call on the UI thread). */
    fun applyWatermark(w: Watermark?) {
        (terminalPanel as AzothPanel).watermark = w
        terminalPanel.repaint()
    }

    /** Set by the owner: called when Enter is pressed after the shell ended. */
    var onRestart: (() -> Unit)? = null
    @Volatile var shellEnded = false

    /** Set by the owner: Ctrl+T / Ctrl+Tab / Ctrl+Shift+Tab were pressed in this terminal. */
    var onTabKey: ((KeyAction) -> Unit)? = null

    /** Print the notice in the terminal itself; Enter then restarts. */
    fun showEnded() {
        shellEnded = true
        terminal.writeCharacters("\r\n[Process ended. Press Enter to restart.]\r\n")
        terminalPanel.repaint()
    }

    /** Set by the owner: is a command (child process of the shell) running right now? */
    var commandRunning: () -> Boolean = { true }

    private fun interrupt() { ttyConnector?.write(byteArrayOf(3)) }

    /** Running command, and whether the input line holds typed text (only read from the cursor row block). */
    private fun shellState(): ShellState {
        val running = runCatching { commandRunning() }.getOrDefault(true)
        val buf = terminalTextBuffer
        val typed = buf.run {
            lock()
            try {
                val row = (terminal.cursorY - 1).coerceIn(0, height - 1)
                val block = ClickCursor.inputBlock(row, height) { r -> getLine(r).isWrapped }
                // The block's last row ends the typed text; a wrapped block means text is there.
                block.first != block.last || PromptLine.hasTypedText(getLine(block.last).text)
            } finally { unlock() }
        }
        return ShellState(running, typed)
    }

    init {
        background = jc(azSettings.background)
        val panel = terminalPanel as AzothPanel
        val selection = SelectionOps(panel, terminalTextBuffer)
        panel.addMouseListener(ClickCursorHandler(panel, selection, terminalTextBuffer, terminal) { ttyConnector })
        panel.addCustomKeyListener(KeyRouter(
            panel, selection, { shellEnded }, ::shellState, ::interrupt,
            { onTabKey?.invoke(it) }, { onRestart?.invoke() },
        ))
    }

    override fun createTerminalPanel(s: SettingsProvider, st: StyleState, b: TerminalTextBuffer): TerminalPanel =
        AzothPanel(s as AzothSettings, b, st)

    override fun createScrollBar(): JScrollBar = darkScrollBar()
}
