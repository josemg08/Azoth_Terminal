package azoth

import azoth.core.Platform
import azoth.core.ShellStart
import java.nio.file.Path

/** A platform for tests: no real shell lookup, no native calls. */
class FakePlatform(private val dir: Path = Path.of("fake-appdir"), private val shell: List<String> = listOf("fakesh")) : Platform {
    override fun shellCommand() = shell
    override fun homeDir() = "fake-home"
    override fun withCwdHook(command: List<String>) = ShellStart(command)
    override fun appDir() = dir
    override fun darkTitleBar(hwnd: Long) = false
}
