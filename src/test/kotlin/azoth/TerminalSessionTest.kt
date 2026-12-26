package azoth

import azoth.platform.WindowsPlatform
import azoth.term.TerminalSession
import kotlin.test.Test
import kotlin.test.assertTrue

class TerminalSessionTest {
    @Test fun echoOutputArrives() {
        val s = TerminalSession(WindowsPlatform.shellCommand(), WindowsPlatform.homeDir(), platform = WindowsPlatform)
        try {
            s.connector.write("echo azoth\r")
            val out = StringBuilder()
            val buf = CharArray(4096)
            val end = System.currentTimeMillis() + 30_000
            // typed echo is the 1st "azoth"; the command's output is the 2nd
            while (System.currentTimeMillis() < end && Regex("azoth").findAll(out).count() < 2) {
                if (s.connector.ready()) out.append(buf, 0, s.connector.read(buf, 0, buf.size)) else Thread.sleep(50)
            }
            assertTrue(Regex("azoth").findAll(out).count() >= 2, "output was: $out")
        } finally { s.close() }
    }
}
