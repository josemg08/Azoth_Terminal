package azoth

import azoth.term.TerminalTab
import azoth.app.TabsController
import azoth.core.Platform
import azoth.platform.WindowsPlatform
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A real PowerShell tab prints OSC 9;4 and the tab becomes busy, then idle. */
class TabActivityRealTest {
    private fun waitFor(what: String, ms: Long = 60_000, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end && !ok()) Thread.sleep(100)
        assertTrue(ok(), "timeout: $what")
    }

    @Test fun progressReportMakesTabBusyThenIdle() {
        val app = Files.createTempDirectory("azoth-act-app").toFile()
        val platform = object : Platform by WindowsPlatform { override fun appDir() = app.toPath() }
        val c = TabsController(platform)
        try {
            val a = c.list.activeId
            c.newTab(); val b = c.list.activeId
            val tty = (c.terminals.getValue(a) as TerminalTab).widget.ttyConnector!!
            waitFor("shell up") { (c.terminals.getValue(a) as TerminalTab).widget.terminalTextBuffer.getScreenLines().contains("PS ") }
            tty.write("\$e=[char]27; [Console]::Out.Write(\"\$e]9;4;3\$e\\\"); 'x'\r")
            waitFor("tab a busy") { a in c.busy }
            assertFalse(b in c.busy)
            tty.write("[Console]::Out.Write(\"\$e]9;4;0\$e\\\"); 'y'\r")
            waitFor("tab a idle") { a !in c.busy }
        } finally { c.closeAll() }
    }
}
