package azoth.term

import azoth.colors.AzothSettings
import azoth.colors.Palettes
import azoth.colors.TermColors
import azoth.core.KeyAction
import azoth.platform.ShellLauncher

/** One tab's terminal: its own shell (pty4j) and its own JediTerm widget. Lives until [close], visible or not. */
class TerminalTab(
    colors: TermColors = Palettes.azoth.colors,
    private val newSession: () -> TerminalSession = { TerminalSession(ShellLauncher.command(), ShellLauncher.homeDir()) },
    onTitle: (String?) -> Unit = {},
    onTabKey: (KeyAction) -> Unit = {},
) {
    private var current = newSession()
    private var closed = false
    private val shellTimer: javax.swing.Timer

    val widget: AzothWidget = run {
        installDarkSwing()
        AzothWidget(AzothSettings(colors)).apply {
            ttyConnector = current.connector
            commandRunning = { current.commandRunning() }
            this.onTabKey = onTabKey
            terminal.addApplicationTitleListener { t -> javax.swing.SwingUtilities.invokeLater { onTitle(t) } }
            start()
            onRestart = {
                current.close()
                current = newSession()
                shellEnded = false
                stop()
                terminal.reset(false)
                ttyConnector = current.connector
                start()
            }
        }
    }

    /** The colours this terminal shows right now. */
    var colors: TermColors = colors
        private set

    /** Show [c] live, including text already on screen. Any thread. */
    fun applyColors(c: TermColors) {
        colors = c
        if (javax.swing.SwingUtilities.isEventDispatchThread()) widget.applyColors(c)
        else javax.swing.SwingUtilities.invokeLater { widget.applyColors(c) }
    }

    init {
        // The shell can end by itself (exit, crash): say so and wait for Enter.
        shellTimer = javax.swing.Timer(500) { if (!widget.shellEnded && !current.pty.isAlive) widget.showEnded() }
            .apply { isRepeats = true; start() }
    }

    /** End the shell and release the widget. Safe to call twice. */
    fun close() {
        if (closed) return
        closed = true
        shellTimer.stop()
        widget.close()
        current.close()
    }
}
