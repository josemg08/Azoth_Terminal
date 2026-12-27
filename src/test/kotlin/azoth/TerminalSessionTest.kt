package azoth

import azoth.platform.WindowsPlatform
import azoth.term.TerminalSession
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

class TerminalSessionTest {
    /** Plain shell (no folder hook), and a marker the typed command does not contain: only the command's output can match. */
    @Test fun echoOutputArrives() {
        val command = WindowsPlatform.shellCommand()
        val s = TerminalSession(command, WindowsPlatform.homeDir())
        val token = Random.nextInt(100_000, 999_999)
        val marker = "AZOTH$token"
        val typed = if (command.first().contains("cmd", ignoreCase = true)) "echo AZ^OTH$token" else "Write-Output ('AZ'+'OTH'+'$token')"
        try {
            s.connector.write("$typed\r")
            val out = StringBuffer()
            // Blocking reads like JediTerm's; ConPTY waits for the terminal's cursor report (ESC[6n), which JediTerm answers.
            Thread {
                val buf = CharArray(4096)
                var asked = false
                while (true) {
                    val n = s.connector.read(buf, 0, buf.size)
                    if (n < 0) break
                    out.append(buf, 0, n)
                    if (!asked && "\u001b[6n" in out) { asked = true; s.connector.write("\u001b[1;1R") }
                }
            }.apply { isDaemon = true; start() }
            val end = System.currentTimeMillis() + 90_000
            while (System.currentTimeMillis() < end && marker !in out) Thread.sleep(50)
            assertTrue(marker in out, "output was: $out")
        } finally { s.close() }
    }
}
