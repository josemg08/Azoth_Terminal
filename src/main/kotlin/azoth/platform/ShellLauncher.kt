package azoth.platform

import java.io.File

/** Picks the shell to start. Windows-specific names live here only. */
object ShellLauncher {
    val candidates = listOf("pwsh.exe", "powershell.exe", "cmd.exe")

    /** First candidate that [exists] reports, else the last (cmd always exists on Windows). */
    fun command(exists: (String) -> Boolean = ::onPath): List<String> {
        val shell = candidates.firstOrNull(exists) ?: candidates.last()
        return if (shell == "cmd.exe") listOf(shell) else listOf(shell, "-NoLogo")
    }

    fun homeDir(): String = System.getProperty("user.home")

    private fun onPath(name: String): Boolean =
        System.getenv("PATH").orEmpty().split(File.pathSeparator)
            .any { it.isNotBlank() && File(it, name).isFile }
}
