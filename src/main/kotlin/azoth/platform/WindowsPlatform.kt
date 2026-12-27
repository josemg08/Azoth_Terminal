package azoth.platform

import azoth.core.Platform
import azoth.core.ShellStart
import java.nio.file.Path

/** Windows: PowerShell/cmd, `%APPDATA%\Azoth`, DWM title bar. Each piece is its own object so it can be tested alone. */
object WindowsPlatform : Platform {
    override fun shellCommand(): List<String> = ShellLauncher.command()
    override fun homeDir(): String = ShellLauncher.homeDir()
    override fun withCwdHook(command: List<String>): ShellStart = ShellLauncher.withCwdHook(command)
    override val defaultColorEscapes = ShellLauncher.CONPTY_DEFAULT_COLORS
    override val consoleHostProcesses = setOf("conhost.exe", "openconsole.exe")
    override fun appDir(): Path = AppDirs.dir()
    override fun darkTitleBar(hwnd: Long): Boolean = WindowTheme.darkTitleBar(hwnd)
}
