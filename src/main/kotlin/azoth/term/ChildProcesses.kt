package azoth.term

/**
 * A command is running when the shell [pid] has a child process other than [ignored] (the console hosts).
 * When that cannot be read the answer is yes: Ctrl+C must still interrupt.
 */
fun hasChildCommand(pid: Long, ignored: Set<String>): Boolean = runCatching {
    ProcessHandle.of(pid).map { h ->
        h.children().anyMatch { c ->
            val name = c.info().command().map { it.substringAfterLast('\\').substringAfterLast('/').lowercase() }.orElse("")
            name !in ignored
        }
    }.orElse(true)
}.getOrDefault(true)
