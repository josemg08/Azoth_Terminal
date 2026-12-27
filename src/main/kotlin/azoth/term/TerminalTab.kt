package azoth.term

import azoth.core.KeyAction
import azoth.core.Palettes
import azoth.core.Platform
import azoth.core.TabActivity
import azoth.core.TermColors

/** One tab's terminal: its own shell (pty4j) and its own JediTerm widget. Lives until [close], visible or not. */
class TerminalTab(
    private val platform: Platform,
    colors: TermColors = Palettes.azoth.colors,
    override val startDir: String = platform.homeDir(),
    /** The shell's folder each time it reports one (EDT). */
    private val onCwd: (String) -> Unit = {},
    onTabKey: (KeyAction) -> Unit = {},
    watermark: Watermark? = null,
    /** The AI-working signals (clock injectable for tests). */
    val activity: TabActivity = TabActivity(),
    /** A title or progress signal arrived (any thread): re-read [activity]. */
    private val onActivity: () -> Unit = {},
) : TabTerminal {
    /** What the shell last reported, else where it was started. */
    @Volatile override var cwd: String = startDir
        private set
    private fun report(dir: String) { cwd = dir; javax.swing.SwingUtilities.invokeLater { onCwd(dir) } }

    private fun newSession(dir: String) = TerminalSession(platform.shellCommand(), dir, ::report, platform, activity, onActivity)
    private var current = newSession(startDir)
    private var closed = false
    private val shellTimer: javax.swing.Timer

    val widget: AzothWidget = run {
        installDarkSwing()
        AzothWidget(AzothSettings(colors)).apply {
            ttyConnector = current.connector
            commandRunning = { current.commandRunning() }
            this.onTabKey = onTabKey
            (terminalPanel as AzothPanel).watermark = watermark
            start()
            onRestart = {
                current.close()
                current = newSession(cwd.takeIf { java.io.File(it).isDirectory } ?: platform.homeDir())
                shellEnded = false
                stop()
                terminal.reset(false)
                ttyConnector = current.connector
                start()
            }
        }
    }

    override val busy: Boolean get() = activity.busy
    override val view: javax.swing.JComponent get() = widget
    override fun focus() { widget.terminalPanel.requestFocusInWindow() }

    /** The colours this terminal shows right now. */
    var colors: TermColors = colors
        private set

    /** Show [c] live, including text already on screen. Any thread. */
    override fun applyColors(c: TermColors) {
        colors = c
        if (javax.swing.SwingUtilities.isEventDispatchThread()) widget.applyColors(c)
        else javax.swing.SwingUtilities.invokeLater { widget.applyColors(c) }
    }

    /** Show or remove the background icon. Any thread. */
    override fun applyWatermark(w: Watermark?) {
        if (javax.swing.SwingUtilities.isEventDispatchThread()) widget.applyWatermark(w)
        else javax.swing.SwingUtilities.invokeLater { widget.applyWatermark(w) }
    }

    init {
        // The shell can end by itself (exit, crash): say so and wait for Enter.
        shellTimer = javax.swing.Timer(500) { if (!widget.shellEnded && !current.pty.isAlive) widget.showEnded() }
            .apply { isRepeats = true; start() }
    }

    /** End the shell and release the widget. Safe to call twice. */
    override fun close() {
        if (closed) return
        closed = true
        shellTimer.stop()
        widget.close()
        current.close()
    }
}

/** The real terminals: a pty shell and a JediTerm widget each. */
fun terminalTabs(platform: Platform): TerminalFactory = { s ->
    TerminalTab(platform, s.colors, s.startDir, s.onCwd, s.onTabKey, s.watermark, onActivity = s.onActivity)
}
