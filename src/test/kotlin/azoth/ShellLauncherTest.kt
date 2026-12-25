package azoth

import azoth.platform.ShellLauncher
import kotlin.test.Test
import kotlin.test.assertEquals

class ShellLauncherTest {
    @Test fun prefersPwsh() =
        assertEquals(listOf("pwsh.exe", "-NoLogo"), ShellLauncher.command { true })

    @Test fun fallsToWindowsPowerShell() =
        assertEquals(listOf("powershell.exe", "-NoLogo"), ShellLauncher.command { it != "pwsh.exe" })

    @Test fun fallsToCmd() =
        assertEquals(listOf("cmd.exe"), ShellLauncher.command { false })
}
