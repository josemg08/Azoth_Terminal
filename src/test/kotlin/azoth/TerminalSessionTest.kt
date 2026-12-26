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
            val out = StringBuilder()
            val buf = CharArray(4096)
            val end = System.currentTimeMillis() + 90_000
            while (System.currentTimeMillis() < end && marker !in out) {
                if (s.connector.ready()) out.append(buf, 0, s.connector.read(buf, 0, buf.size)) else Thread.sleep(50)
            }
            assertTrue(marker in out, "output was: $out")
        } finally { s.close() }
    }
}
