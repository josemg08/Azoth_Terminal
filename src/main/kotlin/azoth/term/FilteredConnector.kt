package azoth.term

import com.jediterm.core.util.TermSize
import com.jediterm.terminal.ProcessTtyConnector
import com.pty4j.PtyProcess
import com.pty4j.WinSize
import java.nio.charset.StandardCharsets

/** JediTerm's connection to a pty, with [filter] applied to everything the program prints. */
internal class FilteredConnector(private val pty: PtyProcess, private val command: List<String>, private val filter: (String) -> String) :
    ProcessTtyConnector(pty, StandardCharsets.UTF_8, command) {
    private val pending = StringBuilder()

    override fun getName() = command.first()
    override fun isConnected() = pty.isAlive
    override fun resize(termSize: TermSize) {
        if (pty.isAlive) pty.winSize = WinSize(termSize.columns, termSize.rows)
    }

    /** Hands out the filtered output. Never returns 0 (the reader would take it as the end). */
    override fun read(buf: CharArray, offset: Int, length: Int): Int {
        while (pending.isEmpty()) {
            val n = super.read(buf, offset, length)
            if (n < 0) return n
            pending.append(filter(String(buf, offset, n)))
        }
        val n = minOf(length, pending.length)
        pending.getChars(0, n, buf, offset)
        pending.delete(0, n)
        return n
    }

    override fun ready(): Boolean = pending.isNotEmpty() || super.ready()
}
