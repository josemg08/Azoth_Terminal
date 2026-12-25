package azoth.term

import com.jediterm.core.util.TermSize
import com.jediterm.terminal.ProcessTtyConnector
import com.jediterm.terminal.TtyConnector
import com.pty4j.PtyProcess
import com.pty4j.PtyProcessBuilder
import com.pty4j.WinSize
import java.nio.charset.StandardCharsets

/** One shell running in a pty4j pseudo-terminal. */
class TerminalSession(command: List<String>, directory: String) {
    val pty: PtyProcess = PtyProcessBuilder(command.toTypedArray())
        .setDirectory(directory)
        .setEnvironment(System.getenv() + ("TERM" to "xterm-256color"))
        .setInitialColumns(120)
        .setInitialRows(30)
        .start()

    val connector: TtyConnector = object : ProcessTtyConnector(pty, StandardCharsets.UTF_8, command) {
        override fun getName() = command.first()
        override fun isConnected() = pty.isAlive
        override fun resize(termSize: TermSize) {
            if (pty.isAlive) pty.winSize = WinSize(termSize.columns, termSize.rows)
        }
    }

    fun close() {
        connector.close()
        pty.destroy()
    }
}
