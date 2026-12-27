package azoth.core

import java.nio.file.Path

/** How to start one shell: the command line plus extra environment variables. */
data class ShellStart(val command: List<String>, val env: Map<String, String> = emptyMap())

/** What differs per operating system. The core and the UI depend on this; one implementation per OS lives in `platform/`. */
interface Platform {
    /** The shell to start, as a command line. */
    fun shellCommand(): List<String>
    fun homeDir(): String
    /** [command] plus whatever makes the shell report its folder (read by [CwdOscFilter]). */
    fun withCwdHook(command: List<String>): ShellStart
    /**
     * Escape sequences the console layer writes for "no colour chosen" as explicit ANSI colours, with what they mean
     * (found -> replacement). Empty when the console layer sends real defaults.
     */
    val defaultColorEscapes: Map<String, String> get() = emptyMap()
    /** Processes (lower-case file names) the console layer runs under every shell: not a command of the user's. */
    val consoleHostProcesses: Set<String> get() = emptySet()
    /** Where Azoth keeps its files. */
    fun appDir(): Path
    /** Dark native title bar for the window with handle [hwnd]; true when it worked. */
    fun darkTitleBar(hwnd: Long): Boolean
}
