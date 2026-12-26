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

class ShellHookTest {
    private fun decode(arg: String) = String(java.util.Base64.getDecoder().decode(arg), Charsets.UTF_16LE)

    @Test fun powershellGetsEncodedPromptWrapper() {
        val s = ShellLauncher.withCwdHook(listOf("powershell.exe", "-NoLogo"), emptyMap())
        assertEquals(listOf("powershell.exe", "-NoLogo", "-NoExit", "-EncodedCommand"), s.command.take(4))
        val script = decode(s.command[4])
        assertEquals(true, script.contains("function global:prompt") && script.contains("]9;9;") && script.contains("AZOTHCWD:"))
        assertEquals(emptyMap(), s.env)
    }

    @Test fun cmdGetsPromptThatReportsFolder() {
        val s = ShellLauncher.withCwdHook(listOf("cmd.exe"), emptyMap())
        assertEquals(listOf("cmd.exe"), s.command)
        assertEquals("\$E]0;AZOTHCWD:\$P\$E\\\$P\$G", s.env["PROMPT"])
    }

    @Test fun cmdKeepsTheUsersPrompt() =
        assertEquals("\$E]0;AZOTHCWD:\$P\$E\\\$T \$P\$G", ShellLauncher.withCwdHook(listOf("cmd.exe"), mapOf("Prompt" to "\$T \$P\$G")).env["PROMPT"])

    @Test fun unknownShellUnchanged() =
        assertEquals(listOf("zsh"), ShellLauncher.withCwdHook(listOf("zsh"), emptyMap()).command)
}
