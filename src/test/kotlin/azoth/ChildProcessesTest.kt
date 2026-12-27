package azoth

import azoth.platform.WindowsPlatform
import azoth.term.hasChildCommand
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChildProcessesTest {
    @Test fun aChildProcessIsACommandUnlessItIsIgnored() {
        val child = ProcessBuilder("cmd.exe", "/c", "ping -n 30 127.0.0.1 >nul").start()
        try {
            val me = ProcessHandle.current().pid()
            assertTrue(hasChildCommand(me, emptySet()))
            val all = ProcessHandle.current().children().map { it.info().command().orElse("").substringAfterLast('\\').lowercase() }.toList().toSet()
            assertFalse(hasChildCommand(me, all))
        } finally { child.descendants().forEach { it.destroy() }; child.destroy() }
    }

    @Test fun anUnknownProcessCountsAsBusy() = assertTrue(hasChildCommand(Long.MAX_VALUE, emptySet()))

    @Test fun windowsIgnoresItsConsoleHosts() = assertTrue("conhost.exe" in WindowsPlatform.consoleHostProcesses)
}
