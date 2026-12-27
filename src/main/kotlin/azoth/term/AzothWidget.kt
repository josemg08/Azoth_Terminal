package azoth.term

import azoth.core.KeyAction
import azoth.core.ShellState
import azoth.core.TermColors
import com.jediterm.terminal.TextStyle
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

    private fun shellState() = ShellState(
        running = runCatching { commandRunning() }.getOrDefault(true),
        lineHasText = lineHasTypedText(terminalTextBuffer, terminal.cursorY),
    )

    init {
        background = jc(azSettings.background)
        val panel = terminalPanel as AzothPanel
        panel.sendToProgram = { ttyConnector?.write(it) }
        val selection = SelectionOps(panel, terminalTextBuffer)
        panel.addMouseListener(ClickCursorHandler(panel, selection, terminalTextBuffer, terminal) { ttyConnector })
        panel.addCustomKeyListener(KeyRouter(
            panel, selection, { shellEnded }, ::shellState, ::interrupt,
            { onTabKey?.invoke(it) }, { onRestart?.invoke() },
            { claudeInputActive(panel, terminalTextBuffer, terminal) }, { ttyConnector?.write(it) },
        ))
    }

    /** Text written in the default colours stores "no colour", so a palette change recolours it too (see [DefaultColorStyleState]). */
    override fun createDefaultStyle(): StyleState = super.createDefaultStyle().let { base ->
        DefaultColorStyleState().apply { setDefaultStyle(TextStyle(base.defaultForeground, base.defaultBackground)) }
    }

    override fun createTerminalPanel(s: SettingsProvider, st: StyleState, b: TerminalTextBuffer): TerminalPanel =
        AzothPanel(s as AzothSettings, b, st)

    override fun createScrollBar(): JScrollBar = darkScrollBar()
}

/**
 * JediTerm resets the text style (SGR 0, which the shell sends after every coloured run) to the explicit default
 * colours, so the cells written afterwards keep those exact colours forever. Here a reset gives the empty style:
 * cells hold "default" and are drawn with the palette's colours of the moment.
 */
class DefaultColorStyleState : StyleState() {
    override fun reset() { current = TextStyle.EMPTY }
}
