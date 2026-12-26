package azoth.platform

import azoth.core.CwdOscFilter
import java.io.File
import java.util.Base64

/** How to start one shell: the command line plus extra environment variables. */
data class ShellStart(val command: List<String>, val env: Map<String, String> = emptyMap())

/** Picks the shell to start. Windows-specific names live here only. */
object ShellLauncher {
    val candidates = listOf("pwsh.exe", "powershell.exe", "cmd.exe")

    /** First candidate that [exists] reports, else the last (cmd always exists on Windows). */
    fun command(exists: (String) -> Boolean = ::onPath): List<String> {
        val shell = candidates.firstOrNull(exists) ?: candidates.last()
        return if (shell == "cmd.exe") listOf(shell) else listOf(shell, "-NoLogo")
    }

    fun homeDir(): String = System.getProperty("user.home")

    /**
     * Adds the folder report to [command]: PowerShell wraps its `prompt` to print the OSC 9;9 sequence, cmd gets a
     * PROMPT that starts with it. The sequence is read and hidden by [azoth.core.CwdOscFilter]. [env] is the
     * environment the shell will inherit (cmd keeps a PROMPT the user already set).
     */
    fun withCwdHook(command: List<String>, env: Map<String, String> = System.getenv()): ShellStart {
        val name = command.first().substringAfterLast('\\').substringAfterLast('/').lowercase().removeSuffix(".exe")
        return when (name) {
            "powershell", "pwsh" -> ShellStart(command + listOf("-NoExit", "-EncodedCommand", encode(PS_HOOK)))
            "cmd" -> {
                val user = env.entries.firstOrNull { it.key.equals("PROMPT", true) }?.value?.takeIf { it.isNotBlank() } ?: "\$P\$G"
                ShellStart(command, mapOf("PROMPT" to CMD_PREFIX + user))
            }
            else -> ShellStart(command)
        }
    }

    internal const val CMD_PREFIX = "\$E]0;${CwdOscFilter.TITLE_MARKER}\$P\$E\\"

    /** Keeps the user's own prompt text; only adds the report in front of it, for file-system folders. */
    internal val PS_HOOK = """
        ${'$'}global:__azothPrompt = ${'$'}function:prompt
        function global:prompt {
            ${'$'}l = Get-Location
            if (${'$'}l.Provider.Name -eq 'FileSystem') {
                [Console]::Out.Write([string][char]27 + ']9;9;"' + ${'$'}l.ProviderPath + '"' + [char]27 + '\')
            }
            ${'$'}Host.UI.RawUI.WindowTitle = '${CwdOscFilter.TITLE_MARKER}' + ${'$'}l.ProviderPath
            & ${'$'}global:__azothPrompt
        }
    """.trimIndent()

    private fun encode(script: String) = Base64.getEncoder().encodeToString(script.toByteArray(Charsets.UTF_16LE))

    private fun onPath(name: String): Boolean =
        System.getenv("PATH").orEmpty().split(File.pathSeparator)
            .any { it.isNotBlank() && File(it, name).isFile }
}
