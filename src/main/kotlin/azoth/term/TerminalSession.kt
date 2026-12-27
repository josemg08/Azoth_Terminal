package azoth.term

import azoth.core.CwdOscFilter
import azoth.core.EscapeRewriter
import azoth.core.Platform
import azoth.core.TabActivity
import azoth.core.ShellStart
import com.jediterm.core.util.TermSize
import com.jediterm.terminal.ProcessTtyConnector
import com.jediterm.terminal.TtyConnector
import com.pty4j.PtyProcess
import com.pty4j.PtyProcessBuilder
import com.pty4j.WinSize
import java.nio.charset.StandardCharsets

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
    private val ready = StringBuilder()

    val connector: TtyConnector = object : ProcessTtyConnector(pty, StandardCharsets.UTF_8, command) {
        override fun getName() = command.first()
        override fun isConnected() = pty.isAlive
        override fun resize(termSize: TermSize) {
            if (pty.isAlive) pty.winSize = WinSize(termSize.columns, termSize.rows)
        }

        /** Hands out the output without the folder reports. Never returns 0 (the reader would take it as the end). */
        override fun read(buf: CharArray, offset: Int, length: Int): Int {
            while (ready.isEmpty()) {
                val n = super.read(buf, offset, length)
                if (n < 0) return n
                ready.append(rewriter.feed(filter.feed(String(buf, offset, n))))
            }
            val n = minOf(length, ready.length)
            ready.getChars(0, n, buf, offset)
            ready.delete(0, n)
            return n
        }

        override fun ready(): Boolean = ready.isNotEmpty() || super.ready()
    }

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
