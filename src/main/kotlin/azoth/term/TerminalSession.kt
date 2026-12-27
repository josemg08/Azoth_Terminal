package azoth.term

import azoth.core.CwdOscFilter
import azoth.core.EscapeRewriter
import azoth.core.Platform
import azoth.core.ShellStart
import azoth.core.TabActivity
import com.jediterm.terminal.TtyConnector
import com.pty4j.PtyProcess
import com.pty4j.PtyProcessBuilder

/**
 * One shell running in a pty4j pseudo-terminal, started in [directory]. The shell is told to report its folder
 * (see [Platform.withCwdHook]); the reports are removed from the output and passed to [onCwd] (any thread).
 * Window titles and OSC 9;4 progress go to [activity]; [onActivity] runs after each (any thread).
 */
class TerminalSession(command: List<String>, directory: String, onCwd: (String) -> Unit = {}, platform: Platform? = null, activity: TabActivity? = null, onActivity: () -> Unit = {}) {
    /** With a [platform] the shell reports its folder; without one it starts plain. */
    private val start = platform?.withCwdHook(command) ?: ShellStart(command)

    val pty: PtyProcess = PtyProcessBuilder(start.command.toTypedArray())
        .setDirectory(directory)
        .setEnvironment(System.getenv() + start.env + mapOf("TERM" to "xterm-256color", "COLORTERM" to "truecolor"))
        .setUseWinConPty(true)
        .setInitialColumns(120)
        .setInitialRows(30)
        .start()

    private val filter = CwdOscFilter(
        onTitle = { activity?.onTitle(it); onActivity() },
        onProgress = { activity?.onProgress(it); onActivity() },
        onCwd = onCwd,
    )
    private val rewriter = EscapeRewriter(platform?.defaultColorEscapes.orEmpty())
    val connector: TtyConnector = FilteredConnector(pty, command) { rewriter.feed(filter.feed(it)) }

    /** A command is running when the shell has a child process (the console host itself does not count). */
    fun commandRunning(): Boolean = runCatching {
        ProcessHandle.of(pty.pid()).map { h ->
            h.children().anyMatch { c ->
                val n = c.info().command().map { it.substringAfterLast('\\').lowercase() }.orElse("")
                n != "conhost.exe" && n != "openconsole.exe"
            }
        }.orElse(true)
    }.getOrDefault(true)

    fun close() {
        connector.close()
        pty.destroy()
    }
}
